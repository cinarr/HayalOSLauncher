# HayalOS Launcher

**Beyond the Screen** — Android TV / Android TV Box launcher, Android 8.0+ (API 26+).

## What is included

- Native Android HOME launcher entry and Android TV Leanback discovery.
- Adaptive dark premium interface, HayalOS H mark, hero area and floating dock.
- Installed-app discovery and launch, searchable application library.
- Quick control panel with safe links to Android Wi-Fi, Bluetooth, display and sound controls.
- Notification center backed by Android `NotificationListenerService` (user must grant access).
- Categorized, locally persisted preference controls in SharedPreferences.
- Live/video navigation areas that act as organized shortcuts; no TV channels or streaming service is bundled.
- GitHub Actions workflow that builds and uploads a debug APK artifact.

## Build APK on GitHub (phone-only workflow)

1. Create a GitHub repository and upload the **contents** of this folder (not the parent folder) to its root.
2. Open the repository's **Actions** tab. Allow workflows if GitHub asks.
3. Choose **HayalOS Android APK** and tap **Run workflow**, or push a commit to `main` / `master`.
4. Open the completed workflow run, scroll to **Artifacts**, and download `HayalOS-debug-APK`.
5. Extract the ZIP and install the APK on the Android TV / TV Box. Enable installation from the file manager/browser if Android asks.
6. Press Home and choose HayalOS as the home app when prompted. You can change the default Home app later in Android settings.

The artifact is a **debug APK** for testing/sideloading. A distributable release build should be signed with a private keystore stored in GitHub Actions Secrets; never commit the keystore or passwords.

## Build locally

Requires JDK 17 and Gradle 8.9:

```bash
gradle clean assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Permissions and Android limitations

- Notification access is optional and must be granted by the user in Android settings. Without it, the notification panel remains empty.
- Wi-Fi, Bluetooth, display and other protected system controls open the device's native settings where Android restricts direct control.
- Brightness, HDMI/CEC, USB status, media-session metadata and device-specific TV inputs differ across vendors; unsupported controls are not faked.
- The Dynamic Island concept is represented by the launcher's own in-app status/notification surfaces. It is not a privileged system overlay.
- Weather, live TV channels and video streams are not bundled. A provider app or a separately configured service is required.

## Compatibility

Minimum SDK 26 (Android 8.0). The project targets API 28 to preserve broad legacy TV-box compatibility while compiling against SDK 35. Test on the actual target device: TV vendors customize package visibility, HOME selection, notification access and remote-control behavior.

## Project structure

- `app/src/main/AndroidManifest.xml` — HOME / Leanback declarations and notification listener.
- `app/src/main/java/com/hayalos/launcher/MainActivity.kt` — launcher UI, navigation, app discovery, settings and panels.
- `app/src/main/java/com/hayalos/launcher/service/` — optional notification bridge.
- `.github/workflows/android.yml` — GitHub Actions APK pipeline.

## Roadmap

This is the first complete buildable foundation, not a claim that every advanced Android feature is already implemented. Next production milestones: reorderable dock persistence, real wallpaper picker, media-session integration, weather provider configuration, backup/restore export, profiles, and signed release automation.
