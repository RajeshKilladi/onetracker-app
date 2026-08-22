# One Tracker 📱

A modern, offline-first personal productivity and work-management Android application built with **Jetpack Compose**, **Material 3**, and **Room Database**.

[![Android](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Material 3](https://img.shields.io/badge/Design-Material%203-7B1FA2?logo=materialdesign&logoColor=white)](https://m3.material.io/)
[![Room DB](https://img.shields.io/badge/Storage-Room%20DB-FFA000?logo=sqlite&logoColor=white)](https://developer.android.com/training/data-storage/room)

---

## 🌟 Overview

**One Tracker** brings together your deliverables, daily tasks, and repeatable workflows into a unified, clean interface:
- **Job Tracker**: Manage complex deliverables, track milestones, log progress updates, record blockers, and monitor timelines.
- **Tasks**: Quick-capture board for action items, due dates, priority labels, and immediate completion tracking.
- **Checklists**: Reusable, repeatable standard procedure checklists with batch reset capabilities and completion metrics.
- **About Me**: A profile and contact hub with bio, skill highlights, and direct social/email links.

---

## ✨ Features

### 📋 1. Job Tracker
- **Deliverable Management**: Track ongoing projects and work items with custom priority flags (*Low*, *Medium*, *High*, *Urgent*) and statuses (*Planned*, *In Progress*, *Blocked*, *In Review*, *Completed*, *Cancelled*).
- **Milestone & Progress Logging**: Add dated work logs and notes directly under each job deliverable.
- **Blocker Tracking**: Mark and resolve blockers with clear resolution notes.
- **Timeline Overview**: Set start dates and target delivery dates with intuitive date-picker dialogs.
- **Quick Filters & Search**: Real-time search and status filter tabs for fast lookup.

### ⚡ 2. Tasks
- **Rapid Task Entry**: Add new tasks with priority ratings and due dates in seconds.
- **Single-Tap Completion**: Instant check-off with clean strikethrough animations and visual feedback.
- **Filter Views**: Switch easily between *All*, *Pending*, and *Completed* tasks.
- **Detailed Notes**: Attach sub-notes or descriptions to individual tasks.

### 🔄 3. Reusable Checklists
- **Repeatable Workflows**: Perfect for recurring routines (e.g., release deployments, onboarding, weekly audits).
- **Batch Reset**: One-tap reset to clear all checkmarks for the next cycle.
- **Live Progress Meters**: Visual progress bars and item completion counts (`X / Y completed`).
- **Flexible Management**: Add, edit, or delete items within any checklist at any time.

### 👤 4. About Me
- **Personal Profile**: Showcase your profile photo, title, and bio.
- **Skill Badges**: Highlight core skills and competencies.
- **Connect Links**: Quick-launch buttons for LinkedIn, GitHub, email, and personal portfolio.

---

## 🛠️ Tech Stack & Architecture

- **UI Framework**: [Jetpack Compose](https://developer.android.com/jetpack/compose) with Material Design 3.
- **Architecture**: MVVM (Model-View-ViewModel) with unidirectional data flow and clean repository pattern.
- **Concurrency & State**: Kotlin Coroutines & `StateFlow` / `collectAsStateWithLifecycle`.
- **Local Persistence**: [Room Database](https://developer.android.com/training/data-storage/room) with SQLite, Kotlin Symbol Processing (KSP), and reactive queries.
- **Design System**: Edge-to-edge support with custom Material 3 color palettes and typography.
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
│   │   │   │   │   │   ├── AppDatabase.kt          # Room Database definition
│   │   │   │   │   │   ├── dao/                     # JobDao, TaskDao, ChecklistDao
│   │   │   │   │   │   ├── model/                   # Job, Task, Checklist Entities
│   │   │   │   │   │   └── repository/              # Repository data layer
│   │   │   │   ├── ui/
│   │   │   │   │   ├── navigation/                  # Navigation drawer items
│   │   │   │   │   ├── screens/
│   │   │   │   │   │   ├── jobtracker/              # Job Tracker list & detail screens
│   │   │   │   │   │   ├── tasks/                   # Tasks board screen
│   │   │   │   │   │   ├── checklists/              # Checklist list & detail screens
│   │   │   │   │   │   └── about/                   # About Me profile screen
│   │   │   │   │   └── theme/                       # M3 Colors, Typography, Theme
│   │   │   │   └── MainActivity.kt                  # Root activity & drawer navigation
│   │   │   └── res/
│   │   │       ├── drawable/                        # Vectors, app icons & profile images
│   │   │       └── values/                          # Strings, colors, themes
│   │   └── test/                                    # Unit & Robolectric tests
│   └── build.gradle.kts
├── gradle/
│   └── libs.versions.toml                           # Version Catalog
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
   git clone https://github.com/<your-username>/one-tracker.git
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

## 🖼️ Profile Photo Customization

To display your personal photo on the **About Me** screen:
1. Place your portrait photo inside `app/src/main/res/drawable/`.
2. Name the file **`img_rajesh_profile.jpg`** (or update the drawable resource reference in `AboutScreen.kt`).
3. Rebuild the app to see your custom photo framed in the profile avatar.

---

## 📄 License

This project is licensed under the [MIT License](LICENSE) - see the LICENSE file for details.
