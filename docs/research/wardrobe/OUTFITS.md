# Wardrobe research 06 — What goes with these trousers?

16 December 2026 · [Wardrobe guide](README.md) · [Previous study on visual similarity](DUPLICATES.md)

**Decision to test.** Start with a tool that completes a look around a piece the wearer chooses. Keep the brief and pinned garments fixed. Offer up to three editable options from the available wardrobe. Compare this with a manual picker before training a personal stylist.

A model pins black trousers for a casting. The brief requires a plain top and closed shoes. The wearer prefers loafers, but the loafers are on loan. An honest result offers available boots, explains why and lets the wearer change the shoes without rebuilding the look.

## Three different questions

| Question | What the research supports | Implication for our app |
|---|---|---|
| Which items are interchangeable, and which go together? | [Vasileva et al., ECCV 2018](https://openaccess.thecvf.com/content_ECCV_2018/html/Mariya_Vasileva_Learning_Type-Aware_Embeddings_ECCV_2018_paper.html) learn type-aware relationships from Polyvore outfits. Similarity within a type and compatibility across types serve different purposes. | The [duplicate detector](DUPLICATES.md) might find another black trouser. Finding shoes requires a different comparison. |
| Which shoes complete this particular look? | [Sarkar et al., CVPR Workshops 2022](https://openaccess.thecvf.com/content/CVPR2022W/CVFAD/html/Sarkar_OutfitTransformer_Outfit_Representations_for_Fashion_Recommendation_CVPRW_2022_paper.html) use attention over an unordered set and a target item specification for complementary retrieval. | When swapping shoes, consider the top and trousers together. Moving a photo on the canvas should leave the recommendation unchanged. |
| Which of the compatible looks would this wearer choose? | [Chen et al., KDD 2019](https://doi.org/10.1145/3292500.3330652) connect individual item preferences with outfit generation in Alibaba iFashion. | Begin with explicit preferences. A new private wardrobe has far less history than a shopping platform. |

These papers motivate comparisons. They do not establish that a model trained on shopping or curated outfit data will satisfy a casting brief or reflect an individual wearer's taste. See [the illustrated type-aware paper](https://openaccess.thecvf.com/content_ECCV_2018/papers/Mariya_Vasileva_Learning_Type-Aware_Embeddings_ECCV_2018_paper.pdf) for examples of the distinction.

## How the first prototype could work

1. **Confirm the brief.** Show editable requirements such as “plain top” and “closed shoes”. Ask about ambiguous details. An unknown toe style needs confirmation before the shoe can satisfy the brief.
2. **Limit the candidates.** Start with the owner's available pieces for the selected date. Check pins by garment ID. If a pin conflicts with a requirement, explain the conflict and offer to change the pin or brief. Never silently drop it.
3. **Choose a structure.** For this example use top, trousers and shoes. A dress with shoes needs a different structure. Treat optional layers separately. A required trouser pin excludes the dress option.
4. **Order the eligible looks.** Try explicitly preferred pieces and previously approved combinations first. For a new user, offer different eligible pieces without assigning invented taste scores. Keep weather optional. Ignore colour rules unless the wearer asks for them.
5. **Vary the alternatives.** Deduplicate by garment IDs. Where possible, vary more than one unpinned piece across the initial suggestions. In a targeted swap, change only the requested slot.
6. **Explain and recover.** Give a short factual reason such as “Keeps your black trousers and uses closed shoes.” If no shoes qualify, show the partial look and the missing requirement. Keep the option to save a draft.

## Reproducible check — when preference overrides the brief

This synthetic wardrobe contains three tops, three trousers and four shoes. Each has an invented preference score. The most preferred choices deliberately conflict with the brief. The test checks selection logic only. It does not measure whether a look is stylish.

Run with Python 3. The values inside each tuple are the item name, preference points, whether it meets the slot requirement and whether it is available.

```python
from itertools import product

tops = [('ivory', 3, True, True), ('navy', 2, True, True),
        ('printed', 9, False, True)]
trousers = [('black A', 2, True, True), ('black B', 5, True, True),
            ('blue', 9, False, True)]
shoes = [('boots', 3, True, True), ('flats', 2, True, True),
         ('sandals', 8, False, True), ('loaned loafers', 9, True, False)]

def ranked(options, pins):
    return sorted((look for look in product(*options)
                   if all(item[2] and item[3] for item in look)
                   and all(look[i][0] == name for i, name in pins.items())),
                  key=lambda look: -sum(item[1] for item in look))

slots = [tops, trousers, shoes]
pin = {1: 'black A'}
raw = list(product(*slots))
valid = ranked(slots, pin)
names = lambda look: tuple(item[0] for item in look)
print(len(raw), len(ranked(slots, {})), len(valid))
print(names(max(raw, key=lambda look: sum(x[1] for x in look))))
print(names(valid[0]))
swap = ranked([tops, trousers, shoes[1:]], {0: 'ivory', **pin})
assert names(swap[0]) == ('ivory', 'black A', 'flats')
assert not ranked([tops, trousers, shoes[2:]], pin)
assert not ranked(slots, {1: 'blue'})
```

| Observed result | Interpretation |
|---|---|
| 36 combinations → 8 eligible → 4 with the pin | Two black trousers satisfy the colour rule. Only one is the item the wearer chose. |
| Unrestricted winner — printed, blue, loaned loafers | A high preference score can select an unavailable piece and break the brief. |
| Filtered winner — ivory, black A, boots | The remaining pieces satisfy the explicit conditions. |
| Swap — ivory, black A, flats | The targeted swap preserves the rest of the look. |
| Only sandals and loaned loafers, or a pinned blue trouser | Both cases yield zero complete options. The interface should distinguish missing shoes from a conflicting pin. |

The point totals are illustrative. An additive score cannot tell whether two individually liked pieces clash. That limitation is the reason to test a whole-outfit model later.

## Screen and feedback decisions

Compare [Alta's customisation rows, Essembl's Studio and Fits' canvas](WARDROBE-APPS.md#design-references) with the [casting look wireframe](../../design.md#3-build-a-casting-look). Put the required pieces above the board, the selected look in the centre and replacements in a tray below. Use plain labels for locked items. Avoid a numerical fashion grade.

| Action | What to remember |
|---|---|
| “Keep these trousers” | Pin this item for this look. |
| “Not together” | Record the rejected combination. Keep both items eligible elsewhere. |
| “Too warm today” | Apply a temporary context preference. |
| “On loan” | Update availability, with a return date when known. |
| Save, plan, wear | Store separately. Only a confirmed wear changes wear counts. |

The [current schema](../../../backend/app/db.py) contains garments only. A later data design will need stable look membership, availability periods, explicit pins and reversible feedback. The [category vocabulary](../../../backend/app/models.py) also needs footwear and editable attributes before this example can run against real wardrobe data.

## How to decide whether a learned model is worthwhile

Compare a manual picker, the rule-based shortlist and a compatibility-ranked shortlist on the same eligible items. Rotate task order and include both a new wardrobe and a returning wearer. Test a casting, a free-choice day, a single replacement and an impossible brief.

- **Correctness:** count broken pins, unavailable items, brief violations and invented garments. Any such failure blocks a recommendation from being presented as complete.
- **Usefulness:** measure time to a look the wearer accepts, changes made and whether any of the first three were usable. Include skipped tasks. Ask why the wearer rejected a suggestion.
- **Personalisation:** reserve later sessions for evaluation. Compare individual preferences against the same ranker without history. Keep a separate first-session result.
- **Decision:** keep the simpler approach unless a learned ranker improves wearer acceptance or time without reducing constraint compliance. Record latency and tell participants where images are processed.

No wearer trials or trained compatibility models were run in this study.
