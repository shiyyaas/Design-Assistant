# Fashyy — Step Plan

**Status:** active
**Supersedes:** the earlier roadmap in `PRODUCT.md` §6.
**Companions:** [PROGRESS.md](PROGRESS.md) · [PRODUCT.md](PRODUCT.md) · [DESIGN.md](DESIGN.md) · [ARCHITECTURE.md](ARCHITECTURE.md) · [API contract](../API-CONTRACT.md)

This plan is ordered by dependency, not by calendar time. Progress is measured
by completed steps and the evidence each step leaves behind. There are no time
estimates, dates, or percentage-complete fields.

## 1. Outcome

The owner approved Tauri as the official Windows application. [Windows release and rollback instructions](../../apps/desktop-tauri/README.md) supersede the historical WinUI build steps. Keep the original implementation for rollback. All builds and validation run on GitHub Actions.

Fashyy ships two native clients offering Local and Hosted modes; see the [accepted operating-mode decision](OPERATING-MODES.md).

| Client | Scope | Release artifact |
| --- | --- | --- |
| **Android** | Wardrobe, Looks/Look Builder, 3D viewer, device-gated live mirror, runway review | Signed `Fashyy-<version>.apk` |
| **Windows** | Wardrobe, saved looks/repair, 3D viewer, device-gated webcam Mirror, runway review | `Fashyy-Setup-x64.exe` (recommended) and `Fashyy-Windows-x64.zip` (portable) |

Every new `v*` tag must produce one GitHub Release containing the Android APK, Windows installer and portable ZIP, and a
single `SHA256SUMS.txt`. A release with only one client is an incomplete
release.

Android remains the reference UI; Windows adapts it for mouse, keyboard and webcam. Both independently gate live Mirror on measured device capability. 3D garment inspection is a v1 target on both, with research and validation before integration.

## 2. Scope

### In scope

- Existing FastAPI service with a stable contract, bearer auth, retention and delete semantics for Hosted and Windows managed Local.
- Android native Local providers and Windows bundled managed Python/FFmpeg service, with mode chooser, model readiness, isolated datasets and explicit Hosted connection.
- A production Android app built with Kotlin and Jetpack Compose.
- A Windows desktop app built with Tauri 2, Rust, React, TypeScript, Vite, Tailwind CSS, Motion and Three.js.
- A single GitHub Actions release pipeline that builds both clients.
- Wardrobe, saved-look browsing/repair, 3D garment inspection and runway features on both clients; full Look Builder on Android only.
- Android and Windows Mirror only after their respective device measurement gates pass.
- Accessibility, empty/loading/error states, privacy checks, and release
  evidence.

### Out of scope

- Runway session comparison (earlier take or external reference).
- Play Store and Microsoft Store listings.
- MSIX packaging. An NSIS installer and portable ZIP are the Windows downloads; MSIX is later.
- Accounts, multi-user tenancy, and cross-device sync.
- Generative try-on, size/fit estimation, and three-dimensional measurement.
- Full rewrite of the existing Python backend in C#; embedding a Python/FastAPI server in Android. Local Mirror inference assets remain independently evaluated.
- Time estimates and calendar-based progress reporting.

## 3. Planning rules

1. **Outcome before tasks.** Each step names the state it produces, not the
   activity it performs.
2. **Vertical slices.** Prefer a thin end-to-end path over layer-by-layer work.
   The first release pipeline is a walking skeleton: a real APK and a real
   Windows executable, built and published together.
3. **Dependency order.** A step starts only when its prerequisites are merged and
   verified.
4. **Binary acceptance.** Every step has an observable check that can pass or
   fail. “Looks good” is not evidence.
5. **Evidence gate.** A step is done only when its output is merged, built,
   tested, documented, and attached as evidence.
6. **Blocked is not done.** A blocked step stays open. The plan never converts an
   unmeasured device result, a missing secret, or an absent Windows project into
   a pass.
