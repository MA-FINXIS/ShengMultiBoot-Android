# Sheng Multi Boot — Android APK (HyperOS)

A standalone, touch-based **HyperOS** app styled after **XNU Multi Boot**:
- **macOS** — Direct one-shot reboot to UniXNU macOS (configure your `ONCE_MACOS` root command inside **Configure Hooks**)
- **Boot Menu** — Ready out of the box (`su -c "reboot"` → opens the 10-second `Sheng-XNU-DualBooter` selector)
- **Fastboot** — Ready out of the box (`su -c "reboot bootloader"`)

No Termux needed. Requires root (Magisk / KernelSU / APatch) to execute reboot commands silently behind the buttons.

## Build the Installable `.apk` (No Android Studio Needed)

1. Create a new GitHub repo (e.g. `MA-FINXIS/ShengMultiBoot-Android`).
2. Upload/push the contents of this zip (including `.github/workflows/build-apk.yml`).
3. Open **Actions → Build Sheng Multi Boot APK → Run workflow**.
4. When it finishes (~2–3 minutes), download **`ShengMultiBoot-APK`**, unzip it, and install **`app-debug.apk`** on HyperOS.

## Using It on HyperOS

1. Open **Sheng Multi Boot** and tap **Boot Menu** or **Fastboot**.
2. Grant **Superuser (root)** permission once when Magisk / KernelSU / APatch prompts you.
3. To enable direct **1-tap macOS** reboot (skipping the 10s boot menu):
   - Tap **Configure Hooks** inside the app.
   - Enter your root command that writes `ONCE_MACOS` (from `firmware/selector/bootflag.h` in `Sheng-XNU-DualBooter`) to the SPMI SDAM bootflag and calls `reboot`.
   - Tap **Save** — the **macOS** badge turns green (**Ready**).
