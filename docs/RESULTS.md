# Measured results

Everything here was produced on a 4-core, 15 GB container with no GPU. Figures
are wall-clock, single run, unless stated otherwise.

## Wardrobe

| Operation | Input | Time |
| --- | --- | --- |
| Extract flat-lay (`u2net`) | 512x768 fixture | 1658 ms via harness, 1190 ms via HTTP |
| Suggest anchors | 395x527 cutout | under 1 ms |
| Extract worn garment (`u2net_cloth_seg`) | 1268x714 frame | 4220 ms, recorded during the feasibility spike |

The worn-garment figure is carried over from the earlier spike: it needs a real
worn photograph, which was not available when this table was written.

Category suggestion is deliberately conservative. On the synthetic fixture it
returned `dresses` at 0.16 confidence, below the 0.25 floor, and abstained. A
synthetic polygon is out of distribution, so this is the expected outcome and
not evidence about accuracy on real photographs.

## Runway analyzer

| Measure | Value |
| --- | --- |
| Clip length | 24.73 s |
| Frames sampled | 371 at 15 fps |
| Analysis time | 7.4 s |
| Usable fraction | 0.224 |
| Outcome | abstained, `insufficient_visibility` |

The clip is framed from the waist up, so the hips are never visible. Refusing
it is the correct result and is the behaviour the abstention path exists for.
No full-body walk was available, so event detection has not yet been run on
real footage.

## Numerical checks

| Check | Result |
| --- | --- |
| TPS interpolates its control points | max error 2e-13 |
| TPS identity solve | exact, 0.0 |
| DTW on identical series | cost 0.0 |
| DTW recovers a 0.25 lean offset | mean delta 0.250 |
| DTW with ragged lengths | aligns, 90 steps |
| DTW with all-missing features | refused, returns null |

## Test suite

15 tests, all passing. They cover upload validation, anchor geometry, storage
and filtering, deletion, erasure, the fixture contract, and the error envelope.

## Not measured

These are the numbers the report still needs, and none of them can be produced
without material that is not in the repository:

- Wardrobe cutout quality against hand-drawn masks on real garment photographs.
- Worn-photo extraction after skin exclusion, on a photograph that actually
  contains a forearm.
- Category suggestion accuracy on a labelled set.
- Runway event precision and recall against a coach's annotations.
- Mirror frame time and stall count on a real phone.
- Any comparison with the commercial application, which was measured only for
  duplicate frames and stall length.
