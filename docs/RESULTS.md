# Measured results

Everything here was produced on a 4-core, 15 GB container with no GPU. Figures
are wall-clock, single run, unless stated otherwise.

## Native mirror

No on-device mirror measurements exist yet. The M0 Android spike in
[`apps/android-m0-spike/`](../apps/android-m0-spike/README.md) builds and writes
a frame trace, but it has not run on the Vivo Y50 or Vivo Y30. FPS, overlay age,
hold time and thermal drift remain unmeasured until it does.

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
has no turn, so phase segmentation correctly reports a single phase.

### Real runway clips

Three free-licence clips from Mixkit, all 1280x720, all full-body:

| Clip | Description | Length | Usable | Outcome | Phases | Events |
| --- | --- | --- | --- | --- | --- | --- |
| 47779 | model walking on a runway | 18.4 s | 0.996 | ok | approach 0–16.7, turn 16.7–17.1, return 17.1–18.3 | 1 |
| 47777 | models on an outdoor catwalk | 25.8 s | 0.858 | ok | three phases | 2 |
| 52270 | model in a white dress | 11.7 s | 0.497 | abstained | — | — |

Clip 47779 is the useful one: a single model, full body throughout, walking
and then turning. The detected turn at 16.7 s matches the clip, so phase
segmentation works on real footage and not only on synthetic input.

Clip 52270 was refused at 0.497 usable frames, just under the 0.60 floor. The
model is framed more tightly there, so the feet leave the picture.

### A defect this exposed

Before any filtering, all four events reported on clip 47779 fell between
15.5 s and 18.3 s — the turn. The system was reporting the model's turn as bad
posture: shoulder tilt, head tilt and lean all spike when a person rotates,
because rotating is what those features measure.

Events inside the turn window are now discarded, which left one event at
17.6 s, just after the turn. So the filter removes the systematic false
positive but does not remove all turn-related residue; the margin is 0.3 s and
is not calibrated. This is exactly the class of defect that only appears on
real footage, and it is why the earlier synthetic tests were not evidence.

The remaining events have still not been checked against a human judgement,
so whether they are correct is unknown.

### After the research pass

The research in [WALK-RESEARCH.md](research/runway/WALK-RESEARCH.md) changed the feature set:
`shoulder_roll` became `counter_rotation`, `head_roll` became relative to the
shoulder line, and `crossing` was added. Thresholds for `lean` and `sway` are
now scaled from published variation in normal gait rather than guessed.

| Clip | Crossing mean | Crossing tightest | Counter-rotation | Events |
| --- | --- | --- | --- | --- |
| 47779, single model on a runway | 0.256 | **0.029** | -0.029 | 0 |
| 47777, several models, outdoor | 0.993 | 0.406 | +0.108 | 2 |

The two fifth-percentile ankle gaps differ by a factor of fourteen. Neither
value identifies a landing across the path. The [walk evidence review](research/runway/WALK-02.md)
explains why this comparison cannot validate crossover detection or coaching thresholds.

Two things follow, and only one is good news. The turn-related false positive is
gone: clip 47779 now reports nothing, because every event it produced fell
inside the turn or the one-second settling window after it. But zero events is
also consistent with an analyzer that has become too quiet, and without
annotations there is no way to tell a clean walk from a silenced detector.

Clip 47777 still reports two events, at 14.7 s and 14.9 s, well away from its
turn at 3.0 s. Whether they are real is unknown for the same reason.

The settling window is one gait cycle, about 1.03 s (Murray et al. 1964), rather
than the 0.3 s that was there before. That is a principled number rather than a
tuned one, but it was chosen after seeing the residue, which is a form of
fitting and should be said out loud.

## Numerical checks

| Check | Result |
| --- | --- |
| TPS interpolates its control points | max error 2e-13 |
| TPS identity solve | exact, 0.0 |
| DTW on identical series | cost 0.0 |
| DTW recovers a 0.25 lean offset | mean delta 0.250 |
| DTW with ragged lengths | aligns, 90 steps |
| DTW with all-missing features | refused, returns null |

## Release v0.1.2

| Asset | SHA-256 |
| --- | --- |
| `Fashyy-0.1.2.apk` | `4ba53ee6daf27742814412117a058c137cf3d60e7fc537379ead97cf60aaf5a7` |
| `Fashyy-Windows-x64.zip` | `161a4b5721dbde766f662cc1e40cd92976f4da5e11fad16a8f72220d82e19726` |

Tag run `50228259850` built both clients, verified the APK signature and both
hashes, and published
<https://github.com/shiyyaas/Design-Assistant/releases/tag/v0.1.2>. Device and
laptop checks are tracked in [`RELEASE-CHECKLIST.md`](RELEASE-CHECKLIST.md).

## Test suite

39 backend tests, 17 Windows core tests, and the Android unit tests all pass.
They cover upload validation, anchor geometry, runway feature geometry, storage
and filtering, deletion, erasure, the fixture contract, and the error envelope.
The numerical checks above were run ad hoc and are not part of the suite.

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
