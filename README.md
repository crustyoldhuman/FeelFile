<h1 align="center">
  <img width="100" alt="Icon" src="https://github.com/user-attachments/assets/ac28a9ef-8bd2-45a1-9b25-8940b406b73e" />
  FeelFile v1.1
</h1>

<p align=center>If you need to log your emotions because you suck at paying attention to them, then this will help you do that.</p>

<p align=center>
<img width="200" src="https://github.com/user-attachments/assets/117b005e-cdd4-4ada-b932-e61e5a9c5ccb" />
</p>

## Features

### Emotion Logging ("File your Feels")
- **~100 Curated Emotions:** Organized into 3 categories — **30 Positive**, **20 Neutral**, and **50 Negative** — illustrated with bundled Microsoft Fluent 3D Emoji icons (MIT license).
- **Multi-Select Entries:** Select as many emotions as you want for any entry. Record everything you feel.
- **Dual Sort Modes:** Toggle between **Grouped** (similar emotions clumped together and separated by dividers) and **Alphabetical** (A–Z within each category), with "falling up" animated entry and saved preference across sessions.
- **Collapsible Categories (Persisted):** If you had nothing but a bad day, just hide those pesky positive emotions entirely. Or vice-versa. 

<p align=center><img width="200" src="https://github.com/user-attachments/assets/d2cfa487-26d5-420e-8de8-a3118979ff48" /></p>

### History & Entry Management ("View your Files")
- **Chronological Entry Log:** Newest-first list of logged entries with locale-aware date/time formatting (`MMM d, yyyy • h:mm a`), per-entry feel counts, and expandable cards displaying each emotion's icon, label, and category.
- **Edit Mode & Deletion:** If you want to forget an entry entirely, delete it from the record. It never happened. 

<p align=center><img width="200" src="https://github.com/user-attachments/assets/94d2cac2-4c38-4ca2-8bb2-d7c3d8c9794c" /></p>

### Live Mood Analytics ("Trends")
- **Customizable Time Windows:** Adjust the timeframe that's being displayed so you can zero in on your ups and downs
- **Overview Metrics:** General information about your entries
- **Mood Balance & Ratios:** This section shows your mood trends in various ways to help gain perspective
- **Emotion Frequency Breakdown:** Keep track of how often you're feeling what

<p align=center><img width="200" src="https://github.com/user-attachments/assets/9d160238-0915-465e-8b31-f7b49e231a0c" /></p>

### Offline HTML Export
- **Self-Contained Reports:** Export history for any custom timeframe (**1–4 Weeks** or **1–9999 Months**) to a standalone, offline-readable `.html` file via Android's Storage Access Framework (SAF) file picker. `.html` was chosen because anyone can view it on any device with no software other than an internet browser. If other formats would be useful, let me know
- **Custom Filenames:** Pre-filled date-stamped default (`FeelFile_History_yyyy-MM-dd.html`) with editable input, filename sanitization, and automatic `.html` suffix enforcement
- **Structured Report Output:** Includes summary, category badges, an emotion frequency table with distribution bars and entry percentages, and month-grouped entry cards

<p align=center><img width="200" src="https://github.com/user-attachments/assets/d0c692db-130e-446e-a16f-a99cff543b01" /></p>

### Weekly Check-In Reminders ("Set Reminders")
- **Flexible Recurring Schedules:** Create multiple weekly reminders with multi-day Sun–Sat selectors, 12-hour hour/minute steppers, `:00` / `:15` / `:30` / `:45` quick presets, and AM/PM toggles.
- **Remembered Day Defaults:** Defaults to all 7 days selected and remembers your last day selection across sessions.
- **Individual Reminder Controls:** Toggle reminders on/off or delete them
- **Direct-to-Logging Notifications:** Tapping a reminder notification opens FeelFile directly to the **File your Feels** screen
- **Reliable Background Scheduling:** Uses native `AlarmManager` (exact alarms when permitted, with automatic fallback) and automatically reschedules enabled alarms after device reboots, time/timezone changes, app updates, or permission changes.
- **Permission Guidance:** Presents conditional banners for Android 13+ notification permissions and Android 12+ exact alarm permissions.

<p align=center><img width="200" src="https://github.com/user-attachments/assets/5f74ced6-e5fe-457e-8301-6a8e2dd6567a" /></p>

### Privacy, UI & Architecture
- **100% Local & Offline-First:** No accounts, no analytics, no internet access, and no third-party libraries. All logs, reminders, and settings are stored locally via native SQLite and `SharedPreferences`.
- **Material 3 & Edge-to-Edge Design:** Dynamic color support on Android 12+, automatic light/dark themes, unified translucent cards (`0.6f` alpha), animated screen transitions, and custom vector/canvas icons.
- **Ambient Swirl Background:** Performance-throttled (~25 FPS) animated 4-orb Lissajous background with light/dark muted palettes that automatically pauses during active scrolling/transitions and freezes when system animations are disabled.
- **Built-In Info & License Viewer:** Accessible **FeelFile Info** dialog on the home screen featuring app details, links, and an in-app viewer for the bundled Microsoft Fluent 3D Emoji MIT license.
- **Tech Stack:** Kotlin, Jetpack Compose, Material 3, strict MVVM architecture, Min SDK 29 (Android 10) / Target SDK 37.
