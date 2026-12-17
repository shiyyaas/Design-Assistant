# Fashyy — step progress

This is the step-only progress record for [PLAN.md](PLAN.md). It has no dates,
weeks, or percentages. A step is done only when its evidence is merged, built,
tested, and linked here.

| Step | State | Evidence |
| --- | --- | --- |
| 1. Baseline and contract freeze | Done | [BASELINE.md](BASELINE.md); backend `32 passed` |
| 2. Windows walking skeleton | In verification | `apps/desktop/`; core tests `8 passed`; smoke check passes against `/healthz`; Windows CI is running against the .NET 8 and PRI-tooling fixes |
| 3. Dual-platform release walking skeleton | In verification | `.github/workflows/release.yml`; manual artifact-only run is being retried after SDK and PRI fixes |
| 4. Backend contract hardening | Done | `docs/API-CONTRACT.md`; backend `39 passed`; pagination, Looks, runway status/delete, tombstones, cleanup queue, and seven-day retention |
| 5. Android production shell and wardrobe | Not started | Depends on Steps 3 and 4 |
| 6. Windows wardrobe | Not started | Depends on Steps 3 and 4 |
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
- `dotnet test Fashyy.Desktop.Core.Tests` passes 8 tests.
- The console smoke harness exits 0 without a service and prints
  `Health: ok; database: ok` when `--check-api` points at the local backend.
- The WinUI build and zip are waiting for `windows-latest`; the XAML compiler
  cannot run on Linux. The first CI run exposed two environment issues, now
  fixed: a repository `global.json` pins the .NET 8 SDK, and the unpackaged
  project disables Visual Studio AppxPackage PRI tooling that the runner does
  not install.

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
