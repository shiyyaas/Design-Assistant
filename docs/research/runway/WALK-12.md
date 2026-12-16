# 12 · Camera placement and calibration

16 December 2026 · [Research guide](README.md) · [Pose outputs](WALK-11.md)

**Correct the coordinate units before tuning posture thresholds.** [MediaPipe](https://ai.google.dev/edge/mediapipe/solutions/vision/pose_landmarker/python) normalises x by image width and y by height. The [extractor](../../../backend/app/runway/landmarks.py) keeps those values. The [feature builder](../../../backend/app/runway/features.py) combines the axes as if a unit of x and y represented equal image distances.

## Reproduction against the current feature function

Run from the repository root with Python and NumPy. The [audit](experiments/walk_audit.py) also supplies the phase and confidence cases in Studies 14 and 15.

```sh
PYTHONPATH=backend python docs/research/runway/experiments/walk_audit.py
```

Hold the shoulder midpoint 10 pixels sideways and 100 pixels above the hip midpoint. Change only the canvas, as with padding. The coordinates are relative to a common origin. Translating the figure into the middle of the image leaves these offsets unchanged.

| Coordinates passed to the feature builder | Reported lean |
|---|---:|
| Equal units on both axes | 0.0995 |
| Normalised by 1280 × 720 | 0.0562 |
| Normalised by 720 × 1280 | 0.1750 |

The difference between normalised cases is about 0.119, greater than the [reference comparison threshold](../../../backend/app/runway/analyze.py) of 0.07. This calculation isolates one feature. It does not claim that a complete clip always generates an alert.

**Proposed correction.** Apply orientation metadata once. Restore x and y to square-pixel units in the actual inference frame before computing mixed-axis distances. Undo any non-uniform resize, crop and padding when mapping to the original frame. Keep display mirroring separate. Rebuild references and re-evaluate thresholds when changing units. A horizontal distance divided by another horizontal distance already cancels common scale.

## What to ask the person recording

| Task | Setup | Downgrade the result when |
|---|---|---|
| Observe route and hands | Fixed, level front view aligned with a marked lane. Test nearest and farthest points with head and shoes visible. | Device pans, another walker overlaps, or the floor is hidden. Retain only unobstructed observations. |
| Inspect contact and forward travel | Fixed side view across a short marked section, with the entire approach to the contact visible. | Far foot disappears or movement runs diagonally through the frame. |
| Resolve an ambiguous turn | Add a synchronised second view with a shared visible cue near both ends of the take. | Clocks drift or the two videos show different repetitions. Never triangulate separate takes. |

## When distance matters

1. Follow [OpenCV calibration](https://docs.opencv.org/4.14.0/d4/d94/tutorial_camera_calibration.html) for intrinsics and lens distortion with the same lens, zoom, resolution and stabilisation settings. Keep a separate set of calibration views for checking reprojection.
2. For a flat rehearsal surface, use four or more well-spread floor correspondences in general position with known lane coordinates. Fit an image-to-floor [homography](https://docs.opencv.org/4.14.0/d9/dab/tutorial_homography.html) after correcting distortion. Reserve additional measured marks near, middle and far for verification.
3. Map only a plausible point touching the floor. An ankle above the shoe and a swinging toe violate the plane assumption. Estimate uncertainty from repeated manual markings and held-out floor errors. If that range reaches both sides of a lane boundary, report placement as unresolved.
4. Recheck after camera movement or digital reframing. Without registration, describe the image and avoid centimetres. Even a perfect floor map cannot reveal a hidden contact.

[Stenum et al.](https://pmc.ncbi.nlm.nih.gov/articles/PMC10965062/) observed depth-dependent frontal step-length errors. Report approach and return separately. Require identical results for the same pixel geometry embedded in portrait and landscape canvases before a new model comparison.
