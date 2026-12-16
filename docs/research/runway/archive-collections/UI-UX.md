> Archived exploration of collection browsing. This is outside the AI runway coach project. [Current research](../README.md)

# Runway Analyser 02 — From a show to a piece you own

16 December 2026 · [Study plan](README.md) · [Competitors](COMPETITORS.md) · [Design system](../../../../Design.md)

**Test an optional detail picker when someone chooses Compare with Wardrobe.** Saving a look stays one tap. A person browsing a collection may know they like a dress long before they can explain why. Asking at comparison time lets the same reference support different outfits.

![Phone showing fringe selected below a dress. Desktop comparing a fringed skirt and a dress with a similar neckline.](comparison.svg)

Original schematic using fictional Look 12. The phone and desktop illustrate different steps available on both platforms. The first candidate keeps the trim while changing the garment. The second shows what someone gives up by choosing the same cut. Label that second option as an alternative and keep it out of exact matches.

## What the sources support

| Reference to open | What to inspect | Design implication |
|---|---|---|
| [Vogue collection](https://www.vogue.com/fashion-shows/fall-2026-ready-to-wear/givenchy) and [detail photography](https://www.vogue.com/fashion-shows/fall-2026-ready-to-wear/givenchy/slideshow/details) | A show can have editorial, full-length and detail views. | Keep the whole silhouette available when inspecting trim. Only attach a detail to a look when the association is verified. |
| [Google Lens multisearch walkthrough](https://blog.google/products-and-platforms/products/search/multisearch/) | An image can be refined with words such as a different colour. | Offer “Add your own detail” beside suggested terms. Separate what to keep from what to change. |
| [Fashion IQ paper, figure 1](https://arxiv.org/html/1905.12794v3) and [dataset repository](https://github.com/XiaoxiaoGuo/fashion-iq/) | Relative captions describe changes between a reference and a target garment. | Prototype “same neckline, longer sleeves” with curated pairs. Product images and paired captions provide no proof of success on layered runway looks or personal photos. |
| [Android adaptive list and detail](https://developer.android.com/develop/adaptive-apps/guides/list-detail) and [Windows list/details](https://learn.microsoft.com/en-us/windows/apps/develop/ui/controls/list-details) | Selection can drive a second pane when space permits. | Preserve one selected look across resize and rotation. Switch to one pane before either image becomes too small. |
| [Apple Materials](https://developer.apple.com/design/human-interface-guidelines/materials) and [project screen specifications](../../../design.md) | Material separates controls from content. The existing Runway screen also serves walk review. | Keep the three main destinations. Offer Collections and Walk review inside Runway. Use solid comparison surfaces and reserve glass for compact navigation. |

These are source-based proposals. No participant sessions or live product benchmarks were conducted.

## Interaction sequence

1. **Browse.** Open Collections in the last used season. Show designer, season and coverage status beside each cover. Search by designer or detail. Offer show order within a collection. Preserve filters on return and expose Clear filters in an empty result.
2. **Inspect.** Fit the entire look by default, including shoes. Previous and Next change looks. Front, Back and Details change views within one look. Hide unavailable angles. Reset zoom on a new look. Keep the source, photographer credit and save action reachable at large text sizes.
3. **Save or compare.** Save immediately with Undo. Compare opens one question, “What caught your eye?” Offer up to three observed details, free text and Skip. Start with no choice. Skip opens manual assembly. For “same fringe, shorter hem”, show editable Keep and Change fields before retrieval.
4. **Evaluate.** Pin the reference and show two owned options with one specific difference each. On phones stack candidates below a compact reference with an Expand action. On wide screens keep the full reference beside them. A single confirmed result is enough. Avoid filling a second slot with an unrelated item.
5. **Act.** Use this piece opens a draft outfit. Changing a suggestion leaves the source intact. Mirror receives only confirmed, supported garment IDs after explicit selection. Explain excluded layers before opening it. Returning restores the draft. Saving a reference, assembling a look and logging a wear remain separate events.

### Failure and recovery

| Situation | Response |
|---|---|
| No confirmed fringe | “No fringe found in tagged items.” Offer Review untagged, Pick manually and Save reference. Do not infer absence from incomplete tags. |
| Wrong suggested detail | Remove it for this reference. Keep the user's preference separate from shared garment metadata. |
| Missing image rights or offline source | Retain permitted metadata and source link. Show a text fallback. Never silently substitute another look. |
| A wardrobe piece disappears while comparing | Mark unavailable, retain the rest of the draft and offer Replace. |
| Window narrows or the user backs out | Restore the active pane, collection filters, stable look ID, view, scroll anchor and focus. Escape dismisses the picker before leaving the look. |

### Video when authorised footage is available

Use the same look IDs on a chapter strip and a keyboard-accessible list. A chapter opens at a reviewed timestamp. Scrubbing previews a frame without changing the saved reference. Commit on release, keep playback paused if it was paused, and offer previous/next chapter buttons. A cut to the audience or an ambiguous group shot should show “No linked look” with the last selection still accessible.

[Media3 scrubbing guidance](https://developer.android.com/media/media3/exoplayer/scrubbing) explains the cost of rapid seeks. Test thumbnail previews against repeated seeks on lower-end Android hardware. Measure time from release to the first correct frame and count wrong chapters. Keep still browsing available while the player loads. Chapter linking depends on studies 03, 04 and 08.

## Layout and accessibility checks

Start with 48 dp touch targets. Use selected text and a check alongside green. When the picker opens, hide the underlying toolbar and move focus into the sheet. Return focus to its trigger on dismissal. Provide buttons for every swipe, keyboard traversal in reading order and a visible focus outline. Announce the look number and angle separately. Use reduced motion and opaque controls when requested. Test light, dark and busy patterned images.

**Space calculation.** For a proposed two-pane comparison, reserve 24 units on each outer edge, a 24-unit gap, 320 for the reference and 360 for the options. The minimum available content width is 752 logical units after any navigation rail. At 720 stack the panes. At 800 there are 48 units to spare. Recalculate using actual label widths at larger text sizes. This is a layout estimate, not a platform breakpoint.

## Validate before building retrieval

Run a moderated, counterbalanced test with authorised stills and a fixed sample closet. Use manually prepared suggestions to isolate the interaction. Ask each participant to name the feature they want before revealing any choices. Use two comparable looks, swapping which one gets the picker and which task goes first. Repeat on both device classes with fresh examples.

| Task | Record |
|---|---|
| Save a look, inspect another, return | Time to save, unintended prompts, restored look and angle |
| Recreate a named detail manually and with assistance | Time to accepted draft, swaps, skips, abandonment and a blinded review of whether the intended feature survived |
| Find a detail absent from the sample wardrobe | False matches accepted, correct recognition of missing evidence and recovery path |
| Resize during comparison and return from Mirror | Lost selections, lost edits, focus position and accidental wear logs |

Report preserved-detail drafts divided by all assigned matched tasks, including abandonment as failure. Report no-match mistakes separately. Compare paired outcomes and show individual exceptions. Keep manual assembly as the default if the picker adds effort without improving preservation or increases false acceptance. If suggestions repeatedly steer people away from their own words, test free text first.

**Next decision.** Study 03 should identify an authorised collection and document permissions for thumbnails, cropping, caching, analysis and linking before any prototype uses real show media.
