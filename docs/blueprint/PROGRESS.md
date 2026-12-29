# Fashyy — step progress

This is the step-only progress record for [PLAN.md](PLAN.md). It has no dates,
weeks, or percentages. A step is done only when its evidence is merged, built,
tested, and linked here.

| Step | State | Evidence |
| --- | --- | --- |
| 1. Baseline and contract freeze | Done | [BASELINE.md](BASELINE.md); backend `39 passed` |
| 2. Windows walking skeleton | Done | `apps/desktop/`; core tests `17 passed`; Windows CI run `50102328012` publishes, smoke-tests, and zips the WinUI app |
| 3. Dual-platform release walking skeleton | Done | `.github/workflows/release.yml`; tag run `50228259850` published signed `v0.1.2` APK, Windows x64 zip, and checksums from one tag |
| 4. Backend contract hardening | Done | `docs/API-CONTRACT.md`; backend `39 passed`; pagination, Looks, runway status/delete, tombstones, cleanup queue, and seven-day retention |
| 4A. Operating-mode contracts and onboarding | In progress | [Decision accepted](OPERATING-MODES.md); Both clients include onboarding and mode settings |
| 5A. Android native Local | Not started | Native Room/ORT/MediaPipe port and validation pending |
| 6A. Windows managed Local | In verification | Bundled worker runtime and model install; `local` CI job and pack self test pass. Clean-machine validation pending |
| 5. Android production shell and wardrobe | In verification | `apps/android/`; Wardrobe and Looks implemented. Android CI run 52150447383 uploaded the debug APK. Physical validation pending |
| 6. Windows wardrobe | In verification | `apps/desktop-tauri/`; Legacy CI evidence; see official Windows application below |
| 7. Android mirror measurement gate | Blocked | No current measured Android gate; available Vivo Y50/Y30 examples are not mandatory; expand the cohort |
| 8. Android mirror alpha | Not started | Depends on Steps 5 and 7 |
| 9. Android runway | In verification | `apps/android/` runway upload/review, Media3 playback, timeline chips, and click-to-seek; Replay, Mark unseen and history implemented. Device validation pending |
| 10. Windows runway | In verification | `apps/desktop-tauri/` video playback, history, seek and replay. Manual validation pending |
| 7W. Windows Mirror measurement | Not started | New v1 target; no measured webcam results |
| 8W. Windows Mirror integration | Not started | Depends on 7W passing |
| 10A. 3D research and renderer gate | Not started | Research plan exists; benchmarks pending |
| 10B. 3D integration | Not started | Depends on 10A |
| 11. Saved Looks, polish, and accessibility | Not started | Depends on relevant client steps and capability gates |
| 12. Release-candidate validation | Not started | Depends on Step 11 |
| 13. Final release | Not started | Depends on Step 12 |

## Official Windows application

The owner approved [Tauri 2](../../apps/desktop-tauri/README.md) as the official Windows client on 29 December 2026. The release workflow now builds Tauri alongside the existing Android job. WinUI is retained for rollback. Production, development and review have separate application identities and storage. The migration leaves legacy data in place. The physical laptop, live Hosted and hardware gates remain open.

