# Mirror study 02 — Keeping the shirt aligned and hands visible

16 December 2026 · [Mirror guide](README.md) · [Competitor comparison](COMPETITORS.md)

**Recommendation to test on Android and Windows.** Start with MediaPipe Pose Landmarker Lite and Selfie Multiclass. Use the shoulders and hips to place the garment and a separate pixel mask to decide which parts of the camera image remain visible. Keep the original camera resolution for display. Compare a roughly 500-pixel analysis width against the native frame before selecting a default.

## Why two models?

Imagine the wearer lifting a bare hand across a printed shirt. Shoulder and hip landmarks can stay almost still throughout the movement. The pixels in front of the print change rapidly. A pose-only renderer can put the print on the hand. A person-only mask also groups the hand and shirt together.

| Candidate | Useful output | Limitation |
|---|---|---|
| [MediaPipe Pose Landmarker and landmark diagram](https://ai.google.dev/edge/mediapipe/solutions/vision/pose_landmarker) | 33 landmarks. Use shoulders 11 and 12 and hips 23 and 24 for the [existing six-anchor mapping](MIRROR-ALGORITHM.md#2-anchors). | The hem is estimated. The tracker cannot locate the actual seam of a new garment. |
| [MoveNet Lightning and Thunder examples](https://www.tensorflow.org/hub/tutorials/movenet) | 17 keypoints, including the shoulders and hips. Compare Lightning for speed and Thunder for precision. | Requires its own landmark mapping and a separate clothing mask. |
| [MediaPipe Image Segmenter examples](https://ai.google.dev/edge/mediapipe/solutions/vision/image_segmenter) | The tested model reports background, hair, body skin, face skin, clothes and others. | A sleeve crossing a shirt may share the same clothes label. The mask alone cannot tell which fabric is closer. |

Only the MediaPipe pair was executed. The first comparison should include a bare hand, a long sleeve and hair falling over the collar. Score each separately. The easiest case can hide failures in the other two.

## Measured resolution experiment

I ran both models sequentially in image mode on Google's [sample pose image](https://storage.googleapis.com/mediapipe-assets/pose.jpg) using Linux, Python 3.12, MediaPipe 1.4.0 and a cloud AMD EPYC 9V74 CPU. Each size had one initial call and 20 timed calls. The timer covers detection, segmentation and reading the outputs. Loading, input resizing, camera capture, garment warping and display are excluded.

| Input | Median ms | 95th percentile ms | Largest change among four anchors | Clothing mask overlap |
|---|---:|---:|---:|---:|
| 1000 × 667 | 192.6 | 240.9 | Reference | Reference |
| 500 × 334 | 164.1 | 212.4 | 1.51 px | 0.969 |
| 250 × 167 | 176.9 | 234.9 | 1.37 px | 0.935 |

The half-width input saved 28.5 ms at the median in this run. Further shrinking the image lost mask agreement without a speed gain. The timing distributions can overlap. Repeat in randomised order on each target device before attributing the difference to resolution.

The anchor distances use original-image pixels. Mask overlap is intersection over union of class 4 after nearest-neighbour resizing to the source dimensions. The reference is the model's own full-resolution prediction. A value of 0.969 indicates agreement with that prediction, not 96.9% accuracy against human labels. A single still cannot measure jitter, recovery or live frame rate.

## Runtime choices

| Platform | First trial | Comparison and fallback |
|---|---|---|
| Android | CameraX and [MediaPipe live stream](https://ai.google.dev/edge/mediapipe/solutions/vision/pose_landmarker/android). Request the GPU delegate, record which backend actually runs and compare against CPU. | Test camera rotation, a sustained ten-minute session and shared GPU load from rendering. Keep a bounded queue. |
| Windows | Run the same reference models on CPU first, checking runtime availability on the target Windows build. Pair with [MediaFrameReader](https://learn.microsoft.com/en-us/windows/apps/develop/camera/process-media-frames-with-mediaframereader). | For a GPU comparison, [Windows ML execution providers](https://learn.microsoft.com/en-us/windows/ai/new-windows-ml/supported-execution-providers) require a compatible model path. Validate any ONNX export, preprocessing and postprocessing against the reference. A MediaPipe task bundle cannot simply be loaded as ONNX. |

Keep depth optional. A pose landmark's depth coordinate gives no per-pixel ordering for a sleeve. [ARCore Depth](https://developers.google.com/ar/develop/depth) describes Android depth capabilities. Verify the exact device, camera direction and session before depending on them. A stationary front camera and an ordinary Windows webcam must both support the basic experience without a depth sensor.

## Keep motion and masks in sync

1. Stamp each captured frame with a monotonically increasing ID, capture time and crop, rotation and mirror transforms. Pass the same frame to both tasks. Transform results back into preview space once.
2. Start with matched results only. A busy live-stream task can skip a frame. Discard unmatched results after a bounded wait and measure how often that happens. Never let late callbacks overwrite newer frames.
3. Compare that baseline with a lower mask update rate. At a hand speed of 600 display pixels per second, a mask 50 ms behind the camera can miss by 30 pixels. This is an illustrative calculation. Measure actual mask age and visible overlap errors.
4. Smooth torso positions separately from mask edges. If tracking fails, fade the garment, clear old state and reacquire the wearer. Stop rendering the overlay if more than one person makes ownership of the mask ambiguous.
5. Test a logo with readable text and a raised left hand. Check preview mirroring, exported orientation and anatomical left/right labels separately.

## Next device test

Use the [same movement sequence on both clients](COMPETITORS.md#first-comparison-protocol). Compare matched frames with reduced-rate segmentation using the same recorded input first. Then measure live motion-to-display delay, stale masks, collar drift, hand coverage errors and recovery time per device. Record whether the selected runtime used CPU or GPU.

Advance to garment deformation with the configuration that keeps the collar stable and foreground hands visible during motion. If neither passes visual review, inspect frame alignment before changing the warp.

## Reproduce the CPU experiment

Use a scratch directory with the [backend Python dependencies](../../../backend/requirements.txt) installed and the platform graphics libraries MediaPipe loads, including libGLESv2 on Linux. The downloads are public model assets and a single sample photo. No personal camera input is required.

```sh
base=https://storage.googleapis.com
curl -fsSLO "$base/mediapipe-assets/pose.jpg"
curl -fsSLO "$base/mediapipe-models/pose_landmarker/pose_landmarker_lite/float16/1/pose_landmarker_lite.task"
curl -fsSLO "$base/mediapipe-models/image_segmenter/selfie_multiclass_256x256/float32/1/selfie_multiclass_256x256.tflite"
python - <<'PY'
import mediapipe as mp
import numpy as np
from time import perf_counter
from PIL import Image
v = mp.tasks.vision
def model(path):
    return mp.tasks.BaseOptions(model_asset_path=path)
pose = v.PoseLandmarker.create_from_options(v.PoseLandmarkerOptions(
    base_options=model('pose_landmarker_lite.task')))
seg = v.ImageSegmenter.create_from_options(v.ImageSegmenterOptions(
    base_options=model('selfie_multiclass_256x256.tflite'),
    output_category_mask=True, output_confidence_masks=False))
source = Image.open('pose.jpg').convert('RGB')
print(seg.labels)
for size in [(1000,667),(500,334),(250,167)]:
    frame = mp.Image(image_format=mp.ImageFormat.SRGB,
                     data=np.array(source.resize(size)))
    def run():
        p = pose.detect(frame).pose_landmarks[0]
        m = seg.segment(frame).category_mask.numpy_view().squeeze().copy()
        return np.array([[p[i].x,p[i].y] for i in (11,12,23,24)]), m
    points, mask = run()
    if size[0] == 1000:
        ref = points
        original = mask == 4
    distance = np.linalg.norm((points-ref)*source.size,axis=1)
    clothes = np.asarray(Image.fromarray(mask).resize(source.size,Image.Resampling.NEAREST)) == 4
    overlap = (clothes & original).sum() / (clothes | original).sum()
    times = []
    for _ in range(20):
        t = perf_counter()
        run()
        times.append((perf_counter()-t)*1000)
    print(size,distance.round(2),round(overlap,3),np.percentile(times,[50,95]).round(1))
pose.close()
seg.close()
PY
```
