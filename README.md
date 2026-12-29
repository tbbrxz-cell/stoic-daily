<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0+-green?style=for-the-badge&logo=android" alt="Android 8.0+"/>
  <img src="https://img.shields.io/badge/Kotlin-1.9.24-blue?style=for-the-badge&logo=kotlin" alt="Kotlin"/>
  <img src="https://img.shields.io/badge/Jetpack%20Compose-1.6.8-blue?style=for-the-badge&logo=jetpackcompose" alt="Jetpack Compose"/>
  <img src="https://img.shields.io/badge/Gradle-8.7-orange?style=for-the-badge&logo=gradle" alt="Gradle"/>
  <img src="https://img.shields.io/badge/Version-1.2.0-brightgreen?style=for-the-badge" alt="Version"/>
  <img src="https://img.shields.io/badge/Offline-First-red?style=for-the-badge" alt="Offline First"/>
</p>

<h1 align="center">Stoic Daily 1.2.0</h1>

<p align="center">
  <b>A native Android app for daily reflection</b> — a curated library of Stoic wisdom<br/>
  and authentic hadiths, a dark gold-and-ivory reading screen, a customizable<br/>
  home-screen widget, and a quiet rotation through the day.
</p>

<p align="center">
  <b>100% offline — no feeds, no ads, no tracking, no accounts.</b> Built for Android 16 / One UI 9.
</p>

---

## 🎯 What's New in 1.2.0

- 🗂️ **Navigation drawer** — slide-out sidebar from every screen header: Home, Quotes & Hadiths libraries, Saved, Journal, Search, Wallpaper Studio, Widget Studio, Settings, About.
- 📚 **Library browser** — browse all 4,397 quotes and 110 hadiths with live Quotes / Hadiths / Both mode and per-category filters.
- 💎 **Curated library** — 4,397 quotes (4,133 legacy + 264 verified premium excerpts from 12 authors) and 110 authenticity-reviewed hadiths, all rewritten in plain language.
- ❤️ **Saved collections** — tap the heart to keep a reflection; group saved items into your own collections with create, rename, delete.
- 📓 **Personal journal** — write your own reflections (280 characters), show one on the widget, or let them join the rotation.
- 🖼️ **Wallpaper studio** — turn any reflection into a 1080-pixel poster (Story / Post / Square), eight palettes, optional Gregorian/Hijri date line, live preview.
- ⏰ **Custom reminder times** — up to eight `HH:mm` slots a day, each re-armed daily and independent of widget rotation.
- 💾 **Backup & restore** — export journal and saved collections to JSON via the system file picker; restore merges by id.
- 🔥 **Daily streak** — consecutive reading days with detail dialog (current / best / total / 14-day activity).
- 🎨 **Eight widget themes** — Midnight, Ivory, Forest, Slate, Ocean, Aurora, Desert, Rose. Three layouts: Classic, Editorial, Minimal.
- 🔖 **App shortcuts** — long-press the launcher icon for My Journal, Wallpaper Studio and Saved.

---

## 📚 Library

| Content | Count | Source |
|---------|-------|--------|
| Quotes | **4,397** | `app/src/main/assets/quotes.json` (version 4) |
| Premium excerpts | **264** | From 12 authors (Frankl, Hadot, Laozi, Greene, Ruiz, Aurelius, Machiavelli, Sun Tzu, Nietzsche, Seneca, Camus, Dazai) |
| Hadiths | **110** | `app/src/main/assets/hadiths.json` (version 4), from 8 collections |

**Fifteen categories:** Stoic, Motivation, Focus & Discipline, Learn Something New, Courage, Success, Happiness, Wisdom, Sadness & Healing, Tawakkul, Patience & Sabr, Gratitude, Hope & Mercy, Faith, Kindness.

---

## 📱 Widget & Studio

| Feature | Description |
|---------|-------------|
| 🏠 **Home-screen widget** | Resizable 4×3 default with NEW button, save heart, EDIT button, optional author/category/Hijri labels, auto-fit text |
| 🎨 **Widget Studio** | Live 4×3 preview using the same auto-fit engine — Photo Picker background, pinch/drag crop, photo shade, text size, layout & theme pickers |
| ⚙️ **Settings** | Content mode, rotation interval, categories, widget theme/layout/size, Hijri visibility, reading text size, notification times, journal rotation |

---

## 🔄 Rotation & Reminders

- **10-minute auto-rotation** by default (configurable 5–60 min), using `AlarmManager` with exact alarms when granted.
- **Custom reminders** (off by default): up to eight `HH:mm` slots, each an exact alarm, re-armed daily, anchored on boot/time changes.

---

## 🛠️ Build

Requires **JDK 17**, **Android SDK platform 36**, **build-tools 35.0.0+**.

```powershell
$env:JAVA_HOME = "C:\path\to\jdk-17"
$env:ANDROID_HOME = "C:\path\to\android-sdk"

.\gradlew.bat :app:assembleDebug :app:lintDebug
```

**Debug APK:** `app/build/outputs/apk/debug/app-debug.apk`

**Ready-to-install:** `dist/StoicDaily-1.2.0-debug.apk` (SHA-256 in `dist/SHA256SUMS.txt`)

Install on a connected device:

```powershell
adb install -r dist/StoicDaily-1.2.0-debug.apk
```

---

## 📁 Project Structure

```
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
app/src/main/assets/quotes.json      4,397 quotes
app/src/main/assets/hadiths.json     110 hadiths
tools/build_quotes.py      Reproducible quote-library builder
tools/curate_library.py    Deterministic quote curation and premium import
tools/premium_quotes.py    Verified 264-entry premium excerpt set
tools/build_hadiths.py     Reproducible curated hadith-library builder
tools/trusted_authors.py   Author quality gate
```

---

## 📱 Adding the Widget

1. **Long-press** an empty area of the home screen → Widgets → Stoic Daily.
2. **Resize** the widget to fit. Use the **NEW** button for another reflection, or the heart to save the current one.
3. Tap **EDIT** (or long-press → Edit) to open Widget Studio. On One UI the studio is the widget's reconfiguration activity.
4. Choose a palette or **CHOOSE PHOTO**, set **PHOTO SHADE**, **TEXT SIZE** and the **Classic / Editorial / Minimal** layout, then tap **DONE**.

---

## 🔐 Permissions & Privacy

- **No internet permission** — everything is local.
- **No accounts, no tracking, no ads.**
- All progress lives on your device. Backup/restore is via your own file picker.

---

<p align="center">
  <b>Built with Kotlin, Jetpack Compose, Material 3, AndroidX.</b>
</p>
