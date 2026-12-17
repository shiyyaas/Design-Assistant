# Fashyy — Step 1 baseline

**Status:** recorded
**Plan:** [PLAN.md](PLAN.md) Step 1
**Code baseline:** `2454e89`

This note records the state the plan starts from. It is evidence, not a
progress estimate.

## Build and test baseline

| Check | Result |
| --- | --- |
| Backend test suite | `32 passed` in `backend/.venv` with Python 3.13.15 |
| Backend CI | `.github/workflows/backend-ci.yml` exists and runs pytest on Ubuntu |
| Android spike | Gradle project exists at `apps/android-m0-spike/`; APK build not run in this environment |
| Windows client | No project under `apps/desktop/` |
| Release workflows | `android-release.yml` and `windows-release.yml` upload separately |

The backend tests were run with:

```sh
cd backend
.venv/bin/python -m pytest -q
```

## Running API surface

The OpenAPI document exposes:

```text
GET    /fixture
GET    /garments
POST   /garments
GET    /garments/{garment_id}
PATCH  /garments/{garment_id}
DELETE /garments/{garment_id}
POST   /garments/{garment_id}/erase
GET    /garments/{garment_id}/original
GET    /garments/{garment_id}/texture
GET    /healthz
POST   /runway/analyze
GET    /runway/{run_id}/video
```

`GET /health` is an alias for `/healthz` and is hidden from OpenAPI.
`GET /fixtures/garment.png` is served by the static fixture mount.

## Contract gaps

These are the known differences between `docs/API-CONTRACT.md` and the running
service. Step 4 closes them before client feature work depends on them.

| Gap | Running behaviour | Contract | Fix |
| --- | --- | --- | --- |
| Missing texture status | `410` for `texture_missing` | `404` | Change the contract to `410`, or change the code to `404`; pick one before clients ship |
| Missing original status | `410` for `original_missing` | `404` | Same decision as the texture status |
| Unreadable image status | `415` for `unreadable_image` | `422` | Align the contract and client error handling |
| Unsupported format | `415` for `unsupported_format` | Not listed | Document the code and status |
| Oversized image | `413` for `image_too_large` | Not listed | Document the code, status, and 40 MP limit |
| Upload size wording | 20 MB for garments; 200 MB for runway | One 20 MB row | Split the limit by endpoint |
| Unknown route | `http_error` envelope | Not listed | Document the generic error code |
| Garment list | Returns every match; no pagination | No pagination | Add pagination in Step 4 |
| Runway lifecycle | Analyze and video only | No status or delete | Add status and delete in Step 4 |
| Looks | No endpoints or tables | Target contract includes Looks | Add schema and endpoints in Step 4 |
| Delete atomicity | DB row deleted before files are unlinked | Contract does not say | Add tombstone plus cleanup queue in Step 4 |
| Runway retention | No retention policy in the route | Target contract says seven days | Add retention in Step 4 |
| Runway response type | Untyped dictionary with `id` and `video_url` | Target contract defines fields | Type the response in Step 4 |

The following are intentional and are not gaps:

- `Garment` has no `original_path`; the original is fetched from
  `/garments/{id}/original`.
- `GET /health` is hidden from OpenAPI.
- `POST /garments` defaults `mode` to `flat`.
- Native desktop requests do not need CORS; only browser origins do.

## Named hardware

| Role | Device | State |
| --- | --- | --- |
| Primary Android | Vivo Y50 | Not connected in this environment |
| Floor Android | Vivo Y30 | Not connected in this environment |
| Windows companion | i5-4310U, 12 GB, Windows 10 | Not available in this environment |

## External dependencies

- `FASHYY_API_TOKEN` or the hosted service's bearer token.
- `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`,
  `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` for signed Android releases.
- A hosted API URL reachable from both clients.
- A Windows machine or `windows-latest` runner for the WinUI build.

## Step 1 exit

- Backend baseline recorded.
- Contract gaps named with fixes.
- No client feature work starts until Step 2 creates the Windows skeleton.
