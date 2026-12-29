# Fashyy Android

Choose Local or Hosted on first launch. Settings manages mode, permissions, storage and appearance. Local uses private files and manual catalogue entry. Hosted requires an HTTPS endpoint and an optional token. Test the connection before saving. Mode and endpoint changes isolate catalogues and clip histories.

**Demo Mode** opens from Settings or the first screen and needs no server or account. It seeds nine Stitch garments, four saved looks (one keeps a missing piece so repair can be exercised), three runway sessions with sample movement notes, and on-device 3D and mirror previews. A Demo Mode strip stays at the top of every screen except the live camera. Demo data lives in its own preferences file and private folder, so entering, resetting or leaving the demo cannot read or write Local or Hosted records. Leaving restores the mode that was active before, and Settings offers Reset demo data.

## Frontend coverage

- Wardrobe supports search, filters, capture, import review, editing, six draggable anchors, deletion and local photo replacement. Hosted supports extraction and erasing. Names are stored on the device.
- Looks supports building, pinning, reordering, editing, deletion and missing-piece repair.
- Runway uses Media3 for playback, seeking, replay and marking observations unseen. Hosted analyzes a single clip. Local supports playback. History is device-scoped with seven-day retention.
- Mirror uses the front camera with a fixed placement overlay. Tracking and rendering require a validated provider. Camera frames stay on the device.
- The 3D demo renders procedural geometry with adjustable silhouettes, rotation, zoom, reset and original photo fallback.

## Verification

The [Android CI workflow](../../.github/workflows/android-ci.yml) builds and tests the debug APK on push. Demo Mode is covered by unit tests for the sample catalogue, the seed keys, the sample analysis, storage separation and mode restore. [Release run 52488526452](https://github.com/shiyyaas/Design-Assistant/actions/runs/52488526452) published the signed `Fashyy-0.1.7.apk` in [Fashyy v0.1.7](https://github.com/shiyyaas/Design-Assistant/releases/tag/v0.1.7); CI also uploads a debug APK on every push. Physical launch, permissions, interaction and visual comparison on the Vivo Y30 are pending. See the [screen inventory](../../docs/blueprint/UI-INVENTORY.md) and [progress record](../../docs/blueprint/PROGRESS.md).
