# Runway · AI walk coach

[All research](../README.md) · [Original walk research and bibliography](WALK-RESEARCH.md) · [Prototype results](../../RESULTS.md#runway-analyzer)

## Phase 1 · Understanding the walk

**Start with the brief.** Identify a visible moment, choose one cue and see whether the walker can repeat the change independently. Use the [blank rehearsal sheet](REHEARSAL.md) to try this with an instructor.

| Study | Decision it supports |
|---|---|
| [01 · Walk fundamentals](WALK-01.md) | What happened during the entrance, approach and exit? |
| [02 · When to correct](WALK-02.md) | Could placement, footwear or a deliberate gesture explain the difference? |
| [03 · Coaching and judging](WALK-03.md) | Which instruction should the reviewer prioritise? |
| [04 · Styles and designer direction](WALK-04.md) | What should change between two interpretations? |
| [05 · Body mechanics](WALK-05.md) | Which movement can a reviewer describe at the same point in a step? |
| [06 · Turns, poses and recovery](WALK-06.md) | When does a hold begin and how should the walker leave? |
| [07 · Training and progression](WALK-07.md) | Does the change survive a later rehearsal and a different route? |

The literature review is complete. The rubric and drills are proposals. No instructor panel or live training trial has verified them.

## Phase 2 · Existing systems and reference data

**Keep the original clock alongside matched poses.** In the prototype test, a one-second pause and a half-speed take each matched the reference with zero alignment cost. Timing needs a separate review.

| Study | What to read or reproduce |
|---|---|
| [08 · Runway coaches](WALK-08.md) | Défilé, StrutAI and CatwalkGrader, including scoring sensitivity, privacy and paired trials |
| [09 · Sports, dance and gait tools](WALK-09.md) | Replay controls, research benchmarks and six alignment tests against the prototype |
| [10 · Reference walks and annotation](WALK-10.md) | Dataset rights, a 3,813-stride timing simulation and a proposed instructor pilot |

[Review template](experiments/review_template.csv) · [Paired review checker](experiments/review_pairs.py) · [Instructor sheet](REHEARSAL.md)

The comparison tests and timing simulation were run. Competitor capabilities come from documentation. No live instructor pilot has taken place.

## Phase 3 · AI and computer vision

**Fix the geometry and timing checks before evaluating a replacement pose model.** The prototype can report different lean values for identical geometry on different canvas shapes. Repeated alignment matches can also produce maximum confidence from a single source frame.

| Study | Decision and evidence |
|---|---|
| [11 · 2D and 3D pose](WALK-11.md) | Lite, Full and Heavy CPU timings and mirror consistency on one sample |
| [12 · Camera calibration](WALK-12.md) | Reproduced aspect-ratio effect and proposed floor checks |
| [13 · Foot contact and gait cycles](WALK-13.md) | View-specific contact candidates and evaluation against reviewed events |
| [14 · Temporal comparison](WALK-14.md) | Synthetic phase failures and separate timing and shape review |
| [15 · Reliability and abstention](WALK-15.md) | Four event counterexamples and a calibration plan |
| [16 · Personalised coaching](WALK-16.md) | Eight rule cases for turning a reviewed hold into a relevant response |

[Pose script](experiments/pose_variants.py) · [Prototype audit](experiments/walk_audit.py) · [Cue cases](experiments/cue_cases.py)

These are research findings against backend revision `5ca42d0`. The application has not been changed. Moving-walker accuracy and instructor agreement remain open. Phase 4 can use these failure cases to design replay, live feedback and validation.
