# Fashyy — Operating modes and local backend decision

**Status:** Accepted by product owner, 27 December 2026. Implementation and validation pending. This decision supersedes earlier hosted-only scope; it does not change the existing application code or claim offline support today.

Research: [Local/hosted feasibility](../research/shared/LOCAL-HOSTED-MODES.md), [Android challenges](../research/shared/ANDROID-LOCAL-CHALLENGES.md), [existing solutions](../research/shared/EXISTING-LOCAL-SOLUTIONS.md).

## Accepted architecture

| Platform | Local mode | Hosted mode |
|---|---|---|
| Android (Kotlin/Compose) | Native Kotlin repository and processing layer, Room/SQLite and private app files. ONNX Runtime Mobile, MediaPipe and native image/video processing, subject to model/runtime gates. No embedded Python/FastAPI server, no local HTTP requirement. | Existing FastAPI service via configured HTTPS endpoint and optional private-server bearer token. |
| Windows (Tauri 2, Rust and React) | Bundled, app-managed Python/FastAPI worker using the existing backend algorithms, SQLite and per-user files. Private loopback only. The app starts and manages it automatically. Native Mirror and 3D remain client-side. | Same existing FastAPI contract via configured HTTPS endpoint and optional private-server bearer token. |

Both modes expose the same domain/result contracts to the UI. Reuse working Python processing and hosted routes; no full C# rewrite in this scope. Native runtime/model selection and packaging details still require validation. Android is implemented first, then the Windows adaptation; both remain required release artifacts.

The Windows client currently uses IndexedDB for manual Local records and private clips, with separate collections for each Hosted URL. Rust handles HTTPS and scoped credentials. The future worker remains Python/FastAPI. Review and development builds have independent identities and an isolated Demo dataset. Production offers only Local and Hosted. See [Windows storage and rollback](../../apps/desktop-tauri/README.md).

## Onboarding and UX

1. First launch: select **Local** or **Connect to server (Hosted)**. No Fashyy account.
2. Local: establish storage and model readiness. Show required/optional packs, sizes, progress, retry, cancellation, and actual supported capabilities. Core catalogue/manual workflows do not require AI.
3. Hosted: enter compatible HTTPS base URL and optional token; test connectivity, authentication and compatibility before saving. A user-managed LAN/remote server belongs here, not phone-local mode.
4. Settings: show current mode, model readiness and server connection; allow explicit switching. Keep separate local and server datasets, ID namespaces and job ownership. Never silently migrate, merge or upload data. In-flight jobs must finish/cancel safely before switching; prevent late results crossing modes.
5. Users must not need installed Python, Docker, WSL or terminal commands for Windows Local. Bundled runtime/dependencies and FFmpeg must ship in the managed distribution or approved setup package. Internet may be needed to install model packs; once installed, validated local features must work offline.

Additional onboarding/setup/connection screens and states need Stitch design review. Existing 51 frames are not changed or claimed to include these screens.

## Windows managed local worker

- Launch bundled executable/runtime with explicit per-user data directory on loopback only; use a protected random credential and verified service identity, health and protocol version. Never trust an unrelated listener on a port.
- Avoid public bindings, firewall exposure and secrets in logs or arguments. Use a secure credential handoff; HTTPS remains required for external connections. Any loopback transport exception must be restricted to the verified managed worker.
- Manage startup, readiness timeout, port conflicts, crash/restart, cancellation and shutdown. Do not kill an unrelated service. Close or safely complete owned jobs before exit; preserve originals and clean staging artifacts.
- Bundle compatible Python dependencies and FFmpeg/ffprobe, model manifest, notices and validated model packs. Select packaging after a clean Windows x64 test; a one-folder ZIP is the baseline distribution candidate. Do not assume current ZIP includes the service.
- Avoid duplicate heavy jobs, validate native CPU compatibility and performance on the target PC and additional available machines. No paid API/GPU requirement.

## Data and capability policy

Local keeps personal photos, videos, landmarks and results on the same device; no automatic cloud fallback or account/sync. Explicit model acquisition is allowed with checksum/size/licence checks. In Hosted mode garment photos and runway clips are sent only to the chosen server as part of intentional import/analysis, with retention and deletion. Mirror camera frames never leave either device, in either mode. 3D viewing remains local, with approximate assets and original-photo fallback.

Feature availability depends on measured hardware/runtime/model capability, not brand/model names. The Vivo Y50/Y30 remain examples only. Preserve core functionality and explain unsupported features; never silently replace a valid result with a lower-quality one. Keep seven-day runway clip retention and explicit delete. Do not claim full feature parity, universal offline AI or performance until independently validated.

## Implementation gates

- **4A:** shared domain/provider contracts, isolated mode stores and job lifecycles, onboarding/settings handoff; retain hosted behavior.
- **5A:** Android native local storage, manual/import and model manager, then validated garment extraction/classification and streaming Runway with golden fixtures. Offline, cancellation, retention, process-death and privacy tests; per-feature capability gates.
- **6A:** Windows bundled FastAPI worker with secure loopback lifecycle; verify clean machine startup, offline CRUD/analysis after setup, port conflict, cancellation, restart, shutdown and packaged runtime/worker/model rights.
- Existing Mirror/3D gates remain independent. Release candidate validates modes and offline behavior on both clients. Use [PLAN](PLAN.md) and [PROGRESS](PROGRESS.md) as the step record.
