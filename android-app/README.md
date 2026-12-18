# ARTEX Field for Android

ARTEX Field is a native Android companion for checking ARTEX assessment status
and recent findings. It uses the ARTEX server's existing login, task-list, and
findings APIs. The UI takes visual cues from Kali Linux but is not affiliated
with or endorsed by Kali Linux.

## What it can do

- Sign in to an existing ARTEX server.
- View assessment status and severity summaries.
- Browse the latest 50 findings.
- Refresh the read-only views or sign out.

The app does not have a terminal, execute Kali tools, create or control
assessments, or perform scans. Those operations remain in the ARTEX web
console and its existing authorization and scope controls.

## Security behavior

- HTTPS is required; cleartext traffic is disabled.
- API requests do not follow redirects, so an authorization header is not
  forwarded to another host.
- Passwords are used only for the login request and are not saved.
- The session token is held in memory only and is discarded when the app exits
  or the user signs out.
- The server URL is the only saved setting.

## Build

Open `android-app/` in Android Studio with Android SDK 35 installed and build
the `app` debug variant. The project uses Java and Android platform APIs only;
the Android Gradle plugin is the sole build plugin.

You can also open [`build-apk.html`](build-apk.html) in a browser to dispatch the
repository's GitHub Actions build and download its debug APK artifact. It
requires a fine-grained token limited to this repository with Actions read/write
access. The HTML keeps the token in memory and sends it only to GitHub's API.
The source is built by GitHub Actions; because this repository is public, the
build run and debug APK artifact may be visible to anyone. The artifact is
retained for seven days.

The current debug APK is also available as
[`ARTEX-Field-v1.0.0-debug.apk`](downloads/ARTEX-Field-v1.0.0-debug.apk) in the
public repository for direct download.

Enter the HTTPS origin of an ARTEX server at sign-in, for example
`https://artex.example.com`. Local HTTP endpoints are intentionally rejected.