7. **One release point.** Build jobs upload workflow artifacts. One publish job
   creates the GitHub Release. No build job writes directly to the release.
8. **Scope changes are explicit.** A new requirement updates this plan before it
   updates the code.

## 4. Decisions

| ID | Decision | Reason |
| --- | --- | --- |
| D1 | Android production app is Kotlin + Compose under `apps/android/`. The M0 spike stays as measurement evidence until the production app replaces it. | The spike is a measurement tool, not the v1 app. |
| D2 | Windows uses **Tauri 2, Rust and React** on x64. | WebView2 hosts the interface and camera preview. Rust owns HTTPS and credentials. |
| D3 | Windows Mirror is a v1 target; benchmark native capture/inference/rendering and alternatives in Steps 7W–8W. | The i5-4310U is a 2-core Haswell CPU; no FPS promise until measured. |
| D4 | One `release.yml` builds Android and Windows and publishes once. | Multiple jobs creating the same release can race. One publish point makes the asset set atomic. |
| D5 | Per-user NSIS installer and portable ZIP containing the same Tauri executable. | WebView2 is required. CI verifies packaging and startup. Physical checks remain separate. |
| D6 | Version comes from the `v*` tag; both clients use the same version string. | One release must not contain files with different versions. |
| D7 | Android release must be signed; missing signing secrets fail the release. | An unsigned APK is not a release artifact. |
| D8 | Android mirror policy is decided by measurement per device, not by an allowlist. | Test a growing device cohort; gate features by measured capability, not phone model. |
| D9 | [Local and Hosted](OPERATING-MODES.md) on both platforms: Android native Local, Windows managed bundled Python/FastAPI, same Hosted contract. | Reuse existing algorithms; standalone after setup, no mandatory account, no automatic upload/sync. |

## 5. Current baseline

| Area | State | Consequence for the plan |
| --- | --- | --- |
| Backend auth + CI | Bearer middleware, health endpoints, 32 tests, `backend-ci.yml` green. | Step 1 can start from a working backend baseline. |
| Android M0 spike | Builds; APK exists; not measured on either phone. | Step 3 can publish a real APK; Step 7 remains blocked until hardware is available. |
| Windows client | Official app in `apps/desktop-tauri/`. | WinUI remains in `apps/desktop/` for rollback. |
| Release workflows | One `release.yml` builds Android and Tauri and publishes once. | Manual dispatch on main produces artifacts only. |
| API contract | Known drift from the backend. | Step 4 hardens it before both clients depend on it. |

## 6. Step plan

Before UI implementation, export Stitch screens/assets, review the [51-frame inventory](UI-INVENTORY.md), lock visual tokens from the exports, map actions to navigation and the real API, and document any needed backend changes. The inventory is design scope, not implementation evidence.

### Step 1 — Baseline and contract freeze

**Depends on:** none.

**Work.**

- Record the current backend test result and the current Android spike build.
- Compare `docs/API-CONTRACT.md` with the running routes and note every drift.
- Confirm the scope, out-of-scope list, and decisions in this plan.
- Record available Android test devices across hardware/OS tiers and the Windows target machine; expand the Android cohort as access grows.
- Identify the signing secrets and the hosted API URL as external dependencies.

**Output.** [BASELINE.md](BASELINE.md) with the test result, route list, contract
gaps, named hardware, and external dependencies.

**Done when.** Backend tests pass; the contract gaps have named fixes; the
working tree is clean.

**Gate.** No client feature work starts until the baseline is recorded.

### Step 2 — Windows walking skeleton (historical WinUI baseline)

**Depends on:** Step 1.

**Work.**

- Create `apps/desktop/Fashyy.Desktop.sln` and
  `apps/desktop/Fashyy.Desktop/Fashyy.Desktop.csproj`.
- Use WinUI 3, C#/.NET 8, `Platforms=x64`,
  `RuntimeIdentifier=win-x64`, `WindowsPackageType=None`, and
  `WindowsAppSDKSelfContained=true`.
