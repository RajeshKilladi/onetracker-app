# One Tracker 📱

A modern, offline-first personal productivity and work-management Android application built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **Room Database**.

[![Android](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Material 3](https://img.shields.io/badge/Design-Material%203-7B1FA2?logo=materialdesign&logoColor=white)](https://m3.material.io/)
[![Room DB](https://img.shields.io/badge/Storage-Room%20DB-FFA000?logo=sqlite&logoColor=white)](https://developer.android.com/training/data-storage/room)

---

## 🌟 Overview

**One Tracker** brings together your deliverables, daily tasks, notes, repeatable procedures, and progress logs into a unified, focused workspace:
- **Job Tracker**: Track complex deliverables and projects, log daily progress notes, manage blockers, monitor deadlines, and sort/filter with a single compact top bar.
- **Tasks**: Quick-capture board for action items, due dates, priority ratings, linked notes, and immediate completion tracking.
- **Notes**: Standalone memos and context-linked notes (tied to a Job or Task) with rich Markdown formatting, pinning, and color categorization.
- **Checklists**: Reusable, repeatable standard procedure checklists with batch reset capabilities and completion metrics.
- **About Me**: Developer profile and contact card with direct links to GitHub, LinkedIn, and email.

---

## ✨ Features

### 📋 1. Job Tracker
- **Unified Top Bar**:
  - **Search**: Instant full-text search across job titles, teams, and descriptions. Expands to a dedicated search bar on tap with one-click clear.
  - **Sort**: 4-way dropdown sort by *Deadline date*, *Last updated date*, *Creation date*, or *None*.
  - **Grouping**: Group jobs with dedicated headers, counters, and color indicators:
    - **Priority Grouping (Default)**: Automatically partitions jobs into *High Priority*, *Medium Priority*, and *Low Priority* sections with colored header badges.
    - **Status Grouping**: Groups jobs by workflow status (*In Progress*, *Blocked*, *Completed*, *On Hold*).
    - **None**: Ungrouped standard list view.
    - Grouping choices are persisted across app sessions via `SharedPreferences`.
  - **Smart Default Filter**: Job Tracker defaults to **In Progress** jobs upon opening to keep the focus purely on active deliverables while hiding completed/archived jobs until explicitly requested.
  - **View Mode Switch**: Toggle button positioned adjacent to Sort/Group allowing seamless switching between:
    - **Detailed View**: Rich project cards displaying descriptions, status badges, priority chips, target dates, latest log summaries, blocker alerts, and log count chips.
    - **Compact View**: High-density title-only list showing job names and subtle status pills, allowing 8–10+ jobs to be visible at once.
  - **Active Filter / Sort / Group Indicator Bar**: Interactive pill row showing active filters, sorts, and grouping criteria with one-tap dismissal chips.
  - **Status Filter Bar**: Compact status overview showing live color-coded counts:
    - **Total Jobs** (Orange, clickable to view all jobs)
    - **In Progress** (Blue, max 99, clickable to filter)
    - **Blocked** (Red, max 99, clickable to filter)
    - **Completed** (Green, max 999, clickable to filter)
  - **1-Second Long-Press Gesture**: Long-pressing (1+ second) on any status count expands the full labeled metrics overview card with overflow indicators.
  - **Single-Tap Toggle**: Tap any status count to filter by that status; tap again to toggle off and return to the normal list.
- **Deliverable Detail & Progress Logs**: Add dated daily progress entries, track blockers and impediments, record next steps, and inspect complete work history.
- **Dedicated Notes Tab**: Directly view, search, add, edit, pin, and manage notes linked specifically to a job.
- **Accidental Dismiss & Unsaved Changes Protection**: Dialogs for creating/editing jobs, tasks, checklists, notes, and progress logs prompt with a "Discard Changes?" confirmation if dismissed while containing unsaved data.
- **Color Accent Tags**: Color-code individual jobs for quick visual recognition.

### ⚡ 2. Tasks
- **Rapid Task Entry**: Add new tasks with due dates, times, and notes in seconds.
- **Single-Tap Completion**: Instant check-off with strikethrough styling and responsive state persistence.
- **Filter Views**: Switch smoothly between *Active* and *Completed* tasks with revive functionality.
- **Linked Notes Integration**: View linked notes count badge directly on task cards, and quickly add or review linked notes inside the task editor dialog.

### 📝 3. Notes (New)
- **Flexible Scope**:
  - **Standalone Notes**: Independent notes for quick ideas, drafts, or general documentation.
  - **Linked Notes**: Attach notes directly to **ONE Job** OR **ONE Task** (enforced mutually exclusive linking).
- **Rich Markdown Formatting**: Supports basic Markdown styling with live rendering in cards and editor preview:
  - **Bold** (`**text**`), *Italic* (`*text*`), and bullet lists (`- item` or `* item`).
  - Formatting toolbar in the editor with quick-insert actions for Bold, Italic, Bullets, and Numbered items.
- **Organization & Filtering**:
  - **Pinning**: Pin critical notes to keep them anchored at the top of the list with a dedicated pin icon.
  - **Filter Chips**: Filter seamlessly by *All*, *Pinned*, *Standalone*, *Linked to Job*, or *Linked to Task*.
  - **Sort Options**: Sort notes by *Last Updated*, *Creation Date*, or *Title (A-Z)*.
  - **Instant Search**: Real-time search across note titles and body content.
  - **Direct Navigation**: Tap the linked Job or Task badge on any note card to jump directly to that deliverable or task screen.
- **Color Categorization**: 6 distinct color tags to visually classify notes.

### 🔄 4. Reusable Checklists
- **Repeatable Workflows**: Designed for recurring routines (e.g., release deployments, onboarding, weekly audits).
- **Batch Reset**: One-tap reset to clear all checkmarks for the next cycle.
- **Live Progress Meters**: Visual progress indicators and item completion counts (`X / Y completed`).
- **Flexible Management**: Add, edit, or delete items within any checklist at any time.

### 👤 5. About Me
- **Profile Photo**: Displays portrait avatar with automatic fallback.
- **Connect Links**: Quick-launch buttons for LinkedIn, GitHub, and email with one-tap copy to clipboard and browser launch.
- **App Details**: Information on version and feature scope.

---

## 🛠️ Tech Stack & Architecture

- **UI Framework**: [Jetpack Compose](https://developer.android.com/jetpack/compose) with Material Design 3 (M3).
- **Architecture**: MVVM (Model-View-ViewModel) with unidirectional data flow and repository pattern.
- **Concurrency & State**: Kotlin Coroutines & `StateFlow` / `collectAsStateWithLifecycle`.
- **Local Persistence**: [Room Database](https://developer.android.com/training/data-storage/room) with SQLite (Database v3 with `NoteEntity`), Kotlin Symbol Processing (KSP), and reactive queries.
- **Design System**: Edge-to-edge layout support with dynamic Material 3 color palettes and typography.
- **Testing**: Local JVM unit and integration testing via **Robolectric** and screenshot testing via **Roborazzi**.

---

## 📂 Project Structure

```
OneTracker/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/example/
│   │   │   │   ├── data/
│   │   │   │   │   ├── local/
│   │   │   │   │   │   ├── AppDatabase.kt          # Room Database definition (v3)
│   │   │   │   │   │   ├── dao/                    # JobDao, TaskDao, ChecklistDao, NoteDao
│   │   │   │   │   │   ├── model/                  # Job, Task, Checklist, Note Entities & Enums
│   │   │   │   │   │   └── repository/             # JobRepository, TaskRepository, ChecklistRepository, NoteRepository
│   │   │   │   ├── ui/
│   │   │   │   │   ├── navigation/                 # Navigation drawer items (Job Tracker, Tasks, Notes, Checklists, About Me)
│   │   │   │   │   ├── screens/
│   │   │   │   │   │   ├── jobtracker/             # Job Tracker & Job Detail screens (Timeline, Calendar, Blockers, Notes)
│   │   │   │   │   │   ├── tasks/                  # Tasks screen with linked note badges & editor dialog
│   │   │   │   │   │   ├── notes/                  # Notes screen, note cards, markdown formatter & editor dialog
│   │   │   │   │   │   ├── checklists/             # Checklist list & detail screens
│   │   │   │   │   │   └── about/                  # About Me profile screen
│   │   │   │   │   └── theme/                      # M3 Colors, Typography, Theme
│   │   │   │   └── MainActivity.kt                 # Root activity & drawer navigation
│   │   │   └── res/
│   │   │       ├── drawable/                       # Vectors, app icons & profile image
│   │   │       └── values/                         # Strings, colors, themes
│   │   └── test/                                   # Unit & Robolectric tests
│   └── build.gradle.kts
├── gradle/
│   └── libs.versions.toml                          # Version Catalog
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

---

## 🚀 Getting Started

### Prerequisites
- **Android Studio**: Android Studio Ladybug (2024.2.1+) or newer recommended.
- **JDK**: Java 17 or Java 21.
- **Android SDK**: Min SDK 24 (Android 7.0), Target SDK 36.

### Build & Run
1. **Clone the repository:**
   ```bash
   git clone https://github.com/RajeshKilladi/one-tracker.git
   cd one-tracker
   ```
2. **Open in Android Studio:**
   Select **File > Open** and choose the cloned project root.
3. **Sync Gradle:**
   Allow Gradle to download dependencies and sync the project.
4. **Run on Device or Emulator:**
   Select your target emulator or physical device and click **Run** (or `Shift + F10`).

### Running Tests
To run local unit and Robolectric tests:
```bash
./gradlew testDebugUnitTest
```

---

## 📄 License

This project is licensed under the [MIT License](LICENSE) - see the LICENSE file for details.

