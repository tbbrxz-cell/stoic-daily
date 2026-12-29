<h1 align="center">
  <br>
  <img src="https://cdn.simpleicons.org/goodreads/377622" width="48" alt="Stoic Daily logo"/>
  <br>
  Stoic Daily
  <br>
</h1>

<p align="center">
  <b>A native Android app for daily reflection</b> — a curated library of Stoic wisdom<br/>
  and authentic hadiths, a dark gold-and-ivory reading screen, a customizable<br/>
  home-screen widget, and a quiet rotation through the day.
</p>

<p align="center">
  <b>100% offline — no feeds, no ads, no tracking, no accounts.</b>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-green?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+"/>
  <img src="https://img.shields.io/badge/Kotlin-1.9.24-blue?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin"/>
  <img src="https://img.shields.io/badge/Jetpack%20Compose-1.6.8-blue?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose"/>
  <img src="https://img.shields.io/badge/Version-1.2.0-brightgreen?style=for-the-badge" alt="Version 1.2.0"/>
  <img src="https://img.shields.io/badge/Offline-First-red?style=for-the-badge&logo=wifi-off&logoColor=white" alt="Offline First"/>
</p>

<p align="center">
  <a href="#-whats-new">What's New</a> •
  <a href="#-features">Features</a> •
  <a href="#-install">Install</a> •
  <a href="#-build">Build</a> •
  <a href="#-structure">Structure</a> •
  <a href="#-credits">Credits</a>
</p>

---

<h2 align="center">🎯 What's New in 1.2.0</h2>

<table>
  <tr>
    <td width="50%">
      🗂️ <b>Navigation drawer</b><br/>
      Slide-out sidebar from every screen header: Home, Quotes & Hadiths libraries, Saved, Journal, Search, Wallpaper Studio, Widget Studio, Settings, About.
    </td>
    <td width="50%">
      📚 <b>Library browser</b><br/>
      Browse all 4,397 quotes and 110 hadiths with live Quotes / Hadiths / Both mode and per-category filters.
    </td>
  </tr>
  <tr>
    <td width="50%">
      💎 <b>Curated library</b><br/>
      4,397 quotes (4,133 legacy + 264 verified premium excerpts from 12 authors) and 110 authenticity-reviewed hadiths, all rewritten in plain language.
    </td>
    <td width="50%">
      ❤️ <b>Saved collections</b><br/>
      Tap the heart to keep a reflection; group saved items into your own collections with create, rename, delete.
    </td>
  </tr>
  <tr>
    <td width="50%">
      📓 <b>Personal journal</b><br/>
      Write your own reflections (280 characters), show one on the widget, or let them join the rotation.
    </td>
    <td width="50%">
      🖼️ <b>Wallpaper studio</b><br/>
      Turn any reflection into a 1080-pixel poster (Story / Post / Square), eight palettes, optional Gregorian/Hijri date line, live preview.
    </td>
  </tr>
  <tr>
    <td width="50%">
      ⏰ <b>Custom reminder times</b><br/>
      Up to eight HH:mm slots a day, each re-armed daily and independent of widget rotation.
    </td>
    <td width="50%">
      💾 <b>Backup & restore</b><br/>
      Export journal and saved collections to JSON via the system file picker; restore merges by id.
    </td>
  </tr>
  <tr>
    <td width="50%">
      🔥 <b>Daily streak</b><br/>
      Consecutive reading days with detail dialog (current / best / total / 14-day activity).
    </td>
    <td width="50%">
      🎨 <b>Eight widget themes</b><br/>
      Midnight, Ivory, Forest, Slate, Ocean, Aurora, Desert, Rose. Three layouts: Classic, Editorial, Minimal.
    </td>
  </tr>
</table>

---

<h2 align="center">✨ Features</h2>

### 📚 Library

| Content | Count | Source |
|---------|-------|--------|
| Quotes | **4,397** | `app/src/main/assets/quotes.json` (version 4) |
| Premium excerpts | **264** | From 12 authors (Frankl, Hadot, Laozi, Greene, Ruiz, Aurelius, Machiavelli, Sun Tzu, Nietzsche, Seneca, Camus, Dazai) |
| Hadiths | **110** | `app/src/main/assets/hadiths.json` (version 4), from 8 collections |

**Fifteen categories:** Stoic, Motivation, Focus & Discipline, Learn Something New, Courage, Success, Happiness, Wisdom, Sadness & Healing, Tawakkul, Patience & Sabr, Gratitude, Hope & Mercy, Faith, Kindness.

### 🏠 Widget & Studio

| Feature | Description |
|---------|-------------|
| 🏠 **Home-screen widget** | Resizable 4×3 default with NEW button, save heart, EDIT button, optional author/category/Hijri labels, auto-fit text |
| 🎨 **Widget Studio** | Live 4×3 preview using the same auto-fit engine — Photo Picker background, pinch/drag crop, photo shade, text size, layout & theme pickers |
| ⚙️ **Settings** | Content mode, rotation interval, categories, widget theme/layout/size, Hijri visibility, reading text size, notification times, journal rotation |

### 🔄 Rotation & Reminders

- **10-minute auto-rotation** by default (configurable 5–60 min), using `AlarmManager` with exact alarms when granted.
- **Custom reminders** (off by default): up to eight `HH:mm` slots, each an exact alarm, re-armed daily, anchored on boot/time changes.

---

<h2 align="center">📥 Install</h2>

