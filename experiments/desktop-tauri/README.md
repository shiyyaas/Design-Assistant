# Fashyy — isolated Tauri desktop research spike

Read the [migration research findings](../../docs/research/shared/TAURI-MIGRATION-FINDINGS.md) and [plan](../../docs/research/shared/TAURI-MIGRATION-PLAN.md) first.

This is NOT the production app or an installer. It has nine repository-owned Android debug garment photos (copied locally from the existing source by `npm prepare`), an original synthetic shirt GLB and generated test MP4, and sample-only wardrobe/detail/review/3D/camera/theme routes. No private data, backend, account or hosted credentials. No Stitch asset retrieval or original-screen fidelity claim. The browser build is tested; native Tauri is not. Tailwind is integrated; most current styling is original CSS, Motion provides transitions. Do not use the demo as proof of real AI.

## Reproduce the browser experiment

From this directory with Node 24 and Python 3:

```sh
npm ci
npm run build
npm test
npm run preview
```

In another terminal, install Python Playwright in an isolated environment and its Chromium browser (`python -m pip install playwright`, `python -m playwright install chromium`), then `python scripts/browser_probe.py`. Optional `CHROMIUM_PATH` selects a compatible browser. Synthetic camera and software GL flags are diagnostic only. Results and screenshots are written to ignored `test-output/`. Recorded results from Linux are in `browser-results.json`. `npm test` runs the included four synthetic legacy storage tests. Never run the legacy audit on real user data; it is read-only but not a production migrator.

## Windows local Codex checkpoint

Install the official [Tauri Windows prerequisites](https://v2.tauri.app/start/prerequisites/) (MSVC tools, WebView2, Rust), then `npm ci` and `npm run tauri -- dev`. Close preview first (port 1420). `npm run tauri -- build --no-bundle` is an exploratory executable compilation, not production distribution; bundling is disabled. Rust dependencies are unverified and Cargo.lock is not yet generated; commit a lockfile after first successful native build. Compare against actual Stitch references with the local Stitch MCP. Record OS/WebView2/GPU/driver, actual camera and media/GL support, full process memory, cold/warm launch, real screenshots, DPI and window controls, following T0–T8 gates. No sidecar or native file access implemented. Note that browser titlebar buttons are no-ops outside Tauri. Do not switch release workflow or change the production WinUI/Android app during this pilot.

The sample GLB is a simple computer-generated extruded shirt-shaped geometry, not reconstructed fabric; test MP4 is a six-second generated clip for seek checks. Both are included as standalone original fixtures. Existing Android sample photo provenance remains governed by the repository's original asset provenance. Do not treat these as real wardrobes or model-analysis evidence.
