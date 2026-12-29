---
title: Fashyy
emoji: 👗
colorFrom: purple
colorTo: pink
sdk: docker
app_port: 8000
pinned: false
---

# Fashyy

Fashyy is a BCA final-year project exploring garment organisation, live outfit previews and runway practice for fashion models.

## Project status

The official Windows client is [Fashyy for Windows](apps/desktop-tauri/README.md), built with Tauri 2, Rust, React, TypeScript, Vite, Tailwind CSS, Motion and Three.js. Android uses Kotlin and Jetpack Compose. Both use the existing Python/FastAPI service for Hosted processing. The [release workflow](.github/workflows/release.yml) builds both clients remotely. The [review workflow](.github/workflows/tauri-windows.yml) includes the demo and screen inspector. [WinUI](apps/desktop/README.md) remains available for rollback.

**Android and Windows are both required release artifacts.** Android was designed first, followed by Windows desktop adaptation. The [Stitch UI inventory](docs/blueprint/UI-INVENTORY.md) contains 30 Android and 31 Windows frames (61 total, including setup and state boards).

The native clients include mode selection, wardrobe, saved looks, runway review, camera previews and interactive 3D demonstrations. Device validation is pending. The [step plan](docs/blueprint/PLAN.md) now targets 3D garment viewing and live Mirror on both platforms, gated by measured hardware capability. Android M0 ([spike](apps/android-m0-spike/README.md)) needs measurements across an expanding Android cohort (Vivo Y50/Y30 are available examples, not exclusive targets); the target Windows laptop likewise needs a webcam and 3D benchmark. No FPS or fidelity claims are implied by designs. Every new release tag must produce a signed Android APK, Windows x64 installer (`Fashyy-Setup-x64.exe`), portable ZIP and checksums. The installer is currently unsigned; the planned bundled Local backend is not yet implemented.

The [FastAPI backend](docs/DEPLOYMENT.md) is available now. It extracts and stores garments with six warp anchors and analyses uploaded runway clips. See [Results](docs/RESULTS.md) for existing measurements and open evaluation questions. Native performance remains unmeasured.