- Build a shell with API URL and bearer-token settings and a health check.
- Add a `--smoke-test` path that initializes the app, validates configuration,
  and exits with code 0 without requiring a user to click.
- Add `apps/desktop/README.md` with build, run, and packaging commands.
- Add a Windows CI job that publishes and runs the smoke test on
  `windows-latest`.

**Output.** `Fashyy.Desktop.exe`, its dependencies, and
`Fashyy-Windows-x64.zip` produced by CI.

**Done when.** `dotnet publish` succeeds; the smoke test exits 0; the zip
contains the executable and dependencies. If the hosted runner cannot host a UI
process, run a console smoke harness against the shared core library and still
verify that the executable and dependencies are present.

**Gate.** No Windows wardrobe or runway work until the skeleton builds in CI
and passes the smoke check.

### Step 3 — Dual-platform release walking skeleton

**Depends on:** Step 2; the Android M0 APK exists.

**Work.**

- Replace the transitional `android-release.yml` and `windows-release.yml`
  with one `.github/workflows/release.yml`.
- Build jobs:
  - `android`: JDK 17, Android SDK 34, signed `assembleRelease`, `apksigner`
    verification. Build `apps/android-m0-spike` at this step; switch the path
    to `apps/android/` in Step 5.
  - `windows`: Tauri 2, x64 NSIS installer, portable ZIP, startup and uninstall checks.
- Each build job uploads a workflow artifact only.
- `publish` job: needs both build jobs, downloads both artifacts, writes
  `SHA256SUMS.txt`, and creates one GitHub Release.
- Give only the publish job `contents: write`; build jobs stay read-only.
- Add `workflow_dispatch` with a `publish` boolean for artifact-only test runs.
- Validate the tag shape and use the tag version for both clients: Gradle
  `-PversionName` / `-PversionCode` and MSBuild `/p:Version`.
- Fail the release if either artifact is missing or the APK is unsigned.

**Output.** One release containing:

- `Fashyy-<version>.apk`
- `Fashyy-Windows-x64.zip`
- `SHA256SUMS.txt`

**Done when.** A manual run produces both workflow artifacts; a `v*` tag
produces one release with both assets; `sha256sum -c SHA256SUMS.txt` passes.

**Gate.** Both artifacts are mandatory. A missing Windows build blocks the
release rather than publishing an Android-only release.

### Step 4 — Backend contract hardening

**Depends on:** Step 1.

**Work.**

- Correct the API contract to match the code.
- Add garment pagination and stable list responses.
- Add runway status and delete endpoints.
- Fix delete atomicity with a tombstone and cleanup queue.
- Implement seven-day runway retention.
- Add `looks` and `look_items` schema and endpoints.
- Extend tests for errors, deletion, retention, and pagination.

**Output.** Updated `docs/API-CONTRACT.md`, schema changes, and green backend
tests.

**Done when.** Contract examples match the running service; delete and
retention checks pass; no known drift remains.

**Gate.** Both clients build against the frozen contract.

### Step 4A — Operating-mode contracts and onboarding

**Depends on:** Step 4.

**Work.** Define mode-aware domain providers, job ownership/cancel, asset resolution, separate local/Hosted stores and capability reporting. Preserve current Hosted path. Review additional Stitch mode chooser, model readiness, connection and Settings states; implement shared behavior without changing the existing navigation.

**Done when.** Contract tests pass; invalid connection, switch with active job and isolated data are handled; no hidden upload; approved UI handoff. Current UI work can proceed with fake providers.

### Step 5 — Android production shell and wardrobe

**Depends on:** Steps 3 and 4.

**Work.**

- Create `apps/android/` as the production Kotlin/Compose app.
- Reuse the M0 measurement code only in a debug benchmark path.
- Add the API client, HTTPS enforcement, and encrypted bearer-token storage.
- Implement wardrobe grid, add/review flow, category confirmation, six-anchor
  editor, search/filter, detail, and delete.
- Add loading, empty, error, and success states.
- Add tests and an Android CI build.

