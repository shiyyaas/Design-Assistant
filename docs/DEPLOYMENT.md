# Deployment

## What actually needs a server

One service, two clients, one release.

The **Android app** is the reference client; the **Windows companion** is built in the same release plan. Both talk to the same HTTP API over JSON and multipart uploads. The mirror runs on the device and needs no server at all; the wardrobe and the runway analyzer do, because they run models in Python and keep a SQLite database.

The Windows companion talks to the hosted service; it does not bundle Python or the model files. Bundling the Python service is a later option, not part of this plan. The Android app cannot carry a Python runtime, so it needs the service hosted somewhere reachable.

## Local

```bash
cd backend
pip install -r requirements-dev.txt
uvicorn app.main:app --reload --port 8000
```

There is no browser client any more, so nothing is served at `/` and that is
expected. Point a native client at `http://localhost:8000`, or exercise the API
directly with `scripts/verify_deploy.py`.

On a machine without the graphics libraries that MediaPipe loads at import time
even for CPU inference, point the loader at them:

```bash
export LD_LIBRARY_PATH=$HOME/.local/egl
```

## Containers

```bash
docker compose up --build
```

This starts the API on port 8000 with a volume for uploaded garments. The
models are baked into the image, so `/models` needs no volume.

TLS is terminated by whatever hosts it. Managed platforms do this for you; a
bare VM needs a proxy in front. The Android client should refuse plain HTTP.

## Models

Four models are baked into the container image at build time, so a cold start
needs no network and the first user request is not a two-minute wait:

| Model | Size | Used by |
| --- | --- | --- |
| `u2net` | 168 MB | flat-lay extraction |
| `u2net_cloth_seg` | 169 MB | worn-photo extraction |
| `mobilenetv2-7` | 14 MB | category suggestion |
| `pose_landmarker_lite` | 5.6 MB | runway analyzer |

They are fetched during `docker build` and land in `/models`. Without that step
every restart downloads 357 MB, which is slow on a free tier and fails outright
when a container starts without outbound network.

Running outside a container, the same files are fetched on first use instead, so
the first flat-lay, worn photograph and clip each pay a download. `U2NET_HOME`
and `WARDROBE_MODEL_CACHE` control where they land.

## Environment

| Variable | Default | Purpose |
| --- | --- | --- |
| `WARDROBE_DATA_DIR` | `backend/data` | database and uploaded files |
| `WARDROBE_MAX_UPLOAD_BYTES` | 20 MB | upload size ceiling |
| `WARDROBE_MAX_PIXELS` | 40,000,000 | decoded pixel ceiling |
| `WARDROBE_ALLOWED_ORIGINS` | `http://localhost:5173` | CORS origins |
| `FASHYY_API_TOKEN` | unset | when set, every route except `/healthz` and `/health` requires `Authorization: Bearer <token>` |
| `WARDROBE_MODEL_CACHE` | `~/.cache/wardrobe` | classifier and pose models |
| `WARDROBE_POSE_MODEL` | cache path | explicit pose model location |
| `WARDROBE_RUNWAY_MIN_VALID` | `0.60` | visibility needed before judging a clip |
| `WARDROBE_RUNWAY_MIN_FRAMES` | `30` | minimum clip length in frames |

## Auth

`FASHYY_API_TOKEN` is optional for local development. When it is set, the API
rejects every route except `/healthz` and `/health` unless the request carries
`Authorization: Bearer <token>`; failures return `401` with the usual error
envelope and a `WWW-Authenticate: Bearer` header. CORS preflight `OPTIONS`
requests are allowed through so a browser client can discover the policy.

```bash
export FASHYY_API_TOKEN=replace-me
curl -H "Authorization: Bearer $FASHYY_API_TOKEN" http://localhost:8000/garments
```

## Hosting

Oracle Cloud Always Free is sufficient: the workload is bursty, and the heaviest
operation is a four-second segmentation. A single small instance with 1 GB of
RAM runs it, though model loading will be slow on the first request of each
process.

A native client plus a small Python instance for the wardrobe and runway is the
cheapest arrangement that still demonstrates everything.

## Hugging Face Spaces

The Docker Space SDK builds this repository's Dockerfile directly, and the free
CPU tier provides 16 GB of RAM. That headroom matters here: the service loads a
segmentation model, a pose model and a classifier, which is uncomfortable in the
512 MB tiers that other free platforms offer.

