# Secrets & GitHub Setup for Mobile Terminal CI

This document lists every secret you must configure in **Settings → Secrets
and variables → Actions** for the `ios.yml` and `android.yml` workflows to
build signed artifacts. All commands assume a macOS/Linux shell; Windows
users can run them inside WSL or Git Bash.

Base64 encoding note: on macOS use `base64 -i <file> -o <out.b64>`; on
Linux use `base64 -w 0 <file> > <out.b64>`. When pasting into GitHub, paste
the content of the `.b64` file directly (no `-----BEGIN-----` markers, no
trailing newline if you can help it).

---

## iOS secrets (required)

| Name                              | Description                                                                 |
|-----------------------------------|-----------------------------------------------------------------------------|
| `IOS_CERTIFICATE_P12_BASE64`      | Base64 of your signing certificate exported as `.p12` from **Keychain Access**. |
| `IOS_CERTIFICATE_PASSWORD`        | The password you set when exporting the `.p12`.                             |
| `IOS_PROVISIONING_PROFILE_BASE64` | Base64 of the `.mobileprovision` file downloaded from developer.apple.com. |
| `KEYCHAIN_PASSWORD`               | Any string. The workflow uses it to protect the temporary runner keychain. |

### How to generate the iOS secrets

1. **On any Mac** (yours, a friend's, a rented Mac in a shop, or a Mac
   Mini in iCloud) open **Xcode → Settings → Accounts**, add your Apple ID
   (free or paid), hit **Manage Certificates**, then **+ → Apple
   Development**. You now have a development certificate tied to your
   Apple ID.

2. **Export the certificate** from Keychain Access:
   - Login keychain → **My Certificates**
   - Right-click "Apple Development: Your Name (TEAMID)" → **Export…**
   - Format: **Personal Information Exchange (.p12)**
   - Set a password — this becomes `IOS_CERTIFICATE_PASSWORD`.

3. **Encode it**:
   ```bash
   base64 -i MobileTerminal-dev.p12 -o cert.b64
   pbcopy < cert.b64        # paste into IOS_CERTIFICATE_P12_BASE64
   ```

4. **Create a Provisioning Profile** at
   [developer.apple.com/account/resources/profiles](https://developer.apple.com/account/resources/profiles):
   - Type: **iOS App Development**
   - App ID: `com.schenkei.mobileterminal`
   - Select the certificate from step 1
   - Select the devices you want to install on (add their UDIDs first at
     **Devices** — for a free Apple ID this flow still works, but the
     profile is only valid 7 days).
   - Download the `.mobileprovision` file.

5. **Encode it**:
   ```bash
   base64 -i MobileTerminal_Development.mobileprovision -o profile.b64
   pbcopy < profile.b64     # paste into IOS_PROVISIONING_PROFILE_BASE64
   ```

6. **`KEYCHAIN_PASSWORD`** — make up any string, e.g. `openssl rand -hex 16`.

> **Free Apple ID path.** A free Apple ID can sign `method=development`
> builds that run on up to 3 personal devices. The provisioning profile
> and installed app expire after **7 days** — rerun the workflow and
> reinstall to refresh. No TestFlight, no App Store. Good enough for
> Dominik's personal daily-driver install.
>
> **Paid Apple Developer Program** ($99/year). Same flow; profiles live
> 1 year; TestFlight + App Store open up.

---

## iOS secrets (optional — TestFlight upload)

Only set these if you have a **paid** Apple Developer account and want the
CI to upload every tagged release to TestFlight.

| Name                              | Description                                                                  |
|-----------------------------------|------------------------------------------------------------------------------|
| `APP_STORE_CONNECT_API_KEY`       | Base64 of the `.p8` key downloaded from App Store Connect (Users & Access → Integrations → Keys). |
| `APP_STORE_CONNECT_API_KEY_ID`    | Key ID string (10 chars, uppercase) shown next to the key.                   |
| `APP_STORE_CONNECT_API_ISSUER`    | Issuer UUID shown at the top of the Keys page.                               |

```bash
base64 -i AuthKey_ABCDEF1234.p8 -o asc_key.b64
```

When all three are set, the iOS workflow uploads on:
- pushes of tags matching `v*.*.*`
- manual runs via **Run workflow** with `upload_testflight=true`.

Also switch `apps/ios/ExportOptions.plist` → `<string>app-store</string>`
for TestFlight; `development` stays for sideload.

---

## Android secrets (required)

| Name                       | Description                                               |
|----------------------------|-----------------------------------------------------------|
| `ANDROID_KEYSTORE_BASE64`  | Base64 of your release keystore (`.jks` or `.keystore`).  |
| `ANDROID_KEYSTORE_PASSWORD`| Password for the keystore.                                |
| `ANDROID_KEY_ALIAS`        | Alias of the release signing key inside the keystore.     |
| `ANDROID_KEY_PASSWORD`     | Password for the key alias (often same as store password).|

### How to generate an Android release keystore

```bash
keytool -genkeypair -v \
  -keystore release.keystore \
  -alias mobileterminal \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -storepass 'your-store-password' \
  -keypass  'your-key-password' \
  -dname "CN=Dominik Schenkel, O=Schenkei, C=DE"

base64 -w 0 release.keystore > keystore.b64    # Linux
# macOS:  base64 -i release.keystore -o keystore.b64
```

Paste the contents of `keystore.b64` into `ANDROID_KEYSTORE_BASE64`. Paste
the passwords / alias into their matching secrets.

> **Store the original `release.keystore` somewhere safe** (password
> manager, encrypted volume, a thumbdrive in a drawer). Losing it means
> you can never publish another update to the Play Store under the same
> package name.

The Gradle build (see `apps/android/app/build.gradle.kts`) picks up
`apps/android/keystore.properties` at build time. CI generates that file
from the secrets and deletes it at the end of the job. Locally, create
`apps/android/keystore.properties` yourself (it's gitignored) if you
want signed builds on your machine.

---

## GitHub repo settings to tweak

1. **Settings → Actions → General**
   - **Workflow permissions** → *Read and write permissions* (so the
     workflows can upload artifacts and, later, push release notes).
   - **Allow GitHub Actions to create and approve pull requests** → off
     unless you actually need it.

2. **Settings → Secrets and variables → Actions → New repository secret**
   - Add every secret from the tables above.

3. **(Optional) Settings → Environments**
   - Create an `testflight` environment and move the App Store Connect
     secrets into it with *Required reviewers = yourself*. Then add
     `environment: testflight` to the TestFlight step so a human has to
     click **Approve** before an IPA ships to Apple.

4. **Tags for releases**
   - Push a tag like `v0.1.0` to trigger a release build:
     ```bash
     git tag v0.1.0
     git push origin v0.1.0
     ```

---

## What the workflows produce

- **iOS (`ios.yml`)**
  - `MobileTerminal-ipa`    signed IPA, 30-day retention
  - `MobileTerminal-xcarchive`   symbols & debug info, 7-day retention

- **Android (`android.yml`)**
  - `MobileTerminal-aab`        signed AAB for Play Store, 30 days
  - `MobileTerminal-apk`        signed APK for sideload, 30 days
  - `MobileTerminal-mapping`    R8/ProGuard mapping, 90 days (for stack-trace symbolication)

Download any of them from the GitHub Actions run page.
