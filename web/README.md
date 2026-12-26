# One Tracker Web (PWA)

A zero-build-step Progressive Web App version of **One Tracker** focused on **Job Tracker**, ready for **GitHub Pages** and **iPhone Home Screen**.

## What is included
- **Job Tracker (fully working):** Create/edit/delete jobs, status summary filters, search, group by status / compact toggles, manual reordering, status transition reasons, On Hold auto-revert after due date, daily progress logs (`On Track` / `Blocked` / `Resolved`), blocker view, and in-app reminders.
- **Dummy placeholder screens:** Notes, Checklists, Work Blocks, and About Me.
- **Local storage (IndexedDB):** Saves directly on your phone/browser with no server or Firebase required.
- **Export / Import Backup (JSON):** Available in the slide-out menu so you can safely back up and restore your data.
- **Custom hand-drawn icon & splash screen** (`./assets/icon.jpg`).

## Deploy to GitHub Pages (3 minutes)
1. Create a new public GitHub repository (for example, `one-tracker-web`).
2. Upload **all contents inside this `web/` folder** (`index.html`, `styles.css`, `db.js`, `app.js`, `manifest.webmanifest`, `sw.js`, and the `assets/` folder) to the root of that repository.
3. In the repository, go to **Settings → Pages**.
4. Under **Source**, choose **Deploy from a branch**, select `main` and `/ (root)`, then click **Save**.
5. After ~1 minute, GitHub gives you your free link: `https://<your-username>.github.io/one-tracker-web/`.

## Add to iPhone Home Screen
1. Open your GitHub Pages link in **Safari** on your iPhone.
2. Tap the **Share** button → **Add to Home Screen** → **Add**.
3. Launch **One Tracker** from your Home Screen like a regular app.