**Output.** A debug APK and a signed release APK built from the production app.

**Done when.** A garment can be added, corrected, searched, and deleted across the available Android test cohort; CI is green and coverage gaps are recorded.

**Gate.** No mirror integration until Step 7 passes.

### Step 6 — Windows wardrobe

**Depends on:** Steps 3 and 4. Runs in parallel with Step 5.

**Work.**

- Add `System.Net.Http.HttpClient`-based API access.
- Store the bearer token with Windows Credential Locker or DPAPI.
- Implement wardrobe grid, detail, add/upload, category confirmation, anchors,
  search, and delete.
- Add loading, empty, error, and success states.
- Keep Hosted HTTPS-only except for development loopback; Step 6A adds a verified managed loopback worker.
- Add screenshots and a manual verification note.

**Output.** A Windows build that performs wardrobe CRUD against the hosted API.

**Done when.** The Windows app can add, view, search, and delete garments; the
smoke test still passes. Bundling the local worker is tracked separately in Step 6A.

**Gate.** No Windows runway work until wardrobe CRUD is verified.

### Step 7 — Android mirror measurement gate

**Depends on:** Step 1; the M0 spike; physical devices.

**Work.**

- Run the M0 spike across available compatible Android devices; Vivo Y50/Y30 are optional examples, not mandatory or exclusive. Add other hardware tiers and runtime environments as available.
- Record median FPS, p95 overlay age, longest hold, collar drift, hand-over-logo
  result, thermal behavior, rotation, background, and camera-switch stability.
- Write a one-page report per phone and attach the trace CSV.
- Decide per device: full mirror, reduced ladder, device-gated, or deferred.

**Output.** Measurement report and trace files in `apps/android-m0-spike/` and
`docs/RESULTS.md`.

**Done when.** The available cohort is measured, support decisions are recorded per profile and untested device classes are explicitly listed; if no hardware is available the step is blocked.

**Gate.** A pass is measured evidence. Enable the full or reduced profile only for demonstrated runtime capability; unsupported devices retain other validated features. A failure on one device does not defer Mirror globally. See [cross-device protocol](../research/shared/ANDROID-LOCAL-CHALLENGES.md).

### Step 8 — Android mirror alpha

**Depends on:** Steps 5 and 7 passing for the target device.

**Work.**

- Integrate the measured pipeline into the production Android app.
- Add ghost outline, alignment pill, garment strip, switch, stop, and the
  degradation ladder.
- Cache textures and model metadata for offline use.
- Add a privacy trace proving no camera frames leave the device.
- Release the camera on exit and after tracking loss.

**Output.** A mirror build that preserves the Step 7 criteria.

**Done when.** The target device still meets the measured gate; unsupported
garments are blocked; no camera upload is observed.

**Gate.** The mirror ships only where the measurement supports it.

### Step 9 — Android runway

**Depends on:** Steps 4 and 5.

**Work.**

- Add upload, guidance, progress, result, timeline, event chips, **Unseen**, and
  notes.
- Review one clip using timestamped observations; defer earlier-take comparison.
- Add the seven-day retention banner and delete action.
- Add abstention for waist-up and feet-out clips.

**Output.** Runway review in the production Android app.

**Done when.** A full-body clip produces events that seek correctly; a waist-up
clip abstains; delete returns 404 on a second request; retention is visible.

**Gate.** Event timing and abstention are checked against the validation plan.

### Step 10 — Windows runway

**Depends on:** Steps 4 and 6. Runs in parallel with Step 9.

**Work.**

- Add upload, progress, result, timeline, event chips, **Unseen**, playback, and
  delete.
- Reuse the same contract and error envelope as Android.
- Add loading, empty, error, and abstention states.
- Add screenshots and a manual verification note.

**Output.** Runway review in the Windows app.

**Done when.** A full-body clip produces a result; a waist-up clip abstains;
delete works; the Windows build still passes its smoke test.

**Gate.** Contract parity is required; visual parity is not.