Three things are specific to Spaces.

The container runs as an unprivileged user, so `/data` and `/models` are created
writable in the image rather than left to the startup code.

Spaces route to a fixed port declared in the Space's README metadata as
`app_port: 8000`. The image honours `$PORT` when a platform injects one and
falls back to 8000 otherwise, so the same image serves both.

Free Spaces have no persistent storage. Uploads, the database and the model
cache live inside the container, so a restart empties the wardrobe and
re-downloads roughly 350 MB of models. Persistent storage is a paid add-on. For
a demonstration that is acceptable; for anything longer, mount a volume.

## Verifying a deployment

`scripts/verify_deploy.py` exercises what a user touches and reports pass or
fail, using only the standard library so it runs from any machine:

```bash
python scripts/verify_deploy.py https://your-app.hf.space
python scripts/verify_deploy.py https://your-app.hf.space --video clip.mp4
```

It checks health, a garment upload through segmentation, the
texture the mirror reads, deletion, and optionally the analyzer. It exits
non-zero when something fails, so it can gate a release. Its output is also the
evidence that a deployment works, which is worth keeping for the report.

## Releases

The target is one `release.yml` that builds both clients and publishes one
release containing:

| Asset | Built from |
| --- | --- |
| `Fashyy-<version>.apk` | Production Android app in `apps/android/` |
| `Fashyy-Setup-x64.exe` | Windows per-user installer (recommended) |
| `Fashyy-Windows-x64.zip` | Portable Windows companion |
| `SHA256SUMS.txt` | All three downloadable binaries |

Build jobs upload workflow artifacts; one publish job creates the release after
both builds pass. A release with only one client is incomplete. This is
`.github/workflows/release.yml`; the old split release workflows are removed.

The Android job builds the production app with the tag version, requires a
signed APK, and fails if the APK is unsigned. Configure these repository
secrets before tagging:

- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

See [`SIGNING.md`](SIGNING.md) for generation and local verification. The
Windows job uses the project at
`apps/desktop/Fashyy.Desktop/Fashyy.Desktop.csproj`. `release.yml` publishes an
unpackaged, self-contained `win-x64` build, runs `Fashyy.Desktop.exe
--smoke-test`, and zips the publish folder as `Fashyy-Windows-x64.zip`. Inno Setup packages the same entire folder into `Fashyy-Setup-x64.exe` with per-user installation, Start Menu shortcut, optional desktop shortcut and uninstaller. CI checks installed payload hashes, installed app smoke test and uninstall before uploading. The installer is currently unsigned; Windows may show a trust warning. End-user install, upgrade and visual verification are separate. Windows
CI also runs the console smoke harness from
`apps/desktop/Fashyy.Desktop.SmokeTest/` so configuration and `/healthz` checks
work when the hosted runner cannot host the WinUI process.

An unpackaged WinUI 3 build must ship `resources.pri` beside
`Fashyy.Desktop.exe`; without it the app exits before showing a window. The
Windows job therefore fails if `resources.pri` is absent from the publish
folder, and it requires the `--smoke-test` run to print its configuration so a
silent early exit cannot pass. See
[`apps/desktop/README.md`](../apps/desktop/README.md#build-rule-resourcespri-is-mandatory).

A manual `workflow_dispatch` run without a tag builds a debug APK and the
Windows zip and installer as workflow artifacts only. A tag run publishes both clients and
`SHA256SUMS.txt` in one release. After downloading a release, use
[`RELEASE-CHECKLIST.md`](RELEASE-CHECKLIST.md) for the device and laptop checks.

The Android release version comes from the tag (`v1.2.3` becomes `1.2.3`);
`versionCode` comes from the GitHub run number.

## Known constraints

- SQLite with one process. Multiple workers would each hold their own file and
  contend on writes, so run a single uvicorn worker.
- A single bearer token protects the demo when `FASHYY_API_TOKEN` is set. There are no accounts, so the token is shared and rotated; that is acceptable for a demonstration and is not acceptable for a multi-user release. Health checks stay public so a platform can probe the service.
- Uploaded clips are retained for 7 days and then removed by the cleanup job; users can delete them sooner.
