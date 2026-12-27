<h1 align="center">
  <img width="100" alt="Icon" src="https://github.com/user-attachments/assets/c6cd565c-a396-4dca-9bd7-229f9e836870" />
  FeelFile
</h1>

<p align=center>A highly polished and feature-rich journal to log and monitor your daily moods.<br>If you need to log your emotions because you suck at paying attention to them in some way then this app will help you do that.<br><br>⭐If you like it give it a star so I can enter "Appreciated" in my FeelFile later tonight.</p>

<p align=center>
<img width="200" src="https://github.com/user-attachments/assets/7f36391c-b781-4959-8fbf-bd31e0de8864" />
</p>

## Features

### Emotion Logging ("File your Feels")
- **100+ Curated Emotions:** Organized into 3 categories — **30 Positive**, **20 Neutral**, and **50 Negative** — illustrated with bundled Microsoft Fluent 3D Emoji icons (MIT license).
- **Custom Emotions:** Add any emotion you want! With over 350 built-in emotes to match your feeling.
- **Multi-Select Entries:** Select as many emotions as you want for any entry. Record everything you feel.
- **Dual Sort Modes:** Toggle between **Grouped** (similar emotions clumped together and separated by dividers) and **Alphabetical** (A–Z within each category).

<p align=center><img width="200" src="https://github.com/user-attachments/assets/7d396dea-cfbf-4e8d-a844-5c76b02c9a73" />&nbsp;&nbsp;&nbsp;&nbsp;<img width="200" src="https://github.com/user-attachments/assets/7851d380-bf67-4130-8c4a-27bc43a7ab1d" /></p>

### Trends & Entry Management "Your FeelFile" 
- **Customizable Time Windows:** Adjust the timeframe that's being displayed so you can zero in on your ups and downs
- **Overview Metrics:** General information about your entries
- **Mood Balance & Ratios:** This section shows your mood trends in various ways to help gain perspective
- **Emotion Frequency Breakdown:** Keep track of how often you're feeling what
- **Feelings Not Felt:** Sometimes, knowing what you're *not* feeling can be even more useful than dwelling on what you *are*.
- **Chronological Entry Log:** Newest-first list of logged entries with locale-aware date/time formatting (`MMM d, yyyy • h:mm a`), per-entry feel counts, and expandable cards displaying each emotion's icon, label, and category.
- **Edit Mode & Deletion:** If you want to forget an entry entirely, delete it from the record. It never happened. 

<p align=center><img width="200" src="https://github.com/user-attachments/assets/9af40358-af5b-4a58-8248-3eec40aaf657" />&nbsp;&nbsp;<img width="200" src="https://github.com/user-attachments/assets/204d2925-39e9-4733-aa08-e53802ed8182" />&nbsp;&nbsp;<img width="200" src="https://github.com/user-attachments/assets/e14a2434-2aa6-437f-be1a-cdfe3f8576ed" /></p>

### Offline HTML Export & Import
- **Self-Contained Reports:** Export history for any custom timeframe (**1–4 Weeks** or **1–9999 Months**) to a standalone, offline-readable `.html` file via Android's Storage Access Framework (SAF) file picker. `.html` was chosen because anyone can view it on any device with no software other than an internet browser, so you can easily send it to mental health professionals or anyone else. If other formats would be useful, let me know.
- **Custom Filenames:** Pre-filled date-stamped default (`FeelFile_History_yyyy-MM-dd.html`) with editable input, filename sanitization, and automatic `.html` suffix enforcement
- **Structured Report Output:** Includes summary, category badges, an emotion frequency table with distribution bars and entry percentages, and month-grouped entry cards
- **Export Options:** Select either `.pdf` or `.html` to export your entries to a shareable, viewable, or printable format
- Import your exported `.html` files to combine, restore, or transfer your entries

<p align=center><img width="200" src="https://github.com/user-attachments/assets/954958c0-d94d-4e9d-9968-a0b9c63e06ec" /></p>

### Check-In Reminders ("Set Reminders")
- **Flexible Recurring Schedules:** Create multiple weekly reminders with multi-day Sun–Sat selectors, 12-hour hour/minute steppers, `:00` / `:15` / `:30` / `:45` quick presets, and AM/PM toggles.
- **Individual Reminder Controls:** Toggle reminders on/off or delete them
- **Direct-to-Logging Notifications:** Tapping a reminder notification opens FeelFile directly to the **File your Feels** screen
- **Reliable Background Scheduling:** Uses native `AlarmManager` (exact alarms when permitted, with automatic fallback) and automatically reschedules enabled alarms after device reboots, time/timezone changes, app updates, or permission changes.
- **Permission Guidance:** Presents conditional banners for Android 13+ notification permissions and Android 12+ exact alarm permissions.

<p align=center><img width="200" src="https://github.com/user-attachments/assets/170801e3-4809-4b53-ad6c-078d055bb4a5" /></p>