### Step 5A — Android native Local processing

**Depends on:** Step 4A; use Step 5/9 existing clients and contracts as baseline.

**Work.** Room/private assets, local catalogue/manual import, on-device model acquisition and validated ONNX/MediaPipe extraction/classification/anchors. Stream Runway frames via native decoder; compare golden results and quality. Retain source, enforce retention/deletion, model readiness, cancellation and safe recovery. Run cross-device C1–C8 tests; model-specific feature gates.

**Done when.** Validated Local features work offline without server/Python, core catalogue remains available if AI unsupported, no private media/landmarks leave device, memory/thermal/accuracy and cancellation tests recorded. No claim of universal support.

### Step 6A — Windows managed Local worker

**Depends on:** Step 4A and Android-first implementation order; Windows Step 6/10 foundations.

**Work.** Bundle existing Python/FastAPI, compatible dependencies, FFmpeg/ffprobe and model readiness. Automate secure loopback startup, owned process health/identity, port conflict, data isolation, job cancellation, crash recovery and shutdown. Use per-user SQLite/files; preserve external Hosted connection mode. Validate on clean Windows x64 without installed Python, Docker or terminal interaction.

**Done when.** Packaged app launches its verified worker, performs validated wardrobe/Runway operations offline after model setup, handles failures and shuts down safely; test rights, CPU compatibility, latency and storage. No accidental network exposure.

### Step 7W — Windows Mirror measurement gate

Depends on Windows skeleton and wardrobe (Steps 2, 6). Build an isolated webcam spike using candidate Windows capture (MediaCapture/MediaFrameReader), local pose/segmentation and rendering (native interop or evaluated WebView2 alternative). Measure target laptop FPS, p95 frame age, occlusion, low light, lost tracking, recovery, memory and camera release. Check permissions and that no frames leave the device. Target at least 15 fps at minimum quality, with no stale overlay; record actual results and any stricter budgets before enablement. No implementation or performance is assumed from Stitch.

### Step 8W — Windows Mirror integration

Depends on 7W passing. Integrate local pipeline, garment eligibility, webcam selection, permissions, calibration, live workspace and unsupported/reduced-quality states. Stop on exit/background; invalidate stale callbacks. If the gate fails, explain unavailability and keep other modules usable.

### Step 10A — 3D research and renderer gate

Depends on wardrobe on both clients. Follow [3D research plan](../research/wardrobe/GARMENT-3D-PLAN.md); compare original UV-authored shirt/trouser templates, validate GLB rendering and texture mapping, licensing, approximation disclosure, and per-device memory/frame timing. Cached first-view within 2 s and 30 fps median are research targets, not measured values. No GPU-heavy generator is assumed.

### Step 10B — 3D integration

Depends on 10A. Implement setup, generation/cancel/retry, original photo fallback, controls, and asset lifecycle. Persist/cache only needed asset metadata and files; invalidate on replacement and cascade cleanup on deletion. Add API changes only if necessary, test the actual contract before relying on them. Gate feature per device; no physical-fit claim.

### Step 11 — Saved Looks, polish, and accessibility

**Depends on:** Steps 4A, 5A, 6A, 5, 6, 8/8W where supported, 9, 10, and 10A/10B with documented device gates.

**Work.**

- Android Look Builder: name, garment IDs, pins, save, reopen, delete. Both clients: saved looks and missing-piece warning, replace/remove or resolve entire set. Windows repairs existing sets without adding a full Look Builder.
- Apply the [Stitch inventory](UI-INVENTORY.md), Android capsule navigation and Windows sidebar with Settings at bottom. Verify cancellation, settings/privacy, photo replacement, and 3D cleanup.
- Empty, loading, error, and success states across both clients.
- Accessibility at 200% text, focus order, labels, and contrast.
- Large-text and narrow-window checks on Windows.
- Usability pilot with the casting task.

**Output.** Release-candidate builds for both clients.

