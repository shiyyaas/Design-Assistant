# Fashyy — UI/UX research and Stitch design direction

**Date:** 26 December 2026  
**Status:** Research synthesis and proposed visual direction; approval pending.  
**Scope:** Android reference client and Windows companion. Existing UI implementation was intentionally excluded from visual benchmarking.

## 1. Product understanding

Fashyy is a private preparation studio for aspiring fashion models and their coaches: catalogue real garments, assemble a casting look, preview eligible garments on a live Android camera, and review recorded runway practice.

Sources: [Product blueprint](../../blueprint/PRODUCT.md), [Design blueprint](../../blueprint/DESIGN.md), [project README](../../../README.md), [measured results](../../RESULTS.md), [research library](../README.md).

| Job | User need | UI implication |
| --- | --- | --- |
| Retrieve | Find pieces for a casting brief quickly | Closet-first home, visual garment grid, search and category filters |
| Assemble | Keep a required garment while changing another | Editable outfit board, pinned pieces, targeted replacement and undo |
| Preview | See a chosen top in the camera before changing clothes | Full-screen placement preview, alignment guidance, garment switcher, clear Stop action |
| Rehearse | Locate the exact moment in a recorded walk worth reviewing | Video-first playback, a seekable timeline, timestamped observations and evidence states |

## 2. Competitor UI audit

This is a desk review of published product material and the repository's earlier competitor studies, not an installed-app usability test. Interfaces may change; screenshots may be staged. Treat the sources as inspiration for independent design, not assets to copy into the product.

