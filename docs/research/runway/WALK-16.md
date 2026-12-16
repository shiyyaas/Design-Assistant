# 16 · Personalised feedback from a verified event

16 December 2026 · [Research guide](README.md) · [Practice and retention](WALK-07.md)

**Start with one verifiable statement and one optional rehearsal cue.** Preserve the timestamp, relevant instruction, uncertainty and the walker’s previous goal. A model can help word a message later. The decision to issue it must be independently testable.

## What research transfers

- [PoseFix, Figure 1](https://arxiv.org/html/2309.08480v2) pairs source and target 3D poses with language describing how to change the first. It offers a useful structure for explaining a visible difference. A pose pair does not supply the timing, intent or intervening path of a walk.
- [BioCoach preprint](https://arxiv.org/html/2603.26938) describes exercise-specific joint selection and structured motion context for generating feedback. Borrow the idea of narrowing the evidence to the task. Fitness results do not validate a runway cue.
- [The practice review](WALK-07.md) distinguishes immediate performance, retention and transfer. Personalisation should use comparable, permissioned attempts and the walker’s stated goal. Avoid inferring confidence, personality or physical condition from posture.

## Worked policy for an endpoint

The walker and instructor define the endpoint and the acceptable hold in beat intervals. Use a reviewed range for the observed hold. If the entire range is longer or shorter than the target, a directional cue is possible. Overlap alone does not settle the question. The continuous examples below interpret zero as no deliberate hold. They assume the labels have already been reviewed.

| Observed hold | Instruction | Result | Example response |
|---|---|---|---|
| Two counts | Hold two | Keep | “You held both counts. Repeat it without my reminder.” |
| Two counts | Continuous exit | Release earlier | “You paused at the mark. Take the next beat into the exit.” |
| Two counts | Unknown | Ask | “Was the pause part of the direction?” |
| One count | Hold two | Extend | “The shape lasted one count. Hold through the second, then leave.” |
| Between one and two | Hold two | Uncertain | “I can’t place the start of the hold. Mark when the pose settled.” |
| End hidden | Any | Unseen | “The exit is outside the frame. Include the end mark in the next take.” |

[Eight runnable cases](experiments/cue_cases.py) also cover a correct continuous exit and a missing evidence reference. Run `python docs/research/runway/experiments/cue_cases.py` from the repository root. This is a rule fixture with hand-specified inputs. It neither detects holds nor verifies that an evidence ID points to the right frames.

## Personalisation across attempts

1. Store the agreed goal, reference take, anchor and view with the cue. A walker can correct the brief, reject the interpretation or request only a replay.
2. On a retry, preserve what already worked. If the hold improves but the entry moves off cue, report both observations and practise the transition. Avoid averaging them into a single score.
3. On the next session, test the same instruction without a prompt. Then vary one condition. Keep success after assistance separate from later independent success. A change of brief starts a new comparison.
4. If the walker has no comparable history, use the current brief and avoid claims about improvement. Keep replay sharing optional and remove derived notes according to the agreed retention policy.

## Test language before adding generation

Use reviewed templates as the baseline. Give a future language model only the permitted observation, direction, time window and approved drill. Validate timestamps, left/right side, quantities and advice direction against the record. Fall back to the template whenever a required field changes or unsupported content appears.

Blind instructors to message source. Compare evidence fidelity, ability to locate the event, usefulness and whether the next take preserves earlier successes. Include changed briefs, hidden feet, mirrored previews and identical movement with different instructions. A fluent sentence with the wrong direction is a failed case. No language model was evaluated on walkers in this study.
