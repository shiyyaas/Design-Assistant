# Wardrobe research 01 — Building a closet from outfit photos

**Question.** Can someone catalogue several garments from photos they already have, while keeping enough detail to reuse each garment in the mirror?

**Source review, 16 December 2026.** Reviewed [tandpfun/wardrobe at 75352bb](https://github.com/tandpfun/wardrobe/tree/75352bb1bb930642246e997b2f0204eb20a13699). This is a reading of code and workflow instructions. No personal photos were submitted, and output quality, cost and speed remain untested.

**Design references.** Compare the [wardrobe gallery](https://github.com/tandpfun/wardrobe/blob/75352bb1bb930642246e997b2f0204eb20a13699/docs/screenshots/gallery.png) with the [modelled item editor](https://github.com/tandpfun/wardrobe/blob/75352bb1bb930642246e997b2f0204eb20a13699/docs/screenshots/editor.png). Look at how much a user can verify about the garment before accepting a generated image.

## What the reference does

- The [Codex import workflow](https://github.com/tandpfun/wardrobe/blob/75352bb1bb930642246e997b2f0204eb20a13699/.agents/skills/import-clothes/SKILL.md) inventories pieces across photos, selects useful crops and asks for evidence before merging repeated appearances. It instructs the agent to hold uncertain items and compare generated images with the sources. These are review instructions, with no measured error rate.
- The [web importer](https://github.com/tandpfun/wardrobe/blob/75352bb1bb930642246e997b2f0204eb20a13699/scripts/import-job-api.mjs#L430-L475) sends a source image to an image editing model, removes the generated solid background and offers review. A separate stage combines the garment and a reference portrait to generate a still photo. The [local library](https://github.com/tandpfun/wardrobe/blob/75352bb1bb930642246e997b2f0204eb20a13699/README.md) stores files on disk. With default settings, the web workflow sends images to OpenAI for processing.
- The [outfit workflow](https://github.com/tandpfun/wardrobe/blob/75352bb1bb930642246e997b2f0204eb20a13699/.agents/skills/generate-outfits/SKILL.md) selects combinations from saved items, rejects repeated sets and checks the generated looks. A lookbook can help users explore combinations. It provides no evidence of physical fit or live tracking performance.

## Design Assistant hypothesis

Start with an outfit photo and show one candidate per visible garment. Let the user confirm a new item, link it to an existing piece or defer it. Keep the source crop available during review. Two similar black shirts should stay separate unless the wearer confirms a match.

Our [current extractor](../../../backend/app/extraction.py) masks source pixels. A jacket covering a shirt hides part of the shirt. A generated catalogue image might fill that gap with a plausible but incorrect pocket. Keep the observed cutout and any generated illustration separate. Ask for a second photo when the shoulder, waist or hem is hidden before approving [mirror anchors](../../../backend/app/anchors.py). A portrait should be optional for basic cataloguing.

## First experiment

1. With consent, photograph ten known garments individually as ground truth. Reuse them across twelve outfit photos, including repeated garments, near-identical pieces, printed text, layering and crossed arms. Keep the individual photos out of the import inputs.
2. Label visible items and their identities by hand. Compare one-photo-per-item entry with outfit import on active time per accepted item, missed items, duplicates and incorrect merges. Count retakes and corrections.
3. For the same visible items, compare masked cutouts and generated images against the held-out photos. Record altered details, missing regions and how many of the six anchors need correction. Record generation time and cost separately. Use external processing only with explicit consent.
4. Decide separately whether batch entry saves time and whether generated assets preserve garment identity. If batch entry helps but reconstruction changes details, keep batch review and request a clearer source for the mirror.

This pilot can expose failure cases. A larger sample would be needed to estimate accuracy across users and clothing styles.
