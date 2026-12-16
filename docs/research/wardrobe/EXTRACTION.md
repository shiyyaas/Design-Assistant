# Wardrobe research 03 — What can we recover from one photo?

16 December 2026 · [Wardrobe guide](README.md) · [Earlier import study](WARDROBE.md)

**Decision to test.** Keep the current flat-lay extractor as the baseline. For a worn outfit, show individual candidate garments and let the wearer correct one at a time. Save a partial item to the wardrobe even if the mirror needs a clearer photo. Test whether a clothing parser plus manual correction saves enough time before investing in automatic video import.

## One jacket, three different tasks

Imagine a black jacket over a white printed shirt, with a hand covering the print. A clothing parser can identify upper clothing. An interactive selection can isolate the visible jacket. Neither establishes what the hidden print says. A generated catalogue image should remain a labelled illustration linked to the original.

| Input | First method to test | Main risk | Recovery in the interface |
|---|---|---|---|
| One top laid flat | Existing U²-Net foreground mask | Hanger or shadow included | Crop, erase or restore |
| Shirt and trousers | Separate upper and lower masks | Waistline assigned to the wrong item | Compare each candidate with the original |
| Jacket over shirt | Tap or box around the intended piece | Both garments share one upper-clothing label | Mark areas to keep and exclude, then inspect the result |
| Dress or jumpsuit | Full-body garment mask | Confusion with separates | Offer another category or manual selection |
| Shoes, scarf or bag | Test a parser with accessory labels | Separate left and right shoes become two records | Ask whether to save as a pair |
| Hidden print, shoulder or hem | Request another view of the same item | Invented details or unreliable anchors | Save for browsing and defer mirror approval |

## Two findings from the current prototype

### Full-body clothing and a complete outfit differ

The [mode mapping](../../../backend/app/extraction.py) passes `cc="full"` for `worn_full`. In [rembg 2.0.93](https://github.com/danielgatis/rembg/blob/v2.0.93/rembg/sessions/u2net_cloth_seg.py), the full palette retains only class 3. The attire palette retains classes 1, 2 and 3 together. I checked the installed palettes. This is a code-level result, independent of prediction accuracy.

| Asked for | Upper pixels | Lower pixels | Full-body garment pixels |
|---|---|---|---|
| full | Drop | Drop | Keep |
| attire | Keep | Keep | Keep |

If the model predicts only upper and lower pixels, full yields an empty mask. Attire would give one combined silhouette. For an inventory, retain separate masks with individual review actions. Label the single-piece option **Dress or jumpsuit**. See the [parser authors’ colour-coded examples](https://github.com/levindabhi/cloth-segmentation#clothes-segmentation-using-u2net).

### The cleanup step can erase actual fabric

I tested the existing colour-based skin removal on 15 opaque synthetic swatches. Each has a navy base and a solid vertical stripe. No people, photographs or model inference were involved. The table shows the share of the **whole garment** made transparent.

| Stripe colour | 10% stripe | 35% stripe | 36% stripe |
|---|---:|---:|---:|
| Peach `#D99A75` | 10% | 35% | 0% |
| Brown `#A76D4D` | 10% | 35% | 0% |
| Ochre `#CE9860` | 10% | 35% | 0% |
| Cream `#F4D1B5` | 10% | 35% | 0% |
| Blue control `#274364` | 0% | 0% | 0% |

The guard skips cleanup only **above** 35%. A tiny change in framing can therefore flip the result. This demonstrates a failure mechanism. Its frequency on real clothes is unknown. Preserve the mask before cleanup, show removed pixels on demand and offer **Restore**. Test arm labels as an alternative to colour alone.

Reproduce from the repository root with backend dependencies installed. The [tested revision](https://github.com/shiyyaas/Design-Assistant/blob/95035433d64de539a5b9992b69e6fd94d36af2a7/backend/app/extraction.py) fixes the baseline for future comparisons.

```sh
cd backend
python - <<'PY'
from PIL import Image
from app.extraction import _strip_skin
for colour in ['#D99A75', '#A76D4D', '#CE9860', '#F4D1B5', '#274364']:
    for width in (10, 35, 36):
        image = Image.new('RGBA', (100, 100), '#24374B')
        image.paste(colour, (0, 0, width, 100))
        cleaned, fraction = _strip_skin(image)
        print(colour, width, fraction)
PY
```

## Which alternatives deserve a trial?

| Candidate and primary source | What the source establishes | What remains to test |
|---|---|---|
| [U²-Net](https://github.com/xuebinqin/U-2-Net) | Salient-object detection can provide a foreground mask. | Does a plain background improve edge quality enough to justify recapture? |
| [SegFormer clothes model](https://huggingface.co/mattmdjaga/segformer_b2_clothes/blob/main/config.json) | Its 18 labels include arms, shoes, bags and scarves. One upper-clothes label still groups jackets and shirts. | Does separating arms preserve patterned fabric and reduce correction time? |
| [SAM 2 illustrated image notebook](https://github.com/facebookresearch/sam2/blob/main/notebooks/image_predictor_example.ipynb) | Point and box prompts guide mask selection. | Can a user fix a merged jacket in fewer actions than manual erasing, within the target device's memory budget? |
| [DeepFashion2 annotations](https://github.com/switchablenorms/DeepFashion2) | Individual garments have polygons and landmarks. An item may occupy disconnected visible regions. | Use as an annotation reference. Check access and reuse terms before adopting data. |

These sources establish capabilities and label sets. No comparative model accuracy, device performance or redistribution rights have been established here.

## Review interaction

Use the [import screen](../../design.md#2-review-an-outfit-photo) with a source photo and candidate tray. Tapping a candidate highlights the corresponding pixels. Offer **Keep**, **Exclude**, **Restore** and **Undo** on an opaque control strip. Let users switch between light and dark backdrops to check lace and outlines. Keep the source available during edits. See the [wardrobe design examples](WARDROBE-APPS.md#design-references).

## Next experiment

Use a consented pilot of 24 photos, six each of flat lays, separates, layered outfits and arm occlusions. Include low contrast, prints and the colours above. Keep all views of a physical garment together when separating tuning and evaluation sets. Hand-label each visible garment and mark obscured anchors as unknown.

1. Compare the existing mask before and after cleanup on identical worn photos. Measure fabric lost and unwanted arm pixels retained separately.
2. Compare the clothing parser with SegFormer on shared categories. Report accessory coverage separately. Count missed pieces, merged items and false splits alongside per-item intersection over union.
3. On failed examples, alternate manual and prompted correction order. Record time to acceptance, edits, retakes and unresolved failures. Include loading time, peak memory and device details.
4. Review mirror suitability separately. The [anchor estimator](../../../backend/app/anchors.py) samples silhouette widths at fixed heights. A good mask can still place a shoulder anchor on a sleeve. Count anchor corrections and false approvals on obscured garments.

Prefer the simplest method that reduces total correction time without increasing lost details or false mirror approvals. If the pilot is mixed, keep the choice open and publish representative failures with permission.
