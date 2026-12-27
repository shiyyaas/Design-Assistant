# Fashyy Android

The production Android client for Wardrobe. It uses the shared FastAPI contract
and keeps camera frames on the device. Runway review is implemented; device validation is pending.

## Status

- Wardrobe list, texture thumbnails, search, category filter, upload, category
  confirmation, six-anchor editing, detail, and delete are implemented.
- Runway upload, optional reference take, abstention, summary, flagged moments,
  retention banner, and delete are implemented.
- Media3 ExoPlayer plays the stored clip with the bearer token. Timeline chips
  and flagged moments seek to the event start. Replay and **Mark unseen** are
  not implemented yet.
- Unit tests cover garment, anchor, and runway JSON, including `video_url`.
- Android CI builds and tests a debug APK.
- Physical installation and gesture checks across an expanding compatible Android
  device cohort are still pending Step 5 verification. Vivo Y50 and Y30 are example test devices, not required or exclusive targets.
- Standalone native Local is an accepted architecture, not implemented; see the [operating modes decision](../../docs/blueprint/OPERATING-MODES.md). See the
  [Android challenge protocol](../../docs/research/shared/ANDROID-LOCAL-CHALLENGES.md).

## Build

```sh
cd apps/android
./gradlew :app:assembleDebug
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

## Configure

Open **Service** in the app and enter:

- an HTTPS API base URL (plain HTTP is accepted only for localhost and the
  Android emulator in debug builds);
- the optional bearer token.

The token is encrypted with Android Keystore-backed `EncryptedSharedPreferences`.
The URL is stored in ordinary preferences. The app never writes the token to a
plain-text file.

## Release

The release workflow builds `apps/android` with the same signing secrets as the
Windows zip. A `v*` tag is not a release unless both the signed APK and the
Windows x64 zip are attached. See [DEPLOYMENT.md](../../docs/DEPLOYMENT.md#releases).
