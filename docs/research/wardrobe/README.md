# Wardrobe

[All research](../README.md)

## Wardrobe decisions still open

| Question | Read first | What to test |
|---|---|---|
| Can we import an outfit without changing garment details? | [01 · Photo import and reconstruction](WARDROBE.md) | Compare original crops and generated images against the actual garment. |
| Should the app open on a closet or a suggested look? | [02 · Five apps and 15 design references](WARDROBE-APPS.md#design-references) | Try both starting screens with the same casting brief. |
| How should we separate layered clothes and preserve fabric? | [03 · Garment extraction and cleanup tests](EXTRACTION.md) | Compare visible masks, correction time and mirror readiness. |
| Which tags should the app suggest? | [04 · Categories, colours and classifier checks](CLASSIFICATION.md) | Compare manual entry with editable suggestions and later retrieval. |
| Is this the same garment or a similar one? | [05 · Duplicate detection and visual similarity](DUPLICATES.md) | Compare candidate retrieval and false prompts on lookalikes. |
| What completes a look while respecting a brief? | [06 · Outfit compatibility and personalisation](OUTFITS.md) | Compare manual selection, rules and learned ranking. |
| How should offline edits and deletion work? | [07 · Local storage, sync and privacy](STORAGE.md) | Decide whether two-device editing is essential for launch. |
| How can a user inspect a garment from multiple angles? | [08 · Interactive 3D garment viewer](GARMENT-3D.md) · [Research plan](GARMENT-3D-PLAN.md) | Validate real rotatable UV templates, photo fidelity, unseen-surface disclosure and rendering on target devices before exploring AI reconstruction. |

[Compare the 15 design screenshots](WARDROBE-APPS.md#design-references)