**Done when.** 8 of 10 participants complete the casting task; no P1 usability
defect remains; accessibility checks pass.

**Gate.** No release candidate until both clients pass their checks.

### Step 12 — Release-candidate validation

**Depends on:** Step 11.

**Work.**

- Tag a release candidate and run the release workflow.
- Download both assets and verify `SHA256SUMS.txt`.
- Install the APK across the recorded Android test cohort; include available older and newer supported devices and list coverage gaps.
- Launch the Windows executable on the Windows 10 target machine.
- Run the backend verification script against the hosted API.
- Validate Local and Hosted onboarding and switching on both clients; airplane mode/no-network after model readiness; clean Windows worker startup and shutdown; document per-feature support.
- Confirm no camera frames leave the device during mirror use.
- Write release notes with known limitations and evidence links.
- Record the rollback path: previous release tag and previous assets.

**Output.** A release-candidate evidence bundle.

**Done when.** Both clients install or launch; both artifacts are present;
checksums pass; known limitations are documented.

**Gate.** No final release until the candidate passes on the named hardware.

### Step 13 — Final release

**Depends on:** Step 12.

**Work.**

- Tag the final `v<version>`.
- Let `release.yml` build both clients and publish one release.
- Download the published assets from GitHub and verify them independently.
- Record the release URL and checksums in `docs/RESULTS.md`.

**Output.** A GitHub Release with both clients and checksums.

**Done when.** The release contains the APK, the Windows zip, and
`SHA256SUMS.txt`; independent verification passes.

**Gate.** The release is complete only when both clients are present.

## 7. Dependency graph

```text
Step 1  Baseline
  ├─► Step 2  Windows skeleton
  │     └─► Step 3  Release skeleton (Android + Windows)
  ├─► Step 4  Backend contract
  │     ├─► Step 5  Android wardrobe ──► Step 8  Android mirror
  │     └─► Step 6  Windows wardrobe
  ├─► Step 7  Android mirror measurement gate ──► Step 8
  ├─► Step 9  Android runway
  └─► Step 10 Windows runway
        │
        └─► Step 11 Looks and polish ──► Step 12 RC ──► Step 13 Release
```

Step 4A follows Step 4; 5A runs Android local implementation first using Step 5/9 foundations, then 6A uses Step 6/10 Windows foundations. All three mode steps are required before Step 11/12. Steps 5 and 6 existing hosted foundations can run in parallel after Step 4. Steps 9 and 10 can run in
parallel after their client’s wardrobe step. Step 8 is conditional on Step 7. Windows Steps 7W → 8W run after Step 6; Steps 10A → 10B run after Steps 5 and 6. Step 11 includes these gates and documented unsupported-device fallbacks.

## 8. Verification matrix

| Claim | Cheapest reliable evidence | Command or check |
| --- | --- | --- |
| Operating modes | Provider tests and physical offline/hosted smoke tests | C1–C8, clean Windows worker/package and mode isolation |
| Backend contract | Backend tests and contract examples | `pytest`; compare examples with responses |
| Android build | Release build plus signature check | `./gradlew :app:assembleRelease`; `apksigner verify` |
| Android wardrobe | Device tests across available hardware/OS cohorts | Add, search, correct, delete |
| Android mirror | M0 trace and report | CSV plus report per phone |
| Android runway | API and device test | Full clip, abstention, delete, retention |
| Windows build | Tauri installer and ZIP | Remote release workflow, executable hash, startup, installation and uninstall |
| Windows wardrobe | Manual CRUD and screenshot | Add, view, search, delete |
| Windows runway | Manual upload and result | Full clip, abstention, delete |
| Windows Mirror | Target-laptop traces and privacy check | Capture, alignment, lost tracking, device gate, camera release |
| 3D on each client | GLB fixture and real-device benchmarks | Orbit/reset, fidelity disclosure, cancellation, fallback and cleanup |
| Release completeness | Downloaded asset check | Both assets present; `sha256sum -c SHA256SUMS.txt` |
| Privacy | Network trace | No camera frames during mirror |
| Accessibility | Manual inspection | 200% text, focus order, labels |

