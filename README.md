# 🌱 Beandroid OS 17.2 (BOSP 17.2)

**Beandroid OS 17.2** is a lightweight, root-powered custom Android desktop environment, overlay SystemUI, lock screen, and live plugin ecosystem built from scratch in **~2,831 lines** of native Java, HTML5, CSS, and JavaScript—engineered to run at a **locked 60 FPS** on low-power tablets like the **Amazon Fire HD 8 Plus (MT8168)** running LineageOS.

<table>
  <tr>
    <td><img src="https://github.com/user-attachments/assets/cd4cd972-b67d-47db-a1ef-2d11616ffc8f" alt="Desktop Environment" /></td>
    <td><img src="https://github.com/user-attachments/assets/b4f7274b-5b7b-4f8e-8cab-80ad5758792d" alt="Control & Notification Shade" /></td>
  </tr>
  <tr>
    <td><img src="https://github.com/user-attachments/assets/f0e4f369-2a09-4e1d-9be1-0902c2c2232d" alt="Mod Helper & Settings" /></td>
    <td><img src="https://github.com/user-attachments/assets/a2ffcd68-ce94-40a6-9008-dc13bb98f516" alt="Root Lock Screen" /></td>
  </tr>
</table>

---

## ✨ What's New in 17.2

* **💎 60 FPS Optical Liquid Glass Engine:** Multi-pass native `RenderScript` Gaussian wallpaper refraction with sub-pixel coordinate alignment, 3D convex beveled glass rings, and zero scroll paint invalidation.
* **🧩 BTD6-Style GitHub Mod Helper:** One-tap community plugin browser, live GitHub repo sync (`kikibeaniambean/BeandroidMods`), instant updates, and per-mod version rollback (`⏪ Prev`).
* **🎛️ Unified Native Control & Notification Shade:** Zero-latency 60 FPS overlay shade (`BeanNavService`) with instant Wi-Fi, Bluetooth, Brightness, Volume, and live Android notifications.
* **🔒 Dedicated Root Lock Screen (`BeanLockActivity`):** Full-screen 4-digit PIN keypad with hardware-blurred wallpaper backdrop, lock-state persistence, and system key interception.
* **⏪ Automatic Update & Rollback Safety (`./rollback.sh`):** Automatically snapshots your previous working build and APK before every `./deploy.sh` run so you can revert in one command.
* **🎨 Bundled Lawnicons & Custom Desktop Widgets:** Built-in monochrome Lawnicons theming, auto-sorting folders, live FPS monitor, Savings Goal tracker, and interactive BOSP Terminal.
* **⚡ Gradient Performance Boost:** Pre-baked hardware gradient and blur caching so overlays and scrolling stay locked at 60 FPS with zero frame drops.

---

## 🚀 Quick Build & Deploy

Requires **Android SDK (`build-tools` + `platform-tools`)**, **JDK 17+**, and a rooted Android tablet over **USB ADB** or **Wireless ADB**:

### Linux / macOS (`deploy.sh`)
```bash
# USB ADB (default single connected device)
./deploy.sh

# Wireless ADB
./deploy.sh <DEVICE_IP>:5555

# Revert to the previous working build & APK at any time
./rollback.sh
```

### Windows PowerShell (`deploy.ps1`)
```powershell
# USB ADB (default single connected device)
.\deploy.ps1

# Wireless ADB
.\deploy.ps1 <DEVICE_IP>:5555
```

---

## 🧩 Community Mods (`BeandroidMods`)

Want to build or submit your own live `.js` mod for Beandroid OS? Check out **[kikibeaniambean/BeandroidMods](https://github.com/kikibeaniambean/BeandroidMods)** and run `./submit-mod.sh` (Linux/macOS) or `.\submit-mod.ps1` (Windows) to generate and submit a mod Pull Request in seconds!
