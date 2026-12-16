# 14 · Comparing two walks without losing time

16 December 2026 · [Research guide](README.md) · [Earlier alignment experiment](WALK-09.md)

**Compare timing on the original clocks. Compare posture at corresponding events.** Preserve both answers when timing differs but movement looks similar.

## Where phase detection breaks

The [current segmenter](../../../backend/app/runway/phases.py) smooths the first feature, called lean, and takes the strongest change between neighbouring windows. This feature measures relative shoulder-to-hip offset. Translating the entire body moves both midpoints equally, so their difference stays constant. A change in lean alone can also exceed the segmenter’s threshold.

The [synthetic audit](experiments/walk_audit.py) calls the actual phase function at 15 Hz. Each example has 120 frames. The figures test invariants and do not simulate a full anatomical turn.

| Input | Output | Implication |
|---|---|---|
| All landmarks translate sideways for 60 frames, then reverse together | One 8 s phase | The internal signal cannot observe this reversal in position. |
| Hips remain fixed and both shoulders shift sideways by 12 pixels at 4 s | Approach, turn from 4.0 to 4.4 s, return | A torso adjustment was sufficient to generate a turn label. |

[Study 09](WALK-09.md) also found that repeating a pose for an extra second or duplicating every frame can produce zero dynamic time warping cost. The first problem is choosing the wrong segment. The second is discarding timing inside a correctly chosen segment.

## Comparison design

1. **Locate the path.** In a fixed calibrated view use floor contacts to infer travel direction, with visible body orientation as separate evidence. An approach directly at the camera can keep the same horizontal midpoint throughout. Allow a manual mark if depth is unresolved.
2. **Describe the sequence.** Start with the declared exercise. Permit approach, arrival, hold, change of facing, departure and repeated presentations. A curve or interrupted take may have no sharp change. Retain unknown intervals and let an instructor adjust boundaries.
3. **Match anchors before warping.** Pair equivalent same-side contacts and end actions in temporal order. Leave an unmatched hold or missed step visible. Never force correspondence across a hidden interval. For two cameras recording one pass, align by shared clock cues first.
4. **Keep time in seconds.** Compare elapsed time from the agreed anchor to each paired event, then compare interval durations. Retain absolute start offset when entrance timing matters. Playback at original speed is the authority for rhythm.
5. **Match shape locally.** Within corresponding sections test direct event comparison, linear phase interpolation and [constrained DTW](https://librosa.org/doc/latest/generated/librosa.sequence.dtw.html). The API documents step patterns, penalties and bands. Limit repeated indices and inspect the mapped timestamps. Report each feature’s shared coverage with its distance.

### Worked pair

| Event | Reference | Attempt | Difference from shared entry |
|---|---:|---:|---:|
| Entry | 0.0 s | 0.0 s | 0.0 s |
| Arrival | 3.0 s | 3.0 s | 0.0 s |
| Release | 4.0 s | 5.0 s | +1.0 s |
| Exit | 6.0 s | 7.0 s | +1.0 s |

The approach took three seconds and the outgoing section two seconds in both. The extra second belongs entirely to the hold. “Walk faster” would target the wrong segment. Check whether the longer hold was requested before suggesting a change.

## Acceptance cases

Run the [geometry audit](WALK-12.md) and [comparison fixtures](experiments/compare_walks.py). Add consented cases for a change in torso angle without a turn, an on-axis return, two turns, a continuous curve and a held pose. Ask reviewers to label intent independently. Compare boundary error, unmatched actions and corrected replay locations against a manual baseline. A better alignment cost alone cannot select the winner.
