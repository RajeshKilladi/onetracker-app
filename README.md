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
- **Work Blocks**: 150-minute structured Pomodoro focus timer (5 cycles totaling 120m Focus + 30m Rest) with pre-seeded OneT template, custom templates, foreground service, Dark Candy OLED focus canvas, burn-in protection, and dynamic screen wake lock.
- **Tasks** *(Dormant)*: Single-window task list (dormant/hidden from the navigation interface, with complete code, entities, and UI preserved for future revival).
- **Notes**: Standalone memos and context-linked notes (tied to a Job) with rich Markdown formatting, pinning, and color categorization.
- **Checklists**: Reusable, repeatable standard procedure checklists with batch reset capabilities and completion metrics.
- **About Me**: Developer profile and contact card with direct links to GitHub, LinkedIn, and email.

---

## ✨ Features

### 📋 1. Job Tracker
- **Unified Top Bar**:
  - **Search**: Instant full-text search across job titles, teams, and descriptions. Expands to a dedicated search bar on tap with one-click clear.
  - **Sort**: 4-way dropdown sort by *Deadline date*, *Last updated date*, *Creation date*, or *None*.
  - **Grouping**: Group jobs with dedicated headers, counters, and color indicators:
    - **Status Grouping**: Groups jobs in a prioritized workflow order:
      1. **In Progress** (Expanded by default)
      2. **On Hold** (Expanded by default)
      3. **Backlog** (Collapsed by default)
      4. **Completed** (Collapsed by default)
      - **Collapsible Headers**: Each status banner features an interactive expand/collapse toggle button (and clickable header banner) to quickly show or hide job items.
    - **None**: Ungrouped standard list view.
    - Grouping choices are persisted across app sessions via `SharedPreferences`.
  - **Smart Default Filter**: Job Tracker defaults to **All** jobs upon opening, allowing users to immediately see active work in the expanded *In Progress* and *On Hold* sections while keeping *Backlog* and *Completed* neatly collapsed.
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
- **Automated Status Transition & Audit Logging**:
  - **Inception Logging**: Creating any job automatically inserts an initial log entry (*"Issue has been created"*). If created directly in *On Hold* status, an additional log entry records the hold reason and pending-until date.
  - **Hold Reason & Date Capture**: Moving a job to **On Hold** (via the status dropdown, detail screen actions, or edit modal) prompts for a required **Hold Reason** and an optional **Pending Until (Hold Due Date)** calendar picker.
  - **Strict Transition Logging Matrix**:
    - **Backlog → In Progress**: Automatically creates **1 log entry** recording the status transition (*"Status changed from Backlog to In Progress"*).
    - **All Other Transitions** (Backlog to On Hold, Backlog to Completed, In Progress to On Hold, In Progress to Completed, On Hold to In Progress, Completed reopens, etc.): Automatically creates **TWO (2) log entries**:
      1. *Log Entry 1*: Captures the reason for moving to the new status (along with the hold due date if placing on hold).
      2. *Log Entry 2*: Captures the explicit status change details (*"Status changed from [Old] to [New]"*).
    - **Safe Transition Dialog**: Fully safe dialog lifecycle handling across all transitions with auto-focus error tolerance and live database invariant guarantees.
- **Deliverable Detail & Progress Logs**: Add dated daily progress entries (recording what was done and next steps), view blocker indicators, and inspect complete work history.
- **Dedicated Notes Tab**: Directly view, search, add, edit, pin, and manage notes linked specifically to a job.
- **Accidental Dismiss & Unsaved Changes Protection**: Dialogs for creating/editing jobs, tasks, checklists, notes, and progress logs prompt with a "Discard Changes?" confirmation if dismissed while containing unsaved data.
- **Color Accent Tags**: Color-code individual jobs for quick visual recognition.
- **Intra-Group Job Reordering & Priority Ranking**:
  - **Drag-and-Drop Reordering**: Reorder jobs intuitively within any status group (or in the ungrouped list) by long-pressing any job card/row or by dragging the dedicated drag handle icon on the card.
  - **Real-Time Visual & Haptic Feedback**: Smooth scale effect, elevation shadow, accent border highlight, and haptic feedback while dragging, with live positional preview in the list.
  - **Rank Badges**: Prominently displays the current priority order within the group (`#1`, `#2`, `#3`, etc.).
  - **Clean Options Menu**: Focused strictly on job management (Edit Job Details, Set/Clear Alarm or Reminder, Status transitions, and Delete) without redundant menu buttons.
  - **Persistent Ranks**: Custom order ranks are stored in the Room Database (`rank` column) and automatically preserved across app restarts and status movements.
