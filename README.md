# Stoic Daily 1.2.0

A native Android app for daily reflection: a curated library of Stoic wisdom and
authentic hadiths, a dark gold-and-ivory reading screen, a customizable
home-screen widget, and a quiet rotation through the day. Built for Android 16 /
One UI 9. 100% offline — no feeds, no ads, no tracking, no accounts.

## What is new in 1.2.0

- **Navigation drawer.** Slide-out sidebar from every screen header: Home,
  Quotes & Hadiths libraries, Saved, Journal, Search, Wallpaper Studio, Widget
  Studio, Settings, About.
- **Library browser.** Browse all 4,397 quotes and 110 hadiths with live
  Quotes / Hadiths / Both mode and per-category filters. Preview any reflection
  and read it on Home, save it, copy, share, or open it in the Wallpaper studio.
- **Curated library.** 4,397 quotes (4,133 legacy + 264 verified premium
  excerpts from 12 authors) and 110 authenticity-reviewed hadiths, all
  rewritten in plain language.
- **Saved collections.** Tap the heart to keep a reflection; group saved items
  into your own collections with create, rename and delete.
- **Personal journal.** Write your own reflections (280 characters), show one on
  the widget, or let them join the rotation.
- **Wallpaper studio.** Turn any reflection into a 1080-pixel poster (Story /
  Post / Square), eight palettes, optional Gregorian/Hijri date line, live
  preview. Save to Photos, share as image, or set as home/lock wallpaper.
- **Custom reminder times.** Up to eight `HH:mm` slots a day, each re-armed
  daily and independent of widget rotation. Test button included.
- **Backup & restore.** Export your journal and saved collections to JSON via the
  system file picker; restore merges by id (never overwrites newer writing).
- **Daily streak.** Consecutive reading days with a detail dialog (current /
  best / total / 14-day activity).
- **Eight widget themes.** Midnight, Ivory, Forest, Slate, Ocean, Aurora,
  Desert, Rose. Three layouts: Classic, Editorial, Minimal.
- **App shortcuts.** Long-press the launcher icon for My Journal, Wallpaper
  Studio and Saved.

## Library

- **4,397 offline quotes** in `app/src/main/assets/quotes.json` (version 4).
- **264 premium excerpts** from Viktor E. Frankl, Pierre Hadot, Laozi, Robert
  Greene, Don Miguel Ruiz, Marcus Aurelius, Niccolò Machiavelli, Sun Tzu,
  Friedrich Nietzsche, Seneca, Albert Camus and Osamu Dazai.
- **110 offline hadiths** in `app/src/main/assets/hadiths.json` (version 4),
  from eight collections (Sahih al-Bukhari, Sahih Muslim, Riyad as-Salihin,
  Sunan Abu Dawud, Jami at-Tirmidhi, Sunan an-Nasa'i, Sunan Ibn Majah, Muwatta
  Malik). Sahih/Hasan only, reflection-relevant, manually reviewed.
- **Fifteen categories:** Stoic, Motivation, Focus & Discipline, Learn Something
  New, Courage, Success, Happiness, Wisdom, Sadness & Healing, Tawakkul,
  Patience & Sabr, Gratitude, Hope & Mercy, Faith, Kindness.

## Widget and studio

- **Home-screen widget** (resizable 4×3 default) with a NEW button, save heart,
  EDIT button, optional author/category/Hijri labels, and auto-fit text that
  never clips at any size.
- **Widget Studio** — live 4×3 preview using the same auto-fit engine as the
  widget, Photo Picker background, pinch/drag crop, photo shade, text size,
  layout and theme pickers.
- **Settings** for content mode, rotation interval, categories, widget theme /
  layout / size, Hijri visibility, reading text size, notification times,
  journal rotation, backup/restore and reset.

## Rotation and reminders

- **10-minute auto-rotation** by default (configurable 5–60 min), using
  `AlarmManager` with exact alarms when granted, falling back otherwise. Runs in
  the background only when a widget is present.
- **Custom reminders** (off by default): up to eight `HH:mm` slots, each an
  exact alarm when allowed, re-armed daily, anchored on boot/time changes.

## Requirements

- JDK 17
- Android SDK platform 36 and build-tools 35.0.0 or newer
- Android 8.0 (API 26) or newer

## Build

```powershell
$env:JAVA_HOME = "C:\path\to\jdk-17"
$env:ANDROID_HOME = "C:\path\to\android-sdk"

.\gradlew.bat :app:assembleDebug :app:lintDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. A
ready-to-install copy is at `dist/StoicDaily-1.2.0-debug.apk`, with its
SHA-256 in `dist/SHA256SUMS.txt`.

Install on a connected device:

```powershell
adb install -r dist/StoicDaily-1.2.0-debug.apk
```

## Project layout

```
app/src/main/java/com/stoicdaily/app/
  MainActivity.kt              Compose host, navigation drawer and screen routing
  MainViewModel.kt             UI state, modes, favorites, streak, library browser
  navigation/                  Screen enum and navigation callback type
  data/                        Quote model, repository, settings, dispatcher,
                               FavoritesRepository (collections), JournalRepository,
                               BackupManager, StreakStore
  poster/                      QuotePoster renderer and gallery/share/wallpaper
                               helpers
  scheduler/                   QuoteScheduler and per-time NotificationScheduler
  widget/                      AppWidgetProvider, RemoteViews, themes,
                               WidgetLayout, HijriDate, WidgetConfigActivity
                               and WidgetUpdater
  receiver/                    Alarm, daily-quote, widget action, boot/time receivers
  notification/                Silent notification channel
  ui/                          Home, Library, Settings, Saved, Journal, Search,
                               About, Wallpaper studio, Widget Studio and crop
                               screens; QuoteShare helpers
  ui/theme/                    Colors, type, shapes
app/src/main/assets/quotes.json
app/src/main/assets/hadiths.json
app/src/main/res/layout/widget_quote.xml
tools/build_quotes.py          Reproducible quote-library builder
tools/curate_library.py        Deterministic quote curation and premium import
tools/premium_quotes.py        Verified 264-entry premium excerpt set
tools/build_hadiths.py         Reproducible curated hadith-library builder
tools/trusted_authors.py       Author quality gate
```

## Adding the widget

1. Long-press an empty area of the home screen → Widgets → Stoic Daily.
2. Resize the widget to fit. Use the **NEW** button for another reflection, or
   the heart to save the current one.
3. Tap **EDIT** (or long-press → Edit) to open Widget Studio. On One UI the
   studio is the widget's reconfiguration activity, so resizing and
   reconfiguring keep the same widget id.
4. Choose a palette or **CHOOSE PHOTO**, set **PHOTO SHADE**, **TEXT SIZE** and
   the **Classic / Editorial / Minimal** layout, then tap **DONE**.
