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

**Android is the reference client; the Windows companion is built in the same release plan.** The step-based [plan](docs/blueprint/PLAN.md) makes both clients required release artifacts: every `v*` tag must produce a signed Android APK and a Windows x64 download. An M0 Android spike now exists at [`apps/android-m0-spike/`](apps/android-m0-spike/README.md). It measures the mirror pipeline on the two target phones (Vivo Y50 primary, Vivo Y30 floor); native performance is not yet measured because the spike has not run on either phone. The Android mirror is gated by that measurement. If the Y50 passes and the Y30 falls short, the mirror is gated by device capability; if the Y50 fails, Android ships the wardrobe and runway modules and the mirror becomes a later experiment. The Windows client starts as a wardrobe and runway companion; a Windows live mirror is not promised. Its WinUI 3 shell now lives at [`apps/desktop/`](apps/desktop/README.md); wardrobe and runway features arrive in Steps 6 and 10. Current [mirror research](docs/research/mirror/NATIVE-MIRROR.md) explores on-device pose tracking, garment warping and latency. The earlier browser prototype has been removed. Its [algorithm](docs/research/mirror/MIRROR-ALGORITHM.md) is a reference for future experiments.

The [FastAPI backend](docs/DEPLOYMENT.md) is available now. It extracts and stores garments with six warp anchors and analyses uploaded runway clips. See [Results](docs/RESULTS.md) for existing measurements and open evaluation questions. Native performance remains unmeasured.

**[Read the research and open design questions](docs/research/README.md)** · [Compare wardrobe app screenshots](docs/research/wardrobe/WARDROBE-APPS.md#design-references)

## Objectives

- Make personal garments easier to photograph, catalogue and retrieve.
- Let a model see a chosen garment replace the one they are wearing, live in the camera preview.
- Help a model review specific moments in a recorded runway walk against a permitted reference recorded under comparable conditions.

## Core features

| Feature | Proposed experience | Prototype scope |
| --- | --- | --- |
| Smart Digital Wardrobe | Upload a garment photo, flat-lay or worn, remove the background, suggest a category, and place six warp anchors before saving. | One garment per image, a small category set, manual correction of both category and anchors. |
| Live Garment Replacement | Open the camera, select a saved garment, and see the garment you are wearing replaced by it in the preview. | One person, front-facing, upper-body garments with a roughly fitted silhouette. Composited, not generated. |
| AI Runway Walk Analyzer | Upload a runway video, select a professional reference, and review timestamped observations on posture, stride, balance, arm movement and turns. | Single-person, fixed-camera clips. Observable movement proxies; sections the view cannot support are reported as unassessable. |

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
