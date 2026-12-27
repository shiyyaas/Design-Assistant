---
name: Fashyy
status: provisional-tokens
colors:
  canvas: "#F7F7F5"
  surface: "#FFFFFF"
  ink: "#191B1A"
  secondary: "#555C58"
  accent: "#145C46"
  on-accent: "#FFFFFF"
  danger: "#A12630"
  dark-canvas: "#101211"
  dark-surface: "#1E2220"
  dark-ink: "#F6F8F7"
  dark-secondary: "#B5BEB9"
  dark-accent: "#91E4C0"
  dark-on-accent: "#10271E"
  dark-danger: "#FFAAA9"
---

# Fashyy · Design system

**Give the clothes the clearest part of the screen.** A model preparing for a casting should be able to find a particular jacket, compare two looks and review a walk without losing sight of the garment. Use a quiet photographic surface for that work. Float a small set of controls above it.

The latest Stitch UI is the target visual reference; the palette and type tokens below are provisional until exported and verified. See [current UI inventory](docs/blueprint/UI-INVENTORY.md). Android uses floating capsule navigation; Windows uses Wardrobe, Mirror, Runway in a collapsible sidebar with Settings at the far bottom. [Screen specifications](docs/design.md) describe the interactions. [Wardrobe research](docs/research/wardrobe/README.md) records the evidence and open questions.

## The visual direction

Imagine a white shirt, a black blazer and silver shoes in the same row. Give each piece equal space, show every edge and keep the floor behind them neutral. A single forest-green check identifies the selected blazer. As the row scrolls beneath the floating navigation, its colours soften at the edge. Opening the blazer expands the same photograph into a larger view with its name and actions below.

Use the precision of Apple's typography and spacing, the depth of Liquid Glass controls and the freedom to arrange clothes on a board. Reserve expressive colour and texture for the user's wardrobe.

## Materials and depth

| Layer | Treatment | Where it belongs |
|---|---|---|
| Canvas | Solid neutral background, no decorative gradient | Wardrobe, outfit board, history |
| Content | Opaque surface or unframed media | Garment photos, editable fields, descriptions, analysis notes |
| Regular glass | Adaptive translucency, soft edge separation and high-contrast labels | Floating navigation, compact toolbars and playback controls |
| Clear glass | Minimal tint over rich imagery, with local dimming where necessary | A small group of mirror or video controls when contrast is reliable |
| Focused task | Solid sheet with a clear title and action row | Import review, metadata editing and deletion confirmation |

**One glass surface per control group.** Place related buttons inside a shared shape. Keep space between navigation and the separate Add action. When a picker expands, retire the underlying toolbar until the picker closes. Keep labels, garment tiles and the picker body free of stacked blur.

Use [Apple’s Materials guidance](https://developer.apple.com/design/human-interface-guidelines/materials) and [Liquid Glass overview](https://developer.apple.com/documentation/technologyoverviews/liquid-glass) as visual references. Android and desktop should use platform controls and available compositor effects. A solid surface with a contrasting outline is the baseline. Enable transparency only when supported and legible. Never sample or blur the full camera frame just to decorate a button.

### When glass changes

- **Scrolling photos** — soften the scroll edge behind the controls. Give the final row enough inset to clear the bar.
- **Live video** — use a stable dark backing with white symbols when exposure changes. Keep dimming local so the garment retains its colour.
- **Reduced transparency, increased contrast or slow rendering** — switch to opaque surfaces. Keep control locations and dimensions identical. Offer an in-app solid-controls preference where the OS lacks one.
- **Opening the keyboard** — move the active sheet above the keyboard. Hide unrelated navigation and keep the focused field visible.

## Colour and imagery

The palette above defines light and dark pairs. Use ink for titles and primary text, secondary for supporting information and accent for the current selection or primary action. Use danger only with explicit destructive wording. Draw focus with a visible two-tone outline over photos.

| Role | Light | Dark |
|---|---|---|
| Canvas / surface | `#F7F7F5` / `#FFFFFF` | `#101211` / `#1E2220` |
| Ink / secondary | `#191B1A` / `#555C58` | `#F6F8F7` / `#B5BEB9` |
| Accent / label on accent | `#145C46` / `#FFFFFF` | `#91E4C0` / `#10271E` |
| Danger text | `#A12630` | `#FFAAA9` |

- Fit cutouts inside a 4∶5 frame with about 8% breathing room. Preserve aspect ratio. Show shoes as a pair when the source includes both.
- Keep the same neutral backplate in comparison views. Offer a light/dark backdrop toggle to inspect fine edges. Never recolour the garment for dark mode.
- Show the source photo alongside any reconstructed image during review. Label generated images **AI preview** wherever they appear. Let users return to the original in one action.
- Use a uniform grid for inventory. Allow overlapping and free placement only in the outfit editor.

## Type, rhythm and shape

Use the platform system font. On Android use scalable sp for type and dp for layout. On desktop use logical pixels and respect display scaling. These are starting sizes for prototype testing.

| Role | Size / line height | Weight | Example |
|---|---|---|---|
| Large title | 32 / 38 | Bold | Wardrobe |
| Section | 22 / 28 | Semibold | Saved looks |
| Body | 17 / 24 | Regular | Black wool blazer |
| Control | 15 / 20 | Semibold | Replace shoes |
| Supporting text | 13 / 18 | Regular | Worn twice |

Use tabular digits for playback times. Allow labels to wrap as text grows. Use familiar platform icons with consistent stroke weight and accessible names.

- Spacing steps are 4, 8, 12, 16, 24 and 32. Start with 16 outer padding on phones and 24 on wide screens.
- Use 12 corner radius for images, 20 for sheets and a capsule for compact floating control groups. Align nested corners to the same centre.
- Give touch actions at least 48 × 48 dp. Keep pointer controls keyboard accessible. Show the selected destination with an icon, label and filled indicator.
- Aim for 4.5∶1 contrast for normal text and 3∶1 for large text and essential control boundaries. Measure the rendered composite over both bright and dark media.

## Movement

Let the selected image expand from its grid position and collapse back to the same row. Keep direct manipulation attached to the finger or pointer. Start with 150 ms for selection changes and 250 ms for opening a sheet. Respect reduced motion with a short fade or immediate state change. Pause decorative animation during capture and playback.

## Design references

The linked [15-screen comparison](docs/research/wardrobe/WARDROBE-APPS.md#design-references) contains original publisher images. Use the following questions when reviewing them.

| Reference | Pattern to borrow | Adaptation for Fashyy |
|---|---|---|
| Fits | Freeform canvas and rapid swapping | Keep required garments fixed while changing one slot |
| Acloset | Import review and calendar | Confirm ownership and distinguish planned looks from actual wears |
| Alta | Named looks and avatar beside pieces | Show the brief and the underlying garment photos beside a preview |
| Essembl | Separate daily suggestion and studio | Offer a single optional look that opens directly in the editor |
| SimpleCloset | Search, item details and location | Reveal storage, loan and return details on demand |
| [tandpfun/wardrobe](docs/research/wardrobe/WARDROBE.md) | Gallery and generated item review | Preserve evidence of the actual garment before approving a cutout |
