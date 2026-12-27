# Fashyy M0 Android spike

A throwaway Android app that measures the live-mirror pipeline on a growing cohort of compatible Android
devices. It is not the v1 app. The goal is a trace, not a polished wardrobe.

## What it does

- CameraX preview plus a requested 640 × 480 RGBA analysis stream with keep-only-latest.
- MediaPipe Pose Landmarker Lite and Selfie Multiclass at up to 500 px wide.
- Six anchors from pose landmarks; a 20 × 28 TPS mesh warped in OpenGL ES 3.
- Two cached garment textures, switchable at runtime.
- A CSV trace with capture, pose, mask, warp, draw and present times.
- A device banner with model, Android build, ABIs and the delegate actually used.

The overlay draws the garment where the segmentation mask and garment alpha
allow. If segmentation is missing, it falls back to the garment alpha. Hands
and hair are not restored in this spike; that is the M2 occlusion pass.

## Build

Requirements: JDK 17, Android SDK 34, and an Android device with a front camera
(Android 10 or newer). The Gradle wrapper pins Gradle 8.7 and AGP 8.5.2.

```sh
cd apps/android-m0-spike
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Or open this directory in Android Studio and run `app`.

The first build downloads two model files (about 22 MB) into
`app/src/main/assets/models/`. They are gitignored. The `downloadModels` Gradle
task caches them and skips the network on later builds. Delete that directory to
force a fresh download.

`local.properties` is generated locally and is not committed.

## Release build

Tagging `v*` runs `.github/workflows/release.yml`, which builds
`assembleRelease`, verifies the signature with `apksigner`, and publishes
`Fashyy-<version>.apk` alongside the Windows build and `SHA256SUMS.txt`. The
workflow requires `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`,
`ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD`; it fails if the APK is
unsigned. A manual `workflow_dispatch` run without a tag builds a debug APK for
artifact-only testing.

For a local signed build, set the same values as environment variables
(`ANDROID_KEYSTORE_PATH` instead of the base64 secret):

```sh
export ANDROID_KEYSTORE_PATH=/path/to/release.jks
export ANDROID_KEYSTORE_PASSWORD=...
export ANDROID_KEY_ALIAS=...
export ANDROID_KEY_PASSWORD=...
./gradlew :app:assembleRelease -PversionName=0.1.0 -PversionCode=1
```

Without the signing variables, `assembleRelease` produces an unsigned APK that
is not suitable for release.

## Run

1. Grant the camera permission.
2. Wait for the banner to show the delegate and analysis size.
3. Tap **Garment** to compare the two textures.
4. Tap **Camera** to switch front/back; the overlay flips with the preview.
5. Tap **Share** to export the CSV, or pull it directly:

```sh
adb pull /sdcard/Android/data/com.fashyy.m0/files/traces ./traces
python3 scripts/analyze_trace.py traces/m0-*.csv
```

The script prints median window FPS, p50/p95 age, longest hold and pose/mask
coverage. Add `--json out.json` to keep a machine-readable copy for the report.

The trace file is a CSV with one row per presented frame:

```
frame_id,capture_t_ns,pose_t_ms,seg_t_ms,warp_t_ms,draw_t_ms,present_t_ns,age_ms,pose_ok,mask_ok,delegate,garment
```

`capture_t_ns` is the CameraX sensor timestamp. `age_ms` is present minus
capture. `draw_t_ms` includes `glFinish`, so it is a conservative draw bound.
The present timestamp is taken after `glFinish` and before the buffer swap; it
does not include SurfaceFlinger composition or display scan-out. Frames
overwritten before presentation are not logged; the FPS column therefore
describes what the viewer actually saw, not what the camera captured.

## M0 protocol

Use the same protocol on available compatible Android devices across hardware tiers.
Vivo Y50 and Y30 are examples only. Record
the outcome in [`M0-REPORT.md`](M0-REPORT.md). Measure on the front camera;
the back camera exists for the switch check.

- Record the banner: model, Android build, ABIs, delegate.
- Run for 10 minutes continuously with the phone unplugged and at room
  temperature. Report FPS, p50/p95 overlay age, longest hold and any stall.
- Run 10 hand-over-logo trials. Count layer-order errors by eye.
- Run 10 slow turns. Measure collar drift as a share of shoulder width.
- Background and foreground the app, rotate the phone, and switch front/back;
  confirm the camera is released and reacquired and the overlay stays aligned.

Pass criteria from the blueprint:

| Criterion | Full profile (any device) | Reduced profile (any device) |
| --- | --- | --- |
| Median frame rate | ≥24 fps | ≥15 fps on the ladder |
| p95 overlay age | ≤100 ms | ≤150 ms |
| Longest hold | ≤150 ms | ≤250 ms |
| Hand over logo | 8/10 correct | 6/10 correct |
| Collar drift | <5% shoulder width | <8% shoulder width |
| Thermal | no recurring stall in 10 min | no crash; degradation allowed |
| Crash-free | rotation, background, camera switch | rotation, background, camera switch |

Classify each device independently; a failed gate disables Mirror on that device, not the product globally. See the [cross-device challenge protocol](../../docs/research/shared/ANDROID-LOCAL-CHALLENGES.md).

## Limitations

- No occlusion pass, so hands and hair can be painted over.
- One garment texture at a time; no wardrobe API call yet.
- GPU delegate falls back to CPU for both models if either GPU task fails.
- The trace measures presented frames only. It does not use Perfetto or
  Macrobenchmark, and it does not read thermal status.
- `glFinish` is deliberate: it makes the present timestamp honest at the cost of
  some throughput. The timestamp still stops before buffer swap and display, so
  it is not an optical latency measurement.
