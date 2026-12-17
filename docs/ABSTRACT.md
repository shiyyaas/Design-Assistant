# Abstract

## Description

Fashyy is a proposed Bachelor of Computer Applications final-year project for fashion models. It investigates whether on-device computer vision can support garment organisation, a live visual preview of a selected garment, and structured runway practice review within a single workflow.

The Android application is the reference client; the Windows desktop companion is built in the same release plan. Both communicate with a shared Python service that stores garments and analyses recorded clips. The live preview runs entirely on the device and needs no service at all; the Windows companion does not include the live mirror.

The Smart Digital Wardrobe will accept a garment photograph, either a flat-lay or a photograph of the garment being worn, extract the garment, suggest a category, and record six warp anchors describing where the garment's shoulders, waist and hem sit inside the extracted image.

The Live Garment Replacement feature will run on the device, in the front-camera preview. Each camera frame is passed through a person segmentation model that labels hair, skin and clothing, and a pose model that locates body landmarks. The selected garment is warped onto the body with a thin-plate spline and masked to the clothing class. The original skin and hair pixels are then restored in front of the fabric, so that an arm crossing the torso or hair falling over a shoulder occludes the garment correctly. Because a front-facing camera provides no depth, occlusion is derived from semantic segmentation rather than from a depth buffer; this is a stated limitation of the approach and is documented in the project's research notes. The result is a composite of an existing photograph rather than a synthesised image, so the preview conveys placement and appearance but not fabric behaviour, fit or lighting. The work will report which conditions produce a plausible result and which do not, and will measure frame rate and latency on real devices, since published pose-inference costs range from about ten milliseconds on current flagship phones to nearly ninety on budget hardware.

The AI Runway Walk Analyzer will extract pose landmarks from an uploaded clip and compare its movement sequence with a permission-cleared professional reference recorded under comparable conditions. Dynamic time warping will align equivalent phases at different speeds. The prototype will report timestamped observations about visible posture, step and stride patterns, lateral sway, arm swing, and turn execution. Sections that the camera view cannot support will be reported as unassessable.

Evaluation will examine garment cutout quality, on-device preview latency and stability, and agreement between the analyzer and human annotations. These are proposed validation activities.

## Technology Stack

The Android client will use Kotlin with CameraX for capture, MediaPipe Tasks for pose landmarks and person segmentation, and OpenGL ES for rendering the warped garment. The Windows client will provide the same wardrobe, live mirror and runway workflows and will bundle the service so that it runs without a network connection. Python and FastAPI provide the wardrobe and video-analysis endpoints, with SQLite storing garment metadata. Rembg extracts garments, and its clothing-parsing model handles photographs of garments being worn. MediaPipe, FFmpeg and NumPy support recorded-video analysis, and dynamic time warping aligns normalised feature sequences.

## Future Scope

A server-side generative try-on model could raise image quality, at the cost of per-image compute and the loss of the on-device privacy property. Depth-based occlusion could replace the segmentation approximation if a device exposes a front-camera depth source. Further studies could compare lightweight garment classifiers, investigate improved occlusion handling, and evaluate multiview capture for runway metrics that a single view leaves ambiguous. Broader testing across devices, lighting, garment types and movement styles could establish where the prototype generalises.
