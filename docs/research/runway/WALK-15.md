# 15 · When the coach should withhold a correction

16 December 2026 · [Research guide](README.md) · [Event audit](experiments/walk_audit.py)

**A large movement difference says how far two values differ. It cannot tell us the probability that an instructor would correct the walker.** Separate evidence availability, event reliability and agreement with the rehearsal brief.

## Reproduced failure cases

Run the [Study 12 command](WALK-12.md). The following controlled inputs exercise the [feature validity rule](../../../backend/app/runway/features.py) and [event helpers](../../../backend/app/runway/analyze.py) directly. They establish what the functions permit. They do not estimate the prevalence of each failure in real videos.

| Fixture | Observed output | Proposed handling |
|---|---|---|
| Both ankles absent throughout, shoulders and hips visible | Core valid fraction 1.0, stride valid fraction 0.0 | Keep available torso review. Block all foot cues until the event has visible evidence. |
| Eight path entries all point to query frame zero with lean delta +0.14 | Event spans 0.00–0.00 s, confidence 1.0 | Count unique source timestamps and duration. Repeated alignment indices add no evidence. |
| Eight lean deltas alternate +0.14 and −0.14 | Direction below, magnitude 0, confidence 0 | Split sign reversals before summarising a directional event. Oscillation requires a separate question. |
| Event 0–3.93 s, detected turn 4.0–4.4 s | Entire event discarded | The one-second margin extends both before and after the turn. Review eligible fragments and mark the excluded interval. |

In reference mode the confidence field is the absolute mean delta divided by twice a threshold, capped at one. In self mode it uses twice the spread. The same observations drive selection and magnitude. A sustained same-direction self deviation over two standard deviations therefore saturates the field. Do not display this value as percentage certainty.

## Evidence gates before any cue

| Gate | Check | Fallback |
|---|---|---|
| Person and view | Continuous identity, known orientation, suitable view for the requested claim | Select the walker or request another view |
| Event | Required landmarks visible around this anchor, distinct source times and credible order | Mark the action unseen |
| Reference | Same phase and side, compatible brief, comparable constraints | Show separate replays |
| Interpretation | Observed interval clearly inside or outside the agreed target | Ask for clarification or report uncertainty |
| Recommendation | One correction supported by evidence and the stated exercise | Preserve an observation without prescribing a change |

Do not let a missing foot suppress a valid observation about an arm. Do not let visible shoulders authorise a statement about a missing foot.

## How to validate a future confidence estimate

Define the outcome before fitting anything. For a directional cue, success requires the independent instructor to locate the same event, agree that intervention is warranted and agree on the direction. Keep disagreements and ambiguous events as separate records. A later successful retry is another outcome.

- Split by walker as in [Study 10](WALK-10.md). Learn thresholds on development data and fit any calibration mapping on separate data. Lock the held-out set. The proposed 12-person pilot is for feasibility only.
- Use [reliability diagrams](https://scikit-learn.org/stable/modules/calibration.html) with counts. Compare predicted probability against observed agreement within each band. Report a Brier score alongside the plot, since the score also reflects discrimination.
- Plot [selective risk versus coverage](https://arxiv.org/abs/1705.08500). For example, 15 issued cues and three errors across 20 assessable opportunities gives 75% coverage and 20% error among issued cues. Withholding everything leaves risk undefined. Count unsupported cues on unobservable tasks separately.
- Break results down by view, phase, occlusion and footwear. Estimate uncertainty by resampling walkers rather than frames. Show counts when any group is too small for inference.

**Interim decision.** Use descriptive statuses such as “foot hidden”, “brief missing” and “ready for replay”. No calibrated probability or validated correction threshold is available.
