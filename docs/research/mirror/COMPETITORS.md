# Mirror study 01 — Which try-on demos behave like a mirror?

16 December 2026 · [Mirror library](README.md) · [Client scope](../../../apps/README.md)

**Product decision.** Android and Windows both include the live mirror. A wearer should be able to lift a hand across a printed shirt, step sideways and change garments while watching their own movement. A generated sequence can illustrate a look, but cannot demonstrate that this interaction works.

**First experiment.** Use one front-facing wearer and two similarly shaped tops from the wardrobe. Keep a logo, collar and sleeve edges visible. Compare how well each client preserves these details as the wearer moves. Leave loose coats and dramatic silhouette changes for a separate experiment.

## Four visual references

The links lead to publisher demos, illustrations and announcements. This is a source review. I did not install the products, time their demos or inspect proprietary code. A historical announcement establishes what was presented at the time.

| Reference | What to look for | What it establishes | What remains uncertain |
|---|---|---|---|
| [Snapchat · FARFETCH and Prada](https://newsroom.snap.com/new-ar-tools-and-camera-experiences-for-snapchatters-creators-and-businesses) | Switching products while the wearer stands away from the phone | Snap describes a 3D body mesh and voice controls for FARFETCH and gestures for Prada. | Whether a single user-supplied cutout could achieve the same effect |
| [Google Labs · Doppl launch](https://blog.google/innovation-and-ai/models-and-research/google-labs/doppl/) | An outfit photo becomes a personal preview and generated video | The user can start from an arbitrary outfit image and save the result. | Response to unplanned live movement or fidelity to fine details |
| [Walmart · Zeekit photos and videos](https://corporate.walmart.com/news/2022/09/15/walmart-levels-up-virtual-try-on-for-apparel-with-be-your-own-model-experience) | Compare a catalogue garment on a selected model and on a shopper's photo | Walmart describes a personal-photo workflow following [Choose My Model](https://corporate.walmart.com/news/2022/03/02/walmart-launches-zeekit-virtual-fitting-room-technology). | Tracking delay, hand occlusion and live recovery |
| [WANNA · interactive web demos](https://wanna.fashion/web-demo) | Compare rotating a 3D product with trying it on through a camera | [WANNA describes](https://wanna.fashion/blog/rocket-science-vto) detecting body parts and continuously updating a virtual overlay. [Footwear](https://wanna.fashion/footwear) is a useful example. | Tracking a shoe tells us little about stretching sleeves, folds or hems |

Treat Doppl as a historical reference. [Jetstream reported a planned closure on 30 April 2026](https://jetstream.blog/en/google-doppl-shut-down-end-of-april-2026/). The linked launch material illustrates the interaction without requiring an active account.

## The constraint that matters most

[Snap's upper garment segmentation guide](https://developers.snap.com/lens-studio/features/ar-tracking/body/segmentation/upper-garment-segmentation.md) describes placing content on part of an existing upper garment. Its [cloth simulation template](https://developers.snap.com/lens-studio/4.55.1/references/templates/interactive/cloth-simulation) uses custom meshes. These represent different preparation costs. Our [wardrobe contract](../../API-CONTRACT.md) supplies a transparent texture and six anchors. It supplies no sleeve geometry, hidden surfaces or fabric properties.

The [earlier compositor](MIRROR-ALGORITHM.md) clips the warped garment to the observed clothing mask. This produces two predictable failure cases even if tracking is perfect.

| Wearer has on | Selected garment | Visible problem | First response to test |
|---|---|---|---|
| Fitted tee | Wide jacket | The mask cuts off the jacket beyond the tee | Warn about silhouette mismatch and offer a closer shape |
| Long sleeves | Sleeveless top | The camera never saw the upper arms behind the sleeves | Request a closer base garment and avoid claiming realistic replacement |
| Printed tee | Similar tee | Hands can cover the print, and the print may slide during turns | Restore foreground hands and evaluate print drift frame by frame |

A useful check is to imagine a single horizontal row through the torso. If the observed mask spans 100 pixels and a centred new texture spans 140, clipping removes 40 of its 140 pixels, about 29%. This is geometry for an illustrative row, not a measured error rate. Faster inference alone cannot restore those edges.

## Same interaction on both platforms

Follow the [mirror screen design](../../design.md#4-mirror). Open a verified top from the wardrobe, show a placement preview, let the wearer switch between two tops and return to the original view. Keep Stop camera visible. When tracking fails, fade the garment and leave the camera visible with a short framing cue. Never imply physical fit.

| Android | Windows |
|---|---|
| Test a phone propped upright and handheld. Put garment controls below the torso. Offer a timed switch for a wearer standing back. | Test a built-in camera and a USB webcam. Use a side tray, arrow-key switching and a timed switch. Keep the framing stable during window resize. |
| [CameraX analysis](https://developer.android.com/media/camera/camerax/analyze) offers a keep-only-latest strategy. Test whether it limits stale frames under load. | [MediaFrameReader](https://learn.microsoft.com/en-us/windows/apps/develop/camera/process-media-frames-with-mediaframereader) supports camera frame processing. Test [Realtime acquisition](https://learn.microsoft.com/en-us/uwp/api/windows.media.capture.frames.mediaframereader.acquisitionmode) and bound any downstream inference queue separately. |

## First comparison protocol

1. Use the same approved cutouts, a consented wearer, marked standing positions and comparable lighting. Record camera resolution, actual frame rate, device, power mode and renderer.
2. Replay an identical test clip locally on both clients to isolate rendering differences. Then use live cameras to measure capture-to-display delay. Replay cannot measure sensor latency.
3. Hold still, step sideways, cross a hand over the logo, turn slightly, leave the frame, return and swap tops. Repeat each sequence three times per device. Repeat after ten minutes to expose sustained-load effects.
4. Film the wearer and display together with a high-frame-rate external camera. Count frames between the same physical movement and displayed response. Report median and 95th percentile delay with sample count. Separately count distinct rendered frames and stalls.
5. During stillness, measure collar drift relative to shoulder width. During hand crossing, count frames where the garment covers the hand. Measure time from re-entry to stable alignment. Record whether the old texture remains after switching.
6. With the garment and models cached, disconnect the network. Check that the mirror still starts, switches garments and releases the camera on exit. Verify network behaviour separately while connected.

**Next decision.** Compare pose tracking and segmentation options on both platforms. Keep the same motion script and garment assets. Publish measurements separately for each device before selecting a runtime or promising frame rates.
