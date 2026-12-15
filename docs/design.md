# Design

Pinterest-shaped: images first, chrome last. Garments and the camera feed are the content, so the interface recedes until you need it.

This is a working draft. Change anything here freely; it is easier to argue with a written token than with a feeling about a screenshot.

## Principles

1. **Images carry the screen.** No illustration, no decorative graphics, no gradients. A screen with no image should have almost nothing else on it.
2. **One accent, for state only.** Colour marks selection, warning and error. Everything else is ink on neutral, because the garment's own colour must not have to compete with the interface.
3. **Never tint the product.** Every cutout sits on the same neutral tile at the same padding, so two garments can be compared honestly.
4. **Flat over layered.** Rounded corners and hairlines instead of shadows and borders. Nothing floats.
5. **The mirror keeps its centre clear.** No controls, labels or chrome over the torso region of the camera view.

## Tokens

| Token | Value | Use |
| --- | --- | --- |
| `--canvas` | `#F6F5F2` | Page background, warm off-white |
| `--surface` | `#FFFFFF` | Cards, sheets |
| `--ink` | `#14110F` | Primary text, primary buttons |
| `--ink-muted` | `#6B6560` | Metadata, secondary text |
| `--hairline` | `#E7E3DD` | Dividers, card edges |
| `--accent` | `#B4552D` | Selection, active state, primary action |
| `--danger` | `#A3271E` | Destructive actions, failures |
| `--warn` | `#8A6A16` | Low confidence, abstention |
| `--scrim` | `rgba(10,9,8,0.55)` | Modal backdrops |
| `--tile` | `#F1EFEB` | Garment tile on cards |
| `--tile-dark` | `#3A3733` | Garment tile in the anchor editor |

Radii: `8` small controls, `12` inputs, `16` cards and sheets, `999` pills.
Spacing scale: `4 8 12 16 24 32 48`.
Type: Inter or `system-ui`. Display `28/1.2`, title `20/1.3`, body `15/1.5`, meta `13/1.4`. Numerals in tables and timestamps use tabular figures.

The anchor editor uses a dark tile because a white shirt on a light tile is invisible, and a black garment on a dark tile is invisible. `--tile-dark` reads both.

## Layout

### Wardrobe

- Masonry grid: 4 columns at 1280 and above, 3 at 960, 2 below. Gaps of 16.
- Cards keep the garment's aspect ratio, minimum height 220. Radius 16, hairline edge, no shadow.
- Card contents in order: cutout on `--tile`, name, category and metadata in `--ink-muted`, actions revealed on hover and focus.
- Sticky filter row: category chips, plus a **Needs anchors** chip. That chip matters — an unverified garment is a garment the mirror cannot use, so it should be visible rather than buried in a detail view.
- Empty state: one sentence and an upload button. No illustration.

### Anchor editor

- Full-screen sheet on a phone, side panel on desktop.
- Scrim behind, garment on `--tile-dark`, centred.
- Six handles, 44 px hit area, joined by hairlines so the torso quad is visible while placing.
- Pinch to zoom. Handles are keyboard-movable with arrow keys, 1% per press and 10% with shift.
- **Suggest** re-runs the silhouette estimate, **Reset** restores the previous positions.
- Save stays disabled until all six anchors exist.

### Mirror

- Full-bleed video, mirrored for display, `object-fit: cover`.
- The middle 60% of the screen is empty. No buttons, no labels, no frame.
- Bottom rail: circular garment thumbnails at 64 px with 16 px gaps, the active one ringed in `--accent`.
- Top-left status pill: **Live**, **Finding you**, **Paused**.
- Bottom-right: one stop button.
- Nothing moves except state transitions.

### Analyzer

- Desktop: video at 60% width on the left, feedback rail at 40% on the right, independently scrollable.
- Phone: video pinned at the top in 16:9, rail below it.
- A feedback row shows timestamp in tabular figures, metric name, direction of difference, and a confidence chip. Clicking the row seeks the clip.
- Low-confidence rows are muted and labelled, never hidden. A withheld measurement is a result.

## States

Every screen needs all four. Missing states are where projects look unfinished.

| State | Treatment |
| --- | --- |
| Loading | Skeleton card at the real card size, not a spinner |
| Empty | One sentence, one action, no illustration |
| Error | Plain sentence, what failed, one retry |
| Permission denied | Explain what the camera is for, and that nothing leaves the device |
| Extraction failed | Show the original photo beside the failure, offer retake or manual erase |

## Motion

160 ms, `cubic-bezier(0.2, 0, 0, 1)`. No bounce, no spring, no parallax. Honour `prefers-reduced-motion` by replacing transitions with instant changes.

## Accessibility

- Text contrast 4.5:1, large text 3:1.
- Focus ring 2 px `--accent` with 2 px offset. Never removed.
- 44 px minimum target on anything tappable.
- State is never communicated by colour alone; every colour change carries a label or an icon.
- The camera and analyzer screens are operable by keyboard.

## What to avoid

- **Shadows or filters on garment images.** They imply depth and change how the product reads.
- **Textured or photographic backgrounds behind cutouts.** The garment edge disappears into it.
- **Category colours.** Six saturated hues will fight every garment in the grid.
- **Anything over the torso in the mirror.** It hides the seams the evaluation is measuring.
- **A flattering frame around the preview.** No vignette, no soft edge, no glow. The preview is being judged, so the interface must not improve it.

That last point is an integrity requirement, not an aesthetic one. The plausibility ratings are only worth recording if the interface is not doing half the work.
