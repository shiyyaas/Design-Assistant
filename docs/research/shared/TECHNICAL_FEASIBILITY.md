# Technical feasibility

> This document describes the earlier browser design. The live-preview sections are superseded by [native mirror research](../mirror/NATIVE-MIRROR.md); the wardrobe and runway sections still describe the current backend service.

This design targets a browser for live preview and a CPU-based Python backend for preparation and recorded-video analysis. Feasibility is conditional on benchmarking the selected model versions on named hardware. A small demonstration needs one supported camera setup, a few garment categories, and short, permission-cleared runway clips. Training custom neural networks, cloth simulation, and multi-camera reconstruction are outside the MVP.

## Architecture and data flow

The system has two runtimes with a narrow boundary between them.

**Browser.** React and Tailwind manage the wardrobe, camera controls and review interface. MediaPipe Tasks Vision supplies two models: the Pose Landmarker and the Selfie Multiclass segmenter. Both run in a Web Worker so that inference does not block the interface, and only masks and keypoints cross back to the main thread, which composites on Canvas. The GPU delegate is used where the browser supports it, with a CPU fallback. No camera frame is uploaded; the live feed stays on the device.

**Backend.** FastAPI accepts garment images and runway videos and exposes job status and results. Rembg performs foreground extraction and clothing parsing. MediaPipe processes recorded video, OpenCV and NumPy support frame handling and feature extraction, and a bounded DTW implementation aligns movement sequences. Use a bounded single worker for CPU-heavy tasks during the demo, with queued, running, completed and failed states.

Store garment metadata, asset identifiers, anchors, reference metadata and timestamped results in SQLite. Keep original uploads and derived assets in private local storage for the demonstration and authorise access by owner. Pin the MediaPipe and model versions, and verify model availability and codec support before committing to a demo machine.

### Design decisions

| Decision | Reason | Cost accepted |
| --- | --- | --- |
| SQLite rather than MongoDB | Self-contained file, no daemon to install or keep running on the demo machine, and easy to back up. | A thin repository layer keeps the storage swap cheap if the course requires MongoDB. |
| Live inference in the browser rather than the server | Latency, no per-frame cost, and the camera feed never leaves the device. | Performance becomes device-dependent, which must be measured and reported. |
| Compositing rather than generation | A generative model cannot run per frame in a browser, and per-image cost is incompatible with a mirror-style preview. | No fabric drape, no realistic lighting, and visible seams at garment boundaries. |
| Manual anchor placement with automatic suggestion | A flat garment photograph contains no body from which to locate anchors. Automatic suggestion reads the alpha silhouette and misreads sleeves as shoulders. | The upload flow needs a review step, and every garment costs the user a few seconds. |

## 1. Smart Digital Wardrobe

1. Accept a camera photograph or an uploaded JPEG/PNG. Verify the decoded format, limit file size and decoded pixel count, normalise orientation, and remove unnecessary metadata.
2. Extract the garment by one of two paths.
   - **Flat-lay.** Run Rembg in a reusable CPU inference session with `u2net` or `isnet-general-use`, and apply the resulting alpha mask.
   - **Worn photograph.** Run `u2net_cloth_seg`, which parses the clothing on a portrait into upper body, lower body and full body, and select the class matching the garment with the `cc` option.
3. Crop to the foreground bounds and retain a transparent PNG. Flag suspicious masks, including near-empty or near-full images, and show the cutout for review with a retake or replacement option. A garment cut from a worn photograph retains the wearer's shading and folds; this is expected and should be shown to the user before saving.
4. Place six warp anchors — shoulder left and right, waist left and right, hem left and right — normalised to the cutout's own bounds. Suggest a starting position from the alpha silhouette's width profile, then require the user to confirm or correct it. Record whether the anchors were verified.
5. Suggest a category from a fixed vocabulary such as tops, bottoms, outerwear, dresses, and other. For the MVP, extract a frozen embedding from each cutout composited on a consistent neutral background, and compare it by cosine similarity with a small set of category-labelled examples. Use an upload-time garment hint as a baseline when evaluating this approach. If the classifier lacks evidence or a compatible label, present "uncategorized" for manual selection.
6. Store the confirmed category, anchors and asset identifiers. Support corrections and deletion of original and derived assets.

Rembg offers a shorter path to a working cutout than training a DeepFashion2-based model. OpenCV GrabCut is an alternative when users can draw an initial rectangle. Compare mask quality on contrasting backgrounds, similarly coloured backgrounds, patterned fabric, loose edges and lace. Report binary mask IoU against hand-labelled masks where useful, user acceptance rate, anchor correction distance, category accuracy and abstention rate, and median processing time on the target CPU.

## 2. Live Garment Replacement

**Request the camera** from a secure browser context using MediaDevices. Start the pose and segmentation models, and stop the media tracks when the session ends. If permission is denied, explain what the feature needs rather than failing silently.

