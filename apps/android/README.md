# Fashyy Android

Choose Local or Hosted on first launch. Settings manages mode, permissions, storage and appearance. Local uses private files and manual catalogue entry. Debug builds seed nine Stitch photos and a saved look, with simulated model setup. Hosted requires an HTTPS endpoint and an optional token. Test the connection before saving. Mode and endpoint changes isolate catalogues and clip histories.

## Frontend coverage

- Wardrobe supports search, filters, capture, import review, editing, six draggable anchors, deletion and local photo replacement. Hosted supports extraction and erasing. Names are stored on the device.
- Looks supports building, pinning, reordering, editing, deletion and missing-piece repair.
- Runway uses Media3 for playback, seeking, replay and marking observations unseen. Hosted analyzes a single clip. Local supports playback. History is device-scoped with seven-day retention.
- Mirror uses the front camera with a fixed placement overlay. Tracking and rendering require a validated provider. Camera frames stay on the device.
- The 3D demo renders procedural geometry with adjustable silhouettes, rotation, zoom, reset and original photo fallback.

## Verification

The [Android CI workflow](../../.github/workflows/android-ci.yml) builds and tests the debug APK on push. [Run 52149009016](https://github.com/shiyyaas/Design-Assistant/actions/runs/52149009016) passed and uploaded the `fashyy-android-debug` artifact. Download it for installation. Physical launch, permissions, interaction and visual comparison on the Vivo Y30 are pending. See the [screen inventory](../../docs/blueprint/UI-INVENTORY.md) and [progress record](../../docs/blueprint/PROGRESS.md).