## 9. Definition of Done

A step is done only when all of the following are true:

1. The change is merged.
2. The relevant build and tests pass in CI.
3. The step’s acceptance evidence exists and is linked.
4. The API contract and user-facing documentation are updated.
5. No secret, keystore, token, or model weight is committed.
6. The change does not regress an earlier step.
7. The release artifacts are reproducible from a clean checkout.
8. The step’s gate is explicitly marked passed, failed, or blocked.

## 10. Risks and mitigations

| Risk | Effect | Mitigation |
| --- | --- | --- |
| Windows project is missing | No Windows artifact | Step 2 creates the skeleton before release work. |
| Windows packaging breaks in CI | No executable | Verify the packaged Tauri executable and retain the previous WinUI distribution for rollback. |
| Android signing secrets are missing | Release fails | Fail fast with the missing secret names; never publish unsigned. |
| Device measurement is blocked | Mirror gate cannot pass | Keep the gate open; do not claim mirror support; continue wardrobe and runway. |
| Two jobs create the same release | Race or partial release | One publish job after both builds; build jobs only upload artifacts. |
| API drift breaks a client | Runtime failures | Step 4 freezes the contract before client feature work. |
| Windows hardware is slow | Poor mirror or 3D performance | Measure independently; degrade or disable unsupported feature, preserve wardrobe and runway. |
| Scope creep into planner or social features | Release scope grows | Keep the out-of-scope list; update the plan before adding work. |

## 11. Change control

A change to scope, platform, contract, or release assets requires:

1. An update to this plan.
2. A note in `PRODUCT.md` or `ARCHITECTURE.md` where the decision lives.
3. A check that the change does not remove the Android or Windows release
   artifact requirement.

## 12. Legacy milestone mapping

The rest of the documentation still refers to the old milestone labels. They map
as follows:

| Old label | Step plan |
| --- | --- |
| M0 | Step 7 — Android mirror measurement gate |
| M1 | Steps 4–5 — contract, backend, Android wardrobe |
| M2 | Step 8 — Android mirror alpha |
| M3 | Step 9 — Android runway |
| M4 | Step 11 — looks, polish, accessibility |
| M5 | Steps 2, 6, and 10 — Windows skeleton, wardrobe, runway |

## 13. Research basis

This plan follows these planning and platform constraints:

- Start with outcome, scope, and constraints; decompose into deliverables with
  clear finish lines; make dependencies and risks explicit.
  [Project implementation plan guide](https://mymanagementguide.com/project-implementation-schedule-the-key-components/)
- Prefer vertical slices and a walking skeleton; order work by dependency and
  risk; give every task binary acceptance criteria.
  [Planning before you build](https://softwarefabrik.io/en/academy/kapitel-05-planen.html)
- Define done once for the project, not differently for every task.
  [Definition of Done](https://techleadhandbook.org/ways-of-working/definition-of-done/)
- Use a single publish job for a multi-platform release so assets do not race.
  [Example release workflow](https://github.com/huhamhire/code-meeseeks/blob/master/.github/workflows/release.yml)
- Historical WinUI 3 packaging references for rollback are
  supported paths.
  [Microsoft: CI for WinUI](https://learn.microsoft.com/en-us/windows/apps/package-and-deploy/ci-for-winui3) ·
  [Microsoft: unpackaged WinUI 3](https://learn.microsoft.com/en-us/windows/apps/package-and-deploy/unpackage-winui-app) ·
  [Microsoft: self-contained deployment](https://learn.microsoft.com/en-us/windows/apps/package-and-deploy/self-contained-deploy/deploy-self-contained-apps)
- The original WinUI 3 baseline considered C++ performance and no-GC
  requirements apply.
  [Microsoft: Introduction to C++/WinRT](https://learn.microsoft.com/en-us/windows/apps/develop/cpp-winrt/intro-to-using-cpp-with-winrt)
