# 11 · Choosing 2D and 3D pose evidence

16 December 2026 · [Research guide](README.md) · [Reference pilot](WALK-10.md)

**Keep MediaPipe Lite as the reproducible baseline. Compare Full on moving feet before changing models.** The first decision is whether a model can locate the relevant contact and preserve left/right identity. A 3D skeleton alone does not establish where the foot landed on the runway.

## Candidate pipelines

| Candidate and technical reference | What the output can support | What needs a test |
|---|---|---|
| [MediaPipe Pose Landmarker diagrams](https://ai.google.dev/edge/mediapipe/solutions/vision/pose_landmarker) · [Python source](https://github.com/google-ai-edge/mediapipe/blob/master/mediapipe/tasks/python/vision/pose_landmarker.py) | 33 landmarks including heels and foot indices. Image coordinates for replay, hip-relative world coordinates for estimated relative pose. | Body-centred estimates cannot locate a painted floor mark without scene information. Check toe swaps and missing far-side feet. |
| [MMPose RTMW](https://github.com/open-mmlab/mmpose/blob/main/configs/wholebody_2d_keypoint/rtmpose/cocktail14/rtmw_cocktail14.md) · [COCO WholeBody mapping](https://github.com/open-mmlab/mmpose/blob/main/configs/_base_/datasets/coco_wholebody.py) | Separate heel, big toe and small toe positions provide a useful offline comparison for foot orientation. | Keep left and right anatomical labels. Do not equate MediaPipe’s foot index with two independently visible toes. Include person detection time. |
| [VideoPose3D](https://github.com/facebookresearch/VideoPose3D) | Temporal lifting from 2D sequences. The repository compares 27, 81 and 243 frame receptive fields. | A 243-frame window spans about 16 seconds at 15 Hz. Check future context and edge padding. CC BY-NC restricts commercial use. Research reference only. |
| [OpenCap validation](https://journals.plos.org/ploscompbiol/article?id=10.1371/journal.pcbi.1011462) | A calibrated multi-view comparator for a subset of rehearsals. | The two-phone study does not establish accuracy for our single front camera. A second view can still help reviewers resolve obscured contacts. |

The [existing extractor](../../../backend/app/runway/landmarks.py) selects one pose in VIDEO mode, stores normalised x, y and visibility, and discards world coordinates. One result per frame cannot guarantee the same walker when two people pass. Mark ambiguous identity intervals unavailable. Audit checkpoint, dependency and dataset terms separately before redistribution.

## CPU and mirror-consistency experiment

I used Google's public sample at 500 × 334, MediaPipe 1.4.0, NumPy 2.5.5 and Pillow 13.0.0 on Linux CPU. Each version 1 bundle ran in IMAGE mode. After two initial calls I timed 30 calls on the original frame, excluding construction and decoding. I also reflected the image horizontally, swapped anatomical pairs 11–32 and reflected the predictions back. Errors are pixel distances between predictions on the two views.

| Bundle | Median ms | p95 ms | Median disagreement across 22 landmarks | Largest disagreement among ankles, heels and foot indices |
|---|---:|---:|---:|---:|
| Lite | 37.91 | 73.10 | 1.98 px | 5.50 px |
| Full | 54.52 | 67.21 | 0.99 px | 7.53 px |
| Heavy | 110.33 | 147.58 | 1.41 px | 5.54 px |

Full had the best median agreement and the largest foot discrepancy. Two predictions can agree and both be wrong. This single static example has no ground truth, excludes face points and includes all selected joints regardless of visibility. MediaPipe warned about a square ROI without image dimensions. Timing is sensitive to host load. No device throughput, video stability or 3D accuracy follows.

Run [the script](experiments/pose_variants.py) from a scratch asset directory with the dependencies above and MediaPipe system libraries installed. Set the script path from the repository root.

```sh
script="$PWD/docs/research/runway/experiments/pose_variants.py"
cd "$(mktemp -d)" || exit 1
base=https://storage.googleapis.com
curl -fsSLO "$base/mediapipe-assets/pose.jpg"
for size in lite full heavy
do
  name=pose_landmarker_$size
  curl -fsSLO "$base/mediapipe-models/pose_landmarker/$name/float16/1/$name.task" || exit 1
done
python "$script"
```

**Decision test.** Run all candidates on the same original timestamps. Measure visible heel error relative to body size, mistaken left/right assignments per crossing, contact recall and lost-track duration. Include long hems, turns, fast approaches and a second person. Report abstention alongside errors. Select Full only if it improves the target events on held-out walkers within the device budget.
