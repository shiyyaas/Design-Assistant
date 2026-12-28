# Agent instructions

## Research policy (required)

Before starting any research task, inspect the current repository for existing work on the same topic. This means checking `docs/research/README.md`, `docs/research/EVIDENCE.md`, the relevant topic indexes and linked studies, plus other relevant documentation, implementation and Git history as needed. Search related terminology and read the actual material; do not assume a topic is unresearched just because a title differs.

- If existing research fully answers the request and is sufficiently current, stop. Report the relevant findings, link the existing files, and explain that no duplicate research was needed.
- If existing work is incomplete, outdated, or the user requests further investigation, identify the specific gap first. Research only what is missing, needs verification, or extends the existing work; build on the existing findings rather than repeating them.
- Update the appropriate existing study when practical. Create a new study only if justified by a distinct topic or scope; link it from the relevant research index and evidence index.
- Clearly distinguish existing findings, newly verified evidence, proposed approaches and actual measured results. Do not present prior research as new work or claim to have run experiments that were not run.
- If repository access is unavailable, report that limitation instead of assuming no prior research exists.

This applies to all research across Fashyy, including product comparisons, UI/UX, implementation alternatives, models, device compatibility and performance.

## Remote builds and releases (required)

All official Fashyy builds must run remotely through GitHub Actions, including Android APKs, Windows executables/installers, research build artifacts, automated build validation, and releases. Do not compile or package applications on the owner's local laptop.

- Use the local checkout and Codex CLI for source editing, Stitch MCP access, and Git operations. Commit and push changes to GitHub, then trigger or monitor the appropriate remote workflow.
- Configure or extend GitHub Actions when a new stack or artifact needs a build. Use a Windows runner for Windows-native compilation and packaging; retain existing Android and Windows workflows until an approved migration.
- Download remote build artifacts to the owner's devices for manual installation, UI, camera, GPU, performance, and compatibility testing. Distinguish remote CI success from physical-device validation.
- Check remote build results and logs before claiming a build passed. Fix failures in source or workflow, push, and rerun remotely. Do not publish a production release just to test a research or development build; use CI artifacts unless the owner requests a release.
- Apply this workflow to future implementation plans and Codex prompts.
