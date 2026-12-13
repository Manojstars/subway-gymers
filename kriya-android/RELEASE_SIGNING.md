# Kriya Breathing — release signing

One stable key for `com.kriyabreathing.app`, from the very first build, so
every future update installs over the previous one (the lesson BreathFlow
learned the hard way in v1.0–v1.2).

## The key

- Keystore: `kriya-breathing-release.keystore` in this folder
  (PKCS12, RSA 2048, alias `kriyabreathing`, validity 10,000 days,
  cert `CN=Kriya Breathing, O=Kriya Breathing, L=Bengaluru, ST=Karnataka, C=IN`).
- Password: stored OUTSIDE this folder at
  `~/.local/share/kriya-breathing/keystore-password.txt` (mode 600;
  store + key password are the same). It was moved out of the project
  folder on 2026-12-13 so keystore and password are never co-located
  (store-readiness audit B4). `tools/sign-apk.sh` reads it from there
  (override: `KRIYA_KEYSTORE_PASSWORD_FILE`).
- **The keystore lives only in this workspace folder; the password
  lives only in the path above — neither is ever in the Git repo
  (`.gitignore` covers both) or in chat.**

## Play App Signing + 3-2-1 backup (Manu, at first upload)

1. **Enrol in Play App Signing** when uploading the first AAB (the
   default for new apps): Google holds the app signing key and this
   keystore becomes the *upload key* only. A lost upload key is
   recoverable through Play support; a lost unenrolled signing key
   is fatal. Enrolment is the fix for the keystore
   single-point-of-failure finding.
2. **3-2-1 backup of the upload keystore + password:**
   - Copy 1: CI secrets (GitHub Actions `KEYSTORE_FILE` base64,
     `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) — the build's
     env contract already supports signed CI builds from secrets.
   - Copy 2: Manu's offline copy (encrypted drive or USB, stored
     away from the computer).
   - Copy 3: one more offline copy in a different physical location.
   Passwords go in Manu's password manager as a separate entry from
   the keystore file — never in the same folder, never in chat.
3. Record the key alias (`kriyabreathing`) and certificate details
   here (never the password): PKCS12, RSA 2048, created 2026-12-03,
   validity 10,000 days.
4. Verify a signed AAB can be produced from CI secrets alone (clean
   runner, no workspace keystore) before the first production upload.

## How a signed APK is produced (v0.1.0 route)

1. GitHub Actions builds the **unsigned** release APK
   (`.github/workflows/build-kriya-android.yml` in the subway-gymers repo)
   and attaches it to the `kriya-android-v0.1.0` GitHub release.
2. The unsigned APK is downloaded and signed locally with the Android
   build-tools that live in `~/workspace/android-toolchain/`:

   ```bash
   export JAVA_HOME=~/workspace/android-toolchain/jdk
   BT=~/workspace/android-toolchain/sdk/build-tools/36.0.0
   PW=$(cat ~/.local/share/kriya-breathing/keystore-password.txt)
   $BT/zipalign -f -p 4 KriyaBreathing-v0.1.0-unsigned.apk KriyaBreathing-v0.1.0-aligned.apk
   $BT/apksigner sign --ks kriya-breathing-release.keystore --ks-pass "pass:$PW" \
     --key-pass "pass:$PW" --out KriyaBreathing-v0.1.0.apk KriyaBreathing-v0.1.0-aligned.apk
   $BT/apksigner verify --print-certs KriyaBreathing-v0.1.0.apk
   ```

3. `tools/sign-apk.sh` wraps exactly these steps.

## Later

When the app gets its own repo, move the keystore into GitHub Actions
secrets (`RELEASE_KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`,
`KEY_PASSWORD`) and let `app/build.gradle.kts` sign in CI — the env-var
signing config is already in place.