| Reference | Interface pattern | Proposed Fashyy adaptation |
| --- | --- | --- |
| [Fits — Outfit Maker](https://www.fits-app.com/outfit-maker) · [Help: making outfits](https://www.fits-app.com/knowledge/how-to-make-outfits-from-your-clothes) | Isolated garment imagery, visual outfit canvas, layer-level swaps | Put the wardrobe first; use a neutral board and selected-slot tray. Pin a casting requirement rather than swapping the whole outfit. |
| [Acloset](https://www.acloset.app/) · [App Store](https://apps.apple.com/in/app/acloset-ai-fashion-assistant/id1542311809) | Photo import, category filters, outfit editing | A short import flow, human confirmation of the extracted garment and category, then six editable anchors. Avoid calendar/social/commerce clutter outside v1. |
| [Alta](https://www.altadaily.com/) | Occasion-driven outfits, visible component garments | Let the user name a look and inspect its actual pieces; do not add avatar generation or calendar integration to v1. |
| [Essembl](https://essembl.com/) | Distinct wardrobe and creative studio contexts | Keep browsing separate from focused look building. Do not require a recommendation before opening the closet. |
| [SimpleCloset](https://apps.apple.com/us/app/id1344153452) | Detailed organisation and filtering | Prioritise category, item imagery and retrieval over lengthy forms. |
| [Snap AR try-on](https://newsroom.snap.com/new-ar-tools-and-camera-experiences-for-snapchatters-creators-and-businesses) · [WANNA](https://wanna.fashion/web-demo) | Camera-led experience with controls around the wearer | Keep the torso unobstructed, use a compact garment strip, guide alignment, preserve an explicit Stop action, indicate tracking loss. Their technology and capability are not equivalent to Fashyy. |
| [Défilé](https://defile.app/app) · [Google Play](https://play.google.com/store/apps/details?id=com.vpurza.modelai) · [StrutAI](https://apps.apple.com/us/app/strutai-walk-with-confidence/id6781397014) | Walk capture, categorised feedback and practice sessions | Use a compact review workflow, but replace numerical grading with timestamped, observable evidence and clear uncertainty. |
| [Onform](https://onform.com/) · [Comparison guide](https://help.onform.com/coaching/analyze/how-to-compare-videos) · [Kinovea](https://www.kinovea.org/help/en/observation/comparison.html) | Video-focused review, scrubbing, frame stepping and comparison | Prioritise play/seek/replay, retain original clip time, show the relevant movement moment. Defer unsupported advanced comparison features. |

### Visual reference board (external links)

- Wardrobe grid: [Fits publisher screenshot](https://is1-ssl.mzstatic.com/image/thumb/PurpleSource211/v4/21/28/d5/2128d581-afc4-bcd7-7e36-2204afa614f1/2Main.jpg/2048x2732.png)
- Outfit composition: [Fits publisher visual](https://cdn.prod.website-files.com/645aa11ba485ec26c84879ba/68232b0ffa96345d04850a64_outfits-header.jpg)
- Garment categories and collage: [Acloset reference in Fits comparison](https://cdn.prod.website-files.com/6694273bb21641a367ef0285/682da092bfd0d0cc89189591_polyvore-alternatives-acloset.jpg)
- Video timeline and playback: [Onform publisher visual](https://onform.com/wp-content/uploads/2024/07/Golf-VideoAnalyze-1024x824%402x.jpg)

Extended reference lists and their original evidence limitations: [Wardrobe apps](../wardrobe/WARDROBE-APPS.md), [Mirror competitors](../mirror/COMPETITORS.md), [Runway coaches](../runway/WALK-08.md), [Video analysis interaction patterns](../runway/WALK-09.md).

## 3. Translate research results into interface requirements

| Evidence / constraint | UI response |
| --- | --- |
| Category suggestion answered 3 of 8 synthetic holdout images; abstained on 5. All three answered were correct, but the sample is too small for an accuracy claim. | Always allow category correction and an Uncategorized option. No confidence percentages or promises of automatic categorisation. |
| Flat-lay extraction took about 1.2 seconds via HTTP on the measured container; the earlier worn-photo spike took 4.2 seconds in a different test. | Show a cancellable processing state before review; retain the original and provide retry/erase. Do not promise these exact durations on a user's device. |
| Garment representation is a cutout with six anchors, not a fabric model. | Show the source/cutout toggle, anchor status and anchor editor; block live preview of unverified or unsupported garments. |
| Android native mirror performance remains unmeasured on target Vivo Y50/Y30. The latest product README gates the mirror on device measurements; Windows mirror is not promised. Some older research notes describe a broader scope. | Design capability-gated Android mirror and unsupported/reduced-quality states. Do not show mirror in Windows navigation or claim a measured frame rate. |
| The mirror composites pixels; it cannot estimate physical fit, garment drape or size. | Label it “Placement preview”; show a brief limitation without obscuring the camera. |
| Runway analyzer correctly abstained on inadequately visible clips, but event accuracy has not been validated by coaches. | Design an abstention state, show visible observations rather than a grade, mark information as uncertain/unseen, and let users seek/replay. No invented confidence metrics. |
| Runway clips are subject to a seven-day deletion policy in the blueprint. | Display expiry and a Delete now action; confirm deletion and explain what is removed. |

See [RESULTS.md](../../RESULTS.md) for conditions and limitations; these figures are not a claim of general product quality.

## 4. Proposed information architecture

Android: persistent Wardrobe, Mirror (if available), Runway destinations; Looks inside Wardrobe. Add garment is a focused modal/task flow, not an extra destination. Hide main navigation in camera and focused editing screens.

| Module | Screens and task flows |
| --- | --- |
| Wardrobe | Closet grid → add (camera/photos → mode → processing → cutout/category review) → garment detail → anchor editor |
| Looks | Saved looks → outfit board → select, pin, replace via category tray, undo, name and save |
| Mirror | Eligible garment picker → permission/alignment → live placement preview → switch/stop; tracking loss, permission and device-gate recovery |
| Runway | Library → upload guidance and picker → progress → review with video, timeline/event chips and observation detail; abstention and deletion |
| Settings | Privacy, retention, data management and licences |

Windows: reuse the same semantic components with a leading sidebar, larger wardrobe grid, adjacent detail/editor pane and video-focused runway workspace. No live mirror in the current release scope.

For each task include populated, empty, loading, error/retry and completion states as applicable. Restore the previous scroll, search and selection on Back. Provide text labels for icon-only or gesture-based actions.

## 5. Proposed visual direction — premium editorial studio

The proposed styling is independent of the existing UI. It should feel like a private fashion preparation tool, rather than a marketplace or generic AI dashboard.

| Role | Proposed token |
| --- | --- |
| Canvas | `#F5F3EF` — warm off-white |
| Content surface | `#FFFFFF` — white |
| Primary text | `#181818` — near black |
| Muted neutral | `#898780` — use for nonessential accents; choose a darker accessible text value where needed |
| Interaction accent | `#136BB3` — restrained blue |

- Garment photographs supply most of the colour; use consistent neutral tiles and generous breathing room.
- Use clear, legible native sans-serif UI typography with restrained editorial headings; exact font family remains open.
- Prefer opaque, solid surfaces. Use subtle glass only on floating controls where supported and legible.
- Visual hierarchy, spacing, accessible contrast, touch targets, text scaling and states take priority over decoration.
- No unnecessary dashboard metrics, gradient-heavy AI badges, score rings or generic marketing copy.
- Maintain a shared component vocabulary: navigation, search, filter chips, garment tiles, image/cutout review, pin controls, button variants, action sheets, evidence chips, timeline, progress and empty/error states.

The palette and styling are proposals, not an approved replacement for the existing design system.

## 6. Stitch workflow

Use Google Stitch directly when access is ready. Keep generated work separate from the implementation until the visual direction is approved.

1. Generate the Android wardrobe home first, with a realistic populated closet and a clear Add action.
2. Compare a small number of distinct editorial layout variants. Choose the design direction with the user before expanding.
3. Refine navigation, component geometry, typography and the shared token set.
4. Generate garment import/review, detail and anchor editor, then the Looks flow.
5. Design the capability-gated mirror flow and its recovery states.
6. Generate Runway Library, upload guidance, progress and evidence-first video review, including abstention.
7. Translate the approved Android system into Windows layouts without mirroring the phone dimensions.
8. Audit the actual generated screens against the product blueprint, backend constraints, accessibility and state coverage. Update the design system only after approval.

No Stitch project or screen has been generated during this research pass.

## 7. Validation before implementation

Test the design with a representative casting brief (black trousers, plain top, closed shoes): find a required garment, pin it, replace a different piece, save a look, review a cutout and recover from a failed import. For mirror, verify guidance and recovery with simulated supported/unsupported conditions until measured device data exists. For runway, test a usable clip, a clip with hidden feet and an analysis abstention; ensure clicking a flagged moment seeks to the relevant timestamp.

Record task completion, wrong turns, unintended swaps, recovery success, and qualitative feedback. Verify keyboard navigation on Windows, Android touch targets and larger text. These are proposed usability tests, not completed evaluations.
