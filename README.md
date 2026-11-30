# <p align=center>FeelFile v1.0
<p align=center><img width="100" alt="Icon" src="https://github.com/user-attachments/assets/3ce5b29f-c2e5-41e6-abc5-f381509d0aa4" /></p>

<p align=center>If you need to log your emotions because you suck at paying attention to them, then this will help you do that.</p>

<p align=center>
<img width="200" src="https://github.com/user-attachments/assets/72382d51-aff5-4007-a0ef-abf935c36616" />
</p>

## Features

### Emotion Logging ("File your Feels")
- **~100 Curated Emotions:** Organized into 3 categories — **30 Positive**, **20 Neutral**, and **50 Negative** — illustrated with bundled Microsoft Fluent 3D Emoji icons (MIT license).
- **Multi-Select Entries:** Log any combination of emotions in a single entry, saved in consistent catalog order.
- **Dual Sort Modes (Persisted):** Toggle between **Grouped** (similar emotions clustered into sub-groups separated by subtle theme-matched vertical dividers) and **Alphabetical** (A–Z within each category), with animated re-entry and saved preference across sessions.
- **Collapsible Categories (Persisted):** Collapse or expand Positive, Neutral, and Negative sections individually; your collapsed state is remembered automatically.
- **Contextual Action Bar:** Bottom **Clear** and **File Feels** actions appear automatically when one or more emotions are selected.

<p align=center><img width="200" src="https://github.com/user-attachments/assets/d2cfa487-26d5-420e-8de8-a3118979ff48" /></p>

### History & Entry Management ("View History")
- **Chronological Entry Log:** Newest-first list of logged entries with locale-aware date/time formatting (`MMM d, yyyy • h:mm a`), per-entry feel counts, and expandable cards displaying each emotion's icon, label, and category.
- **Swipeable Navigation:** Switch between **Entries** and **Trends** via the persistent tab bar or horizontal swipe gestures.
- **Edit Mode & Deletion:** Enter **Edit History** from the top-right overflow menu to reveal animated per-entry delete buttons and a floating **Finished Editing** button. Includes a delete confirmation dialog with a persisted **"Don't ask again"** option.

<p align=center><img width="200" src="https://github.com/user-attachments/assets/94d2cac2-4c38-4ca2-8bb2-d7c3d8c9794c" /></p>

### Live Mood Analytics ("Trends")
- **Customizable Time Windows:** Analyze entries over **1–4 Weeks** or **1–9999 Months** using unit filter chips, `+/-` steppers, or direct numeric input.
- **Overview Metrics:** Displays total entries, total feels logged, and average feels per entry for the selected timeframe.
- **Mood Balance & Ratios:** Stacked category distribution bar, category percentages, dominant category highlight, and **Positive:Negative** and **Positive:Neutral** ratios.
- **Emotion Frequency Breakdown:** Ranked list of logged emotions with counts, percentages, and visual distribution bars.
- **Monthly Activity Summary:** Entry and emotion counts grouped by month.

<p align=center><img width="200" src="https://github.com/user-attachments/assets/9d160238-0915-465e-8b31-f7b49e231a0c" /></p>

### Offline HTML Export
- **Self-Contained Reports:** Export history for any custom timeframe (**1–4 Weeks** or **1–9999 Months**) to a standalone, offline-readable `.html` file via Android's Storage Access Framework (SAF) file picker.
- **Custom Filenames:** Pre-filled date-stamped default (`FeelFile_History_yyyy-MM-dd.html`) with editable input, filename sanitization, and automatic `.html` suffix enforcement.
- **Structured Report Output:** Includes summary metadata, category badges, an emotion frequency table with distribution bars and entry percentages, and month-grouped entry cards (automatically omitting empty months).

<p align=center><img width="200" src="https://github.com/user-attachments/assets/d0c692db-130e-446e-a16f-a99cff543b01" /></p>

### Weekly Check-In Reminders ("Set Reminders")
- **Flexible Recurring Schedules:** Create multiple weekly reminders with multi-day Sun–Sat selectors, 12-hour hour/minute steppers, `:00` / `:15` / `:30` / `:45` quick presets, and AM/PM toggles.
- **Remembered Day Defaults:** Defaults to all 7 days selected and remembers your last day selection across sessions.
- **Individual Reminder Controls:** Toggle reminders on/off or delete them at any time.
- **Direct-to-Logging Notifications:** Tapping a reminder notification opens FeelFile directly to the **File your Feels** screen (on both cold and warm app launches).
- **Reliable Background Scheduling:** Uses native `AlarmManager` (exact alarms when permitted, with automatic fallback) and automatically reschedules enabled alarms after device reboots, time/timezone changes, app updates, or permission changes.
- **Permission Guidance:** Conditional banners for Android 13+ notification permissions and Android 12+ exact alarm permissions.

<p align=center><img width="200" src="https://github.com/user-attachments/assets/5f74ced6-e5fe-457e-8301-6a8e2dd6567a" /></p>

### Privacy, UI & Architecture
- **100% Local & Offline-First:** No accounts, no analytics, no internet access, and no third-party libraries. All logs, reminders, and settings are stored locally via native SQLite and `SharedPreferences`.
- **Material 3 & Edge-to-Edge Design:** Dynamic color support on Android 12+, automatic light/dark themes, unified translucent cards (`0.6f` alpha), animated screen transitions, and custom vector/canvas icons.
- **Ambient Swirl Background:** Performance-throttled (~25 FPS) animated 4-orb Lissajous background with light/dark muted palettes that automatically pauses during active scrolling/transitions and freezes when system animations are disabled.
- **Built-In Info & License Viewer:** Accessible **FeelFile Info** dialog on the home screen featuring app details, links, and an in-app viewer for the bundled Microsoft Fluent 3D Emoji MIT license.
- **Tech Stack:** Kotlin, Jetpack Compose, Material 3, strict MVVM architecture, Min SDK 29 (Android 10) / Target SDK 37.
