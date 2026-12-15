# Deployment

## What actually needs a server

The mirror does not. It is static HTML, JavaScript and two models fetched from a
CDN, so it can be hosted anywhere that serves files. Only the wardrobe and the
runway analyzer need Python, because they run models on the server and keep a
SQLite database.

That split is worth keeping in mind: the mirror can be demonstrated from a
static host even if the backend is down.

## Local

```bash
cd backend
pip install -r requirements-dev.txt
uvicorn app.main:app --reload --port 8000
```

Open `http://localhost:8000`. The wardrobe and the runway page are served from
the same origin, so no CORS configuration is needed in development.

On a machine without the graphics libraries that MediaPipe loads at import time
even for CPU inference, point the loader at them:

```bash
export LD_LIBRARY_PATH=$HOME/.local/egl
```

## Containers

```bash
docker compose up --build
```

This starts the application on port 8000 and a Caddy reverse proxy in front of
it. Set `DOMAIN` to your hostname and Caddy will obtain a certificate.

The proxy is not decoration. `getUserMedia` refuses to run on anything except
`localhost` or an HTTPS origin, so the mirror cannot open the camera on a phone
without a certificate.

## Models

Four models are downloaded on first use and then cached:

| Model | Size | Used by |
| --- | --- | --- |
| `u2net` | 168 MB | flat-lay extraction |
| `u2net_cloth_seg` | 169 MB | worn-photo extraction |
| `mobilenetv2-7` | 14 MB | category suggestion |
| `pose_landmarker_lite` | 5.6 MB | runway analyzer |

The first request for each pays that download. Warm them before a demonstration
by uploading one flat-lay, one worn photograph, and one short clip, or mount the
cache volumes so the images survive a restart.

`U2NET_HOME` and `WARDROBE_MODEL_CACHE` control where they land.

## Environment

| Variable | Default | Purpose |
| --- | --- | --- |
| `WARDROBE_DATA_DIR` | `backend/data` | database and uploaded files |
| `WARDROBE_MAX_UPLOAD_BYTES` | 20 MB | upload size ceiling |
| `WARDROBE_MAX_PIXELS` | 40,000,000 | decoded pixel ceiling |
| `WARDROBE_ALLOWED_ORIGINS` | `http://localhost:5173` | CORS origins |
| `WARDROBE_MODEL_CACHE` | `~/.cache/wardrobe` | classifier and pose models |
| `WARDROBE_POSE_MODEL` | cache path | explicit pose model location |
| `WARDROBE_RUNWAY_MIN_VALID` | `0.60` | visibility needed before judging a clip |
| `WARDROBE_RUNWAY_MIN_FRAMES` | `30` | minimum clip length in frames |

## Hosting

Oracle Cloud Always Free is sufficient: the workload is bursty, and the heaviest
operation is a four-second segmentation. A single small instance with 1 GB of
RAM runs it, though model loading will be slow on the first request of each
process.

Static hosting for the mirror plus a small Python instance for the rest is the
cheapest arrangement that still demonstrates everything.

## Known constraints

- SQLite with one process. Multiple workers would each hold their own file and
  contend on writes, so run a single uvicorn worker.
- No authentication. Anyone who reaches the service can read, add and delete
  garments. That is acceptable for a demonstration and is not acceptable for
  anything else.
- Uploaded clips are kept on disk under the data directory and are never
  cleaned up.
