# Fashyy — engineering blueprint

**Status:** v1 scope updated 27 December 2026; implementation/evidence tracked separately.

This folder is the single source of truth for what Fashyy v1 is, how it looks, and how it is built. It supersedes the proposal language in `docs/design.md` where the two disagree. The research library remains the evidence base.

| Document | Covers | Read it for |
|---|---|---|
| [PRODUCT.md](PRODUCT.md) | 1 Product Vision · 2 Feature Specification · 3 User Journeys · 6 Development Plan · 7 Validation | What we are building, for whom, and how we will know it works |
| [PLAN.md](PLAN.md) | Step plan, dependencies, gates, verification, risks | The order of work and the evidence required for each step |
| [PROGRESS.md](PROGRESS.md) | Step state and evidence | Which steps are done, in verification, or blocked |
| [BASELINE.md](BASELINE.md) | Step 1 baseline, route list, contract gaps | The state the plan started from |
| [UI-INVENTORY.md](UI-INVENTORY.md) | 25 Android + 26 Windows Stitch frames | Design handoff, decisions, screenshot paths and QA |
| [DESIGN.md](DESIGN.md) | 4 UI/UX Planning | Screens, states, navigation, interaction rules, accessibility |
| [ARCHITECTURE.md](ARCHITECTURE.md) | 5 Technical Architecture | Platforms, models, mirror and runway pipelines, data, API, performance, privacy, CI/CD |

## Reading order

1. **PRODUCT.md §1** for the scope and non-goals.
2. **PLAN.md** for the step order and release gates.
3. **DESIGN.md §4.3–4.5** for the screens.
4. **ARCHITECTURE.md §5.0** for the technical decisions, then §5.4–5.8 for the pipelines and contract.

## How to change a decision

- Product, UX, or scope: update `PRODUCT.md` Appendix A and the relevant feature section.
- Engineering: add an ADR in `ARCHITECTURE.md` §5.15 and update the affected contract.
- Evidence: link the measurement in `docs/RESULTS.md`; label it Measured, Simulated, Arithmetic, or Source review.

## Related

- [Research library](../research/README.md)
- [Evidence index](../research/EVIDENCE.md)
- [Current API contract](../API-CONTRACT.md)
- [Existing design system](../../Design.md)
- [Deployment](../DEPLOYMENT.md)
- [Release signing](../SIGNING.md)
- [Release checklist](../RELEASE-CHECKLIST.md)
