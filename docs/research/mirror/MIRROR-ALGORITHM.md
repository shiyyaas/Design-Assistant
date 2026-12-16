# The mirror algorithm

The web implementation is gone, but its behaviour is the specification the
native ports have to match. This records the pipeline exactly as it was built,
so the Android and desktop versions can be compared against it rather than
reinvented.

Models: `pose_landmarker_lite` for the body, `selfie_multiclass_256x256` for the
segmentation. Both are the same files the analyzer and wardrobe already use.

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

This is the part worth copying carefully. There is no depth sensor on a
front-facing camera, so occlusion is done by **restoring the original pixels**:

1. Composite the warped garment over the camera frame.
2. Take the segmentation mask and build a matte for the garment's own region.
3. Draw the *original frame* again, masked to that region, keeping only the
   pixels classified as **hair (1), body skin (2), face skin (3)**.

The effect is that an arm crossing the torso repaints itself over the garment,
because those pixels are classified as body skin. Hair falling over a shoulder
does the same.

Class indices follow the selfie multiclass model: 0 background, 1 hair,
2 body skin, 3 face skin, 4 clothes, 5 accessories.

Limits, stated plainly: it handles something passing *in front* of the garment.
It does not handle the garment occluding itself, and a hand the same colour as
the background will be misclassified. It also flickers without temporal
smoothing of the mask.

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
