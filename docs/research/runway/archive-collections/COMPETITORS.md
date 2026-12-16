> Archived exploration of collection browsing. This is outside the AI runway coach project. [Current research](../README.md)

# Runway Analyser 01 — What happens after someone saves a look?

16 December 2026 · [Research plan](README.md)

**Test a small interaction first.** Let a person select the detail they want to keep, then compare two ways to recreate it with owned clothes. Show what changes in each version. A single overall similarity score can reward a matching colour while losing the silhouette that prompted the save.

This is a review of public product pages, examples and published research. I did not test subscriber accounts, verify vendor performance or obtain image rights. The linked examples are visual references. The design proposals and synthetic test below are ours.

## Seven workflows worth comparing

| Product and visual reference | Documented workflow | Decision for our first design |
|---|---|---|
| [Vogue Runway collection](https://www.vogue.com/fashion-shows/fall-2026-ready-to-wear/givenchy) and [details gallery](https://www.vogue.com/fashion-shows/fall-2026-ready-to-wear/givenchy/slideshow/details) | Move between the collection review, runway photography and close-ups. [Vogue’s saved-image roundup](https://www.vogue.com/slideshow/the-most-saved-images-of-the-fall-2026-season-on-vogue-runway) measures reader saves across app and web. | Keep show, season, credit and return position attached to every saved detail. Separate editorial commentary from audience activity. |
| [Tagwalk search and boards](https://www.tag-walk.com/en/premium-memberships) and [dashboard](https://www.tag-walk.com/en/data-products/dashboard) | Find looks by keyword, collect them in shared boards and explore runway share and traffic. | Make a visible detail such as fringe a tappable search term. Let people undo a tag without losing their place. |
| [WGSN Catwalks dashboard](https://www.wgsn.com/en/features/catwalks-ai-dashboard) and [analyst’s method](https://www.wgsn.com/en/blog/how-does-wgsn-use-catwalk-data-determine-future-trends) | Filter evolving coverage by season, brand and city, then investigate individual styles and product mix. | Show the exact looks behind a count. Mark incomplete seasons and preserve the filters when opening evidence. |
| [Heuritech’s Jacquemus case](https://heuritech.com/articles/jacquemus-tiny-bag-fashion-week/) and [forecast terminology](https://www.heuritech.com/forecasting-fall-winter-2021-womenswear-trends/) | Follow attention around a specific bag and estimate visibility in social imagery. Invitations and posts preceded the show. | Put the observation window beside any popularity claim. Publicity can precede runway exposure, so causal language is risky. |
| [EDITED buyers’ guide](https://edited.com/report/runway-buyers-guide-pre-spring-2026/) and [retail platform](https://edited.com/products/retail-intelligence-platform/) | Analysts connect Pre-Spring collections to market data for buying decisions. | Keep retail availability distinct from runway frequency. A listing alone cannot establish units sold. Defer retail feeds until there is a buying task. |
| [Fashion Snoops creative tools](https://editors.fashionsnoops.com/fashion-trend-tools) and [platform demo](https://editors.fashionsnoops.com/fs-trend-platform) | Bring references into a concept, invite edits and present the result. | Save a short reason alongside a reference. A private board is sufficient to test whether people remember their intent. |
| [Stylebook features](https://stylebookapp.com/features.html) and [outfit recipes](https://www.stylebookapp.com/stories/maximize_wears.html) | Combine inspiration pictures with wardrobe items in an outfit and reuse combinations from past wear. | Use manual outfit assembly as the baseline. Automated suggestions need to improve on a familiar workflow. |

The first two products answer “where can I find that look?” The professional tools serve different decisions about collections, markets and creative direction. Stylebook is the closest comparison for the final personal task. Public documentation cannot establish that any feature is exclusive to us.

## Follow one real look

Open [Vogue’s Fall 2026 most-saved slideshow](https://www.vogue.com/slideshow/the-most-saved-images-of-the-fall-2026-season-on-vogue-runway) beside [Givenchy Fall 2026](https://www.vogue.com/fashion-shows/fall-2026-ready-to-wear/givenchy). Vogue identifies the leading saved image as a floral fringed halter dress with matching ribboned gloves. The collection review discusses several silhouettes. Keep the review at collection level unless the text identifies the pictured garment.

| User action | Proposed response | Failure to avoid |
|---|---|---|
| Save the look | Ask “What caught your eye?” Offer neckline, fringe, floral motif, gloves or free text. Allow skipping. | Assuming everyone saved it for the same reason |
| Choose fringe | Show references tagged with fringe, with the source available beside each match. | Claiming movement from a single still or inferring exact fibre content |
| Open Wardrobe | Compare a fringed skirt with a plain top against a floral halter dress. Label the first as preserving trim and the second as preserving neckline and print. | Implying either is an exact recreation |
| Find no relevant garment | Offer a manual swap or save the idea for later. | Inventing an owned item |
| Open Mirror | Pass confirmed wardrobe IDs and supported layers only. Keep the original reference accessible by link. | Simulating unsupported fringe physics or silently dropping gloves |

The wardrobe examples are hypothetical. Vogue’s result supports a statement about saves among its readers. It cannot establish that fringe drove the saves, that fringe was widespread or that anyone purchased the dress.

## Technical precedent and a small test

The [FashionReGen paper](https://arxiv.org/html/2403.06660) and [GitHub workflow diagram](https://github.com/CompFashion/FashionReGen) show how garment tagging, tag cleaning and aggregation can feed a generated report. The [published demo](https://doi.org/10.1145/3589335.3651232) leaves evaluation open. Its listed garment categories centre on clothing. A glove-led query needs explicit accessory coverage. Before adopting any code or sample data, check their licences independently.

For each assertion retain source, view, look ID, garment, attribute, evidence type and any user correction. Store a personal preference separately from a visual observation. Group views by look before aggregating. A generated explanation should link back to those observations.

**Reproducible counting test.** Suppose one fringed look has four camera angles and two plain looks have one each. Counting frames reports 67% fringe. Counting distinct looks reports 33%. Add an unreviewed fourth look and the possible share becomes 25–50%. A missing label must stay unknown.

```python
views = [('A', True)] * 4 + [('B', False), ('C', False)]
looks = dict(views)  # fixture has identical labels within each look
assert round(100 * sum(v for _, v in views) / len(views)) == 67
assert round(100 * sum(looks.values()) / len(looks)) == 33
known_positive, unknown = sum(looks.values()), 1
total = len(looks) + unknown
assert (known_positive / total, (known_positive + unknown) / total) == (.25, .5)
```

For real data, conflicting views require review. A back view hiding the neckline is uninformative. Show “1 of 3 reviewed looks, 1 pending” with thumbnails. Do not label a single collection a season-wide trend.

## Study 02 brief

Compare manual assembly against the detail picker on phone and desktop. Use the same small wardrobe and two comparable authorised references, alternating task order and which reference receives the picker. Ask participants to name their favourite feature before showing options. Include one trial where no owned item preserves it.

Record time to an accepted outfit, swaps, abandoned attempts and whether an independent reviewer agrees the named detail survived. Ask participants to explain what changed. Track incorrect matches separately in the no-match trial. Keep the picker only if it improves detail preservation without making false matches more frequent. If free text repeatedly beats the proposed choices, revise the vocabulary before testing a model.
