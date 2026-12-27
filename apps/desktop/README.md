# Fashyy Desktop

The current WinUI 3 app has wardrobe and runway foundations and talks to the hosted FastAPI service. Windows webcam Mirror and 3D garment viewing are now v1 design targets, not implemented features. See [UI inventory](../../docs/blueprint/UI-INVENTORY.md) and [plan](../../docs/blueprint/PLAN.md) for independent hardware gates.

## Planned Local mode

The accepted [operating-mode decision](../../docs/blueprint/OPERATING-MODES.md) adds a bundled app-managed Python/FastAPI worker, secure loopback, per-user SQLite/files and model readiness. Local mode will not require installed Python, Docker, or manually starting a server. Current builds require an externally running/configured API; the bundled worker is not implemented. Hosted mode remains available.

## Projects

| Project | Purpose |
| --- | --- |
| `Fashyy.Desktop` | WinUI 3 shell and windows |
| `Fashyy.Desktop.Core` | Settings, API client, and smoke-test logic |
| `Fashyy.Desktop.Core.Tests` | Unit tests for settings and API client |
| `Fashyy.Desktop.SmokeTest` | Console smoke check used by CI and local verification |

The solution is `Fashyy.Desktop.sln`. Build and publish on Windows with the
.NET 8 SDK. The WinUI project targets `net8.0-windows10.0.19041.0` and is
unpackaged and self-contained for `win-x64`.

## Configuration

| Variable | Meaning |
| --- | --- |
| `FASHYY_API_BASE_URL` | Absolute HTTP or HTTPS base URL; defaults to `http://127.0.0.1:8000` |
| `FASHYY_API_TOKEN` | Optional bearer token sent as `Authorization: Bearer <token>` |

The shell prefills these values from the environment. The token is stored in
the Windows Credential Locker when you connect, so it survives a restart
without being written to a plain-text file. `FASHYY_API_BASE_URL` must use
HTTPS unless it points at this machine.

## Wardrobe

The wardrobe lists garment textures, filters by category or id, and lets you:

- add a garment from a photo and see the suggested category;
- confirm the category;
- edit and verify the six normalised anchors;
- delete a garment.

## Runway

The **Runway** button uploads a walking clip to `/runway/analyze` and shows the
result, abstention reason, summary, flagged moments, and delete action. The
result downloads the authenticated clip, plays it in `MediaPlayerElement`, and
seeks when a timeline button is clicked. Replay and **Mark unseen** are not
implemented yet. The current client has no live camera pipeline. Runway clips
expire after seven days.

## Build

```powershell
dotnet build apps/desktop/Fashyy.Desktop.sln -c Release
```

## Run

```powershell
dotnet run --project apps/desktop/Fashyy.Desktop/Fashyy.Desktop.csproj -c Release
```

## Smoke test

The console harness validates configuration without a UI:

```powershell
dotnet run --project apps/desktop/Fashyy.Desktop.SmokeTest/Fashyy.Desktop.SmokeTest.csproj -c Release -- --smoke-test
```

Add `--check-api` to call `/healthz`:

```powershell
$env:FASHYY_API_BASE_URL = "http://127.0.0.1:8000"
dotnet run --project apps/desktop/Fashyy.Desktop.SmokeTest/Fashyy.Desktop.SmokeTest.csproj -c Release -- --smoke-test --check-api
```

The app also accepts `--smoke-test`:

```powershell
dotnet run --project apps/desktop/Fashyy.Desktop/Fashyy.Desktop.csproj -c Release -- --smoke-test
```

## Publish

```powershell
dotnet publish apps/desktop/Fashyy.Desktop/Fashyy.Desktop.csproj `
  -c Release `
  -r win-x64 `
  --self-contained true `
  -p:Platform=x64 `
  -p:WindowsPackageType=None `
  -p:WindowsAppSDKSelfContained=true `
  -o publish
```

`publish/Fashyy.Desktop.exe` and its dependencies are the release payload. The
release workflow packages them as `Fashyy-Windows-x64.zip`.

### Build rule: `resources.pri` is mandatory

An **unpackaged** WinUI 3 app resolves its XAML and resources through the app
PRI index, `resources.pri`, next to the executable. If it is missing, the app
starts and exits before `OnLaunched` without showing a window and without an
error message. This is not a packaging-only concern; it applies to
`WindowsPackageType=None`.

Therefore in `Fashyy.Desktop.csproj`:

- **Never** set `EnablePriGenTooling` or `EnableCoreMrtTooling` to `false`. Their
  defaults (`true`) are what generate the PRI.
- Keep `EnableMsixTooling` set to `true` and pin `ProjectPriFileName` to
  `resources.pri`, so `dotnet publish` names and copies the file. Without this,
  `dotnet publish` can produce the PRI in `bin` yet drop it from the publish
  folder ([WindowsAppSDK#6720](https://github.com/microsoft/WindowsAppSDK/issues/6720)),
  and the runtime will not find a file named after the assembly
  ([#3718](https://github.com/microsoft/WindowsAppSDK/issues/3718)).

`windows-ci.yml` and `release.yml` both fail the build if `resources.pri` is
missing from the publish folder, and both require `--smoke-test` to print its
configuration so a silent pre-`OnLaunched` exit turns the build red.

## Scope

Wardrobe and runway upload/review are implemented, including playback and
timeline seeking. See
[PLAN.md](../../docs/blueprint/PLAN.md).
