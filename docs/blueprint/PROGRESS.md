# Fashyy — step progress

This is the step-only progress record for [PLAN.md](PLAN.md). It has no dates,
weeks, or percentages. A step is done only when its evidence is merged, built,
tested, and linked here.

| Step | State | Evidence |
| --- | --- | --- |
| 1. Baseline and contract freeze | Done | [BASELINE.md](BASELINE.md); backend `39 passed` |
| 2. Windows walking skeleton | Done | `apps/desktop/`; core tests `14 passed`; Windows CI run `50090736480` publishes, smoke-tests, and zips the WinUI app |
| 3. Dual-platform release walking skeleton | In verification | `.github/workflows/release.yml`; manual artifact-only run `50092521637` produced both artifacts from the production Android app and the Windows wardrobe; signed tag release still needs repository signing secrets |
| 4. Backend contract hardening | Done | `docs/API-CONTRACT.md`; backend `39 passed`; pagination, Looks, runway status/delete, tombstones, cleanup queue, and seven-day retention |
| 5. Android production shell and wardrobe | In verification | `apps/android/`; Android CI run `50091852248` builds and tests the debug APK; install on both phones is pending |
| 6. Windows wardrobe | In verification | `apps/desktop/`; Windows CI run `50090736480` builds the wardrobe; interactive checks on the target laptop are pending |
| 7. Android mirror measurement gate | Blocked | No measurement on Vivo Y50 or Vivo Y30 |
| 8. Android mirror alpha | Not started | Depends on Steps 5 and 7 |
| 9. Android runway | Not started | Depends on Steps 4 and 5 |
| 10. Windows runway | Not started | Depends on Steps 4 and 6 |
| 11. Android Looks, polish, and accessibility | Not started | Depends on Steps 5, 6, 8, 9, and 10 |
| 12. Release-candidate validation | Not started | Depends on Step 11 |
| 13. Final release | Not started | Depends on Step 12 |

## Step 2 evidence

- `apps/desktop/Fashyy.Desktop.sln` contains the WinUI app, shared core, core
  tests, and console smoke harness.
- `dotnet build Fashyy.Desktop.Core` succeeds.
- `dotnet test Fashyy.Desktop.Core.Tests` passes 14 tests.
- Windows CI run `50090736480` publishes the unpackaged, self-contained
  `win-x64` app, runs the app smoke test, and uploads the Windows zip.
- The console smoke harness exits 0 without a service and prints
  `Health: ok; database: ok` when `--check-api` points at the local backend.

## Step 3 evidence

- `.github/workflows/release.yml` builds `apps/android` and `apps/desktop`, uploads
  both workflow artifacts, and has one publish job that requires both.
- Manual artifact-only run `50092521637` succeeded with `fashyy-android` and
  `fashyy-windows` artifacts. The publish job is skipped because the run is not
  on a `v*` tag.
- A signed tag release cannot be exercised until the Android keystore secrets
  are available to the workflow.

## Step 5 evidence

- `apps/android/` is a Compose wardrobe client with search, category filters,
  texture thumbnails, upload, category confirmation, six-anchor editing,
  detail, and delete.
- Android CI run `50091852248` runs unit tests and builds a debug APK.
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
- Windows CI run `50090736480` builds and publishes the wardrobe. Manual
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
