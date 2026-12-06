# AI-Powered Fashion and Modeling Assistant

A BCA final-year project proposal for fashion models. It combines a digital wardrobe, a live garment preview, and video-based runway practice feedback. This repository currently contains the research and design documentation.

## Objectives

- Make personal garments easier to photograph, catalogue, and retrieve.
- Let models preview the appearance of selected wardrobe items over a live camera image.
- Help models review specific moments in a recorded runway walk by comparing visible movement with a permitted professional reference recorded under comparable conditions.

## Core features

| Feature | Proposed experience | Prototype scope |
| --- | --- | --- |
| Smart Digital Wardrobe | Photograph or upload a garment, remove its background automatically, suggest a category, and save it to a searchable wardrobe. | One garment per image, a small set of categories, and user corrections before saving. |
| Real-Time Virtual Try-On | Select a saved garment and see a 2D overlay anchored to live body landmarks. | Front-facing upper-body garments. The preview shows approximate placement and appearance. It cannot predict size, physical fit, or drape. |
| AI Runway Walk Analyzer | Upload a runway video, select a professional reference, and review timestamped feedback on posture, stride, balance, arm movement, and turns. | Single-person, fixed-camera clips. Feedback uses observable movement proxies and reports low-confidence sections as unassessable. |

The proposed stack uses React, Tailwind CSS and HTML Canvas in the browser, with Python, FastAPI and MongoDB on the backend. MediaPipe supplies pose landmarks, Rembg removes garment backgrounds, and OpenCV and NumPy support recorded-video analysis. Dynamic time warping aligns comparable movement sequences.

## Documentation

- [Academic abstract](docs/ABSTRACT.md)
- [Research and gap analysis](docs/RESEARCH.md)
- [Technical feasibility and evaluation plan](docs/TECHNICAL_FEASIBILITY.md)
- [References and verification notes](docs/REFERENCES.md)
