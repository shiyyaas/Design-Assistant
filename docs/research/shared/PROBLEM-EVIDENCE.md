# Problem evidence: wardrobe use, try-on trust and privacy

[All research](../README.md) · [Problem and gap analysis](RESEARCH.md)

**Status: secondary evidence.** This page collects published evidence for the
three workflow hypotheses in [RESEARCH.md](RESEARCH.md). It does not replace
interviews or observed sessions with models and coaches, which the project still
needs. Treat every figure here as context for a hypothesis, not as a measurement
of this product's users.

Sources are marked **[R]** research or peer-reviewed, **[I]** industry or
practitioner report, **[A]** inference from the above.

## 1. Is a wardrobe hard to use?

| Source | Finding | What it supports | Caveat |
| --- | --- | --- | --- |
| [Dunne, Zhang & Terveen 2012](https://doi.org/10.1145/2370216.2370247) [R] | Across 11 home wardrobes and 3–6 months of dressing decisions, an average of **7% of female participants' wardrobes and 47% of male participants'** were in regular use. | A large share of owned garments is not reached in daily dressing. | Five users and eleven wardrobes. The 7% figure is striking but cannot be generalised. |
| [WRAP 2022](https://www.wrap.ngo/sites/default/files/2022-10/20220817%20Clothing%20longevity%20and%20CBMs%20receptivity%20in%20the%20UK%20Report.pdf) [I] | 6,000 UK adults report **118 items** on average; **31 (26%)** were not worn in the past year. Skirts (44%) and dresses (43%) were the least used. Reasons: occasion-only, poor fit, or not a priority. | Retrieval, not acquisition, is a real problem. Dresses and occasion wear are the hardest cases. | Self-report, UK-only, and "not worn in the past year" is not the same as "unusable". |
| [Choo et al. 2014](https://doi.org/10.1111/ijcs.12078) [R] | Defines wardrobe utilisation as items worn divided by items owned, and validates the measure on 211 women. | Gives the product a measurable outcome: can a user reach more of what she owns? | The paper studies antecedents of utilisation, not an app intervention. |

**Inference [A].** The problem is plausible and large, but the evidence is about
*under-use*, not about *why* an app would fix it. A wardrobe app has to shorten
the path from "I own it" to "I can find and wear it", which is exactly what the
proposed search, filters and outfit board are for.

## 2. Will people trust a try-on preview?

The consistent finding is that **body-image privacy and perceived intrusiveness
matter more than raw image quality**.

| Source | Finding | Implication |
| --- | --- | --- |
| [Ivanov, Mou & Tawira 2022](https://doi.org/10.1080/17543266.2022.2125589) [R] | 301 survey respondents plus 20 lab users. A **majority were concerned about misuse of their uploaded picture** and preferred a pre-loaded avatar of a model with a similar body. | Offer a non-camera path, and never make the camera the only way to see a look. |
| [Feng & Xie 2018](https://doi.org/10.1080/15252019.2018.1521317) [R] | High privacy concern raises perceived intrusiveness and worsens app attitude, especially when users see themselves rather than a model. **Giving users privacy controls reduced intrusiveness** and improved attitudes and purchase intention. | Visible controls are not cosmetic. Stop camera, delete, and local-only status belong in the first screen. |
| [Youn et al. 2023](https://www.nature.com/articles/s41599-023-01632-y) [R] | In 285 women, **body-information privacy concern reduced adoption intention**. Perceived control and responsiveness of the try-on service mitigated it. | Responsiveness is a trust feature, not only a performance metric. |
| [Muna et al. 2026](https://doi.org/10.5267/j.ijdns.2026.7.010) [R] | In 396 experienced Gen Z users, body privacy concern reduced continuance intention; **trust in the provider mediated** the effect of value and concern. | Trust has to be earned explicitly: say where processing happens and what is retained. |
| [Mao, Cui & Wang 2026](https://www.frontiersin.org/journals/psychology/articles/10.3389/fpsyg.2026.1773754/full) [R] | In 709 Gen Z consumers, **intrusiveness concerns** reduced intention, while generic privacy concern had no direct effect; responsiveness and attitude were positive. | The specific fear is "this feels intrusive", not "data exists". |

**Inference [A].** Keeping the mirror on the device is the strongest answer the
design already has. The wardrobe and runway service is a different trust ask,
because those uploads leave the device; it needs its own consent, retention and
deletion story. Do not let the mirror's local-only property imply that every
feature is local.

## 3. Does try-on change behaviour?

| Source | Finding | Scope |
| --- | --- | --- |
| [Yang & Xiong 2019](https://www.jmis-web.org/articles/1444) [R] | Two field experiments: virtual fitting rooms increased sales and reduced returns, but **personalised try-on could backfire** when combined with conventional product images because self-discrepancy became salient. | Retail virtual fitting rooms, not a live mirror. |
| [Gallino & Moreno 2018](https://doi.org/10.1287/msom.2017.0686) [R] | Randomised field experiments: virtual fit information increased conversion and order value, and reduced returns and multi-size ordering. | Fit information and size recommendation, not garment compositing. |
| [Hwangbo et al. 2020](https://doi.org/10.1109/ACCESS.2020.3023040) [R] | A 3D avatar try-on at one womenswear brand was associated with a **27% lower return rate** and higher average sales across 11,029 transactions. | One brand, 3D avatar, not a camera mirror. |

**Inference [A].** These studies support the commercial logic of try-on, but
they measure **fit and size tools**, not a composited live mirror. Quoting the
27% figure as this product's expected benefit would be a category error. The
more useful lesson is Yang and Xiong's: a preview that makes the gap between the
ideal and the actual body salient can reduce confidence, so keep the original
photo visible and never imply physical fit.

## 4. What this changes in the design

1. **Lead with the privacy property.** The mirror runs on the device; say so on
   the camera screen and in the report. This is the design's best answer to the
   strongest adoption barrier.
2. **Separate the trust stories.** Wardrobe and runway uploads are not local.
   Give them explicit consent, retention and deletion, and describe them
   differently from the mirror.
3. **Make control visible.** Stop camera, delete, and "processed on this device"
   are adoption features, not settings.
4. **Keep the original beside the preview.** The self-discrepancy result argues
   for comparison, not replacement of the source photo.
5. **Do not claim fit, size or confidence outcomes.** The retail evidence does
   not transfer to a composited mirror, and the mirror is a warp, not a fit tool.
6. **Measure retrieval, not just storage.** If wardrobe utilisation is the
   problem, the success metric is "items reached", not "items uploaded".

## 5. What this does not establish

- No study here samples **professional models** or casting directors. The
  wardrobe and try-on evidence comes from consumers, often students or Gen Z,
  and often women.
- No study measures a **composited live mirror**. The commercial evidence is
  about 3D avatars and size recommendation.
- The wardrobe samples are small or self-reported. The 7% figure is five users.
- There is no evidence that runway feedback changes a model's walk, or that a
  model would trust timestamped video observations. That remains the runway
  open question in [WALK-RESEARCH](../runway/WALK-RESEARCH.md#11-open-questions).

## 6. The primary research still needed

A short, consented study would convert these hypotheses into evidence:

1. **Five to eight models**, 30–40 minutes each. Ask how they currently
   catalogue clothes, how they prepare a casting look, whether they would use a
   camera preview, and what they would not upload.
2. **Two or three runway coaches or experienced models.** Ask which observations
   they would trust from a single front camera, and which they would reject.
3. **A task, not an opinion.** Give each participant a brief (black trousers,
   plain top, closed shoes), a small wardrobe, and a time limit. Record time to
   an acceptable look, searches used, and whether the preview changed a choice.
4. **A trust question with a consequence.** Show the same look as a composited
   preview and as a plain photo, and ask which they would send to a casting
   contact. Record the reason.

Keep recordings local, obtain separate consent for publication, and do not
upload participant images to a hosted try-on service.

## References

1. Dunne, L. E., Zhang, J., & Terveen, L. (2012). *An investigation of contents
   and use of the home wardrobe.* UbiComp '12, 203–206.
   [DOI](https://doi.org/10.1145/2370216.2370247)
2. WRAP (2022). *Clothing longevity and receptivity in the UK: key findings
   report.* [Report](https://www.wrap.ngo/sites/default/files/2022-10/20220817%20Clothing%20longevity%20and%20CBMs%20receptivity%20in%20the%20UK%20Report.pdf)
3. Choo, H. J., Sim, S. Y., Lee, H. K., & Kim, H. B. (2014). *The effect of
   consumers' involvement and innovativeness on the utilization of fashion
   wardrobe.* International Journal of Consumer Studies.
   [DOI](https://doi.org/10.1111/ijcs.12078)
4. Ivanov, A., Mou, Y., & Tawira, L. (2022). *Avatar personalisation vs. privacy
   in a virtual try-on app for apparel shopping.* International Journal of
   Fashion Design, Technology and Education, 16(1).
   [DOI](https://doi.org/10.1080/17543266.2022.2125589)
5. Feng, Y., & Xie, Q. (2018). *Privacy concerns, perceived intrusiveness, and
   privacy controls: an analysis of virtual try-on apps.* Journal of Interactive
   Advertising, 19(1). [DOI](https://doi.org/10.1080/15252019.2018.1521317)
6. Youn, S., Hwang, J., Zhao, L., & Kim, J.-B. (2023). *Privacy paradox in 3D
   body scanning technology.* Humanities and Social Sciences Communications.
   [Article](https://www.nature.com/articles/s41599-023-01632-y)
7. Muna, N., Corina, I. D., Harintina, N. P., & Retnasamy, V. (2026). *AI-powered
   virtual try-on as an interactive marketing innovation.* International Journal
   of Data and Network Science. [DOI](https://doi.org/10.5267/j.ijdns.2026.7.010)
8. Mao, K., Cui, R., & Wang, Z. (2026). *Contextualizing the privacy paradox: a
   risk–benefit analysis of Generation Z's adoption intentions toward AI-based
   virtual try-on.* Frontiers in Psychology.
   [Article](https://www.frontiersin.org/journals/psychology/articles/10.3389/fpsyg.2026.1773754/full)
9. Yang, S., & Xiong, G. (2019). *Try it on! Contingency effects of virtual
   fitting rooms.* Journal of Management Information Systems, 36(3), 789–822.
   [Article](https://www.jmis-web.org/articles/1444)
10. Gallino, S., & Moreno, A. (2018). *The value of fit information in online
    retail: evidence from a randomized field experiment.* Manufacturing &
    Service Operations Management. [DOI](https://doi.org/10.1287/msom.2017.0686)
11. Hwangbo, H., Kim, E. H., Lee, S.-H., & Jang, Y. J. (2020). *Effects of 3D
    virtual "try-on" on online sales and customers' purchasing experiences.*
    IEEE Access, 8. [DOI](https://doi.org/10.1109/ACCESS.2020.3023040)
