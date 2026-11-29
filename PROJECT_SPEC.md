# HayalOS — Product & Engineering Specification

## Product direction
A premium, landscape-first Android HOME launcher for Android TV and TV Box devices, minimum Android 8.0 (API 26). The experience is remote-first, D-pad navigable, high-contrast at TV viewing distance and adaptable to touch devices where supported.

## Visual system
- Base: OLED night `#080D18`; elevated panels `#111D30` and `#192A42`.
- Accent: electric cyan `#39DDF2`; holographic violet `#8C78FF`.
- Typography: bold geometric-feeling system sans; large titles, short labels, clear hierarchy.
- Surfaces: restrained translucent panels, 1dp borders, 16–28dp corner radii, radial ambient glows.
- Focus: visible cyan outline / surface lift; no focus state depends on color alone.
- Motion: short ease-out transitions; reduce-motion preference is part of the settings schema.

## Information architecture
1. Home — time/date, hero feature, app row, dock.
2. Apps — installed app index, search, launch.
3. Live — shortcut collection for user-installed live/TV providers.
4. Discover — shortcut collection for video/media apps.
5. Control center — Wi-Fi, Bluetooth, volume, display and notification-access shortcuts.
6. Notifications — optional notification listener feed.
7. Settings — 16 categories, locally persisted preferences.

## Settings taxonomy
Appearance; Home; Dock; Cards; Dynamic Island; Notifications; Animations; Sound; Apps; Display; Remote; Accessibility; Privacy; Backup; System; Advanced. The settings catalog is data-driven so new settings can be added without redesigning the screen. Each setting must declare key, category, type, default, description, persistence and capability/permission requirement. A visible control must only be enabled when its behavior exists.

## Runtime architecture
- Kotlin + Jetpack Compose; Android framework APIs for package discovery and system intents.
- SharedPreferences for first-release local settings; migrate to DataStore when schema/versioned migrations are introduced.
- `PackageManager` launcher activity query for installed apps.
- `NotificationListenerService` for notifications, requiring explicit user approval.
- Android settings intents for privileged controls rather than bypassing platform restrictions.

## Permissions and trust
No account, telemetry, analytics, ads or remote backend is required by the base launcher. Network permission is reserved for future opt-in weather/content providers. Never request notification access without explaining why. Do not request accessibility, overlay, device-admin or all-files access for the first release.

## GitHub Actions delivery
Workflow uses JDK 17, Gradle 8.9 and `assembleDebug`; uploads the APK as an artifact. Release signing is intentionally not configured with fake credentials. For release signing, store keystore/base64 and passwords in GitHub Secrets and decode only during the workflow.

## Release acceptance checklist
- Installs on Android 8+ ARM TV Box and current Android TV device.
- Appears as a HOME app and Leanback app.
- All primary screens reachable with D-pad and Back.
- Installed apps launch correctly.
- Settings survive process restart.
- Notification feed remains empty until access is granted and populates afterward.
- Missing/unsupported system capabilities show a safe settings route or disabled state.
- APK builds in a clean GitHub Actions runner.
