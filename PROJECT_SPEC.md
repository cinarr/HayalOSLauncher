# HAYALOS — Product & Engineering Specification

## Product
A native Android HOME launcher for Android TV and TV Box devices, minimum API 26 / Android 8.0. Landscape-first composition adapts to available screen dimensions. Primary interaction is TV remote D-pad / OK / Back, with touch support where available.

## Brand and visual language
- Name: HAYALOS
- Slogan: BEYOND THE SCREEN
- Signature H mark, OLED night base, elevated navy surfaces, cyan/violet accent system.
- Animated boot identity and clear focus treatment for remote navigation.
- Seven selectable accent presets: Cinematic, Neon Universe, OLED Minimal, Premium Glass, Dashboard, Space Depth and Classic TV.

## Current screens and behavior
1. Home: hero panel, local date, app strip, smart cards and bottom dock.
2. App library: installed launcher activities, text search and launch.
3. Live: shortcut destination for installed TV/live provider apps; no channels are bundled.
4. Discover/video: shortcut destination for installed video/media apps.
5. Quick control panel: Android settings shortcuts for Wi-Fi, Bluetooth, display, volume and notification access.
6. Notifications: optional notification feed via `NotificationListenerService`, only after explicit user authorization.
7. Settings: appearance, home, dock, cards, Dynamic Island, notifications, animations, sound, apps, display, remote, accessibility, privacy, backup, system and advanced groups. The settings catalog is data-driven. Some toggles currently save a preference value only and do not yet alter a system or screen behavior; they are scaffolding for subsequent implementation. Android settings shortcuts open the corresponding system page.

## Current smart cards
- Local time
- Local date
- Number of installed launcher apps

## Current dock
Fixed bottom navigation for Home, Apps, Live, Video and Settings. Reordering, custom app pinning and per-profile docks are planned, not represented as completed functionality.

## Technical architecture
- Kotlin, Android Gradle Plugin, Jetpack Compose, Material 3.
- `PackageManager` query for launcher activities.
- `SharedPreferences` for first-release local preferences.
- `NotificationListenerService` for optional notification access.
- Android settings intents for restricted system controls.
- GitHub Actions with JDK 17 / Gradle 8.9 to build `assembleDebug` and upload the APK artifact.

## Privacy and permissions
No sign-in, analytics, ad SDK, remote backend, accessibility service, overlay permission, device-admin permission or all-files permission is required for the current base launcher. Notification access is optional and user-controlled.

## Planned next releases
- Drag-reorderable dock with persistent pins and folders.
- User-resizable/reorderable widgets and additional real data sources.
- MediaSession integration and richer playback controls.
- Weather provider configuration with clear network/permission behavior.
- Wallpaper picker, screensaver and deeper visual layout presets.
- Profiles, child/guest mode and PIN-protected settings.
- Backup/restore export and signed release workflow.
- Device matrix and remote-control regression tests.

## Acceptance checklist
- [ ] GitHub Actions build completes successfully.
- [ ] Installs on Android 8.0 / API 26 TV Box.
- [ ] Installs on a recent Android TV device.
- [ ] Appears in Android Home-app selection.
- [ ] D-pad can reach all primary actions and Back behaves predictably.
- [ ] Installed apps appear and launch.
- [ ] Preset selection persists after process restart.
- [ ] Settings persist after process restart.
- [ ] Notification list remains empty until access is granted and populates afterward.
- [ ] Unsupported system functions fail safely or open Android settings.