<p align="center">
  <a href="https://raw.githubusercontent.com/tbbrxz-cell/stoic-daily/main/dist/StoicDaily-1.2.0-debug.apk">
    <img src="https://img.shields.io/badge/Download_APK-debug-blue?style=for-the-badge&logo=android&logoColor=white" alt="Download APK"/>
  </a>
</p>

**Requirements:** Android 8.0 (API 26) or newer. Built for Android 16 / One UI 9.

```powershell
adb install -r dist/StoicDaily-1.2.0-debug.apk
```

> **Note:** This is a debug build. SHA-256 checksum is in `dist/SHA256SUMS.txt`.

---

<h2 align="center">📱 Adding the Widget</h2>

1. **Long-press** an empty area of the home screen → Widgets → Stoic Daily.
2. **Resize** the widget to fit. Use the **NEW** button for another reflection, or the heart to save the current one.
3. Tap **EDIT** (or long-press → Edit) to open Widget Studio. On One UI the studio is the widget's reconfiguration activity.
4. Choose a palette or **CHOOSE PHOTO**, set **PHOTO SHADE**, **TEXT SIZE** and the **Classic / Editorial / Minimal** layout, then tap **DONE**.

---

<h2 align="center">🛠️ Build</h2>

Requires **JDK 17**, **Android SDK platform 36**, **build-tools 35.0.0+**.

<p align="center">
  <img src="https://img.shields.io/badge/JDK-17-darkblue?style=flat-square" alt="JDK 17"/>
  <img src="https://img.shields.io/badge/Android_SDK-36-green?style=flat-square" alt="Android SDK 36"/>
  <img src="https://img.shields.io/badge/Build_Tools-35.0.0%2B-orange?style=flat-square" alt="Build Tools 35.0.0+"/>
</p>

```powershell
$env:JAVA_HOME = "C:\path\to\jdk-17"
$env:ANDROID_HOME = "C:\path\to\android-sdk"

.\gradlew.bat :app:assembleDebug :app:lintDebug
```

**Debug APK:** `app/build/outputs/apk/debug/app-debug.apk`

**Ready-to-install:** `dist/StoicDaily-1.2.0-debug.apk` (SHA-256 in `dist/SHA256SUMS.txt`)

---

<h2 align="center">📁 Project Structure</h2>

```text
app/src/main/java/com/stoicdaily/app/
├─ MainActivity.kt         Compose host, navigation drawer, screen routing
├─ MainViewModel.kt        UI state, modes, favorites, streak, library browser
├─ navigation/             Screen enum and navigation callback type
├─ data/                   Quote model, repository, settings, dispatcher,
│                          FavoritesRepository (collections), JournalRepository,
│                          BackupManager, StreakStore
├─ poster/                 QuotePoster renderer and gallery/share/wallpaper helpers
├─ scheduler/              QuoteScheduler and per-time NotificationScheduler
├─ widget/                 AppWidgetProvider, RemoteViews, themes, WidgetLayout,
│                          HijriDate, WidgetConfigActivity, WidgetUpdater
├─ receiver/               Alarm, daily-quote, widget action, boot/time receivers
├─ notification/           Silent notification channel
└─ ui/                     Home, Library, Settings, Saved, Journal, Search,
                           About, Wallpaper studio, Widget Studio and crop screens

app/src/main/assets/
├─ quotes.json              4,397 quotes
└─ hadiths.json             110 hadiths

tools/
├─ build_quotes.py         Reproducible quote-library builder
├─ curate_library.py       Deterministic quote curation and premium import
├─ premium_quotes.py       Verified 264-entry premium excerpt set
├─ build_hadiths.py        Reproducible curated hadith-library builder
├─ trusted_authors.py      Author quality gate
└─ plain_language.py       Hand-checked plain-language rewrites
```

---

<h2 align="center">🔐 Permissions & Privacy</h2>

<p align="center">
  <img src="https://img.shields.io/badge/No_Internet-Permission-green?style=flat-square" alt="No Internet Permission"/>
  <img src="https://img.shields.io/badge/No_Ads-brightgreen?style=flat-square" alt="No Ads"/>
  <img src="https://img.shields.io/badge/No_Tracking-brightgreen?style=flat-square" alt="No Tracking"/>
  <img src="https://img.shields.io/badge/No_Accounts-brightgreen?style=flat-square" alt="No Accounts"/>
</p>

- **No internet permission** — everything is local.
- **No accounts, no tracking, no ads.**
- All progress lives on your device. Backup/restore is via your own file picker.

---

<h2 align="center">🙏 Credits</h2>

- **Premium quotes:** Viktor E. Frankl, Pierre Hadot, Laozi, Robert Greene, Don Miguel Ruiz, Marcus Aurelius, Niccolò Machiavelli, Sun Tzu, Friedrich Nietzsche, Seneca, Albert Camus, Osamu Dazai.
- **Hadith collections:** Sahih al-Bukhari, Sahih Muslim, Riyad as-Salihin, Sunan Abu Dawud, Jami at-Tirmidhi, Sunan an-Nasa'i, Sunan Ibn Majah, Muwatta Malik.
- **Built with:** Kotlin, Jetpack Compose, Material 3, AndroidX.

---

<h2 align="center">📄 License</h2>

<p align="center">
  <img src="https://img.shields.io/badge/License-Private-brightgreen?style=flat-square" alt="Private License"/>
</p>

This project is for personal use. All rights reserved.

---

<div align="center">
  <img src="https://cdn.simpleicons.org/goodreads/377622" width="32" alt="footer icon"/>
  <p><b>A quiet reflection, every day.</b></p>
  <sub>Built with ❤️ and Kotlin by tbbrxz-cell</sub>
</div>
