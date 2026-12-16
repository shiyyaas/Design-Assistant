# 09 · Sports replay, dance practice and gait measurement

16 December 2026 · [Research guide](README.md) · [Runway competitors](WALK-08.md)

**Preserve two ways to watch a comparison.** Play both takes at recorded speed from a shared event to judge timing. Then offer matched movement phases to examine shape. Always label which view is active. A comparison can erase the very pause a coach wants to discuss.

## Interaction patterns and code to inspect

| Source | Technique worth borrowing | Runway-specific limit |
|---|---|---|
| [Kinovea comparison guide](https://www.kinovea.org/help/en/observation/comparison.html) · [GPL v2 licence text](https://github.com/Kinovea/Kinovea/blob/master/license.md) | Set the time origin independently in two videos and link playback. Use as a manual desktop baseline. | Synchronising on departure hides arrival differences. Start before the disputed action and retain both clocks. Review GPL obligations before incorporating code. |
| [Onform comparison walkthrough](https://help.onform.com/coaching/analyze/how-to-compare-videos) · [voice-over](https://help.onform.com/coaching/analyze/how-to-record-a-voiceover) | Side by side, stacked or overlaid playback, frame stepping and drawings. | Default to side by side for different cameras. Overlay can make perspective or body proportions look like movement errors. |
| [STEEZY lesson controls](https://www.steezy.co/posts/start-here) | Mirror, loop a short section and vary playback speed. | Preserve anatomical left and right in notes. A flipped preview must never reverse the original instruction. Return to normal speed before discussing pace. |
| [MoveNet dance demo](https://github.com/talmolab/movenet-dance-demo) | MIT-labelled webcam example of matching target poses. | Useful for a deliberately held position. An intermediate pose can match despite a late entrance or wrong exit. Check model and asset terms separately. |
| [FineDiving paper and implementation](https://github.com/xujinglin/FineDiving) | Pair the complete action with ordered sub-actions and temporal boundaries. | Preserve partial passes and missing phases as such. Diving scores and a fixed sequence do not define runway quality. |

## What validated gait systems can tell us

[OpenCap’s validation study](https://journals.plos.org/ploscompbiol/article?id=10.1371/journal.pcbi.1011462) compared two iPhones with marker-based capture and force plates in ten healthy people across walking, squats, chair rises and jumps. The reported mean absolute joint-angle error was 4.5° across the evaluated tasks and angles. This is not a single-camera runway accuracy claim or an acceptable-error threshold. Inspect the [Apache-2.0 core pipeline](https://github.com/opencap-org/opencap-core) for calibration and multi-view processing. Treat models, supporting tools and hosted services separately.

[Stenum et al., 2024](https://pmc.ncbi.nlm.nih.gov/articles/PMC10965062/) compared frontal and side videos with motion capture. Some frontal step-length errors approached 30% of average step length. Depth and direction mattered. Break out approach and return in any validation table. A reliable event time does not guarantee a reliable ground distance.

## Experiment · Can our alignment hide a coaching cue?

Run from the repository root with Python and NumPy.

```sh
PYTHONPATH=backend python docs/research/runway/experiments/compare_walks.py
```

The [test](experiments/compare_walks.py) imports the project’s [alignment function](../../../backend/app/runway/align.py). It uses 90 synthetic, distinct states at 15 Hz. Each of seven channels increases linearly. This isolates the alignment algorithm from landmarks, phase detection, filtering and advice. These are deliberately simple counterexamples, not real movement accuracy estimates.

| Query against the same reference | Extra duration | Accumulated cost |
|---|---:|---:|
| Identical | 0 s | 0 |
| Hold one state for 15 extra frames | 1 s | 0 |
| Repeat every state twice | 6 s | 0 |
| Add 0.35 to arm swing for 15 frames | 0 s | 0.75 |
| Hide that arm channel for the changed interval | 0 s | 0 |
| Hide every feature at one frame | 0 s | No path |

Dynamic time warping can reuse a reference frame, so the pause and slower motion align perfectly. The cost function uses the mean absolute difference on shared channels, despite its Euclidean-distance docstring. The visible arm perturbation contributes 15 × 0.35 / 7. Once hidden, the comparison has arm data on 83.3% of frames and none over the exact event. A completely missing row makes every match there impossible. The sum also grows with path length. Avoid treating raw cost as a grade.

## Proposed review sequence

1. Pick a comparable take and a shared visible contact before the transition. If the starting foot differs, choose equivalent contacts manually or leave the clips unlinked.
2. Play from the anchor at original speed. Show arrival, settled pose and departure on separate clocks. Compare elapsed times before applying any warp.
3. Pause at the same movement phase to inspect shape. Show both source timestamps and which body parts are visible throughout the disputed interval. With missing evidence, offer manual replay.
4. Loop from the preceding approach through the first outgoing steps. Let the instructor place a cue and ask the walker to repeat it without replay.
5. Preserve an unsegmented review for curves, multiple turns and interrupted takes. The [existing segmenter](../../../backend/app/runway/phases.py) looks for the strongest reversal. A single approach-turn-return sequence cannot describe every brief.

**Pass criterion for a future prototype.** A reviewer must be able to recover the one-second pause, identify the hidden arm interval as unknown and still inspect the unaffected regions. Compare time to correct identification against manually synchronised playback. The tests above establish failure cases for the alignment cost alone.
