# Research and problem analysis

This review distinguishes capabilities described in published research or primary project documentation from hypotheses about fashion models' workflows. The referenced prototypes and products were reviewed through their documentation. Their performance was not benchmarked for this project.

## Industry problems and model requirements

| Area | Problem hypothesis to validate | Proposed model requirement |
| --- | --- | --- |
| Garment organization | Browsing uncategorized photos may make outfit preparation slow, especially when garment photos have cluttered backgrounds. | Capture or upload one garment at a time, review the cutout and category, then filter by category. Preserve a manual correction path for ambiguous garments. |
| Outfit preview | Models may want to check the look of a garment combination when changing clothes is inconvenient. | Start a permission-based camera session, select an upper-body garment, and view an approximate overlay. Stop the camera at any time. |
| Runway practice | Scrubbing rehearsal footage may make it difficult to find or revisit differences in the walk and turn. | Upload a full-body recording, select a comparable reference, and click feedback timestamps to review observations alongside the clip. Indicate when recording conditions prevent assessment. |

These workflow hypotheses require interviews or observed task sessions with consenting models. Ask participants how they currently catalogue clothing, what decisions they expect a preview to support, and how they review rehearsal footage. A runway instructor or experienced model should review the metric definitions and examples before evaluation. Account for different runway briefs, techniques, apparel and footwear rather than assuming a universal ideal.

## Existing solutions and research

| Source | Confirmed from the source | Relevance and scope |
| --- | --- | --- |
| In My Closet and Woobi | In My Closet documents uploads of personal clothes and saved outfits. Woobi describes a digital wardrobe and try-on with supported avatar garments, and flags differences between its documented development state and default branch. [S1, S2] | Existing examples of wardrobe organization and styling. Their public descriptions do not establish the accuracy of their outputs. |
| U²-Net | The authors published a salient-object detection model and pretrained implementation. Rembg documents a U²-Net model option. [P1, D1] | A reasonable starting point for extracting one prominent object from a garment photo. Reliable delineation of lace or a garment on a person remains a hypothesis. |
| DeepFashion2 | The authors describe a dataset and benchmark with clothing categories, bounding boxes, masks, and landmarks. [P2] | Provides a possible taxonomy and an alternative route to garment-specific segmentation. Its dataset and annotations require a terms review and a check against locally captured photos. |
| VITON-HD | The authors report high-resolution image-based virtual try-on using segmentation-guided garment warping and image synthesis. [P3] | A still-image comparison point. Its image results do not validate browser frame rates, size recommendation, or physical fit. |
| MediaPipe and tslearn | Official sources document pose-estimation implementations and time-series alignment with DTW. [D2, D3, P4] | Pose landmarks and alignment can support movement comparison. Their validity as runway quality measures depends on the metrics, viewpoint, and reference selection. |
| OpenCap | The authors document a workflow using two or more synchronized videos for 3D movement estimation. [P5, S3] | A movement-analysis comparison that clarifies the capture and validation burden of estimating biomechanics. This project proposes simpler single-camera image-space proxies. |

See [References](REFERENCES.md) for full citations and verification details.

## Gaps and proposed responses

The comparison covers a selected set of solutions and papers. Claims about gaps refer to project requirements relative to these examples.

- **Personal garment workflow.** The project needs a cutout and category that a model can correct and immediately reuse in the live preview. Pair foreground extraction with editable categories, and measure how often suggestions need correction.
- **Live preview on student hardware.** Still-image synthesis and avatar dressing address different inputs and interaction patterns. Prototype a shoulder-anchored overlay and measure delay, jitter, and tracking loss on target devices. Ask users which visual decisions the preview actually supports.
- **Runway-specific feedback.** Pose and time-series libraries supply generic building blocks. Define a small set of coach-reviewed observations, align comparable walk and turn phases, and attach feedback to original upload timestamps. Compare events with independent annotations and report unsupported measurements explicitly.
- **Reference access and validity.** Professional footage may be unsuitable because of rights, camera cuts, angle, or style differences. Use recordings with documented permission, match the capture protocol and runway brief, and retain a second permitted reference to check how sensitive comparisons are to the selected example.
