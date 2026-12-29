# Abstract

## Description

Fashyy is a proposed Bachelor of Computer Applications final-year project for fashion models. It investigates whether on-device computer vision can support garment organisation, a live visual preview of a selected garment, and structured runway practice review within a single workflow.

The Android application is the reference client; the Windows desktop companion is built in the same release plan. Both communicate with a shared Python service that stores garments and analyses recorded clips. The live preview is designed to run entirely on the device after assets are available. Android and Windows webcam support are target features, subject to independent hardware validation. Both clients also target approximate standalone 3D garment inspection.

The Smart Digital Wardrobe will accept a garment photograph, either a flat-lay or a photograph of the garment being worn, extract the garment, suggest a category, and record six warp anchors describing where the garment's shoulders, waist and hem sit inside the extracted image.

The Live Garment Replacement feature will run on the device, in the front-camera preview. Each camera frame is passed through a person segmentation model that labels hair, skin and clothing, and a pose model that locates body landmarks. The selected garment is warped onto the body with a thin-plate spline and masked to the clothing class. The original skin and hair pixels are then restored in front of the fabric, so that an arm crossing the torso or hair falling over a shoulder occludes the garment correctly. Because a front-facing camera provides no depth, occlusion is derived from semantic segmentation rather than from a depth buffer; this is a stated limitation of the approach and is documented in the project's research notes. The result is a composite of an existing photograph rather than a synthesised image, so the preview conveys placement and appearance but not fabric behaviour, fit or lighting. The work will report which conditions produce a plausible result and which do not, and will measure frame rate and latency on real devices, since published pose-inference costs range from about ten milliseconds on current flagship phones to nearly ninety on budget hardware.

The 3D Garment Viewer will investigate a lightweight template and photo-texture workflow with interactive rotation and zoom, an original-image fallback, and explicit uncertainty for unseen surfaces. It will not estimate physical fit or fabric drape.

The AI Runway Walk Analyzer will extract pose landmarks from a single uploaded clip and report timestamped observations on visible posture, ankle-gap proxies, lateral sway, arm movement and detected changes of direction. Earlier-take and professional reference comparison are deferred. Sections that the camera view cannot support will be reported as unassessable.

Evaluation will examine garment cutout quality, on-device preview latency and stability, and agreement between the analyzer and human annotations. These are proposed validation activities.

## Technology Stack

The Android client will use Kotlin with CameraX for capture, MediaPipe Tasks for pose landmarks and person segmentation, and OpenGL ES for rendering the warped garment. The Windows client uses Tauri 2, React and Rust with the hosted service. The fixed webcam overlay and Three.js examples precede device validation for tracking and garment reconstruction. Python and FastAPI provide the wardrobe and video-analysis endpoints, with SQLite storing garment metadata. Rembg extracts garments, and its clothing-parsing model handles photographs of garments being worn. MediaPipe, FFmpeg and NumPy support recorded-video analysis, while dynamic time warping remains a candidate for later comparison research.

## Future Scope

A server-side generative try-on model could raise image quality, at the cost of per-image compute and the loss of the on-device privacy property. Depth-based occlusion could replace the segmentation approximation if a device exposes a front-camera depth source. Further studies could compare lightweight garment classifiers, investigate improved occlusion handling, and evaluate multiview capture for runway metrics that a single view leaves ambiguous. Broader testing across devices, lighting, garment types and movement styles could establish where the prototype generalises.