### Privacy, UI & Architecture
- **100% Local & Offline-First:** No accounts, no analytics, and no third-party libraries. All logs, reminders, and settings are stored locally via native SQLite and `SharedPreferences`. The F-Droid flavor requests no internet permission; the GitHub flavor uses `INTERNET` solely for rate-limited GitHub Releases update checks.
- **Material 3 & Edge-to-Edge Design:** Dynamic color support on Android 12+, automatic light/dark themes, unified translucent cards (`0.6f` alpha), animated screen transitions, and custom vector/canvas icons.
- **Ambient Swirl Background:** Performance-throttled (~25 FPS) animated 4-orb Lissajous background with light/dark muted palettes that automatically pauses during active scrolling/transitions and freezes when system animations are disabled.
- **Built-In Info & License Viewer:** Accessible **FeelFile Info** dialog on the home screen featuring app details, links, and an in-app viewer for the bundled Microsoft Fluent 3D Emoji MIT license.
- **Tech Stack:** Kotlin, Jetpack Compose, Material 3, strict MVVM architecture, Min SDK 29 (Android 10) / Target SDK 37.

## Installation
- Android 10 and up is required
- Navigate to the releases page [here](https://github.com/crustyoldhuman/FeelFile/releases) and click the newest release at the top.
- Download the `.apk` from the Assets attached below the release message, and run the `.apk` on your android device and follow the instructions on screen.<br>
*Note:* You must enable installation from unknown sources for whatever app you're using to open the `.apk` file. Your phone should give you a message, if not, the information how to enable unknown installation sources is easily searchable.

<img width="150" src="https://github.com/user-attachments/assets/2b85cd2f-a45a-46b7-abca-a2f5d06271ba" /> ***F-Droid Listing pending!*** Apparently F-droid doesn't accept new apps. I ask for an exception since the app is finished, but I'm not keeping my hopes up cuz I never win anything. 

## Building from Source

Requirements: JDK 11+ and Android SDK (API 37).

```bash
# Build the F-Droid flavor (no internet permission or update checker)
./gradlew assembleFdroidRelease

# Build the GitHub flavor (includes GitHub Releases update checker)
./gradlew assembleGithubRelease
```

## License

FeelFile is licensed under the [GNU General Public License v3.0](LICENSE) (`GPL-3.0-only`).

### Assets & Third-Party Licenses
- **Microsoft Fluent 3D Emoji** (`app/src/main/res/drawable-nodpi/emo_*.webp`): Licensed under the MIT License. See [`FLUENT_EMOJI_LICENSE.txt`](app/src/main/assets/FLUENT_EMOJI_LICENSE.txt).
- **Filing Tone Audio** (`app/src/main/assets/FileTone.wav`): Original work by the author, licensed under `GPL-3.0-only`.

## Other Apps by crustyoldhuman

<h3><p align=center>ReadyRadar</h3></p>
Android app. ReadyRadar is a highly optimized and smooth national and local radar app that gets your the information you want right away. It's always ready to give you the radar.

  * GitHub: https://github.com/crustyoldhuman/ReadyRadar
    
<p align=center><img width="150" src="https://github.com/user-attachments/assets/b84d945c-52f9-48f1-bf42-5ec04d677f0c" /></p>

<h3><p align=center>SkyPeek</h3></p>
Windows 10/11. A fully featured, compact, efficient, and privacy-respecting weather app that lives right in your Windows system tray.

  * GitHub: https://github.com/crustyoldhuman/SkyPeek
  * Microsoft Store: https://apps.microsoft.com/detail/9pk6cb35bsgd

<p align=center><img height="175" src="https://github.com/user-attachments/assets/9988126a-3bcc-48c0-ad01-afd7648da16e" /></p>

<h3><p align=center>ProperDim</h3></p>
Windows 10/11. A tiny-but-mighty Windows screen brightness management and automation utility for non-DDC screens (HD TVs, janky monitors, etc.) with a scheduler, hotkeys, and custom minimum brightness.

  * GitHub: https://github.com/crustyoldhuman/ProperDim
  * Microsoft Store: https://apps.microsoft.com/detail/9p4lhj799hxm

<p align=center><img height="175" src="https://github.com/user-attachments/assets/347adefa-d289-4479-887b-3b9f50ac7bb7" /></p>

<h3><p align=center>Rapt Video Player</h3></p>
Windows 10/11. A lightweight video player for Windows and the web.

  * GitHub: https://github.com/crustyoldhuman/Rapt
  * Microsoft Store: https://apps.microsoft.com/detail/9P074TF9RTJ2
  * Try in Browser: https://crustyoldhuman.github.io/Rapt/RaptVideoPlayer.html

<p align=center><img height="175" src="https://github.com/user-attachments/assets/7dcf7c16-474f-4229-a1db-9499117c6a31" /></p>

---
*FeelFile was created with love by [crustyoldhuman](https://github.com/crustyoldhuman)*
