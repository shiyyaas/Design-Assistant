# Fashyy — Stitch UI inventory and handoff

**Updated:** 27 December 2026 · **Status:** design inventory supplied by product owner; export, individual frame visual QA and implementation pending.

Source: Google Stitch project `projects/18070653611072899440`. The supplied manifest contains **25 Android frames + 26 Windows frames = 51**, including UI state boards (not all are separate routes). Android was designed first. The mobile frames are 390 px wide; Windows frames are 1440 px wide, mostly 1024 px tall. Treat these as design references, not fixed application dimensions. See [Product](PRODUCT.md), [Design](DESIGN.md), [Plan](PLAN.md), and [screenshot guide](../screenshots/README.md).

## Additional mode flows needed

The owner accepted [Local/Hosted modes on both platforms](OPERATING-MODES.md) after the 51-frame inventory was supplied. Review/add the first-run mode chooser, local model/readiness/setup, Hosted connection form/test state, and settings mode management/cancellation/failure states. These are required UI handoff additions, not yet verified Stitch exports. Do not inflate the existing frame count or assume these screens already exist.

## Confirmed design and scope decisions

| Area | V1 |
|---|---|
| Android navigation | Floating rounded iOS-inspired capsule: Wardrobe, Mirror, Runway; settings reached separately. Focused tasks hide main navigation. |
| Windows navigation | Collapsible sidebar: Wardrobe, Mirror, Runway; Settings anchored separately at the bottom. |
| Wardrobe | Import/processing/review, detail, name/category edits, replace photo, anchors, delete. Cancel jobs and preserve recoverable input. |
| Looks | Saved looks on both; full Look Builder Android only. Missing alert, replace/remove individual pieces or resolve entire set. |
| 3D | Setup, processing, interactive standalone garment viewer; approximate template/GLB baseline; unsupported/failure fallback; optional back photo when supported. Both platforms, gated by validation. No fit or drape prediction. |
| Mirror | Android camera and Windows webcam; Windows device selection/calibration. Local processing; permission only on entry; stop on exit; capability gate on each target. Supported garment categories only. |
| Runway | One-clip analysis, timeline/seek, evidence and uncertainty; no arbitrary scores; cancellation, retention, delete. Session comparison deferred. |
| Settings | Theme, privacy, storage, seven-day runway retention, data deletion, licenses/version; no login/account/profile or cloud sync. |
| Backend | Extend as necessary; running contract remains authoritative until changes are implemented/tested. |

## Android (25 frames)

