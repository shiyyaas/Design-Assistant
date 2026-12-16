# The mirror algorithm

The retired browser implementation provides a comparison baseline for Android and Windows. This page describes the intended pipeline. [Study 04](OCCLUSION.md) reproduced a defect in the final compositing pass. Use its corrected reference when testing the native renderers. The archived source is at commit `4ce1152` (`backend/web/`); the reproduce commands in studies 03 and 04 use it.

Models: `pose_landmarker_lite` for the body, `selfie_multiclass_256x256` for the
segmentation. See [the tracking study](TRACKING.md) for model assets and output labels.

## 1. Pipeline

```
camera frame
  → pose landmarks (33 points)
  → 6 anchors in person space
  → temporal smoothing
  → TPS fitted person-space → texture-space
  → triangle mesh over the garment bounds
  → draw each triangle with its affine transform
  → mask to the "clothes" class
  → composite over the frame
  → restore hair and skin on top          ← this is the occlusion
```

## 2. Anchors

Six points, in normalised coordinates, on both the person and the garment:
`shoulder_left`, `shoulder_right`, `waist_left`, `waist_right`, `hem_left`,
`hem_right`.

On the person they come from landmarks 11, 12, 23, 24 and interpolated points
below the hips. On the garment they are stored in the wardrobe record, set at
upload time or corrected by hand.

## 3. Thin-plate spline

The spline is fitted **from person space to texture space**, not the other way
round. That choice matters: every point the renderer needs is then a forward
evaluation, with no iterative inverse.

The kernel is `U(r) = r² log r²`, evaluated on squared distance, and the system
is the standard `n + 3` block matrix (kernel block, ones, x, y) solved by
Gauss-Jordan with partial pivoting. Degenerate pivots below `1e-12` are skipped
rather than raising.

The fit produces per-control-point weights plus an affine term. Evaluating a
point is the affine term plus the weighted sum of kernels against every control
point.

## 4. Mesh and rasterisation

A regular grid is laid over the garment's bounding box — the implementation used
a fixed number of columns and rows — and each vertex is pushed through the
spline to get its texture coordinate. The grid is triangulated as two triangles
per cell.

Each triangle is drawn by clipping to its outline and setting the affine
transform implied by its three vertex correspondences, then drawing the garment
texture. On a GPU this becomes a vertex buffer with the texture coordinates as
attributes and a single draw call, which is the main reason the native version
should be cheaper.

## 5. Occlusion, without depth

The intended effect is to keep foreground hair and skin visible over the replacement garment. The archived implementation instead overwrote its restoration mask and painted the camera's original clothing back over the replacement. The [isolated Canvas check](OCCLUSION.md#finding-1--the-archived-renderer-covered-the-replacement-shirt) reproduces this behaviour.

For the next experiment, retain the camera as an opaque base and blend the warped garment only inside its alpha, the torso support and the visible clothing region. Match the mask and frame timestamps and apply the same orientation to both. Avoid a second restoration pass when hard labels already exclude skin and hair.

The tested selfie model uses 0 background, 1 hair, 2 body skin, 3 face skin, 4 clothes and 5 others. A long sleeve over the chest can share label 4 with the torso. Treat this as a separate test from a bare arm crossing.

## 6. Temporal smoothing

Anchor positions are smoothed across frames before the spline is fitted.
Smoothing is not cosmetic: an unsmoothed spline jitters, and jitter in a mirror
is more objectionable than latency, because it is constant rather than only
apparent when you move.

## 7. What the native ports must preserve

- the six anchors and their names
- the person→texture direction of the spline fit
- the mask classes used for restoration
- smoothing before fitting, not after

What they are free to change: grid resolution, how the affine is derived (a GPU
vertex buffer replaces the per-triangle transform), and the smoothing filter
itself.