[Non-publishing release run 52470626698](https://github.com/shiyyaas/Design-Assistant/actions/runs/52470626698) passed for `ac5e3a7` with version `0.0.0-dev.16`. The Android job uploaded the debug APK. The Windows job passed type checking, one production browser test, nine review tests covering the 31 frames and one Rust test. The runner installed the NSIS package, opened both Windows builds, verified the Start Menu shortcut, matched the executable hashes and uninstalled with the legacy, preview and production marker files intact. The checksum job verified all three binaries. The publish job was skipped.

[Installer and portable ZIP](https://github.com/shiyyaas/Design-Assistant/actions/runs/52470626698/artifacts/18124310476) · [Checksums](https://github.com/shiyyaas/Design-Assistant/actions/runs/52470626698/artifacts/18124096204) · [Debug APK](https://github.com/shiyyaas/Design-Assistant/actions/runs/52470626698/artifacts/18123123402)

Demo Mode is enabled in the production client. Settings and the first-run screen open the same sample collection, 31 screens, state boards and inspector that review builds used; a Demo Mode label stays in the title bar, and Settings holds Reset Demo Data and Exit Demo Mode. Exiting restores the previous mode and server address. Demo records live in a separate IndexedDB database, so entering, resetting or leaving the demo cannot read or write Local and Hosted collections, and the demo never reaches the Hosted request path. The review label and preview identity still depend on `VITE_REVIEW`.

[Non-publishing release run 52484315766](https://github.com/shiyyaas/Design-Assistant/actions/runs/52484315766) passed for `a808baf` with version `0.0.0-dev.19`. The Windows job passed type checking, two production browser tests (demo entry from Settings across all 31 screens and state boards, reset, exit, mode restoration and zero external requests, plus Local data left intact), nine review tests and one Rust test. The runner installed the NSIS package, opened both Windows builds, matched the executable hashes and uninstalled with all three data markers intact. The checksum job verified all three binaries and the publish job was skipped. Physical installation and on-device verification remain pending.

[Windows installer and portable ZIP](https://github.com/shiyyaas/Design-Assistant/actions/runs/52484315766/artifacts/18129082985) · [Checksums](https://github.com/shiyyaas/Design-Assistant/actions/runs/52484315766/artifacts/18130240742) · [Debug APK](https://github.com/shiyyaas/Design-Assistant/actions/runs/52484315766/artifacts/18129191380)

Tag `v0.1.7` shipped Demo Mode on both clients. [Release run 52488526452](https://github.com/shiyyaas/Design-Assistant/actions/runs/52488526452) built the signed Android release APK, the Windows installer and portable ZIP, verified the checksums and published [Fashyy v0.1.7](https://github.com/shiyyaas/Design-Assistant/releases/tag/v0.1.7). Android unit tests cover the demo catalogue, the seeded preference keys, the sample analysis, storage separation and mode restore. Windows kept its two production demo tests, nine review tests and one Rust test. Physical installation on the phone and the laptop is still pending.

The run verifies packaging on a disposable runner. The signed Android tag path, physical Windows upgrade, real webcam, GPU, DPI and live Hosted checks remain separate.

## Historical preview evidence

[Preview CI run 52308864138](https://github.com/shiyyaas/Design-Assistant/actions/runs/52308864138) passed for `e6bcce3`. Nine browser tests covered all 31 frames and the state inspector. The Windows job passed one Rust test, built the x64 NSIS installer and kept the packaged executable running for eight seconds. [Installer and checksum](https://github.com/shiyyaas/Design-Assistant/actions/runs/52308864138/artifacts/18056880127) · [Browser screenshots and report](https://github.com/shiyyaas/Design-Assistant/actions/runs/52308864138/artifacts/18056970087). Physical installation, webcam, GPU, DPI and Hosted integration remain pending.

## Frontend CI evidence

Commit `5d6bc03` passed [Android CI](https://github.com/shiyyaas/Design-Assistant/actions/runs/52150447383), [Windows CI](https://github.com/shiyyaas/Design-Assistant/actions/runs/52150447324) and [backend CI](https://github.com/shiyyaas/Design-Assistant/actions/runs/52150447353). The debug APK and Windows ZIP are available as workflow artifacts. The Windows smoke test verifies configuration startup. The UI launch, interaction and visual checks remain pending.

## Android frontend checkpoint

The Android source includes **Wardrobe, Looks, Runway, Mirror and the interactive 3D demo**. The [UI inventory](UI-INVENTORY.md) tracks 30 Android and 31 Windows frames. Android includes onboarding, settings, manual Local storage, Hosted API access, six-point anchor editing, missing-piece repair, Media3 playback and timestamp controls. Mirror uses a fixed camera overlay. The 3D viewer draws original procedural geometry with three silhouettes, rotation, zoom, reset and photo fallback.

Demo Mode is available in production builds from Settings and the first screen. It seeds nine Stitch garments, four saved looks with one missing piece for repair, three runway sessions with sample movement notes, and the existing 3D and mirror previews. Demo preferences and files use their own keys, so demo, Local and Hosted data cannot read or write each other; leaving the demo restores the previous mode and Settings offers a reset. A Demo Mode strip marks the session on every screen except the live camera. Debug builds keep their simulated model setup. Automated Local processing, live tracking, reconstruction and the Windows worker remain separate integration gates. Hosted photo replacement and server-side cancellation require API support.

Structural checks covered XML, source references, fonts, photos and 3D routes. [Android CI run 52150447383](https://github.com/shiyyaas/Design-Assistant/actions/runs/52150447383) passed the Gradle build and unit tests and uploaded the debug APK for 5d6bc03. **Physical launch, gestures and visual comparisons on the Vivo Y30 are pending**. Earlier CI results below apply to the previous implementation.

## Historical WinUI frontend checkpoint

The WinUI shell includes a collapsible sidebar, mode selection and connection testing, manual Local storage, Hosted wardrobe and Runway, saved-look browsing and repair, webcam selection and a fixed overlay preview. The interactive 3D demonstration uses procedural geometry. [Windows CI run 52150447324](https://github.com/shiyyaas/Design-Assistant/actions/runs/52150447324) passed the core tests, publish and smoke checks for 5d6bc03. Interactive checks are pending. Full Look Builder remains Android-only.

## Step 2 evidence (legacy WinUI)

- `apps/desktop/Fashyy.Desktop.sln` contains the WinUI app, shared core, core
  tests, and console smoke harness.
- `dotnet build Fashyy.Desktop.Core` succeeds.
- `dotnet test Fashyy.Desktop.Core.Tests` passes 17 tests.
- Windows CI run `50102328012` publishes the unpackaged, self-contained
  `win-x64` app, runs the app smoke test, and uploads the Windows zip.
- The console smoke harness exits 0 without a service and prints
  `Health: ok; database: ok` when `--check-api` points at the local backend.
- Unpackaged WinUI 3 needs `resources.pri` beside `Fashyy.Desktop.exe` or it
  exits before showing a window. `Fashyy.Desktop.csproj` now keeps PRI
  generation enabled (`EnablePriGenTooling` / `EnableCoreMrtTooling` unset) with
  `EnableMsixTooling=true` and `ProjectPriFileName=resources.pri`, plus a
  fallback copy-to-publish target. `windows-ci.yml` and `release.yml` fail if
  `resources.pri` is missing or if `--smoke-test` prints nothing. Confirmed by
  release run `51803130468`: the Windows job passed `Verify executable and
  resources.pri` and `Run app smoke test`, and `v0.1.3` published both artifacts.

## Step 9 evidence

- Android streams a clip to `/runway/analyze`, supports an optional reference
  take, renders abstention reasons, summary metrics, flagged moments, the
  seven-day retention notice, and deletes a stored run.
- Android uses Media3 ExoPlayer with the bearer token on the video request. A
  timeline chip or a flagged moment seeks the player to that start time.
- Android CI run `50102327963` runs the runway parser tests, builds the debug
  APK, and passes after the playback change.
- Full-body, waist-up, and delete-then-404 checks still need the physical
  phones, so Step 9 remains in verification. Replay and **Mark unseen** are not
  built yet.

## Step 10 evidence

- Windows uploads a clip to `/runway/analyze`, renders abstention, summary,
  flagged moments, and **Unseen**, and deletes a stored run.
- The result downloads the authenticated clip to a temporary file, plays it in
  `MediaPlayerElement`, and seeks `PlaybackSession.Position` when a timeline
  button is clicked. The temporary file is removed when the dialog closes.
- Windows CI run `50102328012` passes 17 core tests, publishes the app, runs the
  smoke test, and uploads the zip.
- Manual clip validation on the target laptop is still pending, so Step 10
  remains in verification.

## Step 3 evidence

- `.github/workflows/release.yml` builds `apps/android` and `apps/desktop`, uploads
  both workflow artifacts, and has one publish job that requires both.
- Manual artifact-only run `50104037101` succeeded with `fashyy-android` and
  `fashyy-windows` artifacts after the playback change. The publish job is
  skipped because the run is not on a `v*` tag.
- The first downloadable test build, `v0.1.0`, was assembled from a locally
  signed APK and the Windows CI artifact because the integration token could not
  write repository secrets.
- The signing secrets are now configured. Tag run `50228259850` built both
  clients, verified the APK signature and both hashes, and published
  <https://github.com/shiyyaas/Design-Assistant/releases/tag/v0.1.2> from one tag.
- The earlier tag run `50103396809` failed on missing secrets, and `v0.1.1`
  failed because the secret UI retained a trailing newline. `release.yml` now
  strips whitespace from all four signing values before decoding and signing.

## Step 5 evidence

- `apps/android/` is a Compose wardrobe client with search, category filters,
  texture thumbnails, upload, category confirmation, six-anchor editing,
  detail, and delete.
- Android CI run `50102327963` runs unit tests and builds a debug APK.
- The bearer token is stored with Keystore-backed `EncryptedSharedPreferences`;
  plain HTTP is limited to localhost and the emulator in debug builds.
- Installing and exercising the APK across available Android devices, including Vivo examples if available, is still pending, so Step 5 remains in verification.

## Step 6 evidence

- The Windows wardrobe lists textures with bearer-authenticated requests,
  filters locally, uploads with `multipart/form-data`, confirms categories,
  edits six anchors, and deletes garments.
- The token is stored in the Windows Credential Locker. Plain HTTP is rejected
  outside loopback.
- Windows CI run `50102328012` builds and publishes the wardrobe. Manual
  interaction on the target laptop is still pending, so Step 6 remains in
  verification.

## Step 4 evidence

- `docs/API-CONTRACT.md` matches the running service: pagination, Looks,
  runway status/delete, target error statuses, and retention are documented.
- Backend tests pass: `39 passed`.
- Garment deletion tombstones the row and queues file cleanup in one
  transaction; a failed unlink leaves a retryable cleanup job.
- Looks and look items have schema, CRUD endpoints, duplicate protection, and
  preserve a deleted garment as a missing look piece.
- Runway analyses are stored, can be fetched by id, deleted, and expire after
  seven days; expired clips are queued for cleanup.

## Release signing

The four repository secrets are documented in
[`docs/SIGNING.md`](../SIGNING.md):

- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

They are configured. Tag run `50228259850` signed and published the `v0.1.2`
APK; `apksigner verify` passed in the publish job. The workflow strips
whitespace from the values, so a trailing newline from the GitHub secret editor
no longer breaks signing.

`v0.1.3` (commit `26c91e3`) is the Windows startup fix: the release run
`51803130468` built a signed `Fashyy-0.1.3.apk`, a `Fashyy-Windows-x64.zip`
whose Windows job passed the `resources.pri` and `--smoke-test` checks, and
`SHA256SUMS.txt`.

## Manual verification

After downloading `Fashyy-0.1.3.apk` and `Fashyy-Windows-x64.zip` from the
release, follow [`docs/RELEASE-CHECKLIST.md`](../RELEASE-CHECKLIST.md). The
short version:

- Android: install across available test cohorts; add and delete a garment; upload a
  full-body clip; tap a timeline chip and confirm playback seeks; upload a
  waist-up clip and confirm abstention; delete the analysis.
- Windows: unzip and run the companion; connect to the service; exercise
  wardrobe edit/delete; upload a clip; click a timeline button and confirm
  `MediaPlayerElement` seeks; delete the analysis.
- Report the device or laptop, the clip used, whether the result was `ok` or
  `abstained`, and any error text.

Local mode now runs its own worker. The Tauri shell starts a bundled runtime (`worker/python.exe -m app.worker`) once per launch with the parent process id, receives one handshake line with a loopback port and a per-launch token, and kills it on exit. The worker binds `127.0.0.1`, writes to `%LOCALAPPDATA%\Fashyy\worker`, and shares nothing with the app profile except the bytes it is given. `GET /models` reports readiness and `POST /models/install` downloads the five processing models once; Local setup and Settings show both. Imports, photo replacements and runway clips are processed by the worker, and the app keeps only the original photo, the cutout and the analysis.

[Non-publishing release run 52522530673](https://github.com/shiyyaas/Design-Assistant/actions/runs/52522530673) passed for `f22fbd4` with version `0.0.0-dev.25`. The Windows job built the 1,022 MB worker runtime, packaged NSIS with it as a bundle resource, opened both the installed and the portable application, matched their hashes and uninstalled with all three data markers intact. The installer and portable archive now carry the runtime, so the Windows artifact is 624 MB; the five models are still downloaded after installation.

Evidence for `0f6e92a`: the `local` job installed the models, started the worker and passed three browser tests against it (cutout with a transparent corner and an opaque centre, the original photo still opaque, runway analysis instead of playback-only). The `pack` job built the Windows runtime (1,075 MB uncompressed) and its self test produced a 393×521 cutout, six anchors and a clip analysis. The preview installer job and the nine review tests still pass without the worker, which is the manual fallback. Nothing here is validated on the owner's laptop yet.