**Infer per frame.** The Selfie Multiclass segmenter labels each pixel as background, hair, body-skin, face-skin, clothes or other accessories, and returns a category mask plus per-class confidence masks. The Pose Landmarker supplies body landmarks. Video-mode calls require monotonically increasing timestamps, so derive them from the media clock rather than a frame counter.

**Erase the worn garment.** Remove the pixels labelled as clothing. The class covers all clothing, so restrict erasure to the torso region bounded by the shoulder and hip landmarks for upper-body garments, or accept whole-body erasure when the selected garment is a dress.

**Warp the garment.** Compute a thin-plate-spline map from the garment's six stored anchors to target positions derived from the current landmarks, and render it as a mesh of affine-textured triangles. Canvas 2D cannot express a nonlinear warp, so the triangle approximation is the practical route. Use both shoulders for translation, scale and rotation, and hips to estimate torso length when the landmarks are reliable.

**Restore occlusion.** Draw body-skin pixels back over the fabric so that arms and hands appear in front of the garment, then restore hair. Without this step the garment swallows the wearer's arms and the result reads as a pasted card rather than clothing.

**Feather and stabilise.** Feather the garment boundary, using the confidence masks where available, and filter landmark positions with an adaptive low-pass filter that reduces jitter at low speed without adding lag during movement. Tune the two filter parameters by the documented procedure: hold still and reduce the minimum cutoff until jitter is acceptable, then move quickly and raise the speed coefficient until lag is acceptable. When landmarks are lost, fade the overlay and prompt the user to reframe rather than leaving a frozen garment.

**Report what it cannot do.** The composite cannot model fabric physics, body measurements, fit, or lighting changes across the body. It will look plausible on a fitted upper garment and implausible when the stored garment's silhouette differs substantially from the one being worn. Side views, self-occlusion, loose sleeves, hands crossing the torso, long hair over the garment and flutter all degrade the result. Evaluate inference latency, displayed update rate, anchor jitter over a static interval, and a blind plausibility rating from independent reviewers on a fixed clip set, and publish the failure catalogue alongside the numbers. Report the device, browser, input resolution and capture conditions with the measurements.

**Rejected alternative.** Generative try-on such as VITON-HD synthesises a convincing image but cannot run per frame in a browser, and per-image compute is incompatible with a free, instant preview. It remains a documented later tier: capture one frame, process it server-side, and return a still. Keeping the live preview and the generated still as separate, labelled features avoids presenting a slow result as a live one.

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

**Alignment and feedback.** Separate approach, turn and return using a marked turn interval or verified trajectory cues. Compare the same phases. Resample onto a common analysis grid while retaining the time of every user sample. Run multivariate DTW with scaled per-feature costs, masking unavailable dimensions and rejecting segments with inadequate overlap. Use a Sakoe–Chiba band around the length-normalized diagonal to limit unrealistic matches. Compare phase duration, cadence and turn time separately because warping can hide timing differences. Backtrack the alignment and aggregate persistent deviations across consecutive user samples. Map events to original user timestamps and include the metric, direction of difference, confidence and reference interval. Use transparent thresholds calibrated on annotated clips. Example feedback is "00:06.4–00:07.1: visible lateral sway is greater than in the selected reference. Review the straight segment around 00:06." Verify this wording with a reviewer before using it in the prototype.

Start with NumPy for feature extraction and use tslearn to check DTW behavior on small complete sequences. If implementing a masked alignment, compare it with the library on complete inputs and explicitly test rejection for insufficient overlap. Full DTW uses quadratic time for equal-length sequences. Downsampling and a bounded band reduce work for short clips. Evaluate phase timing and feedback timestamps against human annotations using a declared time tolerance, report event precision and recall, agreement between reviewers, and coverage of assessable segments. Include clips with deliberately poor framing and report whether the system abstains. Use separate clips for calibration and evaluation.

## Delivery order and safeguards

1. Demonstrate wardrobe upload, cutout review, anchor placement, storage, retrieval and deletion for both extraction paths, with modest image sizes. This unblocks the garment textures and anchors the preview consumes.
2. Validate one live replacement session on a named laptop and phone, including camera permission denial, tracking loss, and a garment whose silhouette does not match the one being worn.
3. Validate uploaded-video comparison with a small, consented test set and at least one professionally performed reference with documented permission. Test playback seeking, feedback accuracy, and degraded recordings before widening support.

Obtain consent for participant footage and rights to use reference clips. Document retention, keep raw video private, and allow users to delete it and its derived analysis. Keep media and model weights out of Git. Measure results on recordings and hardware available to the project. Treat all performance figures and acceptance thresholds as future evaluation outputs.

See [References](REFERENCES.md) for the research and implementation sources.