**[Read the research and open design questions](docs/research/README.md)** · [Compare wardrobe app screenshots](docs/research/wardrobe/WARDROBE-APPS.md#design-references)

## Operating modes (accepted architecture)

| Platform | Local | Hosted |
|---|---|---|
| Android | Native Kotlin, Room/SQLite and on-device inference | Configured FastAPI server |
| Windows | Bundled app-managed Python/FastAPI service, per-user data and models | Configured FastAPI server |

No account or mandatory cloud service. Validated Local features will work offline after model setup; Windows will not require manual Python/Docker/terminal setup. The frontend supports manual Local catalogues and playback. Automated Local processing remains pending. See [Operating modes decision](docs/blueprint/OPERATING-MODES.md).

## Objectives

- Make personal garments easier to photograph, catalogue and retrieve.
- Let a model see a chosen garment replace the one they are wearing, live in the camera preview.
- Help a model review specific moments in a recorded runway walk within a single clip; session comparison is deferred.

## Core features

| Feature | Proposed experience | Prototype scope |
| --- | --- | --- |
| Smart Digital Wardrobe | Upload a garment photo, flat-lay or worn, remove the background, suggest a category, and place six warp anchors before saving. | One garment per image, a small category set, manual correction of both category and anchors. |
| Live Garment Replacement | Open the camera, select a saved garment, and see the garment you are wearing replaced by it in the preview. | One person, front-facing, upper-body garments with a roughly fitted silhouette. Composited, not generated. |
| 3D Garment Viewer | Inspect an approximate 3D garment from the wardrobe with orbit, zoom and preset views. | V1 target on both platforms: template/texture workflow, GLB validation, original photo fallback; not fit simulation. |
| AI Runway Walk Analyzer | Upload a runway video and review timestamped observations on visible posture, movement, arm swing and changes of direction. | Single-person, fixed-camera clips. Observable movement proxies; sections the view cannot support are reported as unassessable. |

## UI previews

Selected **Stitch design concepts**, not screenshots of the implemented application. Image links are placeholders; export the PNGs using the exact filenames in [screenshot upload guide](docs/screenshots/README.md). See the [full 51-frame inventory](docs/blueprint/UI-INVENTORY.md).

### Android

| Wardrobe | Mirror | Runway | 3D garment viewer |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/android/wardrobe.png" alt="Android Wardrobe" width="200"> | <img src="docs/screenshots/android/live-mirror.png" alt="Android Live Mirror" width="200"> | <img src="docs/screenshots/android/runway-review.png" alt="Android Runway Review" width="200"> | <img src="docs/screenshots/android/garment-3d-viewer.png" alt="Android 3D Garment Viewer" width="200"> |

### Windows

| Wardrobe | Live Mirror |
| :---: | :---: |
| <img src="docs/screenshots/windows/desktop-wardrobe.png" alt="Windows Wardrobe" width="420"> | <img src="docs/screenshots/windows/desktop-live-mirror.png" alt="Windows Live Mirror" width="420"> |

| Runway Review | 3D Garment Viewer |
| :---: | :---: |
| <img src="docs/screenshots/windows/desktop-runway-review.png" alt="Windows Runway Review" width="420"> | <img src="docs/screenshots/windows/desktop-3d-viewer.png" alt="Windows 3D Garment Viewer" width="420"> |

## Proposed live preview

The proposed mirror would process camera frames on the device using the following pipeline from the browser prototype.

```
camera frame
  -> pose landmarks and a six-class person mask, every frame
  -> erase the pixels labelled as clothing
  -> warp the saved garment onto the body with a thin-plate spline
  -> restore body-skin and hair pixels in front of the fabric
  -> feather the seams
```

The garment is a flat photograph of a garment, warped onto a body. The preview composites existing pixels; it does not synthesise new ones. It therefore conveys placement and appearance, and cannot reproduce fabric drape, physical fit or lighting. [Technical feasibility](docs/research/shared/TECHNICAL_FEASIBILITY.md) records the resulting limitations and the alternatives that were considered and rejected.

## Technology stack

The earlier browser prototype used MediaPipe for pose landmarks and person segmentation and a triangle mesh to render the garment.

The Python backend uses FastAPI and SQLite for wardrobe storage, garment preparation and video analysis. Rembg extracts garments, and its clothing-parsing model handles photographs of garments being worn. MediaPipe supplies landmarks for recorded video, and FFmpeg and NumPy support frame processing. Dynamic time warping aligns comparable movement sequences.

## Scope limits

- It does not generate a photorealistic image of the wearer. That needs a server-side generative model and is documented as a possible later tier, not part of this build.
- It does not estimate size, fit or drape, and cannot say whether a garment suits the wearer.
- It does not support several people, side views, or garments whose silhouette differs substantially from the one being worn.
- It does not measure three-dimensional movement from a single camera.

## Documentation

- [UI screen inventory and navigation](docs/blueprint/UI-INVENTORY.md)
- [Screenshot upload guide](docs/screenshots/README.md)
- [3D garment viewer research and implementation plan](docs/research/wardrobe/GARMENT-3D-PLAN.md)
- [Android local challenges and broad-device benchmarks](docs/research/shared/ANDROID-LOCAL-CHALLENGES.md)
- [Product blueprint](docs/blueprint/PRODUCT.md)
- [Step plan](docs/blueprint/PLAN.md)
- [Design blueprint](docs/blueprint/DESIGN.md)
- [Technical architecture](docs/blueprint/ARCHITECTURE.md)
- [Results](docs/RESULTS.md)
- [Runway walk research](docs/research/runway/README.md)
- [Native mirror research](docs/research/mirror/NATIVE-MIRROR.md)
- [Mirror algorithm spec](docs/research/mirror/MIRROR-ALGORITHM.md)
- [Native clients](apps/README.md)
- [API contract](docs/API-CONTRACT.md)
- [Deployment](docs/DEPLOYMENT.md)
- [Review checklist](docs/REVIEW.md)
- [Demonstration script](docs/DEMO.md)
- [Design system and Liquid Glass guidance](Design.md)
- [Screen layouts and interactions](docs/design.md)
- [Academic abstract](docs/ABSTRACT.md)
- [Research and gap analysis](docs/research/shared/RESEARCH.md)
- [Technical feasibility and evaluation plan](docs/research/shared/TECHNICAL_FEASIBILITY.md)
- [References and verification notes](docs/research/shared/REFERENCES.md)
