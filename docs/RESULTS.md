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

### Category suggestion

Measured with `scripts/evaluate_category.py` on the 8 held-out pairs of
`fashiolabs/flatlay-to-model-pairs` (CC-BY-4.0, synthetic).

| Item | Expected | Suggested | Outcome |
| --- | --- | --- | --- |
| p04 | bottoms | bottoms @ 1.00 | correct |
| p07 | dresses | dresses @ 0.40 | correct |
| p12 | tops | — | abstained |
| p27 | tops | — | abstained |
| p30 | bottoms | — | abstained |
| p35 | tops | — | abstained |
| p42 | tops | tops @ 0.57 | correct |
| p47 | tops | — | abstained |

Answered 3 of 8 (38%), abstained 5 (62%), and was correct on all three it
answered. So it never mislabels, but it is silent more often than not. The
subset is small and synthetic, which makes the 100% figure weak evidence: eight
items cannot support a precision claim, and synthetic flat-lays are cleaner than
photographs taken on a bed.

Flat-lay extraction succeeded on all eight, producing cutouts covering 37% to
50% of the frame with no flags raised.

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

A full-body walk was then run through the same pipeline: Mixkit stock clip
4855, 640x360, 11.9 s, 178 sampled frames.

| Measure | Value |
| --- | --- |
| Usable fraction | 1.0 |
| Outcome | ok |
| Phases | one, whole clip |
| Events, self-comparison | 0 |

Full visibility throughout, so the landmarks hold up on real footage. The clip
has no turn, so phase segmentation correctly reports a single phase and the
approach/turn/return split is still unexercised on real video. Zero events in
self-comparison is the expected result for a clip with no reference and is not
evidence that the detector fires when it should.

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
- Category suggestion accuracy on a larger, real set. Eight synthetic items is
  enough to show the abstention behaviour, not to state an accuracy.
- Whether reported events correspond to real defects: that needs human
  annotations, which stock footage does not carry.
- Runway event precision and recall against a coach's annotations.
- Mirror frame time and stall count on a real phone.
- Any comparison with the commercial application, which was measured only for
  duplicate frames and stall length.
