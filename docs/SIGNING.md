# Android release signing

`.github/workflows/release.yml` refuses to publish a `v*` tag unless all four
Android signing secrets exist. The Gradle config reads the keystore from a
temporary file and the other values from environment variables:

| Secret | Used as |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64 of the `.jks` file, decoded to `ANDROID_KEYSTORE_PATH` |
| `ANDROID_KEYSTORE_PASSWORD` | `storePassword` |
| `ANDROID_KEY_ALIAS` | `keyAlias` |
| `ANDROID_KEY_PASSWORD` | `keyPassword` |

Set them in **Settings → Secrets and variables → Actions → New repository
secret**. The workflow checks all four and fails fast with the missing names;
it never publishes an unsigned APK.

## Generate a keystore

Run this once and keep the `.jks` file and both passwords safe. Losing them
means future APKs cannot update an installed copy.

```bash
keytool -genkeypair \
  -keystore fashyy-release.jks \
  -storetype JKS \
  -alias fashyy \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass "$STORE_PASSWORD" \
  -keypass "$KEY_PASSWORD" \
  -dname "CN=Fashyy Release, O=Fashyy, C=IN"

base64 -w0 fashyy-release.jks > fashyy-release.jks.b64
```

Use `ANDROID_KEY_ALIAS=fashyy`, and set the two password secrets to the values
used above. Do not commit the `.jks`, the Base64 file, or the passwords.

## Local release build

```bash
export ANDROID_KEYSTORE_PATH=/absolute/path/to/fashyy-release.jks
export ANDROID_KEYSTORE_PASSWORD=...
export ANDROID_KEY_ALIAS=fashyy
export ANDROID_KEY_PASSWORD=...
cd apps/android
./gradlew :app:assembleRelease -PversionName=0.1.2 -PversionCode=2
apksigner verify --verbose app/build/outputs/apk/release/app-release.apk
```

## Current state

The four secrets are configured. Tag run `50228259850` built, signed, verified,
and published `v0.1.2` from one tag. The publish job reported
`apksigner verify` passing with one v2 signer.

The GitHub secret editor can retain a trailing newline. `release.yml` strips
whitespace from all four values before decoding and signing, so `v0.1.1` failed
with `Keystore was tampered with, or password was incorrect` even though the
keystore itself was correct. The fix is in the workflow; re-pasting is no
longer required.

The generated values remain in `.signing/secrets.env` (gitignored, mode 600).
Keep the keystore and both passwords: future APKs must use the same key to
update an installed copy. If the secrets are ever lost, re-set them with:

```bash
set -a
. .signing/secrets.env
set +a
gh secret set ANDROID_KEYSTORE_BASE64 --body "$ANDROID_KEYSTORE_BASE64"
gh secret set ANDROID_KEYSTORE_PASSWORD --body "$ANDROID_KEYSTORE_PASSWORD"
gh secret set ANDROID_KEY_ALIAS --body "$ANDROID_KEY_ALIAS"
gh secret set ANDROID_KEY_PASSWORD --body "$ANDROID_KEY_PASSWORD"
```

See the release checklist for the manual download test.
