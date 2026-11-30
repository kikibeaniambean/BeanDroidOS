# 🌱 Beandroid OS 17.1 (BOSP 17.1)

<img width="1280" height="800" alt="shade" src="https://://github.comuser-attachments/assets/235e61e0-af17-4277-a412-a4cbf462c05b" />
<img width="1280" height="800" alt="desktop_folders" src="https://://github.comuser-attachments/assets/06ab56c5-1535-4d99-9f08-febd748d03dd" />
<img width="1280" height="800" alt="lock" src="https://://github.comuser-attachments/assets/9eec76aa-6324-4c8b-9303-394cbfd8a68c" />
<img width="1280" height="800" alt="desktop" src="https://://github.comuser-attachments/assets/eed35913-8a7c-4232-9a8e-4180122a494f" />

A lightweight, hardware-accelerated custom Android desktop shell and system-wide overlay experience built from scratch using native Java (`WindowManager`, `NotificationListenerService`, `SoundPool` PCM synthesis) + WebView + Magisk integration.

> [!WARNING]
> **MAGISK (ROOT) + AUTOMATED DEPLOY SCRIPT REQUIRED!**
> * **You MUST have Magisk (root) installed on your device** — Beandroid OS relies on root (`su`) and a custom Magisk module (`beannavbar`) to hide the stock navigation bar (`qemu.hw.mainkeys=1`), enable SurfaceFlinger GPU window blur, block the stock shade (`SSIB`), and control system toggles/navigation keys.
> * **Use the automated deploy script (`deploy.sh` / `deploy.ps1`)** to install! It automatically fetches the Lawnicons SVG pack, compiles, signs, grants `SYSTEM_ALERT_WINDOW` + `NotificationListenerService` AppOps, configures instant power-button locking, and provisions the `beannavbar` Magisk module.
> * **Manual APK installation is NOT for beginners** — installing the standalone APK from Releases without Magisk and manual ADB/root provisioning will leave overlays, notifications, and navigation bar replacement broken.

---

## 🆕 What's New in 17.1

* **🎨 Built-In Monochrome Lawnicons Pack (Apache 2.0):** `deploy.sh` & `deploy.ps1` automatically bundle 12,106+ Lawnicons SVGs straight into the APK with full-stream SVG caching (`svgCache`)—no external icon pack app required.
* **⚙️ Android 17 Material You `Beandroid Settings`:** Two-pane responsive Settings UI with live search, Material accent palette + custom color wheel, Wallpaper Dim & Icon Size sliders, root resolution scaling presets, and a quick jump to stock Android Settings.
* **🎯 Customizable Desktop Savings Goal Widget:** Tap the widget title or **`Goal` / `Edit $`** buttons to set your own custom goal title, target amount, and saved balance.
* **🛠️ BOSP Terminal `errorrp` Diagnostics:** Built-in runtime error logger and `errorrp` command for instant bridge and JS status checks.
* **⚡ Snappy 130ms NavBar & Stability Fixes:** Eliminated `WindowManager` relayout loops, ensured `device_provisioned=1` & `user_setup_complete=1`, and improved search placeholder contrast.

---

## ✨ Core Features

* **🖥️ Custom Desktop, Smart Folders & BOSP Terminal:**
  * Auto-sorted Android app categories (`Games`, `Media & Audio`, `Web & Social`, `System & Tools`, `More Apps`), custom wallpaper picker, and built-in terminal (`neofetch`, `apps`, `errorrp`, `clear`).
* **🧭 System-Wide Auto-Hiding Navigation Bar (`BeanNavService`):**
  * Floating `◁  ○  ▢  📁  ⚙️  🔒` bar that stays pinned on the launcher, auto-hides after **3 seconds** inside full-screen apps (swipe up from bottom edge to reveal), and docks cleanly **above the on-screen keyboard**.
* **🧊 Frosted-Glass Control & Notification Shade:**
  * Full-width top swipe-down gesture across **every app** with native Android **window-level GPU blur** (`FLAG_BLUR_BEHIND`).
  * **`SSIB` (Stock Shade Is Blocked):** Automatically locks out the stock ROM shade while keeping `▢` Recents working.
  * Hardware quick toggles (`Wi-Fi`, `Bluetooth`, `Airplane`, `Rotate`, `Dark UI`, `Screenshot`), hardware brightness slider, and live Android notifications (`NotificationListenerService`).
* **🔊 Hardware-Speaker Console SFX & 4-Digit PIN Lock Screen:**
  * Zero-latency `SoundPool` WAV synthesizer + Web Audio UI chimes, custom lock screen (`🔒`), and instant power-button locking.

---

## 📦 Repository Structure

* **`main` branch:** Clean source code (`src/`, `assets/`, `AndroidManifest.xml`), cross-platform build scripts (`deploy.sh` for Linux/macOS, `deploy.ps1` for Windows), and license/attribution files (`LICENSE`, `LICENSE-APACHE-2.0.txt`, `NOTICE`).
* **`archive/`:** Archived snapshots of earlier source builds.
* **[Releases](../../releases):** Pre-compiled, signed **`BeandroidOS-17.1.apk`** binaries *(for advanced rooted users who prefer manual ADB/root provisioning)*.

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

---

## 📱 Tested Devices
* **Amazon Fire HD 8 Plus (`KFRAPWI` / `onyx`)** — Rooted with Magisk
* **Universal Phone & Tablet Ready** — Responsive portrait/landscape overlay layout (ready for Google Pixel / PixelOS + Magisk)

---

## 📄 License & Attributions
* **Beandroid OS Source Code:** Released under the **MIT License** (see `LICENSE`).
* **Monochrome Icon Pack:** Sourced from **[Lawnicons](https://://github.comuser-attachments/assets/LawnchairLauncher/lawnicons)** by the Lawnchair Team and contributors, licensed under the **Apache License 2.0** (see `LICENSE-APACHE-2.0.txt` and `NOTICE`).
