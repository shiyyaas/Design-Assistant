# Wardrobe research 04 — What should the app tag automatically?

16 December 2026 · [Wardrobe guide](README.md) · [Previous study on extraction](EXTRACTION.md)

**Recommendation to test.** Suggest a category and up to two colours after the user chooses an item. Make each suggestion editable and allow an immediate save with unknown fields. Compare this with choosing a category manually. Defer brand, fibre composition and fit until the wearer supplies evidence.

Imagine importing a navy blazer over a striped shirt. The wearer wants to find the blazer later by searching for “blue jacket”. Classifying the whole outfit risks attaching stripes to the blazer. Extract the selected piece first, keep navy under the broader blue filter and include blazer in a jacket search.

## Two checks on the existing classifier

The [upload route](../../../backend/app/routes/garments.py) passes the original photo to [MobileNetV2 and the category rules](../../../backend/app/category.py). It stores a supplied category first, otherwise the suggestion or an uncategorized fallback. A score of 0.25 applies to an ImageNet class. It has no established interpretation as a probability that a wardrobe category is correct.

### 1. The same word can refer to two objects

I applied the keyword rules to the 1,000 labels used by the prototype. They match 19 entries before ranking and score checks.

| Destination | Matching entries | Practical gap |
|---|---:|---|
| Tops | 4 | Two entries become “cardigan” after lowercasing |
| Bottoms | 6 | No general trousers label in the matches |
| Outerwear | 6 | A suit can be more than one item |
| Dresses | 3 | Academic gown, gown and kimono cover a narrow range |

The [ImageNet class list](https://github.com/onnx/models/blob/main/validated/vision/classification/synset.txt#L265) identifies index 264 as a Cardigan Welsh corgi. [Index 474](https://github.com/onnx/models/blob/main/validated/vision/classification/synset.txt#L475) is the garment. With simulated winning scores, the current code sends both to Tops. This demonstrates a mapping defect. It does not measure how often the model predicts a dog on wardrobe photos.

**Candidate fix for a later implementation.** Map explicit class IDs for a pinned model and label order. Include a negative test for 264 and a positive one for 474. Simply lowering the score threshold would leave this ambiguity in place.

### 2. The background changes the top prediction

I ran the existing model on the [same transparent fixture](../../../backend/fixtures/garment.png) composited over three solid backgrounds. Only the background changed.

| Background | Highest scoring ImageNet class | Softmax score | Wardrobe suggestion |
|---|---|---:|---|
| White | Academic gown | 0.1591 | None |
| Mid-grey | Envelope | 0.1013 | None |
| Black | Obelisk | 0.2770 | None |

The threshold filters the gown. The obelisk passes the threshold but has no wardrobe mapping. All three runs abstained. This single fixture demonstrates sensitivity in the underlying ranking. It cannot establish which background works best. The [earlier eight-item evaluation](../../RESULTS.md#category-suggestion) answered three times and abstained five times.

## What to compare next

| Approach | Evidence | Trial |
|---|---|---|
| Current MobileNetV2 | Runs in the existing backend. Limited category mapping. | Keep as a baseline alongside a manual picker. |
| [FashionCLIP](https://huggingface.co/patrickjohncyh/fashion-clip) | The authors describe training on over 800,000 product pairs and a bias towards centred products on white. | Compare a full source photograph with a selected cutout on white. Include worn clothes and difficult lighting. |
| [Marqo-FashionCLIP](https://huggingface.co/Marqo/marqo-fashionCLIP) | The model card describes text and image retrieval and category-to-product tests. | Score the same candidate labels and photos. Retrieval benchmarks cannot establish accuracy for this task. |
| [Fashionpedia](https://github.com/cvdfoundation/fashionpedia) | An annotation scheme with 27 main categories, 19 parts and 294 attributes tied to individual masks. | Use its vocabulary to define test labels. Keep the first screen small. |

The two fashion models have not been run in this study. Before distributing weights, review the chosen checkpoint and dataset terms. Verify latency on target hardware.

## Proposed review screen

[Compare Fits item editing, Acloset import and SimpleCloset details](WARDROBE-APPS.md#design-references). Use an opaque sheet under the selected photo, following the [screen guide](../../design.md#2-review-an-outfit-photo).

| Field | Example | Behaviour |
|---|---|---|
| Category | Outerwear › Blazer | Tap to change. Keep an Other option and allow unknown. |
| Colour | Navy, secondary white | Show words and swatches. Keep the more general Blue filter searchable. |
| Pattern | Striped | Suggest only if visible on this item. Let the user clear it. |
| More details | Brand, fibre, size, notes | Optional. A smooth surface alone cannot establish silk content. |

Start with tops, bottoms, outerwear, one-piece garments, footwear, bags and accessories. Keep subtype names such as kurta, sari and jumpsuit searchable. Let users group pieces of a set while editing them separately. Test the vocabulary with people who own those garments.

For colour, sample opaque interior pixels before compositing, ignore transparent edges and group similar colours in a perceptual colour space such as CIELAB. Compare results under daylight and warm indoor light. Keep a minority accent only if the user finds it useful for search. Never overwrite a wearer correction on reprocessing.

## Decision experiment

Use 35 distinct garments, five per proposed category. Photograph each laid flat and worn. Keep both views of each garment together, reserving two garments per category for prompt and threshold selection and three for evaluation. Include dark-on-dark combinations, small prints and layered outfits. Confirm category and colour names with the wearer.

1. Run each classifier on the same original and selected white-background cutout. Use a fixed label list. Record mask failures separately and also count them in end-to-end results.
2. Report correct, wrong and unanswered counts per category. Measure coverage as answered divided by total and precision as correct divided by answered. Report unavailable precision when nothing was suggested. Tune abstention separately for each model.
3. Compare manual entry with editable suggestions in alternating order. Measure time to a correct save, fields corrected, incorrect tags left behind, peak memory and warmed-up inference time.
4. Ask the wearer to retrieve a saved piece using a broad colour and a subtype. Compare success with and without suggested tags. Prefer manual entry if suggestions increase retained errors or fail to save time.

## Reproduce the checks

Run from the repo root with the backend dependencies installed. The first inference may download the [baseline model and labels](https://github.com/shiyyaas/Design-Assistant/blob/6aef7d33c026c732f5e864342d7cbc3455dd89f4/backend/app/category.py). The simulated scores are confined to the mapping check.

```sh
cd backend
python - <<'PY'
from unittest.mock import patch
import numpy as np
from PIL import Image
from app import category as c

labels = c._labels()
assert len(labels) == 1000
for words, group in c._RULES:
    matches = [l for l in labels if l.lower() not in c._EXCLUDE
               and any(w in l.lower() for w in words)]
    print(group.value, len(matches), matches)

im = Image.open('fixtures/garment.png').convert('RGBA')
with patch.object(c, '_session') as session:
    for i in (264, 474):
        scores = np.zeros((1, 1000), dtype=np.float32)
        scores[0, i] = 20
        session.return_value.run.return_value = [scores]
        print(i, labels[i], c.suggest_category(im))

model = c._session()
for bg in ('white', '#808080', 'black'):
    x = Image.new('RGB', im.size, bg)
    x.paste(im, mask=im.getchannel('A'))
    logits = model.run(None, {model.get_inputs()[0].name: c._preprocess(x)})[0][0]
    p = np.exp(logits - logits.max())
    p /= p.sum()
    print(bg, labels[p.argmax()], round(float(p.max()), 4), c.suggest_category(x))
PY
```
