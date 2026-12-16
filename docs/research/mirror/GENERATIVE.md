# Mirror study 05 — Can a generated outfit follow the wearer?

16 December 2026 · [Mirror guide](README.md) · [Previous study on shadows and occlusion](OCCLUSION.md)

**Recommendation for Android and Windows.** Keep the live mirror on the local tracking and rendering path. Test one optional action, **Generate a photo**, from a frozen frame. Show the original beside the result and label it **AI preview**. The garment and person may change in the generated image. Keep it separate from the source cutout, mirror calibration and runway evidence.

**Decision still open.** Would users accept a wait and possibly sending two images to a provider to see a looser garment or a different silhouette? Test that question before adding an account, paid endpoint or GPU service. A user who declines should still have the complete live mirror.

## Where generation helps

If someone wears a long-sleeved shirt and chooses a vest, the camera cannot see the skin behind the sleeves. The [geometric warp](DEFORMATION.md) cannot supply it. A generator can propose plausible arms, wrinkles and shadows. It can also change a tattoo, invent a pocket or shift a logo. Preserve the original frame for direct comparison. A convincing preview gives no size measurement.

| Experience | Input and response | Evidence to demand |
|---|---|---|
| Live mirror | Current pose drives a local overlay | Time between an unexpected hand movement and the visible response |
| Generated still | A chosen frame and garment produce a new image | Wait until a usable result, preservation of identity and visible garment details |
| Edited clip | A recorded walk is processed as a sequence | Stability on turns, drift near the end and total processing time |
| Streaming generation | Incoming video is processed in rolling groups of frames | Startup, continuous delay, queue growth and recovery after a garment switch |

This review covers papers, official repositories, model cards, engineering articles and API documentation. I measured input preparation on the repository fixture. I did not execute diffusion checkpoints, send photos to external services or benchmark either native client. Performance figures below come from their respective authors or vendors.

## Streaming evidence — read the timer before the headline