- **Progress Log Recency Visual Indicator (24-Hour Sliding Window)**: Job cards (both in Detailed and Compact view) dynamically tint their background and borders based on log activity:
  - 🟢 **Very Light Green**: Updated within the last 24 hours (a full 24-hour rolling window from the last log entry).
  - 🟠 **Very Light Orange**: Most recent progress log recorded between 24 hours and 7 days ago.
  - 🔴 **Very Light Red**: No progress logs recorded in the last 7 days or no logs yet (attention required).
  - ⚪ **Standard Surface**: Completed jobs retain their neutral card appearance.

### ⏱️ 2. Work Blocks (Focus Timer)
- **150-Minute / 5-Cycle Structure**: Every Work Block strictly enforces a 150-minute total session composed of exactly 5 cycles totaling 120 minutes of Focus and 30 minutes of Rest.
- **Pre-Seeded OneT Template**: Ships with the standard OneT cadence:
  - *Cycle 1*: 24m Focus / 7m Rest
  - *Cycle 2*: 34m Focus / 7m Rest
  - *Cycle 3*: 24m Focus / 6m Rest
  - *Cycle 4*: 24m Focus / 10m Rest
  - *Cycle 5*: 14m Focus / 0m Rest (Session Finishes)
- **Custom Template Creator**: Create and edit custom 5-cycle templates with live balance validation (120m focus / 30m rest check meter) and unsaved changes confirmation.
- **Optional In-Progress Deliverable Linking**: Link active sessions to an existing Deliverable (strictly filtered to `IN_PROGRESS` status only; Backlog, On Hold, and Completed deliverables are excluded) for targeted focus tracking.
- **Dark Candy OLED Focus Canvas**:
  - Immersive near-black canvas (`#0D0D12`) accented with vivid magenta (`#FF2E88`) for Focus and cyan (`#2EE6FF`) for Rest.
  - **Left 5-Cycle Progression Rail**: Live visual badges showing cycle numbers (`1`..`5`) or green completed checkmarks (`✔`). Directly underneath each cycle badge, displays the exact cycle duration with a single clean vertical dividing line: Focus minutes in vivid theme Red/Magenta (`#FF2E88`) on the left and Rest minutes in Green (`#06D6A0`) on the right.
  - **Right Zone Countdown Display**: Monospace countdown with smooth interval indicators.
  - **2dp Straight Divider Lines**: Clean, theme-matched vertical and horizontal dividers separating the progress rail, timer canvas, and bottom controls.
  - **OLED Burn-In Prevention**: Smoothly repositions timer text every 60 seconds within safe bounds to preserve display longevity.
  - **Dynamic Screen Wake Lock**: Keeps screen awake while the timer is actively counting down, and restores normal screen timeout/locking when paused or awaiting acknowledgment.
- **Background Foreground Service**:
  - `WorkBlockTimerService` provides rock-solid background timing across app switches, notifications with interval progress, and pause/resume/stop actions.
- **Non-Auto-Advancing Acknowledgment**:
  - Pauses timer at `0:00` and sounds high-priority sound and vibration alerts, awaiting user confirmation before advancing to the next interval.
- **Metrics & History Dashboard**:
  - Seamlessly records both completed and abandoned (partial) sessions into history and deliverable logs with distinct status badges.
  - Automatically credits all actual logged focus time towards *Today's Focus*, *Weekly Focus*, *Total Focus*, and streak metrics.
  - Inspect complete historical session logs with cycle breakdown and deliverable associations.

