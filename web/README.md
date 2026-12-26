# One Tracker Web (PWA)

A lightweight, offline-ready **Progressive Web App (PWA)** version of **One Tracker**, designed for personal use on **iPhone (Home Screen)** and **desktop browsers** with zero backend and zero build step.

[![Live Site](https://img.shields.io/badge/Live-GitHub%20Pages-6750A4?logo=githubpages&logoColor=white)](https://rajeshkilladi.github.io/Onetrackerweb/)
[![PWA](https://img.shields.io/badge/Platform-iOS%20%26%20Desktop%20PWA-1976D2)](https://rajeshkilladi.github.io/Onetrackerweb/)
[![Storage](https://img.shields.io/badge/Storage-IndexedDB%20(Local)-388E3C)](https://developer.mozilla.org/en-US/docs/Web/API/IndexedDB_API)
[![Zero Build](https://img.shields.io/badge/Build-None%20(Vanilla%20JS)-F57C00)](https://github.com/RajeshKilladi/Onetrackerweb)

**Live App:** https://rajeshkilladi.github.io/Onetrackerweb/

---

## Overview

**One Tracker Web** brings the core workflows of the One Tracker Android app into a single mobile-first web app that installs directly onto your iPhone Home Screen via Safari—no App Store, Mac, or server required.

| Feature | Status | Description |
| :--- | :--- | :--- |
| **Job Tracker** | Live | Track jobs, status transitions, daily progress logs, blockers, and in-app reminders |
| **Notes** | Live | Standalone and job-linked memos with pinning, color tags, search, and filters |
| **Checklists** | Live | Reusable checklists with progress bars, item reordering, and one-tap reset |
| **About Me** | Live | Profile card, version info, and quick copy/open contact links |
| **Work Blocks** | Coming Soon | Placeholder screen (planned for a future update) |

---

## Features

### 1. Job Tracker
- **Summary Filter Cards:** Tap **Total**, **Active** (*In Progress*), **On Hold**, **Backlog**, or **Done** (*Completed*) to filter jobs instantly.
- **Search & View Controls:** Full-text search across title, company/team, and description, plus persisted **Group by Status** / **Flat List** and **Compact** / **Detailed** view toggles.
- **Manual Reordering:** Move jobs up or down within their status group; custom order is saved locally.
- **Status Transition & Audit Logging:**
  - Creating a job automatically adds an *"Issue has been created"* log entry (plus hold reason and due date if created *On Hold*).
  - Moving **Backlog → In Progress** records the status transition automatically.
  - All other status transitions prompt for a required **Reason** (and an optional **Pending Until / Hold Due Date** when moving to *On Hold*), recording both the reason and the status change in the timeline.
  - **Auto-Revert Rule:** Any *On Hold* job whose hold due date has passed automatically reverts to *Backlog* with a system log entry the next time the app loads.
- **Job Detail View:**
  - **Timeline:** Add, edit, and delete dated progress logs (`On Track`, `Blocked`, `Resolved`) with optional blockers and next steps. Logging `Blocked` on an *In Progress* job moves it to *On Hold*; logging `Resolved` on an *On Hold* job moves it back to *In Progress*.
  - **Blockers:** Filtered view of logs containing blockers or marked *Blocked*.
  - **Details:** Full metadata (dates, target end date, hold due date, reminder), description, and a **Linked Notes** section where you can view or add notes connected to that job.
- **In-App Reminders:** Schedule a reminder date/time and note for any job. Reminders display as a banner while the app is open *(note: iOS Safari web apps cannot ring full lock-screen alarms when closed)*.

### 2. Notes
- **Flexible Scope:** Create standalone notes or link a note directly to a job. Deleting a job safely keeps its linked notes as standalone memos.
- **Organization:** Search by title, content, or linked job name; filter by *All*, *Standalone*, or *Linked*; sort by *Last Updated* or *Created*; pin important notes to the top; and apply any of 6 color tags.
- **Quick Navigation:** Tap a job badge on a note card to jump straight to that job's detail screen.

### 3. Checklists
- **Repeatable Lists:** Build reusable checklists for routines, releases, or personal workflows with color tags and live completion bars (`X/Y` and percentage).
- **Item Management:** Quick-add items, check/uncheck, edit text, reorder up/down, and delete individual items.
- **Batch Actions:** **Check All**, **Reset All** (for repeatable runs), and **Clear Done**.

### 4. About Me
- Profile avatar (`assets/profile.jpg`), name (**Rajesh Killadi**), version badge (**Version 0.1**), and app summary.
- Direct **GitHub**, **LinkedIn**, and **Email** rows with one-tap **Copy** and **Open** buttons.

### 5. Experience & Design
- **Custom Icon & Splash Screen:** Uses the hand-drawn One Tracker artwork as the app icon, Apple touch icon, and launch splash screen.
- **Light & Dark Themes:** Automatically adapts to your device's system color scheme with Material 3-inspired colors and iOS safe-area inset support.
- **Offline Support:** Powered by a Service Worker (`sw.js`) so the app opens fast and works offline after the first visit.

---

## Local Storage & Backups

All data is stored **privately on your device** in the browser's **IndexedDB** (`one_tracker_web_db`, schema v2). No data is sent to any external server.

### Important Things to Know
- **No automatic cross-device sync:** Jobs, notes, and checklists saved on your iPhone stay on that iPhone and do **not** automatically appear in Chrome on Windows (and vice versa).
- **Updates vs. clearing data:** Normal iOS updates and security patches keep Home Screen web app data intact. However, clearing *Safari History & Website Data*, deleting the Home Screen icon, or switching phones can remove local storage.
- **Backup & Restore:** Use **Export Backup** in the slide-out menu to save a `.json` backup file (e.g., to iCloud Drive or Google Drive), and **Import Backup** to restore it or move data between devices. Older v1 backups (jobs & logs only) remain supported.

---

## Install as an App

### iPhone (Safari)
1. Open **https://rajeshkilladi.github.io/Onetrackerweb/** in **Safari**.
2. Tap the **Share** button.
3. Select **Add to Home Screen** → **Add**.
4. Launch **One Tracker** from your Home Screen like a native app.

### Windows / Desktop (Chrome or Edge)
1. Open **https://rajeshkilladi.github.io/Onetrackerweb/**.
2. Click the **Install** icon in the address bar (or **Menu → Save and share → Install One Tracker**).

---

## Hosting & Updating on GitHub Pages

No build tools, Node.js, or package installs are needed—every file uses relative paths so it works directly at `/Onetrackerweb/`.

1. Upload all contents of the `web/` folder to the root of a **public** GitHub repository (e.g., `RajeshKilladi/Onetrackerweb`), making sure `index.html` is at the top level.
2. In the repository, open **Settings → Pages**.
3. Under **Build and deployment**, set **Source** to **Deploy from a branch**, pick **`main`** and **`/ (root)`**, and click **Save**.
4. After ~1–2 minutes, the live site is published at `https://<username>.github.io/<repo-name>/`.

*(When updating an existing deployment, overwrite the updated files and `sw.js`—bumping `CACHE_NAME` ensures installed phones pick up the new version.)*

---

## Project Structure

```text
Onetrackerweb/
├── index.html              # App shell, iOS PWA meta tags, drawer, modals & splash screen
├── styles.css              # Responsive Material 3 + dark mode + iOS safe-area styles
├── db.js                   # IndexedDB v2 layer (jobs, logs, notes, checklists & backups)
├── features.js             # Notes, Checklists, and About Me UI modules
├── app.js                  # Main controller, navigation, Job Tracker UI & backup handlers
├── sw.js                   # Offline service worker (network-first HTML, cache-first assets)
├── manifest.webmanifest    # PWA manifest with relative paths for GitHub Pages
├── assets/
│   ├── icon.jpg            # Custom hand-drawn app icon & splash image
│   └── profile.jpg         # Profile avatar for About Me
└── README.md               # Documentation
```

---

## Tech Stack

- **UI:** Vanilla HTML5, CSS3 (Material 3-inspired tokens, automatic dark mode, safe-area insets)
- **Logic:** Vanilla JavaScript (ES6+), zero runtime dependencies
- **Persistence:** IndexedDB v2 + `localStorage` for view preferences
- **Offline & Installability:** Web App Manifest + Service Worker
- **Hosting:** GitHub Pages

---

## Roadmap

- [ ] **Work Blocks:** 5-cycle focus timer adapted for web browsers
- [ ] **Optional Cloud Sync:** Firebase Firestore + Google Sign-In for automatic sync and cloud backup across iPhone and Windows

---

## Author

**Rajesh Killadi**
- GitHub: [github.com/RajeshKilladi](https://github.com/RajeshKilladi)
- LinkedIn: [linkedin.com/in/rajesh-killadi](https://www.linkedin.com/in/rajesh-killadi/)
- Email: [rkilladi@gmail.com](mailto:rkilladi@gmail.com)
