# HAYALOS — Beyond the Screen

Native Android HOME launcher project for Android TV and Android TV Box. Minimum Android version: 8.0 (API 26). The source is Kotlin + Jetpack Compose.

## Included in this repository

- Android HOME intent filter and Android TV Leanback discovery.
- Animated HayalOS opening screen and custom vector H launcher icon.
- Seven selectable visual presets: Sinematik, Neon Evren, OLED Minimal, Premium Cam, Dashboard, Uzay Derinliği and Klasik TV. Presets change the accent palette and persist locally.
- Home screen with hero area, installed-app strip, smart information cards and floating dock.
- Installed launcher-app discovery, app search and app launching.
- Live/video areas that organize shortcuts to apps installed by the device owner. No channels or paid streams are bundled.
- Quick settings shortcuts for Android Wi-Fi, Bluetooth, display, sound and notification-access settings.
- Optional notification listener bridge. The user must explicitly grant notification access.
- Categorized settings catalog with locally persisted toggles and safe Android settings shortcuts.
- GitHub Actions workflow for a debug APK artifact.

## Build the APK using only a phone

1. Create a new repository on GitHub.
2. Upload the **contents** of this folder to the repository root. The `.github/workflows/android.yml` file must remain inside `.github/workflows/`.
3. Open the repository's **Actions** tab and enable workflows if GitHub asks.
4. Select **HayalOS Android APK** and tap **Run workflow**. A push to `main` or `master` also starts a build.
5. When the run completes successfully, open it and download **HayalOS-debug-APK** under Artifacts.
6. Extract the artifact ZIP and install the APK on the TV / TV Box. Android may require enabling installation from the app used to download or open the APK.
7. Press the Home button and select HayalOS as the Home app. The exact chooser/settings path differs by device manufacturer.

## Local build

Requires JDK 17, Android SDK platform 35 and Gradle 8.9:

```bash
gradle --no-daemon clean assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`.

## Important Android limitations

- This is a native launcher foundation, not a replacement Android operating system or firmware.
- Notification access is optional and must be granted manually in Android settings.
- Wi-Fi, Bluetooth, display and other protected controls open Android's own settings screens when direct control is restricted.
- The smart cards currently show local time, date and installed-app count. Weather, calendar account sync, media-session cards, USB state and provider-specific live content are not implemented in this first build.
- The dock is a working fixed navigation dock in this build; user drag-reordering and per-item pin management remain future work.
- The Dynamic Island concept is an in-launcher UI surface, not a privileged overlay above other apps.
- Hardware, remote-control focus behavior, Home-app selection and vendor package visibility must be tested on the actual TV / TV Box model.
- The workflow produces a debug APK for testing. A public release needs a private signing keystore stored in GitHub Secrets. Never commit keystores or passwords.

## Project structure

- `app/src/main/AndroidManifest.xml` — HOME / DEFAULT / LEANBACK filters and optional notification service.
- `app/src/main/java/com/hayalos/launcher/MainActivity.kt` — launcher screens, presets, app library, dock, cards, settings and system shortcuts.
- `app/src/main/java/com/hayalos/launcher/service/HayalNotificationListener.kt` — optional notification bridge.
- `app/src/main/res/` — launcher vector icon and theme resources.
- `.github/workflows/android.yml` — GitHub Actions build and APK artifact upload.

## Before calling it production-ready

Run the GitHub Actions build, install on at least one Android 8 TV Box and one newer Android TV device, and test every screen with the actual remote. The repository is not claiming a successful build until GitHub Actions reports success.