### ⚡ 3. Tasks *(Dormant)*
- **Interface Status**: Dormant and hidden from the drawer navigation and linking interfaces, keeping the workspace centered purely on Deliverables, Focus Blocks, Notes, and Checklists.
- **Code Preservation**: 100% of underlying models, Room entities (`TaskEntity`), DAOs, `TaskRepository`, `TasksViewModel`, and `TasksScreen` are preserved intact in the repository for immediate revival whenever needed.
- **Feature Capabilities (Preserved)**:
  - Rapid task entry with due dates, times, and priority ratings.
  - Single-tap completion with strikethrough styling and state persistence.
  - Active and Completed filter views with revive functionality.
  - Linked notes integration.

### 📝 4. Notes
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

### 🔄 5. Reusable Checklists
- **Repeatable Workflows**: Designed for recurring routines (e.g., release deployments, onboarding, weekly audits).
- **Batch Reset**: One-tap reset to clear all checkmarks for the next cycle.
- **Live Progress Meters**: Visual progress indicators and item completion counts (`X / Y completed`).
- **Flexible Management**: Add, edit, or delete items within any checklist at any time.

### 👤 6. About Me
- **Profile Photo**: Displays portrait avatar with automatic fallback.
- **Connect Links**: Quick-launch buttons for LinkedIn, GitHub, and email with one-tap copy to clipboard and browser launch.
- **App Details**: Information on version and feature scope.

### 🎨 7. Branding & Experience
- **Custom Adaptive Icon**: Hand-drawn character artwork on pitch-black background with adaptive round/squircle launcher support.
- **Animated Splash Screen**: Fullscreen pitch-black entrance with gentle scale and fade animations, subtle floating motion, and tap-to-skip. Instant-bypass on alarm notifications.

---

## 🛠️ Tech Stack & Architecture

- **UI Framework**: [Jetpack Compose](https://developer.android.com/jetpack/compose) with Material Design 3 (M3).
- **Architecture**: MVVM (Model-View-ViewModel) with unidirectional data flow and repository pattern.
- **Concurrency & State**: Kotlin Coroutines & `StateFlow` / `collectAsStateWithLifecycle`.
- **Background Service**: Android Foreground Service (`WorkBlockTimerService`) with persistent notifications.
- **Local Persistence**: [Room Database](https://developer.android.com/training/data-storage/room) with SQLite (Database v4 with `WorkBlockTemplateEntity`, `TemplateCycleEntity`, `WorkBlockSessionEntity`, and `NoteEntity`), KSP, and reactive queries.
- **Design System**: Edge-to-edge layout support with dynamic Material 3 color palettes and Dark Candy OLED theme.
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
│   │   │   │   │   │   ├── AppDatabase.kt          # Room Database definition (v4)
│   │   │   │   │   │   ├── dao/                    # JobDao, TaskDao, ChecklistDao, NoteDao, WorkBlockDao
│   │   │   │   │   │   ├── model/                  # Job, Task, Checklist, Note, WorkBlock Entities & Enums
│   │   │   │   │   │   └── repository/             # JobRepository, TaskRepository, ChecklistRepository, NoteRepository, WorkBlockRepository
│   │   │   │   ├── service/
│   │   │   │   │   └── WorkBlockTimerService.kt    # Foreground service for countdown & notification management
│   │   │   │   ├── ui/
│   │   │   │   │   ├── navigation/                 # Navigation drawer items (Job Tracker, Work Blocks, Tasks, Notes, Checklists, About Me)
│   │   │   │   │   ├── screens/
│   │   │   │   │   │   ├── jobtracker/             # Job Tracker, Job Detail & Status Transitions (Timeline, Calendar, Blockers, Notes)
│   │   │   │   │   │   ├── workblocks/             # Work Blocks hub, Active Focus screen, Template editor, History & metrics
│   │   │   │   │   │   ├── tasks/                  # Tasks screen with linked note badges & editor dialog
│   │   │   │   │   │   ├── notes/                  # Notes screen, note cards, markdown formatter & editor dialog
│   │   │   │   │   │   ├── checklists/             # Checklist list & detail screens
│   │   │   │   │   │   └── about/                  # About Me profile screen
│   │   │   │   │   └── theme/                      # M3 Colors, Typography, Theme & Dark Candy Palettes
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

