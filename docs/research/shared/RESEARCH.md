# Research and problem analysis

This review distinguishes capabilities described in published research or primary project documentation from hypotheses about fashion models' workflows. The referenced prototypes and products were reviewed through their documentation. Their performance was not benchmarked for this project.

## Industry problems and model requirements

| Area | Problem hypothesis to validate | Proposed model requirement |
| --- | --- | --- |
| Garment organisation | Browsing uncategorised photos may make outfit preparation slow, especially when garment photos have cluttered backgrounds. | Capture or upload one garment at a time, review the cutout and category, then filter by category. Preserve a manual correction path for ambiguous garments. |
| Garment preview | A model may want to see a garment on her own body when changing clothes is inconvenient, and may expect the preview to replace what she is wearing rather than sit on top of it. | Start a permission-based camera session, select an upper-body garment, and see the worn garment removed and the selected one composited in its place. Stop the camera at any time. |
| Runway practice | Scrubbing rehearsal footage may make it difficult to find or revisit differences in the walk and turn. | Upload a full-body recording, select a comparable reference, and click feedback timestamps to review observations alongside the clip. Indicate when recording conditions prevent assessment. |

These workflow hypotheses require interviews or observed task sessions with consenting models. Ask participants how they currently catalogue clothing, whether they would trust a composited preview, and how they review rehearsal footage. A runway instructor or experienced model should review the metric definitions and examples before evaluation. Account for different runway briefs, techniques, apparel and footwear rather than assuming a universal ideal.

Published evidence that bears on these hypotheses, and what it does not establish, is collected in [Problem evidence](PROBLEM-EVIDENCE.md). It is secondary evidence and does not replace the sessions above.

## Existing solutions and research

| Source | Confirmed from the source | Relevance and scope |
| --- | --- | --- |
| In My Closet and Woobi | In My Closet documents uploads of personal clothes and saved outfits. Woobi describes a digital wardrobe and try-on with supported avatar garments, and flags differences between its documented development state and default branch. [S1, S2] | Existing examples of wardrobe organisation and styling. Their public descriptions do not establish the accuracy of their outputs. |
| U²-Net and Rembg | The authors published a salient-object detection model and pretrained implementation. Rembg documents a U²-Net model option, and also a clothing-parsing model that splits a portrait's clothing into upper body, lower body and full body. [P1, D1, D10] | Supports both upload paths: extracting a flat-lay garment, and extracting a garment from a photograph of it being worn. Reliable delineation of lace, patterns and low-contrast edges remains a hypothesis. |
| MediaPipe person segmentation | Official documentation lists a six-class selfie model labelling background, hair, body-skin, face-skin, clothes and accessories, and exposes both a category mask and per-class confidence masks. [D8, D9] | Supplies the mask used to remove the worn garment. Its accuracy at garment boundaries, and its behaviour on loose or patterned clothing, are untested here. |
| pravoobi/try-on | Documents an on-device pipeline of person segmentation, pose estimation, a thin-plate-spline garment warp rendered as a triangle mesh, and restoration of arm pixels in front of the fabric. [S4] | The closest published browser pipeline. It clips the garment to the person mask and leaves the original clothing underneath rather than removing it. |
| rokib16x/virtual-try-on | Documents a browser overlay fitted from shoulder and hip landmarks, plus an upload flow that separates a garment from its wearer using clothing segmentation. [S5] | Demonstrates the anchor-fitting approach and a garment preparation route. Its own description characterises the result as an affine fit. |
| ylu1983/azhen-tryon | Documents piecewise affine warping for still photographs, and states explicitly that it does not erase original clothing, so loose garments can show outside the replacement. [S6] | States the central limitation of compositing plainly. Supports restricting the prototype to fitted silhouettes. |
| VITON-HD | The authors report high-resolution image-based virtual try-on using segmentation-guided garment warping and image synthesis. [P3] | The generative alternative. Its image results do not validate browser frame rates, size recommendation or physical fit, and its compute cost is incompatible with a live preview. |
| Hosted live try-on services | A live try-on service reviewed for this project presents a continuous camera preview, requests a try-on session from a server, and reports a credit balance charged per generated image. [S7] | Establishes the experience a user may expect: an immediate preview and a generated result. The generation happens server-side, so this sets a quality bar rather than an on-device one. |
| MediaPipe and tslearn | Official sources document pose-estimation implementations and time-series alignment with DTW. [D2, D3, P4] | Pose landmarks and alignment can support movement comparison. Their validity as runway quality measures depends on the metrics, viewpoint and reference selection. |
| OpenCap | The authors document a workflow using two or more synchronised videos for 3D movement estimation. [P5, S3] | A movement-analysis comparison that clarifies the capture and validation burden of estimating biomechanics. This project proposes simpler single-camera image-space proxies. |

See [References](REFERENCES.md) for full citations and verification details.

## Gaps and proposed responses

The comparison covers a selected set of solutions and papers. Claims about gaps refer to project requirements relative to these examples.

- **Garment removal, not garment overlay.** Every browser try-on project reviewed composites a garment over the wearer and leaves the original clothing underneath, visible wherever the new garment does not cover it. Removing the worn garment first, then restoring skin and hair in front of the composite, is the step this project proposes to implement and evaluate. It is also the step where visible seams and artefacts appear, so the work must report where it fails.
- **Garment preparation for a warp.** A warp needs control points, and a flat photograph has no body in it to locate them. The prototype will place six anchors during upload review, and treat automatic suggestion as a starting point only. Measure how often users correct them.
- **Live preview on student hardware.** Two models plus a mesh render per frame is the real cost. Prototype the pipeline in a worker, measure latency, update rate, jitter and tracking loss on named devices, and record where the result stops being plausible.
- **Runway-specific feedback.** Pose and time-series libraries supply generic building blocks. Define a small set of coach-reviewed observations, align comparable walk and turn phases, and attach feedback to original upload timestamps. Compare events with independent annotations and report unsupported measurements explicitly.
- **Reference access and validity.** Professional footage may be unsuitable because of rights, camera cuts, angle or style differences. Use recordings with documented permission, match the capture protocol and runway brief, and retain a second permitted reference to check how sensitive comparisons are to the selected example.
