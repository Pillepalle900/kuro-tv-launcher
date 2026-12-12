# Kuro TV Launcher

Minimal, ad-free Android TV & Google TV launcher in pure OLED black (`#000000`) with a centered lockscreen clock and floating dock. Open source.

- **Website & Install Guide:** https://pillepalle900.github.io/kuro-tv-launcher/
- **Direct Download (APK v1.2.0):** https://github.com/Pillepalle900/kuro-tv-launcher/releases/download/v1.2.0/KuroTVLauncher-1.2.0.apk
- **SHA-256 (`KuroTVLauncher-1.2.0.apk`):** `1704f16c356a46ebd6feda41797520d15f3d627770867d82f762944c3b0ec3a8`

---

## Features

- **Pure OLED Black (`#000000`):** Clutter-free home screen with zero sponsored banners, recommendations, or tracking.
- **Centered Lockscreen Clock:** Sharp 24h clock and date (optional Open-Meteo weather in the date line can be enabled in settings).
- **Floating Glass Dock:** Translucent bottom dock with squircle icons, magnification, and focus glow.
- **Quick Menu (D-Pad Up / Menu key):** Direct HDMI 1–4 and Live TV switching, picture/sound settings, Bluetooth pairing, Wi-Fi settings, RAM cleaner, and TV standby.
- **Reliable HOME Key Override:** Built-in `BootReceiver` and lightweight `HomeKeyService` (`AccessibilityService` with `canRetrieveWindowContent="false"`).
- **Remote-Friendly Settings:** Customize dock apps, icon order, icon size, squircle shape, accent color, HDMI shortcuts, and JSON backup/restore.

---

## Install via ADB

```bash
adb connect <TV-IP>:5555
adb devices
adb install -r -g KuroTVLauncher-1.2.0.apk
adb shell settings put secure enabled_accessibility_services com.kurotv.launcher/.HomeKeyService
adb shell settings put secure accessibility_enabled 1
adb shell cmd package set-home-activity com.kurotv.launcher/.MainActivity
```

## Build from Source

Requirements: JDK 17 and Android SDK (`compileSdk 36`, `minSdk 24`).

```bash
./gradlew assembleRelease
```
