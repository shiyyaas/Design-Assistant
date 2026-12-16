# 10 · Reference walks, usable datasets and instructor labels

16 December 2026 · [Runway library](README.md) · [Comparison experiments](WALK-09.md)

**Build the coaching reference set from permissioned rehearsals.** Public data can test timing, motion processing and camera geometry. The missing ingredient is a record of what the walker was asked to do, whether the instruction was met and what changed on the next take.

## Source and rights review

| Resource | What it can test | Access and limits |
|---|---|---|
| [Kobayashi et al. runway study](https://www.mdpi.com/1424-8220/24/12/3865) | 69 selected show videos underpin the analysis. Compare reconstructed walks in Figure 3 and the supplementary animations. | Data available from the corresponding author on reasonable request. No author contact made. The article does not grant general rights to republish show footage or train on it. |
| [Kuopio gait dataset](https://zenodo.org/records/10559504) · [DataCite rights metadata](https://api.datacite.org/dois/10.5281/zenodo.10559504) | 51 participants, barefoot trials, 3D markers, force data, inertial recordings and side-view OpenPose keypoints. Candidate for checking contact timing against independent measurements. | CC BY 4.0 for the deposited dataset. Credit Lavikainen and colleagues, link the version and licence, and identify changes. Verify file alignment before pairing streams. No runway instructions or instructor labels. |
| [PhysioNet Gait in Aging and Disease](https://doi.org/10.13026/C2C889) | Same-foot stride intervals from shoe sensors. Used below to test rounding in isolation. | [Open Data Commons Attribution 1.0](https://physionet.org/content/gaitdb/view-license/1.0.0/). Cite the database and platform. No footage or alternating-foot annotations. |
| [AIST++ downloads](https://google.github.io/aistplusplus_dataset/download.html) · [annotation API](https://github.com/google/aistplusplus_api) | Multi-view dance, 2D and 3D keypoints, camera parameters and motion data. Useful for checking left/right consistency and synchronisation. | Archived Apache-2.0 API repository. The underlying AIST video database has separate terms. Verify the relevant media, music and annotation permissions before use. API licensing alone is insufficient. |
| [FineDiving](https://github.com/xujinglin/FineDiving) | Study the separation of action labels and temporal boundaries. | Use the annotation design as a reference. Do not assume the code licence covers competition videos. |
| [Earlier prototype clips](../../RESULTS.md#runway-analyzer) | Regression examples for visibility, reversal and multiple people. | Existing results are engineering observations. Preserve source, licence version and permitted purpose per file before further reuse. Existing clips already seen in development cannot be a blind test. |

Only PhysioNet interval files were analysed in the public-data experiment. The other entries are source reviews. No footage, personal recordings or model weights are included in this research commit.

## Experiment · How much timing error can frame sampling introduce?

The [prototype sampler](../../../backend/app/runway/ingest.py) uses 15 fps. I took the five young-adult interval series in version 1.0.0 of the PhysioNet database. Files yielded 730, 806, 816, 709 and 752 stride intervals. Checksums matched the publisher’s manifest. I used only the second column, accumulated each series into a continuous event timeline and rounded each event to its nearest frame. Each timeline was tested at 20 evenly spaced starting offsets within a frame.

| Grid | Mean absolute stride-duration error | 95th percentile |
|---|---:|---:|
| 15 fps | 23.20 ms | 50.33 ms |
| 30 fps | 10.96 ms | 26.33 ms |
| 60 fps | 5.45 ms | 13.33 ms |

There were 3,813 source intervals and 76,260 simulated comparisons per rate. The offsets reuse the same events. The pooled values weight longer series more heavily. The files contain ordinary walking, not a professional standard. The experiment assumes perfect event detection, regular frames and no dropped images. It tests stride durations, not step asymmetry, pose recognition or how accurately an instructor hears a beat.

**Interpretation.** If two endpoints round in opposite directions, interval error can approach one full frame. A 40 ms difference at 15 fps can therefore be a sampling artefact. Preserve original timestamps and test native-rate contact review before offering fine timing cues. Upsampling a 15 fps source does not recover lost timing.

### Reproduce from the repository root

Python 3, NumPy and curl are sufficient. The five text files remain in a scratch directory.

```sh
data=$(mktemp -d)
base=https://physionet.org/files/gaitdb/1.0.0
for file in SHA256SUMS.txt y1-23-si.txt y2-29-si.txt y3-23-si.txt y4-21-si.txt y5-26-si.txt
do
  curl -fsSL "$base/$file" -o "$data/$file" || exit 1
done
python docs/research/runway/experiments/stride_clock.py "$data"
```

Attribution — Hausdorff JM, Purdon PL and Peng CK, [Gait in Aging and Disease Database v1.0.0](https://physionet.org/content/gaitdb/1.0.0/), PhysioNet, 2000. See also Pollard et al., [PhysioNet as a global platform for biomedical research](https://doi.org/10.1038/s44360-026-00096-z). The derived timing simulation is ours.

## Proposed reference pilot

Recruit 12 consenting adult walkers across experience levels for feasibility. This is a workload estimate, not a powered validation sample. Use a clear level route and familiar shoes. Stop if a walker feels unsafe. Record the same walking direction convention, surface, camera position, pace cue and any change of footwear. No need to capture speech or identities for timing.

| Brief | What the reviewer should locate | Contrasting example |
|---|---|---|
| Walk through a mark | Crossing the mark while maintaining the agreed rhythm | A deliberate pause in another brief |
| Arrive, hold two intervals, then exit | Arrival, settled shape and release separately | Hold counted from arrival instead of settled shape |
| Follow a continuous corner | Approach change and first outgoing contact | A held presentation before leaving |
| Carry a light prop | Which hand was intentionally occupied and when | Same route with hands free |

For each brief capture baseline, coached retry and delayed unprompted repeat. This yields 12 × 4 × 3 = 144 performances. Two simultaneous views yield 288 files, still 144 performances. Two reviewers each assessing every performance produce 288 independent review assignments before adjudication. Account for repeated observations within walkers in any statistical analysis.

**Split before tuning.** One possible feasibility allocation is six walkers for development training, three for tuning and three held back. Group all cameras, retakes, crops and sessions for each person together. Keep reference performers disjoint across partitions too. Flag shared routines or locations. Three held-out people cannot support a broad accuracy claim.

**Choose the reference deliberately.** Compare with the walker’s own prior take for progress. Use a coach demonstration when a precise action has been assigned. Mark mismatched footwear, route, view, cue or supporting hand. A celebrity clip without the original brief can illustrate a question but cannot establish the right correction.

**Permissions.** Record capture, reviewer access, training, publication and retention separately. Store consent and contact information outside the annotation table. Restrict access to the smallest team needed. Map each take to its derived clips, coordinates and annotations so withdrawal can be acted on. Agree on retention and deletion before capture. Do not assume removing facial pixels makes a movement trace anonymous.

## What counts as evidence for a correction?

1. Give reviewers a common list of anchor IDs such as second right contact, arrival and release. Use the [field sheet](REHEARSAL.md). Keep the identifier independent of their chosen timestamp.
2. Have each reviewer mark the source time and visibility before seeing the brief. Preserve an independent record of missing or unexpected events. Then reveal the brief and ask each for keep, cue or unclear, plus their proposed direction in separate notes.
3. If using [CVAT video tracks](https://docs.cvat.ai/docs/dataset_management/formats/format-cvat/), preserve occlusion and outside-frame flags. Check interpolated frames around contacts manually. Record times against original timestamps, especially with variable-rate video.
4. Retain disagreements. Review the source together only after both records are locked. A third instructor may resolve a training label. Keep the original pair for measuring agreement.
5. For each phase report expected anchors, mutually visible anchors, missed events, timing differences, cue disagreements and unsupported corrections. If both say cue, compare the direction manually. Test whether a fresh take changes as requested.

### Runnable annotation check

Use [this CSV template](experiments/review_template.csv) with [the checker](experiments/review_pairs.py). The sample rows are fictional. Replace them before use.

```sh
cd docs/research/runway/experiments
python review_pairs.py
python review_pairs.py review_template.csv
```

The fixture returns two anchors, one mutually clear, a median absolute time difference of 0.04 s and one keep/cue disagreement. The second anchor has limited visibility and a visibility disagreement. The checker rejects duplicate entries, missing partners, cross-split walkers and unsupported judgements on obscured evidence. Reviewer order is alphabetical. Use one reviewer pair per input.

The checker only compares supplied anchors. It cannot find an event omitted by both reviewers, detect duplicated videos with different IDs, verify consent or score free-text advice. Check the planned anchor list separately. With a single mutually clear event the example is a software test only.

**Decision.** Start Phase 3 with capture and pose tests on visible, time-labelled events. Do not train a coaching score from unrelated gait data. The unresolved question is whether independent instructors can consistently identify the same correction and whether it helps on a later pass.
