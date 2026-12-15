# Design, applied

`Design.md` at the repository root describes Pinterest's system: its palette, type scale, radii, spacing and component vocabulary. This document applies that system to this product, and records the places where the product forces a departure.

Token names below refer to entries in `Design.md`. Where a rule is taken unchanged it is not repeated here.

## Taken unchanged

- The radius vocabulary: `{rounded.md}` 16px for controls and standard cards, `{rounded.lg}` 32px for sheets and modals, `{rounded.full}` for pills and thumbnails. No value in between.
- The spacing scale on an 8px base, with `{spacing.sm}` 8px gutters in grids.
- The type scale, with Inter as the documented substitute for Pin Sans and -1.2px tracking retained at the largest sizes.
- Flat elevation. No shadow on any card. The only shadow is the modal's.
- The blue focus ring `{colors.focus-outer}`, kept precisely because it is neither the brand red nor the error red.
- Pinterest Red `{colors.primary}` used sparingly, and only for primary actions and active state.

## Dropped

`Design.md` describes a marketing and discovery site. This product has no marketing surface, so `{typography.display-xl}`, the hero feature row, the sign-up CTA, the footer and the board vocabulary do not appear. The largest type in this application is `{typography.heading-xl}` 28px, used for screen titles.

## Where the product overrides the system

| System rule | Rule here | Why |
| --- | --- | --- |
| The photograph is the card: no internal padding, metadata as an overlay pill | Garment tiles are padded, with metadata below the cutout | An overlay pill sits on the product and hides the hem and shoulder, which are exactly what the user is judging |
| Pins are never landscape | Landscape tiles are allowed | Flat-lay garments are wide. A pair of trousers is not a 2:3 portrait |
| Pin tiles sit on `{colors.surface-card}` warm cream | Garment tiles sit on `{colors.canvas}` white with a `{colors.hairline}` border | A cream or white garment on a cream tile has no visible edge. The border guarantees an edge for every garment |
| Red is the primary action | Red stays primary, but destructive actions are text-only behind a confirmation | `{colors.error}` is `#9e0a0a` and `{colors.primary}` is `#e60023`. A red Save beside a red Delete, in the same card, is ambiguous |
| Hover states are undocumented by policy | Hover and focus states are documented per component | Cards carry actions that must be discoverable, and the anchor editor needs an obvious affordance |

## Screens

### Wardrobe

- Masonry grid at `{spacing.sm}` gutters, 4 columns at 1280 and above, 3 at 1024, 2 at 768, 2 at 480. Two columns on a phone rather than one, because a wardrobe is browsed by comparison.
- Tile: cutout on `{colors.canvas}` inside a `{rounded.md}` border, `{spacing.lg}` padding, metadata below in `{typography.body-sm}`.
- Filter row: `{component.filter-chip}` vocabulary, plus a **Needs anchors** chip. An unverified garment cannot be used by the mirror, so it is surfaced rather than buried.
- Empty state: one sentence in `{typography.body-md}`, one `{component.button-primary}`. No illustration.

### Anchor editor

- Full-width sheet on a phone, side panel on desktop, `{rounded.lg}` top corners.
- Garment on `{colors.surface-dark}`. A white shirt on a light tile is invisible and a black garment on a dark tile is invisible; the mid-dark surface reads both.
- Six handles at 44px, joined by `{colors.hairline}` lines so the torso quad is visible while placing.
- Handles are keyboard-movable with arrow keys, 1% per press and 10% with shift.
- Save is disabled until all six anchors exist.

### Mirror

- Full-bleed video, mirrored for display, `object-fit: cover`. No card, no border, no radius.
- The middle 60% of the screen carries nothing. No controls, no labels, no frame.
- Bottom rail: circular thumbnails at 64px on `{rounded.full}`, the active one ringed in `{colors.primary}`.
- Top-left status pill, `{rounded.full}`, on `{colors.surface-dark}` at 70% opacity.
- Bottom-right: a single stop control.
- Nothing moves except state transitions.

### Analyzer

- Desktop: video at 60% width, feedback rail at 40%, independently scrollable. Phone: video pinned in 16:9 at the top, rail below.
- A feedback row carries the timestamp in tabular figures, the metric, the direction, and a confidence chip.
- Rows below the confidence threshold are muted and labelled, never hidden. A withheld measurement is a result.

## States

Every screen needs all five. Missing states are where a project looks unfinished.

| State | Treatment |
| --- | --- |
| Loading | Skeleton at the real card size, not a spinner |
| Empty | One sentence, one action, no illustration |
| Error | What failed, in a sentence, with one retry |
| Permission denied | What the camera is for, and that nothing leaves the device |
| Extraction failed | The original photo beside the failure, with retake and manual erase |

## Motion

160ms, `cubic-bezier(0.2, 0, 0, 1)`. No bounce, no spring, no parallax. `prefers-reduced-motion` replaces transitions with instant changes.

## Accessibility

- Text contrast 4.5:1, large text 3:1.
- The focus ring is never removed.
- 44px minimum on anything tappable, including anchor handles.
- State is never carried by colour alone; every colour change carries a label or an icon.
- The wardrobe, editor and analyzer are fully keyboard operable.

## Integrity rule

The preview is not to be flattered. No vignette, no soft edge, no glow, no filter, and nothing over the torso region.

This is a requirement rather than a preference. The plausibility ratings are recorded as a result, and they are worthless if the interface is doing part of the work.
