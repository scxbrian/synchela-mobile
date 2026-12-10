# Releasing a test APK on GitHub

`.github/workflows/android-apk.yml` builds a signed APK and attaches it to a GitHub Release.
Testers open the release page on their phone, download the APK and install it.

## One-time setup

### 1. Make the release key (once, ever)

    keytool -genkeypair -keystore synchela-release.jks -alias synchela -keyalg RSA -keysize 4096 -validity 10000

It asks for a password and a name. **Back the file and password up somewhere safe (a password
manager).** Every future APK must be signed with this same key, or Android refuses to install it
over the old one and testers would have to uninstall (losing nothing on the server, but the app
PIN and offline cache on the phone).

Never commit it: `*.jks` is in `.gitignore`.

### 2. Add the repository secrets

GitHub → the repo → Settings → Secrets and variables → Actions → New repository secret:

| Secret | Value |
| --- | --- |
| `SYNCHELA_KEYSTORE_BASE64` | the key file as base64, see below |
| `SYNCHELA_KEYSTORE_PASSWORD` | the password you chose |
| `SYNCHELA_KEY_ALIAS` | `synchela` |
| `SYNCHELA_API_BASE` | the live API address, the same one `synchela.apiBase` holds in local.properties |
| `SYNCHELA_GOOGLE_WEB_CLIENT_ID` | optional: the Google web client id (hides the Google button when empty) |

Base64 of the key, copied straight to the clipboard:

    PowerShell:  [Convert]::ToBase64String([IO.File]::ReadAllBytes("synchela-release.jks")) | Set-Clipboard
    Git Bash:    base64 -w0 synchela-release.jks | clip

### 3. Google sign-in for the APK

Google checks which key signed the app. Print the release key's SHA-1:

    keytool -list -v -keystore synchela-release.jks -alias synchela

and add it to the **Android** OAuth client in Google Cloud (alongside the debug SHA-1).

## Each release

    git tag v0.2.0
    git push origin v0.2.0

About ten minutes later the release "SyncHela 0.2.0" has `SyncHela-0.2.0.apk` attached.
To try a build without tagging: Actions → Android APK → Run workflow; it publishes a
pre-release named "test-N".

The version number comes from the tag; the build number (which must keep growing for an
update to install) comes from the workflow run number.

## Building the same APK on this computer

Add to `local.properties`:

    synchela.keystore=C:/path/to/synchela-release.jks
    synchela.keystorePassword=...
    synchela.keyAlias=synchela
    synchela.releaseApiBase=https://...

then `./gradlew :composeApp:assembleRelease`. The APK lands in
`composeApp/build/outputs/apk/release/composeApp-release.apk`.

## For testers

1. Open the release link on the phone and tap the `.apk` file.
2. Android asks to allow installs from the browser: allow it once.
3. "Play Protect" may warn because the app isn't from the Play Store: choose "Install anyway".
4. New versions install over the old one; nothing is lost.
5. SMS capture (Settings → SMS capture): if Android blocks the SMS permission as a
   "Restricted setting", open Settings → Apps → SyncHela, tap ⋮ → "Allow restricted settings",
   then turn it on again.

If the repository is private, testers need to be added as collaborators to see releases. For
outside testers, keep the code private and publish releases from a separate public repo, or use
Firebase App Distribution.
