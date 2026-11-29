<img width="1280" height="800" alt="shade" src="https://github.com/user-attachments/assets/235e61e0-af17-4277-a412-a4cbf462c05b" />
<img width="1280" height="800" alt="desktop_folders" src="https://github.com/user-attachments/assets/06ab56c5-1535-4d99-9f08-febd748d03dd" />
<img width="1280" height="800" alt="lock" src="https://github.com/user-attachments/assets/9eec76aa-6324-4c8b-9303-394cbfd8a68c" />
<img width="1280" height="800" alt="desktop" src="https://github.com/user-attachments/assets/eed35913-8a7c-4232-9a8e-4180122a494f" />
# 🌱 Beandroid OS 17.0 (BOSP 17.0)

A lightweight, hardware-accelerated custom Android desktop shell and system-wide overlay experience built from scratch using native Java (`WindowManager`, `NotificationListenerService`, `SoundPool` PCM synthesis) + WebView + Magisk integration.

> [!WARNING]
> **MAGISK (ROOT) + AUTOMATED DEPLOY SCRIPT REQUIRED!**
> * **You MUST have Magisk (root) installed on your device** — Beandroid OS relies on root (`su`) and a custom Magisk module (`beannavbar`) to hide the stock navigation bar (`qemu.hw.mainkeys=1`), enable SurfaceFlinger GPU window blur, block the stock shade (`SSIB`), and control system toggles/navigation keys.
> * **Use the automated deploy script (`deploy.sh` / `deploy.ps1`)** to install! It automatically compiles, signs, grants `SYSTEM_ALERT_WINDOW` + `NotificationListenerService` AppOps, configures instant power-button locking, and provisions the `beannavbar` Magisk module.
> * **Manual APK installation is NOT for beginners** — installing the standalone APK from Releases without Magisk and manual ADB/root provisioning will leave overlays, notifications, and navigation bar replacement broken.

---

## 📦 Repository Structure

* **`main` branch:** Clean, zero-binary source code (`src/`, `assets/`, `AndroidManifest.xml`) + automated cross-platform build scripts (`deploy.sh` for Linux/macOS, `deploy.ps1` for Windows).
* **`archive/`:** Archived snapshots of earlier source builds.
* **[Releases](../../releases):** Pre-compiled, signed **`BeandroidOS-17.0.apk`** binaries *(for advanced rooted users who prefer manual ADB/root provisioning)*.

---

## ✨ Key Features

* **🖥️ Custom Desktop & Smart Folders:**
  * Auto-sorted Android app categories (`Games`, `Media`, `Tools`, `Social`, `System`) with staggered 60fps wave animations.
  * **84px Lawnicons Monochrome Theme Engine** with real-time accent color dots + custom color wheel.
  * Custom wallpaper picker (`Downloads`) + built-in **BOSP Terminal** (`neofetch`, `apps`, `clear`).
* **🧭 System-Wide Auto-Hiding Navigation Bar (`BeanNavService`):**
  * Floating `◁  ○  ▢  📁  ⚙️  🔒` bar that stays pinned on the launcher, auto-hides after **3 seconds** inside full-screen apps (swipe up from bottom edge to reveal), and docks cleanly **above the on-screen keyboard**.
* **🧊 Frosted-Glass Control & Notification Shade:**
  * Full-width top swipe-down gesture across **every app** with native Android **window-level GPU blur** (`FLAG_BLUR_BEHIND`).
  * **`SSIB` (Stock Shade Is Blocked):** Automatically locks out the stock ROM shade (`statusbar-expansion quick-settings notification-peek`) while keeping `▢` Recents working.
  * Hardware quick toggles (`Wi-Fi`, `Bluetooth`, `Airplane`, `Rotate`, `Dark UI`, `Screenshot`), hardware brightness slider, and live Android notifications (`NotificationListenerService`).
* **🔊 Hardware-Speaker Console SFX:**
  * Zero-latency `SoundPool` WAV synthesizer + Web Audio UI chimes on boot, theme switching, folder pops, PIN keypad entry, shade swooshes, and camera shutter.
* **🔒 4-Digit PIN Lock Screen & Instant Power Lock:**
  * Built-in custom lock screen (`🔒`) + automatic `power_button_instantly_locks` configuration.

---

## 🚀 1-Command Build & Wireless Deploy (Requires Magisk + USB/Wireless ADB)

### Linux / macOS (`deploy.sh`)
```bash
chmod +x deploy.sh
./deploy.sh 10.0.0.252:5555
```

### Windows (`deploy.ps1`)
```powershell
.\deploy.ps1 -Target 10.0.0.252:5555
```

### What the Deploy Script Automates
1. Compiles resources (`aapt2`), Java sources (`javac --release 8`), DEX bytecode (`d8`), aligns (`zipalign`), and signs `BeandroidLauncher.apk` (`apksigner` — auto-generating a local `bean_debug.jks` keystore if missing).
2. Connects over wireless ADB, installs the APK, grants `SYSTEM_ALERT_WINDOW` and `NotificationListenerService` permissions, and sets **Beandroid OS 17.0** as the default Home launcher.
3. Configures instant power-button locking and automatically provisions the **`beannavbar` Magisk module** (`qemu.hw.mainkeys=1` + `ro.surface_flinger.supports_background_blur=1`) — reboot once after initial setup to hide the stock navigation bar.

---

## 📱 Tested Devices
* **Amazon Fire HD 8 Plus (`KFRAPWI` / `onyx`)** — Android 17 / Rooted with Magisk
* **Universal Phone & Tablet Ready** — Responsive portrait/landscape overlay layout (ready for Google Pixel / PixelOS + Magisk)

---

## 📄 License
100% original source code — zero proprietary ROM or GApps binaries included. Released under the **MIT License**.
