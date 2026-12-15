# Abstract

## Description

The AI-Powered Fashion and Modeling Assistant is a proposed Bachelor of Computer Applications final-year project for fashion models. It investigates whether browser-based computer vision can support garment organisation, a live visual preview of a selected garment, and structured runway practice review within a single workflow.

The Smart Digital Wardrobe will accept a garment photograph, either a flat-lay or a photograph of the garment being worn, extract the garment, suggest a category, and record six warp anchors describing where the garment's shoulders, waist and hem sit inside the extracted image.

The Live Garment Replacement feature will run in the browser. Each camera frame is passed through a person segmentation model that labels hair, skin and clothing, and a pose model that locates body landmarks. Pixels labelled as clothing are removed, the selected garment is warped onto the body with a thin-plate spline, and skin and hair pixels are restored in front of the fabric so that arms and hands occlude it correctly. The result is a composite of an existing photograph rather than a synthesised image, so the preview conveys placement and appearance but not fabric behaviour, fit or lighting. The work will report which conditions produce a plausible result and which do not.

The AI Runway Walk Analyzer will extract pose landmarks from an uploaded clip and compare its movement sequence with a permission-cleared professional reference recorded under comparable conditions. Dynamic time warping will align equivalent phases at different speeds. The prototype will report timestamped observations about visible posture, step and stride patterns, lateral sway, arm swing, and turn execution. Sections that the camera view cannot support will be reported as unassessable.

Evaluation will examine garment cutout quality, preview latency and stability, and agreement between the analyzer and human annotations. These are proposed validation activities.

## Technology Stack

React and Tailwind CSS will provide the interface, and HTML5 Canvas will render the preview. MediaPipe tasks will supply pose landmarks and person segmentation in the browser. Python and FastAPI will provide wardrobe and video-analysis endpoints, with SQLite storing garment metadata and analysis results. Rembg will extract garments, and its clothing-parsing model will handle photographs of garments being worn. MediaPipe, OpenCV and NumPy will support recorded-video analysis, and dynamic time warping will align normalised feature sequences.

## Future Scope

A server-side generative try-on model could raise image quality, at the cost of per-image compute and the loss of the on-device privacy property. Further studies could compare lightweight garment classifiers, investigate improved occlusion handling, and evaluate multiview capture for runway metrics that a single view leaves ambiguous. Broader testing across devices, lighting, garment types and movement styles could establish where the prototype generalises.