| # | Frame | Stitch source URI | PNG path (planned) |
|---|---|---|---|
| 1 | Wardrobe | `screens/wardrobe/Wardrobe.html` | `docs/screenshots/android/wardrobe.png` |
| 2 | Mirror | `screens/mirror/Mirror.html` | `docs/screenshots/android/mirror.png` |
| 3 | Garment Detail | `screens/garment-detail/GarmentDetail.html` | `docs/screenshots/android/garment-detail.png` |
| 4 | Add Garment | `screens/add-garment/AddGarment.html` | `docs/screenshots/android/add-garment.png` |
| 5 | Mirror — Camera Permission | `screens/mirror-permission/MirrorCameraPermission.html` | `docs/screenshots/android/mirror-permission.png` |
| 6 | Live Mirror | `screens/live-mirror/LiveMirror.html` | `docs/screenshots/android/live-mirror.png` |
| 7 | Anchor Editor | `screens/anchor-editor/AnchorEditor.html` | `docs/screenshots/android/anchor-editor.png` |
| 8 | Mirror — UI States | `screens/mirror-states/MirrorStates.html` | `docs/screenshots/android/mirror-states.png` |
| 9 | Runway | `screens/runway/Runway.html` | `docs/screenshots/android/runway.png` |
| 10 | Upload Runway Video | `screens/runway-upload/RunwayUpload.html` | `docs/screenshots/android/runway-upload.png` |
| 11 | Analysis Progress | `screens/runway-progress/RunwayProgress.html` | `docs/screenshots/android/runway-progress.png` |
| 12 | Runway Analysis & Review | `screens/runway-review/RunwayReview.html` | `docs/screenshots/android/runway-review.png` |
| 13 | Runway — UI States | `screens/runway-states/RunwayStates.html` | `docs/screenshots/android/runway-states.png` |
| 14 | Garment Processing | `screens/garment-processing/GarmentProcessing.html` | `docs/screenshots/android/garment-processing.png` |
| 15 | Import Review | `screens/import-review/ImportReview.html` | `docs/screenshots/android/import-review.png` |
| 16 | Saved Looks | `screens/saved-looks/SavedLooks.html` | `docs/screenshots/android/saved-looks.png` |
| 17 | Look Builder | `screens/look-builder/LookBuilder.html` | `docs/screenshots/android/look-builder.png` |
| 18 | Wardrobe — UI States | `screens/wardrobe-states/WardrobeStates.html` | `docs/screenshots/android/wardrobe-states.png` |
| 19 | 3D Garment Viewer | `screens/garment-3d-viewer/Garment3DViewer.html` | `docs/screenshots/android/garment-3d-viewer.png` |
| 20 | 3D Garment Setup | `screens/garment-3d-setup/Garment3DSetup.html` | `docs/screenshots/android/garment-3d-setup.png` |
| 21 | 3D Processing | `screens/garment-3d-processing/Garment3DProcessing.html` | `docs/screenshots/android/garment-3d-processing.png` |
| 22 | Settings | `screens/settings/Settings.html` | `docs/screenshots/android/settings.png` |
| 23 | Edit Garment | `screens/edit-garment/EditGarment.html` | `docs/screenshots/android/edit-garment.png` |
| 24 | Missing Garment — Saved Look | `screens/saved-look-missing/MissingGarmentLook.html` | `docs/screenshots/android/saved-look-missing.png` |
| 25 | Additional UI States | `screens/additional-states/AdditionalStates.html` | `docs/screenshots/android/additional-states.png` |

## Windows (26 frames)

