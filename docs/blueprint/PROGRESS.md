# Fashyy — step progress

This is the step-only progress record for [PLAN.md](PLAN.md). It has no dates,
weeks, or percentages. A step is done only when its evidence is merged, built,
tested, and linked here.

| Step | State | Evidence |
| --- | --- | --- |
| 1. Baseline and contract freeze | Done | [BASELINE.md](BASELINE.md); backend `39 passed` |
| 2. Windows walking skeleton | Done | `apps/desktop/`; core tests `17 passed`; Windows CI run `50102328012` publishes, smoke-tests, and zips the WinUI app |
| 3. Dual-platform release walking skeleton | In verification | `.github/workflows/release.yml`; artifact-only run `50095475403` and the signed `v0.1.0` release both contain Android and Windows assets; the tag-triggered workflow still needs repository signing secrets |
| 4. Backend contract hardening | Done | `docs/API-CONTRACT.md`; backend `39 passed`; pagination, Looks, runway status/delete, tombstones, cleanup queue, and seven-day retention |
| 5. Android production shell and wardrobe | In verification | `apps/android/`; Android CI run `50102327963` builds and tests the debug APK; install on both phones is pending |
| 6. Windows wardrobe | In verification | `apps/desktop/`; Windows CI run `50102328012` builds the wardrobe; interactive checks on the target laptop are pending |
| 7. Android mirror measurement gate | Blocked | No measurement on Vivo Y50 or Vivo Y30 |
| 8. Android mirror alpha | Not started | Depends on Steps 5 and 7 |
| 9. Android runway | In verification | `apps/android/` runway upload/review, Media3 playback, timeline chips, and click-to-seek; Android CI run `50102327963`; device validation pending |
| 10. Windows runway | In verification | `apps/desktop/` runway upload/review, `MediaPlayerElement` playback, and click-to-seek; Windows CI run `50102328012`; manual validation pending |
| 11. Android Looks, polish, and accessibility | Not started | Depends on Steps 5, 6, 8, 9, and 10 |
| 12. Release-candidate validation | Not started | Depends on Step 11 |
| 13. Final release | Not started | Depends on Step 12 |

## Step 2 evidence

- `apps/desktop/Fashyy.Desktop.sln` contains the WinUI app, shared core, core
  tests, and console smoke harness.
- `dotnet build Fashyy.Desktop.Core` succeeds.
- `dotnet test Fashyy.Desktop.Core.Tests` passes 17 tests.
- Windows CI run `50102328012` publishes the unpackaged, self-contained
  `win-x64` app, runs the app smoke test, and uploads the Windows zip.
- The console smoke harness exits 0 without a service and prints
  `Health: ok; database: ok` when `--check-api` points at the local backend.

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
- `v0.1.0` was published with a signed Android APK, the Windows x64 zip, and
  `SHA256SUMS.txt`: <https://github.com/shiyyaas/Design-Assistant/releases/tag/v0.1.0>.
  The APK was built locally with the generated release keystore because the
  integration token cannot write repository secrets; the Windows zip came from
  Windows CI run `50102328012`.
- The tag-triggered run `50103396809` reached `version` and `windows`, then the
  Android job failed fast with `Missing repository secrets: ...` and `publish`
  was skipped. The tag-triggered publish path remains unverified until the four
  signing secrets are pasted into GitHub. It must produce the same three assets
  from one tag run.

## Step 5 evidence

- `apps/android/` is a Compose wardrobe client with search, category filters,
  texture thumbnails, upload, category confirmation, six-anchor editing,
  detail, and delete.
- Android CI run `50102327963` runs unit tests and builds a debug APK.
- The bearer token is stored with Keystore-backed `EncryptedSharedPreferences`;
  plain HTTP is limited to localhost and the emulator in debug builds.
- Installing and exercising the APK on the Vivo Y50 and Vivo Y30 is still
  pending, so Step 5 remains in verification.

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

The current integration token receives `HTTP 403` from the repository-secrets
API. The `v0.1.0` APK is signed and `apksigner verify` passes, but the secrets
still need to be pasted into **Settings → Secrets and variables → Actions** so
a future `v*` tag can sign its own APK in `release.yml`.

## Manual verification

After downloading `Fashyy-0.1.0.apk` and `Fashyy-Windows-x64.zip` from the
release, follow [`docs/RELEASE-CHECKLIST.md`](../RELEASE-CHECKLIST.md). The
short version:

- Android: install on both Vivo phones; add and delete a garment; upload a
  full-body clip; tap a timeline chip and confirm playback seeks; upload a
  waist-up clip and confirm abstention; delete the analysis.
- Windows: unzip and run the companion; connect to the service; exercise
  wardrobe edit/delete; upload a clip; click a timeline button and confirm
  `MediaPlayerElement` seeks; delete the analysis.
- Report the device or laptop, the clip used, whether the result was `ok` or
  `abstained`, and any error text.
