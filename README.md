# 🌱 Beandroid OS 17.1 (BOSP 17.1)

A lightweight, hardware-accelerated custom Android desktop shell and system-wide overlay experience built from scratch using native Java (`WindowManager`, `NotificationListenerService`, `SoundPool` PCM synthesis) + WebView + Magisk integration.

> [!WARNING]
> **MAGISK (ROOT) + AUTOMATED DEPLOY SCRIPT REQUIRED!**
> * **You MUST have Magisk (root) installed on your device** — Beandroid OS relies on root (`su`) and a custom Magisk module (`beannavbar`) to hide the stock navigation bar (`qemu.hw.mainkeys=1`), enable SurfaceFlinger GPU window blur, block the stock shade (`SSIB`), and control system toggles/navigation keys.
> * **Use the automated deploy script (`deploy.sh` / `deploy.ps1`)** to install! It automatically fetches the Lawnicons SVG pack, compiles, signs, grants `SYSTEM_ALERT_WINDOW` + `NotificationListenerService` AppOps, configures instant power-button locking, and provisions the `beannavbar` Magisk module.
> * **Manual APK installation is NOT for beginners** — installing the standalone APK from Releases without Magisk and manual ADB/root provisioning will leave overlays, notifications, and navigation bar replacement broken.

---

## 📦 Repository Structure

* **`main` branch:** Clean source code (`src/`, `assets/`, `AndroidManifest.xml`), cross-platform build scripts (`deploy.sh` for Linux/macOS, `deploy.ps1` for Windows), and license/attribution files (`LICENSE`, `LICENSE-APACHE-2.0.txt`, `NOTICE`).
* **`archive/`:** Archived snapshots of earlier source builds.
* **[Releases](../../releases):** Pre-compiled, signed **`BeandroidOS-17.1.apk`** binaries *(with 12,106+ monochrome Lawnicons SVGs baked in — for advanced rooted users who prefer manual ADB/root provisioning)*.

---

## ✨ What's New in 17.1 & Key Features

* **🎨 Built-In Monochrome Lawnicons Engine (Apache 2.0):**
  * `deploy.sh` & `deploy.ps1` automatically bundle 12,106+ monochrome Lawnicons SVGs into the APK with full-stream SVG caching (`svgCache`)—no external icon pack app needed—plus automatic fallback to standard app icons.
* **⚙️ Android 17 Material You `Beandroid Settings`:**
  * Two-pane responsive Settings interface with live search, Material accent palette + custom color wheel, Wallpaper Dim & Icon Size sliders, root resolution scaling presets, and a quick jump to stock Android Settings.
* **🖥️ Custom Desktop, Smart Folders & `errorrp` Terminal:**
  * Left-column Live Clock, Pixel 7a Hardware Fund Tracker, and built-in **BOSP Terminal** (`neofetch`, `apps`, `errorrp`, `clear`).
  * Auto-sorted Android app categories (`Games`, `Media & Audio`, `Web & Social`, `System & Tools`, `More Apps`).
* **🧭 Snappy 130ms System-Wide Navigation Bar (`BeanNavService`):**
  * Floating `◁  ○  ▢  📁  ⚙️  🔒` bar that stays pinned on the launcher, auto-hides after **3 seconds** inside full-screen apps (swipe up from bottom edge to reveal), and docks cleanly **above the on-screen keyboard**.
* **🧊 Frosted-Glass Control & Notification Shade:**
  * Full-width top swipe-down gesture across **every app** with native Android **window-level GPU blur** (`FLAG_BLUR_BEHIND`).
  * **`SSIB` (Stock Shade Is Blocked):** Automatically locks out the stock ROM shade while keeping `▢` Recents working.
  * Hardware quick toggles (`Wi-Fi`, `Bluetooth`, `Airplane`, `Rotate`, `Dark UI`, `Screenshot`), hardware brightness slider, and live Android notifications (`NotificationListenerService`).
* **🔊 Hardware-Speaker Console SFX & 4-Digit PIN Lock Screen:**
  * Zero-latency `SoundPool` WAV synthesizer + Web Audio UI chimes, custom lock screen (`🔒`), and instant power-button locking.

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
1. Automatically fetches the official **Lawnicons** monochrome SVG pack (`Apache 2.0`) into `assets/lawnicons/`.
2. Compiles resources (`aapt2`), Java sources (`javac --release 8`), DEX bytecode (`d8`), aligns (`zipalign`), and signs `BeandroidLauncher.apk` / `BeandroidOS-17.1.apk` (`apksigner` — auto-generating a local `bean_debug.jks` keystore if missing).
3. Connects over wireless ADB, installs the APK, grants `SYSTEM_ALERT_WINDOW` and `NotificationListenerService` permissions, ensures `device_provisioned=1` & `user_setup_complete=1`, and sets **Beandroid OS 17.1** as the default Home launcher.
4. Configures instant power-button locking and automatically provisions the **`beannavbar` Magisk module** (`qemu.hw.mainkeys=1` + `ro.surface_flinger.supports_background_blur=1`) — reboot once after initial setup to hide the stock navigation bar.

---

## 📱 Tested Devices
* **Amazon Fire HD 8 Plus (`KFRAPWI` / `onyx`)** — Rooted with Magisk
* **Universal Phone & Tablet Ready** — Responsive portrait/landscape overlay layout (ready for Google Pixel / PixelOS + Magisk)

---

## 📄 License & Attributions
* **Beandroid OS Source Code:** Released under the **MIT License** (see `LICENSE`).
* **Monochrome Icon Pack:** Sourced from **[Lawnicons](https://github.com)** by the Lawnchair Team and contributors, licensed under the **Apache License 2.0** (see `LICENSE-APACHE-2.0.txt` and `NOTICE`).
