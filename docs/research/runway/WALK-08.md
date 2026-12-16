# 08 · What existing runway coaches actually assess

16 December 2026 · [Phase 2](README.md) · [Professional coaching criteria](WALK-03.md)

**Prioritise a reviewable correction.** Give the walker a moment to watch, the relevant instruction, one action to try and a second pass. A drill library and a walk score already exist in competing products. The open question is whether the suggested change fits this rehearsal.

## Direct competition

I reviewed public descriptions, store listings, a privacy policy and a paper. The links include screenshots, examples and diagrams. No competitor app was installed, no traffic was intercepted and no product was tested on a shared set of clips. Features missing from public documentation remain unknown.

| Product and visual evidence | Documented experience | What to test before relying on it |
|---|---|---|
| [Défilé site](https://defile.app/app) and [store screenshots](https://apps.apple.com/us/app/d%C3%A9fil%C3%A9-runway-walk-coach/id6782122018) | Site groups a score out of 100 into posture, alignment, tempo and runway line. Listing describes one priority, 12 stages, 72 drills and checkpoint walks. | Can the same continuous turn and deliberately held pose both pass under their respective instructions? Can a walker see the evidence behind a finding? |
| [StrutAI listing and screenshots](https://apps.apple.com/us/app/strutai-walk-with-confidence/id6781397014) | Record or import a walk, receive posture, stride, balance and presence scores and a personal plan. The listing addresses everyday confidence as well as runway practice. | Separate a self-reported sense of confidence from an observer’s interpretation. Ask whether the posture cue changes when playing a character. |
| [CatwalkGrader site](https://catwalkgrader.com/) and [Dong and Sun, 2021, figures 1–5](https://aircconline.com/mlaij/V8N3/8321mlaij03.pdf) | A 2D grading approach with shoulder, arm and foot components. The website advertises personalised feedback and scoring history. | Does a changed camera angle or a hidden ankle change the grade? The paper describes a prototype. Current app availability and parity with that prototype are unverified. |

These sources do not establish independent agreement with runway instructors on unseen walkers or durable improvement. Store positioning cannot answer either question.

## What the grading paper establishes

The authors describe 30 great, 20 good and five bad walks **per component**. Those descriptions do not imply 165 independent walkers. The comparison of two weighting formulas uses **three sample videos**. Experiment 2 lists two formulas but later refers to formula 3. The preferred formula is identifiable, while the comparison wording needs caution.

| Hypothetical component marks out of 100 | 35% shoulders, 30% arms, 35% feet | 30% shoulders, 25% arms, 45% feet |
|---|---:|---:|
| A · 90, 90, 50 | 76 | 72 |
| B · 70, 70, 80 | 73.5 | 74.5 |

This is a sensitivity calculation using the paper’s weights. The ranking reverses with identical movement evidence. If A carried a prop or B was asked to cross deliberately, neither formula contains the instruction needed to interpret the difference. Keep component observations available without ranking people.

## Where the data goes

[Défilé’s policy dated 2 October 2026](https://defile.app/privacy) distinguishes several data flows. It says Google ML Kit processes the clip locally and the app deletes its video copy. For coaching, it sends scores, measurements, positions of 17 joints on about eight frames, movement summaries, clip metadata and recent trends to its backend. It says joint positions are not stored, while account-linked scores, measurements and written coaching are retained. This is a policy review, not a technical audit.

**Proposed boundary for our coach.** Offer a local review without an account. Explain separately what happens to the source clip, extracted coordinates, selected replay and progress history. Make sharing an explicit choice per rehearsal. Deleting a clip should explain whether saved notes remain. Test offline operation and deletion before promising either. The current backend prototype does not establish this capability.

## A fair comparison before choosing features

Use consenting adults and clips cleared for each service. Do not submit research footage to a third party without permission for that destination. If a product cannot accept the brief, record that limitation separately from detection errors.

| Paired trial | What stays fixed | What would count as useful behaviour |
|---|---|---|
| Identical movement, opposite endpoint instructions | Same clip, only the brief changes | Hold is described consistently. Advice changes or asks for intent. |
| Same walk, feet cropped on one copy | Upper body and timing | Foot claims become unavailable. Visible upper-body observations can remain. |
| Straight walk and a deliberate pause | Same path, same person | Replay identifies the pause without assuming it is a fault. |
| Empty hand and a prop | Route and pace cue | Occupied side is acknowledged before recommending symmetry. |
| Same clip analysed twice | File, settings, brief | Check event location, advice direction and wording separately. |
| Later unprompted take | Same instruction and setup | A blinded instructor can tell whether the intended change persisted. |

Record useful cues over all eligible tasks, unsupported corrections over unobservable tasks, cases with no answer and time to find the relevant moment. Keep products with different tasks in separate columns. A system can avoid false criticism by never offering feedback, so report coverage alongside accuracy.

**Decision for Phase 3.** Start with the local replay and manual reference workflow in [Study 09](WALK-09.md). Compare automated suggestions with that baseline using [Study 10](WALK-10.md). Delay any progression gate tied to a numerical grade until it predicts a meaningful rehearsal outcome.
