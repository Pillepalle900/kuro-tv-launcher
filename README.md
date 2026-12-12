<div align="center">
  <img src="docs/assets/kuro-icon.svg" alt="Kuro TV Launcher" width="84" height="84" />
  <h1>Kuro TV Launcher</h1>
  <p>Minimal, ad-free Android TV &amp; Google TV launcher in pure OLED black (<code>#000000</code>).</p>
  <p>
    <a href="https://pillepalle900.github.io/kuro-tv-launcher/"><strong>Website &amp; Install Guide</strong></a>
    ·
    <a href="https://github.com/Pillepalle900/kuro-tv-launcher/releases/download/v1.2.0/KuroTVLauncher-1.2.0.apk"><strong>Download APK (v1.2.0)</strong></a>
    ·
    <a href="https://github.com/Pillepalle900/kuro-tv-launcher/releases/tag/v1.2.0"><strong>Release Notes</strong></a>
  </p>
</div>

---

<p align="center">
  <img src="docs/assets/home-dock.png" alt="Kuro TV Launcher Home Screen" width="88%" />
</p>

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/assets/quick-menu.png" alt="Quick Menu" />
      <br />
      <sub><strong>Quick Menu (D-Pad Up)</strong> — HDMI 1–4, Picture/Sound, Bluetooth, Wi-Fi, RAM &amp; Standby</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/assets/settings.png" alt="Remote-Friendly Settings" />
      <br />
      <sub><strong>Settings</strong> — Dock apps, icon size, squircle shape, accent color &amp; JSON backup</sub>
    </td>
  </tr>
</table>

---

## Highlights

- **True OLED Black (`#000000`):** Pure black canvas with zero sponsored banners, recommendations, or telemetry.
- **Lockscreen Clock &amp; Floating Dock:** Centered `24h` clock and date above a translucent bottom dock with squircle icons, magnification, and focus glow.
- **Instant Quick Menu:** Press **D-Pad Up** or **Menu** anywhere on the home screen for direct HDMI 1–4 switching, Live TV, picture/sound settings, Bluetooth pairing, Wi-Fi, RAM cleanup, and standby.
- **Reliable HOME Override:** Combines `HOME` intent priority, `BootReceiver` (`directBootAware`), and a lightweight `HomeKeyService` (`AccessibilityService` with `canRetrieveWindowContent="false"`).
- **Remote-Configurable &amp; Portable:** Customize dock apps, icon sizes, squircle radius, accent colors, optional Open-Meteo weather in the date line, and export/import settings as JSON.
- **Zero Dependencies:** Pure Java 17 + Android Framework APIs (`minSdk 24`, `targetSdk 34`, APK size ~677 KB).

---

## Download &amp; Integrity

| Artifact | Link |
| --- | --- |
| Android TV / Google TV APK (`v1.2.0`) | [KuroTVLauncher-1.2.0.apk](https://github.com/Pillepalle900/kuro-tv-launcher/releases/download/v1.2.0/KuroTVLauncher-1.2.0.apk) |
| Checksums | [SHA256SUMS.txt](https://github.com/Pillepalle900/kuro-tv-launcher/releases/download/v1.2.0/SHA256SUMS.txt) |
| Interactive Install Guide | [pillepalle900.github.io/kuro-tv-launcher](https://pillepalle900.github.io/kuro-tv-launcher/) |

```text
1704f16c356a46ebd6feda41797520d15f3d627770867d82f762944c3b0ec3a8  KuroTVLauncher-1.2.0.apk
```

Verify locally before installing:

```powershell
# Windows (PowerShell)
Get-FileHash .\KuroTVLauncher-1.2.0.apk -Algorithm SHA256
```

```bash
# macOS / Linux
sha256sum KuroTVLauncher-1.2.0.apk
```

---

## Quick Install via ADB

> For the no-PC installation guide using *Downloader*, see the **[Website &amp; Install Guide](https://pillepalle900.github.io/kuro-tv-launcher/#installation)**.

```bash
adb connect <TV-IP>:5555
adb devices
adb install -r -g KuroTVLauncher-1.2.0.apk
adb shell settings put secure enabled_accessibility_services com.kurotv.launcher/.HomeKeyService
adb shell settings put secure accessibility_enabled 1
adb shell cmd package set-home-activity com.kurotv.launcher/.MainActivity
```

Optional reversible debloat for the stock launcher (user 0 only):

```bash
# Android TV 7–10: com.google.android.leanbacklauncher
# Google TV:      com.google.android.apps.tv.launcherx
adb shell pm disable-user --user 0 com.google.android.leanbacklauncher
```

Restore anytime with `adb shell pm enable <package-name>`.

---

## Architecture

```text
app/src/main/java/com/kurotv/launcher/
├── MainActivity.java       # Lockscreen clock, floating squircle dock, magnification & quick menu
├── AppDrawerActivity.java  # Searchable app drawer with hide/pin context menu
├── SettingsActivity.java   # D-Pad settings UI & JSON backup/restore
├── HomeKeyService.java     # AccessibilityService intercepting KEYCODE_HOME & screen-on wake
├── BootReceiver.java       # Autostart on BOOT_COMPLETED / LOCKED_BOOT_COMPLETED
├── Startup.java            # Startup routing (Launcher / HDMI 1–4 / Live TV)
├── AppRepository.java      # Launchable app discovery & icon color extraction
├── InputHelper.java        # TvInputManager HDMI passthrough & TV settings intents
├── WeatherHelper.java      # Optional Open-Meteo weather (no API key)
├── BackgroundHelper.java   # OLED black, image, and blur background renderer
├── Config.java             # JSON config persistence & backup export/import
└── Ui.java                 # Squircle tiles, dock magnification & focus glow animations
```

---

## Build from Source

Requirements: **JDK 17** and **Android SDK** (`compileSdk 36`, `minSdk 24`).

```bash
./gradlew assembleRelease
```

The release APK is generated at `app/build/outputs/apk/release/app-release.apk`.

---

Open source.
