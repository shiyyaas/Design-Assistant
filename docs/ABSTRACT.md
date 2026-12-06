# Abstract

## Description

The AI-Powered Fashion and Modeling Assistant is a proposed Bachelor of Computer Applications final-year project for fashion models. It investigates whether computer vision and browser-based augmented reality can support garment organization, visual outfit preview, and structured runway practice review within a single workflow. The Smart Digital Wardrobe will accept garment photographs, extract foreground cutouts, suggest categories, and store corrected entries. Real-Time Virtual Try-On will map selected cutouts onto body landmarks in a live camera feed. The resulting two-dimensional preview will convey approximate placement and appearance. Physical fit, garment size, and fabric drape are outside the measurement scope.

The AI Runway Walk Analyzer will extract pose landmarks from an uploaded clip and compare its movement sequence with a permission-cleared professional reference recorded under comparable conditions. Dynamic time warping will align equivalent phases at different speeds. The prototype will report timestamped observations about visible posture, step and stride patterns, lateral sway, arm swing, and turn execution. The evaluation will examine cutout quality, overlay stability and latency, and agreement between the analyzer and human annotations. These are proposed validation activities.

## Technology Stack

React and Tailwind CSS will provide the user interface, and HTML5 Canvas will render camera overlays. Python and FastAPI will provide upload, wardrobe, and video-analysis endpoints. MongoDB will store garment metadata and analysis results. Rembg will perform foreground extraction, MediaPipe will estimate pose landmarks, and OpenCV and NumPy will support frame processing and movement feature extraction. A bounded dynamic time warping implementation will align normalized feature sequences.

## Future Scope

Future studies may compare lightweight garment classifiers, investigate improved occlusion handling, and evaluate multiview capture for runway metrics that are ambiguous in one view. More realistic virtual fitting would require independent evaluation with calibrated measurements, garment geometry and fabric information. Broader testing across devices, lighting, clothing types, and movement styles could establish where the prototype generalizes.
