# DualSpace Curve — Native Android Project (Kotlin + Jetpack Compose + BlackBox)

This folder contains the native **Kotlin + Jetpack Compose** Android app wired to automatically use **BlackBox (`ALEX5402/NewBlackbox` `:Bcore`)** when built via GitHub Actions (default), with a clean **Managed Profile / Standalone** fallback.

## Engine Modes (Automatic via Gradle)
- **BlackBox Virtual Sandbox (`engine: blackbox`, default):**
  When `third_party/NewBlackbox/Bcore` is present (fetched automatically by `.github/workflows/build-android-apk.yml`), `settings.gradle.kts` includes `:Bcore` and `app/build.gradle.kts` compiles `src/blackbox/java` (`BlackBoxCloneEngine` + `BlackBoxCore`). Each clone gets its own unique `containerUserId` (`0, 1, 2...`), keeping WhatsApp #1, #2, #3 completely isolated from each other and from the host phone's original app.
- **Standalone / Work Profile (`engine: standalone`):**
  Compiles `src/standalone/java` (`ManagedProfileCloneEngine`) using Android's official `UserManager` + `LauncherApps` APIs with zero native hooks. It never silently launches the host OS original app when no isolated profile is present.

## Build via Termux + GitHub Actions
1. Push this project to your GitHub repository.
2. Open the repository's **Actions** tab → **Build Android APK** → **Run workflow** (choose `blackbox` for multi-instance cloning or `standalone` for fast launcher/work-profile build).
3. Download **`DualSpaceCurve-debug-apk`** from **Artifacts**, unzip, and install `app-debug.apk`.

*(Note: Because `ALEX5402/NewBlackbox` is an upstream community repository, its `Bcore/build.gradle` may occasionally require an SDK/NDK version match depending on its latest commit. If GitHub Actions shows a compile error inside `:Bcore`, copy that error line to fix the pinned version or test with `engine: standalone`.)*
