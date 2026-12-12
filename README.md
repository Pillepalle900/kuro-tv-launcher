# Kuro TV Launcher

Minimalistischer, werbefreier Android-TV- &amp; Google-TV-Launcher im reinen OLED-Schwarz-Design (`#000000`) mit zentrierter Lockscreen-Uhr und schwebendem macOS-/iOS-inspiriertem Glas-Dock.

- **Website &amp; Anleitung:** https://pillepalle900.github.io/kuro-tv-launcher/
- **Direkt-Download (APK v1.2.0):** https://github.com/Pillepalle900/kuro-tv-launcher/releases/download/v1.2.0/KuroTVLauncher-1.2.0.apk
- **SHA-256 (`KuroTVLauncher-1.2.0.apk`):** `1704f16c356a46ebd6feda41797520d15f3d627770867d82f762944c3b0ec3a8`

---

## Features

- **Pure OLED-Schwarz (`#000000`):** Maximal reduzierter Startbildschirm ohne Werbebanner, Empfehlungen oder Tracking.
- **Zentrierte Lockscreen-Uhr:** Große, gestochen scharfe `24h`-Uhrzeit mit Datum (optionales dezentes Wetter über Open-Meteo in den Einstellungen aktivierbar).
- **Schwebendes Glas-Dock:** Transluzentes Dock am unteren Bildschirmrand mit abgerundeten Squircle-Icons, macOS-Dock-Magnification und sanfter Glow-Fokus-Animation.
- **Quick-Menü (D-Pad Hoch / Menü-Taste):** Direktwahl für HDMI 1–4 und Live TV, Bild- und Toneinstellungen, Bluetooth-Kopplung, WLAN-Einstellungen, RAM-Bereinigung und TV-Standby.
- **Zuverlässige HOME-Tasten-Übernahme:** Integrierter `BootReceiver` und schlanker `HomeKeyService` (`AccessibilityService`, liest keine Bildschirminhalte aus).
- **Vollständig konfigurierbar per Fernbedienung:** Dock-Apps, Reihenfolge, Icon-Größe, Squircle-Form, Akzentfarbe, HDMI-Shortcuts und JSON-Backup/Restore.

---

## Installation per ADB

```bash
adb connect <TV-IP>:5555
adb install -r -g KuroTVLauncher-1.2.0.apk
adb shell settings put secure enabled_accessibility_services com.kurotv.launcher/.HomeKeyService
adb shell settings put secure accessibility_enabled 1
adb shell cmd package set-home-activity com.kurotv.launcher/.MainActivity
```

## Build aus dem Quellcode

Voraussetzungen: JDK 17 und Android SDK (`compileSdk 36`, `minSdk 24`).

```bash
./gradlew assembleRelease
```

## Lizenz

MIT
