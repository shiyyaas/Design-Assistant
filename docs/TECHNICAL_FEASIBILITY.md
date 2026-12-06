# Technical feasibility

This design targets a browser and a CPU-based Python backend. Feasibility is conditional on benchmarking the selected model versions on student hardware. A small demonstration needs one supported camera setup, a few garment categories, and short, permission-cleared runway clips. Training custom neural networks, cloth simulation, and multi-camera reconstruction are outside the MVP.

## Architecture and data flow

React and Tailwind manage the wardrobe, camera controls, and video review interface. Canvas renders the live preview. FastAPI accepts images and videos and exposes job status and results. Use a bounded single worker for CPU-heavy tasks during the demo, with queued, running, completed and failed states. Store garment metadata, asset IDs, reference metadata and timestamped results in MongoDB. Keep original uploads and derived assets in private local storage for the demonstration and authorize access by owner. SQLite is a viable substitute if the course does not require MongoDB and a self-contained demo is preferable. Use Python's supported MediaPipe platform and architecture matrix when choosing pinned versions, and verify model availability and codec support before committing to a demo machine.

## 1. Smart Digital Wardrobe

1. Accept a camera photograph or an uploaded JPEG/PNG. Verify the decoded format, limit file size and decoded pixel count, normalize orientation, and remove unnecessary metadata.
2. Run Rembg in a reusable CPU inference session with U²-Net or its lightweight variant. Apply the resulting alpha mask, crop to the foreground bounds, and retain a transparent PNG. Flag suspicious masks, including near-empty or near-full images. Show the cutout for review and allow a retake or replacement.
3. Suggest a category from a fixed vocabulary such as tops, bottoms, outerwear, dresses, and other. For the MVP, extract a frozen MobileNet embedding from each cutout composited on a consistent neutral background. Compare it by cosine similarity with a small set of category-labelled examples. Use an upload-time garment hint as a baseline when evaluating this approach. A pretrained garment classifier with a suitable category mapping is an alternative if enough compatible labels are available. Hold out photos by garment to avoid evaluating on near-duplicates. If the classifier lacks evidence or a compatible label, present “uncategorized” for manual selection.
4. Store the confirmed category and asset identifiers. Support corrections and deletion of original and derived assets. Reuse the accepted transparent cutout in the preview.

Rembg offers a shorter path to a working cutout than training a DeepFashion2-based model. OpenCV GrabCut is an alternative when users can draw an initial rectangle. It is more interactive and depends on foreground/background separation. Compare mask quality on contrasting backgrounds, similarly coloured backgrounds, patterned fabric, loose edges and lace. Report binary mask IoU against hand-labelled masks where useful, user acceptance rate, category accuracy and abstention rate, and median processing time on the target CPU.

## 2. Real-Time Virtual Try-On

Request the camera from a secure browser context using MediaDevices. Run MediaPipe Pose Landmarker locally in the browser and composite the garment with Canvas. Use both shoulders to estimate translation, scale and rotation, with hip landmarks to estimate torso length if reliable. Define garment shoulder and hem anchors in the cutout image. Start with a similarity transform and explicit anchor adjustments for upper-body garments. Apply temporal smoothing to the transform and align landmarks with the displayed video's scale, crop and mirroring. When landmarks are lost, fade or hide the overlay and prompt the user to reframe. Stop media tracks when the session ends. The live feed stays on the device in this design.

Benchmark throttled inference at reduced input resolution and render the most recent valid transform. A worker is an option if inference blocks the main thread. TensorFlow.js MoveNet offers an alternative with a smaller landmark set. Canvas 2D is sufficient for a first overlay. WebGL may be worth evaluating if later versions require mesh deformation. VITON-HD is a useful still-image comparison, but model assets, compute, and temporal consistency make it unsuitable as the default live pipeline.

Limit the demonstration to one person facing the camera. Side views, self-occlusion, loose sleeves, hands crossing the torso, flutter, and layering can make an overlay visually wrong. The overlay cannot model fabric physics, body measurements, or fit. Evaluate inference latency, displayed update rate, static anchor jitter, and tracking recovery after occlusion. Report the device, browser, input resolution and capture conditions with the measurements.