| # | Frame | Stitch source URI | PNG path (planned) |
|---|---|---|---|
| 1 | Wardrobe — Windows | `screens/desktop-wardrobe/DesktopWardrobe.html` | `docs/screenshots/windows/desktop-wardrobe.png` |
| 2 | Garment Detail — Windows | `screens/desktop-garment-detail/DesktopGarmentDetail.html` | `docs/screenshots/windows/desktop-garment-detail.png` |
| 3 | Add Garment — Windows | `screens/desktop-add-garment/DesktopAddGarment.html` | `docs/screenshots/windows/desktop-add-garment.png` |
| 4 | Import Review — Windows | `screens/desktop-import-review/DesktopImportReview.html` | `docs/screenshots/windows/desktop-import-review.png` |
| 5 | Garment Processing — Windows | `screens/desktop-garment-processing/DesktopGarmentProcessing.html` | `docs/screenshots/windows/desktop-garment-processing.png` |
| 6 | Edit Garment — Windows | `screens/desktop-edit-garment/DesktopEditGarment.html` | `docs/screenshots/windows/desktop-edit-garment.png` |
| 7 | Anchor Editor — Windows | `screens/desktop-anchor-editor/DesktopAnchorEditor.html` | `docs/screenshots/windows/desktop-anchor-editor.png` |
| 8 | Saved Looks — Windows | `screens/desktop-saved-looks/DesktopSavedLooks.html` | `docs/screenshots/windows/desktop-saved-looks.png` |
| 9 | Missing Garment — Saved Look — Windows | `screens/desktop-saved-look-missing/DesktopMissingGarmentLook.html` | `docs/screenshots/windows/desktop-saved-look-missing.png` |
| 10 | Wardrobe — UI States — Windows | `screens/desktop-wardrobe-states/DesktopWardrobeStates.html` | `docs/screenshots/windows/desktop-wardrobe-states.png` |
| 11 | 3D Garment Setup — Windows | `screens/desktop-3d-setup/Desktop3DSetup.html` | `docs/screenshots/windows/desktop-3d-setup.png` |
| 12 | 3D Processing — Windows | `screens/desktop-3d-processing/Desktop3DProcessing.html` | `docs/screenshots/windows/desktop-3d-processing.png` |
| 13 | 3D Garment Viewer — Windows | `screens/desktop-3d-viewer/Desktop3DViewer.html` | `docs/screenshots/windows/desktop-3d-viewer.png` |
| 14 | 3D Viewer — UI States — Windows | `screens/desktop-3d-states/Desktop3DStates.html` | `docs/screenshots/windows/desktop-3d-states.png` |
| 15 | Runway — Windows | `screens/desktop-runway/DesktopRunway.html` | `docs/screenshots/windows/desktop-runway.png` |
| 16 | Upload Runway Video — Windows | `screens/desktop-runway-upload/DesktopRunwayUpload.html` | `docs/screenshots/windows/desktop-runway-upload.png` |
| 17 | Analysis Progress — Windows | `screens/desktop-runway-progress/DesktopRunwayProgress.html` | `docs/screenshots/windows/desktop-runway-progress.png` |
| 18 | Runway Analysis & Review — Windows | `screens/desktop-runway-review/DesktopRunwayReview.html` | `docs/screenshots/windows/desktop-runway-review.png` |
| 19 | Runway — UI States — Windows | `screens/desktop-runway-states/DesktopRunwayStates.html` | `docs/screenshots/windows/desktop-runway-states.png` |
| 20 | Settings — Windows | `screens/desktop-settings/DesktopSettings.html` | `docs/screenshots/windows/desktop-settings.png` |
| 21 | Additional UI States — Windows | `screens/desktop-additional-states/DesktopAdditionalStates.html` | `docs/screenshots/windows/desktop-additional-states.png` |
| 22 | Mirror — Garment Selection — Windows | `screens/desktop-mirror/DesktopMirror.html` | `docs/screenshots/windows/desktop-mirror.png` |
| 23 | Mirror — Camera Permission & Device Selection — Windows | `screens/desktop-mirror-permission/DesktopMirrorPermission.html` | `docs/screenshots/windows/desktop-mirror-permission.png` |
| 24 | Mirror — Body Tracking Calibration — Windows | `screens/desktop-mirror-calibration/DesktopMirrorCalibration.html` | `docs/screenshots/windows/desktop-mirror-calibration.png` |
| 25 | Live Mirror — Windows | `screens/desktop-live-mirror/DesktopLiveMirror.html` | `docs/screenshots/windows/desktop-live-mirror.png` |
| 26 | Mirror — UI States — Windows | `screens/desktop-mirror-states/DesktopMirrorStates.html` | `docs/screenshots/windows/desktop-mirror-states.png` |

## Flow and interaction checks before coding

- Wardrobe → Add → Processing → Import Review → Detail → Edit/Anchor Editor; replacement invalidates anchors and derived 3D.
- Wardrobe → Saved Looks → missing-item warning → replace/remove or resolve set; Android-only full builder.
- Detail → 3D Setup → Processing → Viewer → original; cancel/retry, unsupported and missing assets.
- Mirror → garment selection → permissions (webcam choice on desktop) → calibration → live → stop/return; verify tracking lost, multiple people, device unsupported and privacy.
- Runway → Upload → Progress → Review → Library; verify cancellation, seeking, abstention, expiry/deletion.
- Settings accessible without an account; verify destructive confirmations, offline/error/recovery, keyboard/focus, contrast, 200% text and resize.

## Handoff checklist

- [ ] Export actual PNGs and HTML/assets from Stitch; fill screenshot paths.
- [ ] Inspect each frame and verify navigation/actions, not just titles.
- [ ] Extract exact design tokens and reconcile with provisional [Design.md](../../Design.md).
- [ ] Map state boards to components/dialogs rather than unnecessary routes.
- [ ] Validate backend capabilities and add only needed contract changes.
- [ ] Run device benchmarks for Mirror and 3D before making performance claims.

No placeholders are claimed to be actual application screenshots or evidence of completed implementation.
