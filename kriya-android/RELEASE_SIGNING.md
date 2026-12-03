# Kriya Breathing — release signing

One stable key for `com.kriyabreathing.app`, from the very first build, so
every future update installs over the previous one (the lesson BreathFlow
learned the hard way in v1.0–v1.2).

## The key

- Keystore: `kriya-breathing-release.keystore` in this folder
  (PKCS12, RSA 2048, alias `kriyabreathing`, validity 10,000 days,
  cert `CN=Kriya Breathing, O=Kriya Breathing, L=Bengaluru, ST=Karnataka, C=IN`).
- Password: `.keystore-password.txt` in this folder (store + key password
  are the same).
- **The keystore and password file live ONLY in this workspace folder —
  never in the Git repo, never in chat.** Manu: back both up somewhere safe
  (password manager + an offline copy). Losing them means the app can never
  be updated under the same signing key again.

## How a signed APK is produced (v0.1.0 route)

1. GitHub Actions builds the **unsigned** release APK
   (`.github/workflows/build-kriya-android.yml` in the subway-gymers repo)
   and attaches it to the `kriya-android-v0.1.0` GitHub release.
2. The unsigned APK is downloaded and signed locally with the Android
   build-tools that live in `~/workspace/android-toolchain/`:

   ```bash
   export JAVA_HOME=~/workspace/android-toolchain/jdk
   BT=~/workspace/android-toolchain/sdk/build-tools/35.0.0
   PW=$(cat .keystore-password.txt)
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