| System | Published result | What it means here |
|---|---|---|
| [WearAct project and interactive examples](https://taobaotmall-algorithmproducts.github.io/wearact/) · [technical report](https://arxiv.org/abs/2612.13700) | The project page gives 30.55 FPS at 720p in its optimised deployment and 537 ms per-frame latency under continuous input. The throughput plot excludes the first output. | A stream can look smooth while showing an old pose. At 30 Hz, 537 ms spans about 16 display intervals. A streamed preview must be timed with the actual network and display. |
| [WearAct repository](https://github.com/TaobaoTmall-AlgorithmProducts/wearact/tree/a66095ecdbc322cd8526295cbc9ad4a220c0ad63) · [studio screenshot and launch modes](https://github.com/TaobaoTmall-AlgorithmProducts/wearact/blob/a66095ecdbc322cd8526295cbc9ad4a220c0ad63/demo/README.md) | The released checkpoint is 480p. The README associates 35.2 FPS with five GPUs, four for the transformer and one for encoding. A single-GPU launcher exists. | Do not attribute the five-GPU number to a laptop. Test the released weights separately from the hosted 720p demo. The [checkpoint card](https://huggingface.co/TaobaoTmall-AlgorithmProducts/WearAct-480p) lists CC BY-NC-ND 4.0. |
| [LiveVVT, preprint](https://arxiv.org/html/2608.26714) | At 512 × 384 the authors report 1.56 s until the first chunk and 22.39 FPS thereafter. The rolling window and bounded cache address long streams. | Startup spans about 47 intervals at 30 Hz. This is a different measurement from WearAct's continuous delay. The eight A100s described for training do not establish inference hardware requirements. |
| [Mobile-VTON, CVPR 2026](https://openaccess.thecvf.com/content/CVPR2026/papers/Wan_Mobile-VTON_High-Fidelity_On-Device_Virtual_Try-On_CVPR_2026_paper.pdf) | The authors report roughly 80 seconds per 1024 × 768 result on a Xiaomi 17 Pro Max with preloaded weights, NPU inference and CPU VAE work. Table 1 reports 2.84 GB memory. | An offline still is feasible in that reported setup. It is a poor basis for promising continuous front-camera replacement across Android phones. |

For a quick wearer test, ask someone to raise a hand at an unpredictable moment. Compare their real hand and displayed hand using an external high-speed recording. Record both the delay to the first edited frame and the age of later frames. If the camera image is current but generated clothing arrives late, the hand can pass under the virtual sleeve. Delaying the whole picture preserves alignment at the cost of responsiveness.

## Code and licence audit

The links below pin inspected implementations where available. Review code, weights, base models, preprocessing tools and data terms separately before sharing a build. These observations flag dependencies for review and do not constitute legal clearance.

### IDM-VTON — a useful image-quality reference

[Paper](https://arxiv.org/abs/2403.05139) · [Example gallery and terms](https://github.com/yisol/IDM-VTON/tree/06ad89ba2f78d77a5ba21d7f7fd392254971fda2) · [Demo source](https://github.com/yisol/IDM-VTON/blob/06ad89ba2f78d77a5ba21d7f7fd392254971fda2/gradio_demo/app.py#L126-L228)

The demo converts the garment to RGB and resizes to 768 × 1024. Automatic upper-body masking runs OpenPose and parsing. The manual path accepts a drawn mask. Both proceed to DensePose with an explicit CUDA device and pass pose, cloth, text features and a mask into diffusion. A CPU fallback near the top of a file does not guarantee a CPU-ready demo. The repository applies CC BY-NC-SA 4.0 to its code and checkpoints.

**Trial.** Compare a hand-corrected mask with automatic masking on the same person and garment. If correction recovers fingers or the collar, record preprocessing as the source of that difference before comparing generators.

### StableVITON — inspect the boundary of the edited region

[Paper](https://arxiv.org/abs/2312.01725) · [Data layout and licence](https://github.com/rlawjdghek/StableVITON/tree/1d8ef0d8df15ad2aa2a0eb77508f4bb80aa37fa8) · [Inference code](https://github.com/rlawjdghek/StableVITON/blob/1d8ef0d8df15ad2aa2a0eb77508f4bb80aa37fa8/inference.py#L17-L106)

The reference expects prepared DensePose, clothing-agnostic images and masks. It defaults to 50 denoising steps at 512 × 384, moves data to CUDA and can combine untouched source pixels with the generated region using the repaint flag. The repository states CC BY-NC-SA 4.0.

**Trial.** Compare repaint on and off. Check whether the preserved background improves while seams around hair or the neckline become more obvious. Report preparation time separately.

### CatVTON — lower memory still needs an input pipeline

[ICLR paper](https://arxiv.org/abs/2407.15886) · [Author project page](https://github.com/Zheng-Chong/CatVTON-Page) · [Model card](https://huggingface.co/zhengchong/CatVTON)

CatVTON concatenates person and garment information. The card reports 899.06 million total parameters and under 8 GB VRAM for 1024 × 768 inference. It lists CC BY-NC-SA 4.0. The inspected author repository is a project overview. The original implementation URL could not be verified during this review. Treat the card's CUDA instructions as a reproducibility lead. Allow headroom for parsing and rendering before selecting hardware.

[FASHN's comparison blog](https://fashn.ai/blog/comparing-the-top-4-open-source-virtual-try-on-viton-models) reports about 11 seconds on A100-class hardware in its CatVTON test. This is a competing vendor's measurement with its own setup. Do not rank it against a phone or a hosted API from that figure.

### FASHN VTON 1.5 — check the parser even in flat-lay mode

[Research article](https://fashn.ai/research/vton-1-5) · [Release blog](https://fashn.ai/blog/fashn-vton-1-5-open-source-release) · [Repository](https://github.com/fashn-AI/fashn-vton-1.5/tree/194a30deb69ebf9acc445a13a8695a0d85aa16ea) · [Weights](https://huggingface.co/fashn-ai/fashn-vton-1.5)

This pixel-space model accepts tops, bottoms and one-pieces. The approximately 2 GB download describes weights, not peak memory. The [example](https://github.com/fashn-AI/fashn-vton-1.5/blob/194a30deb69ebf9acc445a13a8695a0d85aa16ea/examples/basic_inference.py#L37-L103) defaults to a garment worn by a model. Explicitly select flat-lay for a product shot.

The [pipeline](https://github.com/fashn-AI/fashn-vton-1.5/blob/194a30deb69ebf9acc445a13a8695a0d85aa16ea/src/fashn_vton/pipeline.py#L247-L289) substitutes dummy garment pose points in flat-lay mode, but still calls the human parser on **both** images before disabling garment masking. The user does not have to draw a mask. Parsing remains a dependency.

The main repository and weights list Apache 2.0. The [parser's licence note](https://github.com/fashn-AI/fashn-human-parser/blob/f2771f2fb8655349e87e2869bbde7ace0bd06f2c/README.md#license) points to the [NVIDIA SegFormer terms](https://github.com/NVlabs/SegFormer/blob/65fa8cfa9b52b6ee7e8897a98705abf8570f9e32/LICENSE), which limit the covered use to research or evaluation. Resolve the parser rights or evaluate an independently cleared replacement before considering commercial distribution. Do not extrapolate these downloadable-component terms to a separately contracted API.

## Input experiment — distortion before inference

I checked the [transparent garment fixture](../../../backend/fixtures/garment.png) with the [reproducible Pillow script](experiments/tryon_inputs.py). Run from the repository root with `python docs/research/mirror/experiments/tryon_inputs.py`. The test uses the same RGB conversion and target size seen in the IDM demo. It measures the alpha bounding box with nearest-neighbour sampling to isolate geometry.

| Operation | Measured result on this fixture | Design consequence |
|---|---|---|
| Drop alpha using RGB conversion | 255,738 of 393,216 pixels are transparent. The top-left becomes black instead of the white obtained by compositing. | Explicitly composite over the model's expected background. Hidden RGB can contain arbitrary colours. |
| Stretch 512 × 768 to 768 × 1024 | Visible width-to-height ratio increased 12.35%. | A logo or collar can enter the model wider than the source. |
| Fit and centre with padding | Visible width-to-height ratio changed −0.05% from rounding. | Use as the shape-preserving comparison. Retain the padding transform for any mask or landmark coordinates. |

This measures input preparation only. The fixture does not establish which background produces the best generated output. Keep original RGBA intact and create a temporary per-model copy. A worn crop with a missing sleeve remains incomplete even after padding.

## Commercial options and privacy

| Service | Documented behaviour | Decision for a pilot |
|---|---|---|
| [Google Cloud Virtual Try-On 001](https://docs.cloud.google.com/gemini/platform/models/vto/virtual-try-on-001) | Person and product images in, images out. The model page lists JPEG/PNG, two input images, up to four candidates and no video support. | Request one result initially. Check region, access, retention, model lifecycle and live tariff before any upload. [Google Shopping's illustrated article](https://blog.google/products-and-platforms/products/shopping/virtual-try-on-google-generative-ai/) is useful for judging folds visually, without assuming the same API internals. |
| [FASHN direct API](https://docs.fashn.ai/api-reference/tryon-v1-6) | The legacy v1.6 page gives roughly 5 seconds for performance, 8 for balanced and 12–17 for quality. It recommends the Agent API for new integrations. | Use v1.6 as a historical timing reference. Recheck the actual endpoint, price and privacy contract before a new trial. |
| [fal-hosted FASHN](https://fal.ai/models/fal-ai/fashn/tryon/v1.6) | Separate hosted interface for on-model or flat-lay still inputs. | Review both the host and upstream processor. A similarly named model does not guarantee identical storage, timing or billing. |

[FASHN's direct retention policy](https://docs.fashn.ai/api-overview/data-retention-privacy) says submitted URLs can remain in request records with no automatic deletion. It describes processing copies of base64 inputs being removed at completion with a one-day cleanup backstop, base64 outputs available for 60 minutes and default CDN outputs scheduled for deletion after three days. Base64 is an encoding, not encryption. Recheck terms at use time.

**Consent flow.** Leave the camera local. After a deliberate freeze, show exactly which two images will leave the device and name the provider. Strip metadata, avoid public URLs, keep API credentials on the server and obtain permission for anyone depicted. Give users a local-only exit. Deleting a local preview cannot erase provider logs. Never upload a practice video implicitly.

**Cost comparison.** Record all chargeable attempts including retries. Divide the invoice by previews the wearer accepted. If 30 paid outputs produce 18 acceptable looks, the effective cost is 1.67 times the unit price before hosting and transfer. This is illustrative arithmetic. No account-specific rate or spend was verified.

## What to look for in visual examples

- [TryOnDiffusion](https://research.google/pubs/tryondiffusion-a-tale-of-two-u-nets/) and [Google's engineering explanation](https://blog.google/products-and-platforms/products/shopping/ai-virtual-try-on-google-shopping/) — compare the same garment on different poses. Check print spacing and neckline shape.
- [ViViD](https://arxiv.org/html/2405.11794) — inspect the outdoor failure examples in figure 11. The authors identify indoor-heavy training data as a limitation.
- [CatV2TON](https://arxiv.org/abs/2501.11325) and [author page](https://github.com/Zheng-Chong/CatV2TON-Page) — compare temporal concatenation for images and clips with the causal streaming approach above. Check whether an example uses future frames before treating it as live.
- [WearAct web studio](https://github.com/TaobaoTmall-AlgorithmProducts/wearact/blob/a66095ecdbc322cd8526295cbc9ad4a220c0ad63/demo/README.md) — compare the input and output during a sudden interaction. The optional framing detectors can be absent, so independently test what happens when the user leaves the frame.

## Proposed evaluation before choosing a provider

1. Collect permission-cleared front views from three volunteers and four physically available tops per wearer. Include a plain tee, asymmetric lettering, stripes and a loose layer. Photograph the actual worn look separately for review. Do not feed that reference to the generator.
2. Compare the existing warp specification, one locally runnable research model and one approved hosted service. For each generator, run the 12 pairs twice with the same crop policy, logging steps, seed where available, hardware, failure and wall time. Preserve the first output to avoid cherry-picking.
3. Randomise outputs. Ask the wearer and an independent reviewer to mark changes to identity, body proportions, print spelling, closures, sleeve length, hair, hands and background. Rate realism separately from fidelity. A convincing substituted logo is a fidelity failure.
4. For video, use the [same movement protocol](COMPETITORS.md#first-comparison-protocol) on both platforms. Add a sudden direction reversal, a garment switch and an exit followed by a new wearer. Clear generated history between people. Measure first output, sustained delay, late-frame drift and whether the previous identity or garment reappears.
5. Keep still generation optional only if it helps a documented decision beyond the local preview and the wearer accepts the delay and disclosure. Do not use edited media for runway scoring. Leave live generation outside the default path until measured on both target devices.

**Next engineering question.** How can Android capture, inference and rendering share frame timestamps and GPU resources without queuing stale poses? The Windows mirror needs an equivalent test under its own camera and GPU stack.