## 3. AI Runway Walk Analyzer

**Capture and preprocessing.** Accept short single-person, full-body clips with a stationary camera, a visible floor and a clearly marked turnaround point. A marked oblique view can be the first supported protocol. Compare clips from the same camera position and direction, and skip metrics that the view cannot resolve. Use OpenCV to decode frames, retain a reliable source time map, and use MediaPipe in video mode with increasing timestamps. Initially accept known constant-frame-rate inputs, verifying the time map against playback. Before supporting variable frame rates, preserve presentation timestamps through a decoder such as PyAV or FFmpeg. Reject invalid or excessively long clips and cap processing resolution and sample count.

**Features.** Smooth high-confidence landmarks, then compute view-specific image-space features. Center positions around the pelvis for relative joint motion and scale distances by a robust torso length, retaining the original pelvis trajectory for sway. Use a consistent camera frame and avoid treating normalized image coordinates as measured 3D coordinates. Mask invalid samples and interpolate only short gaps. Preserve leading and trailing missing intervals and require adequate joint coverage per metric.

| Dimension | Proposed observable features | Reportable limitation |
| --- | --- | --- |
| Posture | Shoulder-to-pelvis axis tilt and shoulder-line asymmetry during straight segments. | Perspective and camera roll affect image angles. |
| Stride | Estimate step events from ankle separation and motion. Use successive same-foot events for stride timing when feet are visible. Compare image-space foot separation under matched views. | No distance in metres or force estimation. If feet overlap or leave frame, withhold the stride measure. |
| Balance | Track lateral pelvis displacement relative to a fitted screen-space walk line during straight travel. | This is a visible sway proxy. It cannot measure centre of mass or stability. |
| Arm movement | Compare left and right wrist excursions relative to shoulders, normalized by torso length, and elbow angles where visible. | Occlusion and foreshortening reduce reliability. |
| Turns | Estimate onset, duration and exit from trajectory reversal and changes in visible shoulder/hip configuration. | A single view can leave turn direction and joint rotation ambiguous. Withhold technique observations if evidence is weak. |

**Alignment and feedback.** Separate approach, turn and return using a marked turn interval or verified trajectory cues. Compare the same phases. Resample onto a common analysis grid while retaining the time of every user sample. Run multivariate DTW with scaled per-feature costs, masking unavailable dimensions and rejecting segments with inadequate overlap. Use a Sakoe–Chiba band around the length-normalized diagonal to limit unrealistic matches. Compare phase duration, cadence and turn time separately because warping can hide timing differences. Backtrack the alignment and aggregate persistent deviations across consecutive user samples. Map events to original user timestamps and include the metric, direction of difference, confidence and reference interval. Use transparent thresholds calibrated on annotated clips. Example feedback is “00:06.4–00:07.1: visible lateral sway is greater than in the selected reference. Review the straight segment around 00:06.” Verify this wording with a reviewer before using it in the prototype.

Start with NumPy for feature extraction and use tslearn to check DTW behavior on small complete sequences. If implementing a masked alignment, compare it with the library on complete inputs and explicitly test rejection for insufficient overlap. Full DTW uses quadratic time for equal-length sequences. Downsampling and a bounded band reduce work for short clips. Evaluate phase timing and feedback timestamps against human annotations using a declared time tolerance, report event precision and recall, agreement between reviewers, and coverage of assessable segments. Include clips with deliberately poor framing and report whether the system abstains. Use separate clips for calibration and evaluation.

## Delivery order and safeguards

1. Demonstrate upload, cutout review, editing, storage, retrieval and deletion with modest image sizes.
2. Validate one live overlay on a target laptop and phone, including camera permission denial and tracking loss.
3. Validate uploaded-video comparison with a small, consented test set and at least one professionally performed reference with documented permission. Test playback seeking, feedback accuracy, and degraded recordings before widening support.

Obtain consent for participant footage and rights to use reference clips. Document retention, keep raw video private, and allow users to delete it and its derived analysis. Keep media and model weights out of Git. Measure results on recordings and hardware available to the project. Treat all performance figures and acceptance thresholds as future evaluation outputs.

See [References](REFERENCES.md) for the research and implementation sources.
