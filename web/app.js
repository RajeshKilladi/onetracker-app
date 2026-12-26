/* One Tracker Web App (PWA) - Job Tracker Controller & UI */
(function () {
  'use strict';

  const Store = window.JobStore;

  const PLACEHOLDER_INFO = {
    work_blocks: {
      title: 'Work Blocks',
      subtitle: '150-min 5-cycle focus timer',
      description: 'This section is a placeholder for now. We will add focus sessions and linking to In Progress jobs in a later step.',
      icon: '<svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>'
    }
  };

  const state = {
    currentNav: 'job_tracker',
    selectedJobId: null,
    selectedChecklistId: null,
    detailTab: 'timeline',
    filterStatus: 'ALL',
    searchQuery: '',
    noteFilter: 'ALL',
    noteSort: 'UPDATED',
    noteSearch: '',
    prefs: Store.getPrefs(),
    jobs: [],
    logs: [],
    notes: [],
    checklists: [],
    checklistItems: [],
    dueReminderJobId: null,
    toastTimer: null
  };

  const els = {};
  let features = null;

  function escapeHtml(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function toDateInputValue(millis) {
    if (!millis) return '';
    const d = new Date(millis);
    const pad = (n) => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
  }

  function toDateTimeInputValue(millis) {
    if (!millis) return '';
    const d = new Date(millis);
    const pad = (n) => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
  }

  function parseDateInput(value, endOfDay = false) {
    if (!value) return null;
    const parts = value.split('-').map(Number);
    if (parts.length !== 3 || parts.some(Number.isNaN)) return null;
    const d = endOfDay
      ? new Date(parts[0], parts[1] - 1, parts[2], 23, 59, 59)
      : new Date(parts[0], parts[1] - 1, parts[2], 12, 0, 0);
    return d.getTime();
  }

  function showToast(message) {
    els.toast.textContent = message;
    els.toast.hidden = false;
    clearTimeout(state.toastTimer);
    state.toastTimer = setTimeout(() => {
      els.toast.hidden = true;
    }, 2800);
  }

  function cacheElements() {
    els.splash = document.getElementById('splash-screen');
    els.drawer = document.getElementById('nav-drawer');
    els.drawerBackdrop = document.getElementById('drawer-backdrop');
    els.drawerActiveBadge = document.getElementById('drawer-active-badge');
    els.drawerNotesBadge = document.getElementById('drawer-notes-badge');
    els.drawerChecklistsBadge = document.getElementById('drawer-checklists-badge');
    els.storageStatus = document.getElementById('storage-status');
    els.btnNavLeft = document.getElementById('btn-nav-left');
    els.iconMenu = document.getElementById('icon-menu');
    els.iconBack = document.getElementById('icon-back');
    els.topTitle = document.getElementById('top-bar-title');
    els.topSubtitle = document.getElementById('top-bar-subtitle');
    els.topActions = document.getElementById('top-bar-actions');
    els.btnToggleCompact = document.getElementById('btn-toggle-compact');
    els.btnToggleGroup = document.getElementById('btn-toggle-group');
    els.reminderBanner = document.getElementById('reminder-banner');
    els.reminderTitle = document.getElementById('reminder-banner-title');
    els.reminderReason = document.getElementById('reminder-banner-reason');
    els.btnReminderOpen = document.getElementById('btn-reminder-open');
    els.btnReminderDismiss = document.getElementById('btn-reminder-dismiss');
    els.viewTracker = document.getElementById('view-job-tracker');
    els.viewDetail = document.getElementById('view-job-detail');
    els.viewNotes = document.getElementById('view-notes');
    els.viewChecklists = document.getElementById('view-checklists');
    els.viewAbout = document.getElementById('view-about');
    els.viewPlaceholder = document.getElementById('view-placeholder');
    els.summaryCards = document.getElementById('summary-cards');
    els.searchInput = document.getElementById('search-input');
    els.btnClearSearch = document.getElementById('btn-clear-search');
    els.jobsContainer = document.getElementById('jobs-container');
    els.fab = document.getElementById('fab-add-job');
    els.fabLabel = document.getElementById('fab-label');
    els.modalRoot = document.getElementById('modal-root');
    els.modalDialog = document.getElementById('modal-dialog');
    els.toast = document.getElementById('toast');
    els.btnExport = document.getElementById('btn-export-backup');
    els.btnImport = document.getElementById('btn-import-backup');
    els.inputImport = document.getElementById('input-import-file');
  }

  function openDrawer() {
    els.drawer.classList.add('is-open');
    els.drawer.setAttribute('aria-hidden', 'false');
    els.drawerBackdrop.hidden = false;
  }

  function closeDrawer() {
    els.drawer.classList.remove('is-open');
    els.drawer.setAttribute('aria-hidden', 'true');
    els.drawerBackdrop.hidden = true;
  }

  function openModal(html, onMount) {
    els.modalDialog.innerHTML = html;
    els.modalRoot.hidden = false;
    if (typeof onMount === 'function') onMount(els.modalDialog);
  }

  function closeModal() {
    els.modalRoot.hidden = true;
    els.modalDialog.innerHTML = '';
  }

  async function refreshData() {
    const reverted = await Store.checkAndRevertOverdueOnHoldJobs();
    const [jobs, logs, notes, checklists, checklistItems] = await Promise.all([
      Store.getAllJobs(),
      Store.getAllLogs(),
      Store.getAllNotes(),
      Store.getAllChecklists(),
      Store.getAllChecklistItems()
    ]);
    state.jobs = jobs;
    state.logs = logs;
    state.notes = notes;
    state.checklists = checklists;
    state.checklistItems = checklistItems;
    if (reverted > 0) {
      showToast(`${reverted} overdue On Hold job${reverted > 1 ? 's' : ''} moved back to Backlog.`);
    }
    if (state.selectedJobId && !jobs.some((j) => j.id === state.selectedJobId)) {
      state.selectedJobId = null;
    }
    if (state.selectedChecklistId && !checklists.some((c) => c.id === state.selectedChecklistId)) {
      state.selectedChecklistId = null;
    }
    checkDueReminders();
    render();
  }

  function openJobById(jobId) {
    if (!state.jobs.some((j) => j.id === jobId)) return;
    state.currentNav = 'job_tracker';
    state.selectedJobId = jobId;
    state.detailTab = 'timeline';
    render();
    window.scrollTo({ top: 0, behavior: 'instant' });
  }

  function checkDueReminders() {
    const now = Date.now();
    const due = state.jobs.find(
      (j) => j.reminderTimeMillis && j.reminderTimeMillis <= now && !j.isReminderFired
    );
    if (due) {
      state.dueReminderJobId = due.id;
      els.reminderTitle.textContent = `Reminder: ${due.title}`;
      els.reminderReason.textContent = due.reminderReason || `Scheduled for ${Store.formatDateTime(due.reminderTimeMillis)}`;
      els.reminderBanner.hidden = false;
    } else {
      state.dueReminderJobId = null;
      els.reminderBanner.hidden = true;
    }
  }

  function computeJobsWithStats() {
    const logsByJob = new Map();
    for (const log of state.logs) {
      if (!logsByJob.has(log.jobId)) logsByJob.set(log.jobId, []);
      logsByJob.get(log.jobId).push(log);
    }

    const q = state.searchQuery.trim().toLowerCase();
    const filtered = state.jobs.filter((job) => {
      const matchStatus = state.filterStatus === 'ALL' || job.status === state.filterStatus;
      const matchQuery =
        !q ||
        job.title.toLowerCase().includes(q) ||
        job.description.toLowerCase().includes(q) ||
        job.companyOrTeam.toLowerCase().includes(q);
      return matchStatus && matchQuery;
    });

    return filtered
      .map((job) => {
        const jobLogs = logsByJob.get(job.id) || [];
        const blockerCount = jobLogs.filter((l) => (l.blockers && l.blockers.trim()) || l.statusUpdate === 'BLOCKED').length;
        const latestLog = jobLogs.reduce((best, cur) => {
          const curTime = Math.max(cur.dateMillis || 0, cur.createdAtMillis || 0);
          const bestTime = best ? Math.max(best.dateMillis || 0, best.createdAtMillis || 0) : -1;
          return curTime >= bestTime ? cur : best;
        }, null);
        return { job, logCount: jobLogs.length, blockerCount, latestLog };
      })
      .sort((a, b) => {
        const ra = a.job.rank > 0 ? a.job.rank : Number.MAX_SAFE_INTEGER;
        const rb = b.job.rank > 0 ? b.job.rank : Number.MAX_SAFE_INTEGER;
        if (ra !== rb) return ra - rb;
        if (a.job.createdAtMillis !== b.job.createdAtMillis) return b.job.createdAtMillis - a.job.createdAtMillis;
        return a.job.id - b.job.id;
      });
  }

  function render() {
    // Drawer active item & badges
    document.querySelectorAll('.drawer-item').forEach((btn) => {
      btn.classList.toggle('is-active', btn.dataset.nav === state.currentNav);
    });
    const activeCount = state.jobs.filter((j) => j.status === 'IN_PROGRESS' || j.status === 'ON_HOLD').length;
    els.drawerActiveBadge.textContent = String(activeCount);
    els.drawerActiveBadge.hidden = activeCount === 0;
    els.drawerNotesBadge.textContent = String(state.notes.length);
    els.drawerNotesBadge.hidden = state.notes.length === 0;
    els.drawerChecklistsBadge.textContent = String(state.checklists.length);
    els.drawerChecklistsBadge.hidden = state.checklists.length === 0;

    els.btnToggleCompact.classList.toggle('is-active', Boolean(state.prefs.compactView));
    els.btnToggleGroup.classList.toggle('is-active', Boolean(state.prefs.groupByStatus));

    const nav = state.currentNav;
    const isJobTracker = nav === 'job_tracker';
    const isJobDetail = isJobTracker && state.selectedJobId !== null;
    const isNotes = nav === 'notes';
    const isChecklists = nav === 'checklists';
    const isChecklistDetail = isChecklists && state.selectedChecklistId !== null;
    const isAbout = nav === 'about_me';
    const isPlaceholder = !isJobTracker && !isNotes && !isChecklists && !isAbout;
    const showBack = isJobDetail || isChecklistDetail;

    els.viewTracker.hidden = !isJobTracker || isJobDetail;
    els.viewDetail.hidden = !isJobDetail;
    els.viewNotes.hidden = !isNotes;
    els.viewChecklists.hidden = !isChecklists;
    els.viewAbout.hidden = !isAbout;
    els.viewPlaceholder.hidden = !isPlaceholder;
    els.topActions.hidden = !isJobTracker || isJobDetail;

    els.iconMenu.style.display = showBack ? 'none' : '';
    els.iconBack.style.display = showBack ? '' : 'none';
    els.btnNavLeft.setAttribute('aria-label', showBack ? 'Go back' : 'Open menu');

    // FAB config per screen
    if (isJobTracker && !isJobDetail) {
      els.fab.hidden = false;
      els.fabLabel.textContent = 'New Job';
      els.fab.setAttribute('aria-label', 'Add new job');
    } else if (isNotes) {
      els.fab.hidden = false;
      els.fabLabel.textContent = 'New Note';
      els.fab.setAttribute('aria-label', 'Add new note');
    } else if (isChecklists && !isChecklistDetail) {
      els.fab.hidden = false;
      els.fabLabel.textContent = 'New List';
      els.fab.setAttribute('aria-label', 'Add new checklist');
    } else {
      els.fab.hidden = true;
    }

    if (isNotes) {
      els.topTitle.textContent = 'Notes';
      els.topSubtitle.textContent = `${state.notes.length} note${state.notes.length === 1 ? '' : 's'} • Saved locally`;
      features.renderNotesView();
      return;
    }

    if (isChecklists) {
      if (isChecklistDetail) {
        const cl = state.checklists.find((c) => c.id === state.selectedChecklistId);
        els.topTitle.textContent = cl ? cl.title : 'Checklist';
        els.topSubtitle.textContent = 'Reusable checklist';
      } else {
        els.topTitle.textContent = 'Checklists';
        els.topSubtitle.textContent = `${state.checklists.length} list${state.checklists.length === 1 ? '' : 's'} • Saved locally`;
      }
      features.renderChecklistsView();
      return;
    }

    if (isAbout) {
      els.topTitle.textContent = 'About Me';
      els.topSubtitle.textContent = 'Rajesh Killadi • One Tracker';
      features.renderAboutView();
      return;
    }

    if (isPlaceholder) {
      const info = PLACEHOLDER_INFO[nav] || PLACEHOLDER_INFO.work_blocks;
      els.topTitle.textContent = info.title;
      els.topSubtitle.textContent = info.subtitle;
      renderPlaceholder(info);
      return;
    }

    if (isJobDetail) {
      const job = state.jobs.find((j) => j.id === state.selectedJobId);
      els.topTitle.textContent = job ? job.title : 'Job Details';
      els.topSubtitle.textContent = job ? Store.STATUS_META[job.status].label : '';
      if (job) renderJobDetail(job);
      return;
    }

    els.topTitle.textContent = 'Job Tracker';
    els.topSubtitle.textContent = `${state.jobs.length} total • Saved locally`;
    renderSummaryStrip();
    renderJobList();
  }

  function renderSummaryStrip() {
    const counts = {
      ALL: state.jobs.length,
      BACKLOG: state.jobs.filter((j) => j.status === 'BACKLOG').length,
      IN_PROGRESS: state.jobs.filter((j) => j.status === 'IN_PROGRESS').length,
      ON_HOLD: state.jobs.filter((j) => j.status === 'ON_HOLD').length,
      COMPLETED: state.jobs.filter((j) => j.status === 'COMPLETED').length
    };

    const items = [
      { key: 'ALL', label: 'Total', color: '#4F46E5' },
      { key: 'IN_PROGRESS', label: 'Active', color: '#1976D2' },
      { key: 'ON_HOLD', label: 'On Hold', color: '#F57C00' },
      { key: 'BACKLOG', label: 'Backlog', color: '#64748B' },
      { key: 'COMPLETED', label: 'Done', color: '#388E3C' }
    ];

    els.summaryCards.innerHTML = items
      .map(
        (item) => `
        <button type="button"
          class="summary-card ${state.filterStatus === item.key ? 'is-selected' : ''}"
          style="--card-accent: ${item.color}"
          data-filter="${item.key}"
          role="tab"
          aria-selected="${state.filterStatus === item.key}">
          <span class="summary-count">${counts[item.key]}</span>
          <span class="summary-label">${escapeHtml(item.label)}</span>
        </button>`
      )
      .join('');

    els.summaryCards.querySelectorAll('[data-filter]').forEach((btn) => {
      btn.addEventListener('click', () => {
        state.filterStatus = btn.dataset.filter;
        render();
      });
    });
  }

  function renderJobCard(item, idx, totalInGroup, groupKey) {
    const { job, logCount, blockerCount, latestLog } = item;
    const statusMeta = Store.STATUS_META[job.status];
    const tagColor = Store.TAG_COLORS[job.colorTag % Store.TAG_COLORS.length] || statusMeta.color;
    const isCompact = Boolean(state.prefs.compactView);

    const holdChip = job.holdDueDate
      ? `<span class="pill pill-hold">Hold till ${escapeHtml(Store.formatShortDate(job.holdDueDate))}</span>`
      : '';
    const dueChip = job.targetEndDateMillis
      ? `<span class="pill">Due ${escapeHtml(Store.formatShortDate(job.targetEndDateMillis))}</span>`
      : '';
    const reminderChip =
      job.reminderTimeMillis && !job.isReminderFired
        ? `<span class="pill pill-reminder">Alarm ${escapeHtml(Store.formatDateTime(job.reminderTimeMillis))}</span>`
        : '';

    return `
      <article class="job-card ${isCompact ? 'is-compact' : ''}" data-job-id="${job.id}">
        <div class="job-card-accent" style="background:${tagColor}"></div>
        <div class="job-card-body">
          <div class="job-card-top">
            <div style="min-width:0;flex:1">
              <h3 class="job-card-title">${escapeHtml(job.title)}</h3>
              ${job.companyOrTeam ? `<div class="job-card-team">${escapeHtml(job.companyOrTeam)}</div>` : ''}
            </div>
            <div class="job-card-actions" data-stop-nav="true">
              <button type="button" class="move-btn" data-move="up" data-job-id="${job.id}" data-group="${groupKey}" ${idx === 0 ? 'disabled' : ''} aria-label="Move up">
                <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.2"><polyline points="18 15 12 9 6 15"/></svg>
              </button>
              <button type="button" class="move-btn" data-move="down" data-job-id="${job.id}" data-group="${groupKey}" ${idx === totalInGroup - 1 ? 'disabled' : ''} aria-label="Move down">
                <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.2"><polyline points="6 9 12 15 18 9"/></svg>
              </button>
            </div>
          </div>
          ${!isCompact && job.description ? `<p class="job-card-desc">${escapeHtml(job.description)}</p>` : ''}
          ${!isCompact && latestLog ? `<div class="job-card-latest">${escapeHtml(latestLog.dateString)}: ${escapeHtml(latestLog.summary)}</div>` : ''}
          <div class="job-card-meta">
            <span class="pill pill-status" style="background:${statusMeta.color}">${escapeHtml(statusMeta.label)}</span>
            <span class="pill">${logCount} log${logCount === 1 ? '' : 's'}</span>
            ${blockerCount > 0 ? `<span class="pill pill-blocker">${blockerCount} blocker${blockerCount === 1 ? '' : 's'}</span>` : ''}
            ${holdChip}
            ${dueChip}
            ${reminderChip}
          </div>
        </div>
      </article>
    `;
  }

  function renderJobList() {
    const items = computeJobsWithStats();

    if (items.length === 0) {
      const hasAny = state.jobs.length > 0;
      els.jobsContainer.innerHTML = `
        <div class="empty-state">
          <span class="empty-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="7" width="20" height="14" rx="2"/><path d="M16 7V5a2 2 0 0 0-2-2h-4a2 2 0 0 0-2 2v2"/></svg>
          </span>
          <h2>${hasAny ? 'No matching jobs' : 'No jobs yet'}</h2>
          <p>${hasAny ? 'Try clearing your search or choosing a different status filter.' : 'Tap "New Job" below to track your first work item. Everything saves right on this device.'}</p>
          ${hasAny ? '<button id="btn-reset-filters" class="btn btn-tonal" type="button">Reset Filters</button>' : '<button id="btn-empty-add" class="btn btn-primary" type="button">Add Your First Job</button>'}
        </div>`;

      const resetBtn = document.getElementById('btn-reset-filters');
      if (resetBtn) {
        resetBtn.addEventListener('click', () => {
          state.filterStatus = 'ALL';
          state.searchQuery = '';
          els.searchInput.value = '';
          els.btnClearSearch.hidden = true;
          render();
        });
      }
      const addBtn = document.getElementById('btn-empty-add');
      if (addBtn) addBtn.addEventListener('click', () => openJobModal(null));
      return;
    }

    const groupMap = new Map();
    if (state.prefs.groupByStatus && state.filterStatus === 'ALL') {
      for (const status of Store.STATUS_ORDER) {
        const list = items.filter((i) => i.job.status === status);
        if (list.length > 0) groupMap.set(status, list);
      }
      els.jobsContainer.innerHTML = Array.from(groupMap.entries())
        .map(([status, groupItems]) => {
          const meta = Store.STATUS_META[status];
          return `
            <div class="group-block">
              <div class="group-header">
                <div class="group-title">
                  <span class="group-dot" style="background:${meta.color}"></span>
                  <span>${escapeHtml(meta.label)}</span>
                </div>
                <span class="group-count">${groupItems.length}</span>
              </div>
              <div class="job-list">
                ${groupItems.map((it, i) => renderJobCard(it, i, groupItems.length, status)).join('')}
              </div>
            </div>`;
        })
        .join('');
    } else {
      groupMap.set('FLAT', items);
      els.jobsContainer.innerHTML = `
        <div class="job-list">
          ${items.map((it, i) => renderJobCard(it, i, items.length, 'FLAT')).join('')}
        </div>`;
    }

    els.jobsContainer.querySelectorAll('.job-card').forEach((card) => {
      card.addEventListener('click', (e) => {
        if (e.target.closest('[data-stop-nav]')) return;
        state.selectedJobId = Number(card.dataset.jobId);
        state.detailTab = 'timeline';
        render();
        window.scrollTo({ top: 0, behavior: 'instant' });
      });
    });

    els.jobsContainer.querySelectorAll('[data-move]').forEach((btn) => {
      btn.addEventListener('click', async (e) => {
        e.stopPropagation();
        const groupKey = btn.dataset.group;
        const jobId = Number(btn.dataset.jobId);
        const dir = btn.dataset.move;
        const list = (groupMap.get(groupKey) || []).map((x) => x.job.id);
        const idx = list.indexOf(jobId);
        if (idx === -1) return;
        if (dir === 'up' && idx > 0) {
          [list[idx - 1], list[idx]] = [list[idx], list[idx - 1]];
        } else if (dir === 'down' && idx < list.length - 1) {
          [list[idx + 1], list[idx]] = [list[idx], list[idx + 1]];
        }
        await Store.reorderJobs(list);
        await refreshData();
      });
    });
  }

  function renderJobDetail(job) {
    const jobLogs = state.logs
      .filter((l) => l.jobId === job.id)
      .sort((a, b) => Math.max(b.dateMillis, b.createdAtMillis) - Math.max(a.dateMillis, a.createdAtMillis));
    const blockerLogs = jobLogs.filter((l) => (l.blockers && l.blockers.trim()) || l.statusUpdate === 'BLOCKED');

    const statusChips = Object.values(Store.STATUS_META)
      .map((meta) => {
        const active = job.status === meta.key;
        return `<button type="button" class="status-chip-btn ${active ? 'is-active' : ''}" style="${active ? `background:${meta.color}` : ''}" data-transition-to="${meta.key}">${escapeHtml(meta.label)}</button>`;
      })
      .join('');

    let tabBody = '';
    if (state.detailTab === 'timeline' || state.detailTab === 'blockers') {
      const shownLogs = state.detailTab === 'blockers' ? blockerLogs : jobLogs;
      const listHtml = shownLogs.length
        ? shownLogs.map((log) => renderLogCard(log)).join('')
        : `<div class="empty-state"><h2>${state.detailTab === 'blockers' ? 'No blockers logged' : 'No progress logs yet'}</h2><p>${state.detailTab === 'blockers' ? 'Logs marked Blocked or containing blocker details appear here.' : 'Add a daily update to track progress, blockers, and next steps.'}</p></div>`;

      tabBody = `
        <div class="log-composer-row">
          <strong>${state.detailTab === 'blockers' ? `Blockers (${blockerLogs.length})` : `Progress Logs (${jobLogs.length})`}</strong>
          <button id="btn-add-log" class="btn btn-primary btn-sm" type="button">+ Add Log</button>
        </div>
        ${listHtml}`;
    } else {
      tabBody = `
        <div class="info-grid">
          <div class="info-tile">
            <div class="info-tile-label">Status</div>
            <div class="info-tile-value">${escapeHtml(Store.STATUS_META[job.status].label)}</div>
          </div>
          <div class="info-tile">
            <div class="info-tile-label">Start Date</div>
            <div class="info-tile-value">${escapeHtml(Store.formatShortDate(job.startDateMillis))}</div>
          </div>
          <div class="info-tile">
            <div class="info-tile-label">Target End Date</div>
            <div class="info-tile-value">${job.targetEndDateMillis ? escapeHtml(Store.formatShortDate(job.targetEndDateMillis)) : 'Not set'}</div>
          </div>
          <div class="info-tile">
            <div class="info-tile-label">Hold Due Date</div>
            <div class="info-tile-value">${job.holdDueDate ? escapeHtml(Store.formatShortDate(job.holdDueDate)) : 'None'}</div>
          </div>
          <div class="info-tile">
            <div class="info-tile-label">Completed Date</div>
            <div class="info-tile-value">${job.completedDateMillis ? escapeHtml(Store.formatShortDate(job.completedDateMillis)) : '—'}</div>
          </div>
          <div class="info-tile">
            <div class="info-tile-label">In-App Reminder</div>
            <div class="info-tile-value">${job.reminderTimeMillis ? escapeHtml(Store.formatDateTime(job.reminderTimeMillis)) : 'Not set'}</div>
          </div>
        </div>
        ${job.description ? `<div class="log-card" style="margin-top:12px"><div class="info-tile-label" style="margin-bottom:4px">Description</div><p class="log-summary">${escapeHtml(job.description)}</p></div>` : ''}
        <div class="log-composer-row" style="margin-top:16px">
          <strong>Linked Notes (${state.notes.filter((n) => n.linkedJobId === job.id).length})</strong>
          <button id="btn-add-job-note" class="btn btn-tonal btn-sm" type="button">+ Add Note</button>
        </div>
        ${(() => {
          const linked = state.notes.filter((n) => n.linkedJobId === job.id);
          if (!linked.length) return '<div class="modal-note">No notes linked to this job yet.</div>';
          return linked.map((n) => `
            <div class="note-card" data-open-note-id="${n.id}" style="margin-bottom:8px">
              <div class="note-card-title">${escapeHtml(n.title || 'Untitled Note')}</div>
              ${n.content ? `<p class="note-card-content">${escapeHtml(n.content)}</p>` : ''}
            </div>`).join('');
        })()}
      `;
    }

    els.viewDetail.innerHTML = `
      <div class="detail-hero">
        <div class="detail-header-row">
          <div style="min-width:0;flex:1">
            <h2 class="detail-title">${escapeHtml(job.title)}</h2>
            ${job.companyOrTeam ? `<div class="detail-team">${escapeHtml(job.companyOrTeam)}</div>` : ''}
          </div>
          <span class="pill pill-status" style="background:${Store.STATUS_META[job.status].color}">${escapeHtml(Store.STATUS_META[job.status].label)}</span>
        </div>

        <div class="detail-status-row" aria-label="Change job status">
          ${statusChips}
        </div>

        <div class="detail-toolbar">
          <button id="btn-edit-job" class="btn btn-tonal btn-sm" type="button">Edit Job</button>
          <button id="btn-set-reminder" class="btn btn-outlined btn-sm" type="button">${job.reminderTimeMillis ? 'Edit Reminder' : 'Set Reminder'}</button>
          <button id="btn-delete-job" class="btn btn-danger btn-sm" type="button">Delete</button>
        </div>
      </div>

      <div class="tabs-bar" role="tablist">
        <button class="tab-btn ${state.detailTab === 'timeline' ? 'is-active' : ''}" data-tab="timeline" type="button">Timeline (${jobLogs.length})</button>
        <button class="tab-btn ${state.detailTab === 'blockers' ? 'is-active' : ''}" data-tab="blockers" type="button">Blockers (${blockerLogs.length})</button>
        <button class="tab-btn ${state.detailTab === 'details' ? 'is-active' : ''}" data-tab="details" type="button">Details</button>
      </div>

      ${tabBody}
    `;

    els.viewDetail.querySelectorAll('[data-transition-to]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const toStatus = btn.dataset.transitionTo;
        if (toStatus === job.status) return;
        if (job.status === 'BACKLOG' && toStatus === 'IN_PROGRESS') {
          Store.changeJobStatus(job.id, toStatus).then(() => {
            showToast('Moved to In Progress');
            refreshData();
          });
        } else {
          openStatusTransitionModal(job, toStatus);
        }
      });
    });

    els.viewDetail.querySelectorAll('[data-tab]').forEach((btn) => {
      btn.addEventListener('click', () => {
        state.detailTab = btn.dataset.tab;
        renderJobDetail(job);
      });
    });

    document.getElementById('btn-edit-job').addEventListener('click', () => openJobModal(job));
    document.getElementById('btn-set-reminder').addEventListener('click', () => openReminderModal(job));
    document.getElementById('btn-delete-job').addEventListener('click', () => openDeleteConfirm(job));

    const addLogBtn = document.getElementById('btn-add-log');
    if (addLogBtn) addLogBtn.addEventListener('click', () => openLogModal(job, null));

    const addJobNoteBtn = document.getElementById('btn-add-job-note');
    if (addJobNoteBtn) addJobNoteBtn.addEventListener('click', () => features.openNoteModal(null, job.id));

    els.viewDetail.querySelectorAll('[data-open-note-id]').forEach((card) => {
      card.addEventListener('click', () => {
        const note = state.notes.find((n) => n.id === Number(card.dataset.openNoteId));
        if (note) features.openNoteModal(note, job.id);
      });
    });

    els.viewDetail.querySelectorAll('[data-edit-log]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const log = jobLogs.find((l) => l.id === Number(btn.dataset.editLog));
        if (log) openLogModal(job, log);
      });
    });

    els.viewDetail.querySelectorAll('[data-delete-log]').forEach((btn) => {
      btn.addEventListener('click', async () => {
        if (!confirm('Delete this progress log?')) return;
        await Store.deleteLog(Number(btn.dataset.deleteLog));
        showToast('Log deleted');
        await refreshData();
      });
    });
  }

  function renderLogCard(log) {
    const tagColors = {
      ON_TRACK: '#1976D2',
      BLOCKED: '#B3261E',
      RESOLVED: '#388E3C'
    };
    const tagLabels = {
      ON_TRACK: 'On Track',
      BLOCKED: 'Blocked',
      RESOLVED: 'Resolved'
    };
    const status = log.statusUpdate || 'ON_TRACK';
    return `
      <div class="log-card">
        <div class="log-card-header">
          <span class="log-date">${escapeHtml(log.dateString)}</span>
          <span class="pill pill-status" style="background:${tagColors[status] || '#64748B'}">${escapeHtml(tagLabels[status] || status)}</span>
        </div>
        <p class="log-summary">${escapeHtml(log.summary)}</p>
        ${log.blockers ? `<div class="log-extra log-extra-blocker"><strong>Blocker:</strong> ${escapeHtml(log.blockers)}</div>` : ''}
        ${log.nextSteps ? `<div class="log-extra log-extra-next"><strong>Next steps:</strong> ${escapeHtml(log.nextSteps)}</div>` : ''}
        <div class="log-actions">
          <button class="btn btn-text btn-sm" data-edit-log="${log.id}" type="button">Edit</button>
          <button class="btn btn-text btn-sm" style="color:var(--danger)" data-delete-log="${log.id}" type="button">Delete</button>
        </div>
      </div>`;
  }

  function renderPlaceholder(info) {
    els.viewPlaceholder.innerHTML = `
      <div class="placeholder-card">
        <span class="empty-icon" aria-hidden="true">${info.icon}</span>
        <span class="drawer-pill">Coming Soon</span>
        <h2>${escapeHtml(info.title)}</h2>
        <p>${escapeHtml(info.description)}</p>
        <button id="btn-back-to-jobs" class="btn btn-primary" type="button" style="margin-top:8px">Open Job Tracker</button>
      </div>`;
    document.getElementById('btn-back-to-jobs').addEventListener('click', () => {
      state.currentNav = 'job_tracker';
      state.selectedJobId = null;
      render();
    });
  }

  function openJobModal(existingJob) {
    const isEdit = Boolean(existingJob);
    const status = existingJob ? existingJob.status : 'BACKLOG';
    const colorTag = existingJob ? existingJob.colorTag : 0;

    const html = `
      <h2 class="modal-title">${isEdit ? 'Edit Job' : 'New Job'}</h2>
      <p class="modal-subtitle">${isEdit ? 'Update details for this work item.' : 'Add a job to start tracking progress logs.'}</p>
      <form id="job-form">
        <div class="form-field">
          <label class="form-label" for="job-title">Title *</label>
          <input id="job-title" class="form-input" required maxlength="140" value="${escapeHtml(existingJob ? existingJob.title : '')}" placeholder="e.g. Quarterly API Migration" />
        </div>
        <div class="form-field">
          <label class="form-label" for="job-team">Company / Team</label>
          <input id="job-team" class="form-input" maxlength="100" value="${escapeHtml(existingJob ? existingJob.companyOrTeam : '')}" placeholder="Optional" />
        </div>
        <div class="form-field">
          <label class="form-label" for="job-desc">Description</label>
          <textarea id="job-desc" class="form-textarea" placeholder="Scope, goals, or notes...">${escapeHtml(existingJob ? existingJob.description : '')}</textarea>
        </div>
        ${isEdit ? '' : `
          <div class="form-field">
            <label class="form-label" for="job-status">Initial Status</label>
            <select id="job-status" class="form-select">
              ${Object.values(Store.STATUS_META).map((m) => `<option value="${m.key}" ${status === m.key ? 'selected' : ''}>${escapeHtml(m.label)}</option>`).join('')}
            </select>
          </div>
          <div id="hold-extra-fields" hidden>
            <div class="form-field">
              <label class="form-label" for="job-hold-reason">Hold Reason</label>
              <input id="job-hold-reason" class="form-input" placeholder="Why is this job starting on hold?" />
            </div>
            <div class="form-field">
              <label class="form-label" for="job-hold-due">Pending Until (Hold Due Date)</label>
              <input id="job-hold-due" class="form-input" type="date" />
            </div>
          </div>
        `}
        <div class="form-row">
          <div class="form-field">
            <label class="form-label" for="job-start">Start Date</label>
            <input id="job-start" class="form-input" type="date" value="${toDateInputValue(existingJob ? existingJob.startDateMillis : Date.now())}" />
          </div>
          <div class="form-field">
            <label class="form-label" for="job-target">Target End Date</label>
            <input id="job-target" class="form-input" type="date" value="${toDateInputValue(existingJob ? existingJob.targetEndDateMillis : null)}" />
          </div>
        </div>
        <div class="form-field">
          <span class="form-label">Color Tag</span>
          <div class="color-picker-row">
            ${Store.TAG_COLORS.map((c, i) => `<button type="button" class="color-swatch ${colorTag === i ? 'is-selected' : ''}" data-color-idx="${i}" style="background:${c}" aria-label="Color tag ${i + 1}"></button>`).join('')}
          </div>
        </div>
        <div class="modal-actions">
          <button type="button" class="btn btn-outlined" data-close-modal>Cancel</button>
          <button type="submit" class="btn btn-primary">${isEdit ? 'Save Changes' : 'Create Job'}</button>
        </div>
      </form>
    `;

    openModal(html, (root) => {
      let chosenColor = colorTag;
      root.querySelectorAll('[data-color-idx]').forEach((sw) => {
        sw.addEventListener('click', () => {
          chosenColor = Number(sw.dataset.colorIdx);
          root.querySelectorAll('[data-color-idx]').forEach((x) => x.classList.toggle('is-selected', x === sw));
        });
      });

      const statusSel = root.querySelector('#job-status');
      const holdFields = root.querySelector('#hold-extra-fields');
      if (statusSel && holdFields) {
        const syncHold = () => { holdFields.hidden = statusSel.value !== 'ON_HOLD'; };
        statusSel.addEventListener('change', syncHold);
        syncHold();
      }

      root.querySelector('[data-close-modal]').addEventListener('click', closeModal);
      root.querySelector('#job-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        const title = root.querySelector('#job-title').value.trim();
        if (!title) return;
        const payload = {
          title,
          companyOrTeam: root.querySelector('#job-team').value.trim(),
          description: root.querySelector('#job-desc').value.trim(),
          startDateMillis: parseDateInput(root.querySelector('#job-start').value) || Date.now(),
          targetEndDateMillis: parseDateInput(root.querySelector('#job-target').value, true),
          colorTag: chosenColor
        };

        if (isEdit) {
          await Store.updateJob({ ...existingJob, ...payload });
          showToast('Job updated');
        } else {
          payload.status = statusSel ? statusSel.value : 'BACKLOG';
          payload.holdReason = root.querySelector('#job-hold-reason')?.value || '';
          payload.holdDueDate = parseDateInput(root.querySelector('#job-hold-due')?.value || '', true);
          await Store.createJob(payload);
          showToast('Job created');
        }
        closeModal();
        await refreshData();
      });
    });
  }

  function openStatusTransitionModal(job, toStatus) {
    const fromMeta = Store.STATUS_META[job.status];
    const toMeta = Store.STATUS_META[toStatus];
    const isHold = toStatus === 'ON_HOLD';

    const html = `
      <h2 class="modal-title">Move to ${escapeHtml(toMeta.label)}</h2>
      <p class="modal-subtitle">${escapeHtml(job.title)}</p>
      <div class="transition-badge">
        <span>${escapeHtml(fromMeta.label)}</span>
        <span style="color:var(--primary)">→</span>
        <span style="color:${toMeta.color}">${escapeHtml(toMeta.label)}</span>
      </div>
      <form id="transition-form">
        <div class="form-field">
          <label class="form-label" for="tr-reason">${isHold ? 'Hold Reason *' : 'Reason *'}</label>
          <textarea id="tr-reason" class="form-textarea" required placeholder="Add a short reason for this status change..."></textarea>
        </div>
        ${isHold ? `
          <div class="form-field">
            <label class="form-label" for="tr-hold-date">Pending Until (optional — auto-reverts to Backlog after date)</label>
            <input id="tr-hold-date" class="form-input" type="date" value="${toDateInputValue(job.holdDueDate)}" />
          </div>
        ` : ''}
        <div class="modal-actions">
          <button type="button" class="btn btn-outlined" data-close-modal>Cancel</button>
          <button type="submit" class="btn btn-primary" style="background:${toMeta.color};color:#fff">${isHold ? 'Put On Hold' : 'Confirm'}</button>
        </div>
      </form>
    `;

    openModal(html, (root) => {
      root.querySelector('[data-close-modal]').addEventListener('click', closeModal);
      root.querySelector('#transition-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        const reason = root.querySelector('#tr-reason').value.trim();
        if (!reason) return;
        const holdDue = isHold ? parseDateInput(root.querySelector('#tr-hold-date').value, true) : null;
        await Store.changeJobStatus(job.id, toStatus, reason, holdDue);
        closeModal();
        showToast(`Moved to ${toMeta.label}`);
        await refreshData();
      });
    });
  }

  function openLogModal(job, existingLog) {
    const isEdit = Boolean(existingLog);
    const html = `
      <h2 class="modal-title">${isEdit ? 'Edit Progress Log' : 'Add Progress Log'}</h2>
      <p class="modal-subtitle">${escapeHtml(job.title)}</p>
      <form id="log-form">
        <div class="form-row">
          <div class="form-field">
            <label class="form-label" for="log-date">Date</label>
            <input id="log-date" class="form-input" type="date" value="${toDateInputValue(existingLog ? existingLog.dateMillis : Date.now())}" />
          </div>
          <div class="form-field">
            <label class="form-label" for="log-status">Status Tag</label>
            <select id="log-status" class="form-select">
              <option value="ON_TRACK" ${(!existingLog || existingLog.statusUpdate === 'ON_TRACK') ? 'selected' : ''}>On Track</option>
              <option value="BLOCKED" ${(existingLog && existingLog.statusUpdate === 'BLOCKED') ? 'selected' : ''}>Blocked</option>
              <option value="RESOLVED" ${(existingLog && existingLog.statusUpdate === 'RESOLVED') ? 'selected' : ''}>Resolved</option>
            </select>
          </div>
        </div>
        <div class="form-field">
          <label class="form-label" for="log-summary">Summary *</label>
          <textarea id="log-summary" class="form-textarea" required placeholder="What happened today?">${escapeHtml(existingLog ? existingLog.summary : '')}</textarea>
        </div>
        <div class="form-field">
          <label class="form-label" for="log-blockers">Blockers</label>
          <input id="log-blockers" class="form-input" value="${escapeHtml(existingLog ? existingLog.blockers : '')}" placeholder="Optional" />
        </div>
        <div class="form-field">
          <label class="form-label" for="log-next">Next Steps</label>
          <input id="log-next" class="form-input" value="${escapeHtml(existingLog ? existingLog.nextSteps : '')}" placeholder="Optional" />
        </div>
        <div class="modal-actions">
          <button type="button" class="btn btn-outlined" data-close-modal>Cancel</button>
          <button type="submit" class="btn btn-primary">${isEdit ? 'Save Log' : 'Add Log'}</button>
        </div>
      </form>
    `;

    openModal(html, (root) => {
      root.querySelector('[data-close-modal]').addEventListener('click', closeModal);
      root.querySelector('#log-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        const summary = root.querySelector('#log-summary').value.trim();
        if (!summary) return;
        const payload = {
          dateMillis: parseDateInput(root.querySelector('#log-date').value) || Date.now(),
          summary,
          blockers: root.querySelector('#log-blockers').value.trim(),
          nextSteps: root.querySelector('#log-next').value.trim(),
          statusUpdate: root.querySelector('#log-status').value
        };
        if (isEdit) {
          await Store.updateLog({ ...existingLog, ...payload });
          showToast('Log updated');
        } else {
          await Store.addLog({ jobId: job.id, ...payload });
          showToast('Log added');
        }
        closeModal();
        await refreshData();
      });
    });
  }

  function openReminderModal(job) {
    const html = `
      <h2 class="modal-title">In-App Reminder</h2>
      <p class="modal-subtitle">${escapeHtml(job.title)}</p>
      <div class="modal-note">Note: On iPhone Safari web apps, reminders appear as a banner when you open the app rather than ringing as a lock-screen alarm.</div>
      <form id="reminder-form">
        <div class="form-field">
          <label class="form-label" for="rem-dt">Date &amp; Time *</label>
          <input id="rem-dt" class="form-input" type="datetime-local" required value="${toDateTimeInputValue(job.reminderTimeMillis || Date.now() + 3600000)}" />
        </div>
        <div class="form-field">
          <label class="form-label" for="rem-reason">Reminder Note</label>
          <input id="rem-reason" class="form-input" value="${escapeHtml(job.reminderReason || '')}" placeholder="e.g. Follow up with stakeholder" />
        </div>
        <div class="modal-actions">
          ${job.reminderTimeMillis ? '<button type="button" id="btn-clear-rem" class="btn btn-danger">Clear</button>' : ''}
          <button type="button" class="btn btn-outlined" data-close-modal>Cancel</button>
          <button type="submit" class="btn btn-primary">Save</button>
        </div>
      </form>
    `;

    openModal(html, (root) => {
      root.querySelector('[data-close-modal]').addEventListener('click', closeModal);
      const clearBtn = root.querySelector('#btn-clear-rem');
      if (clearBtn) {
        clearBtn.addEventListener('click', async () => {
          await Store.clearJobReminder(job.id, true);
          closeModal();
          showToast('Reminder cleared');
          await refreshData();
        });
      }
      root.querySelector('#reminder-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        const val = root.querySelector('#rem-dt').value;
        const ts = new Date(val).getTime();
        if (Number.isNaN(ts)) return;
        await Store.setJobReminder(job.id, ts, root.querySelector('#rem-reason').value.trim());
        closeModal();
        showToast('Reminder saved');
        await refreshData();
      });
    });
  }

  function openDeleteConfirm(job) {
    openModal(`
      <h2 class="modal-title">Delete Job?</h2>
      <p class="modal-subtitle">This permanently deletes "${escapeHtml(job.title)}" and all of its progress logs on this device.</p>
      <div class="modal-actions">
        <button type="button" class="btn btn-outlined" data-close-modal>Cancel</button>
        <button type="button" id="btn-confirm-delete" class="btn btn-danger">Delete</button>
      </div>
    `, (root) => {
      root.querySelector('[data-close-modal]').addEventListener('click', closeModal);
      root.querySelector('#btn-confirm-delete').addEventListener('click', async () => {
        await Store.deleteJob(job.id);
        state.selectedJobId = null;
        closeModal();
        showToast('Job deleted');
        await refreshData();
      });
    });
  }

  async function handleExportBackup() {
    try {
      const data = await Store.exportBackup();
      const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      const stamp = new Date().toISOString().slice(0, 10);
      a.href = url;
      a.download = `one-tracker-backup-${stamp}.json`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
      showToast('Backup exported');
    } catch {
      showToast('Could not export backup');
    }
  }

  async function handleImportBackup(file) {
    if (!file) return;
    try {
      const text = await file.text();
      const parsed = JSON.parse(text);
      const jobsN = parsed.jobs?.length ?? 0;
      const logsN = parsed.jobLogs?.length ?? 0;
      const notesN = parsed.notes?.length ?? 0;
      const clN = parsed.checklists?.length ?? 0;
      const summary = Array.isArray(parsed.notes) || Array.isArray(parsed.checklists)
        ? `${jobsN} jobs, ${logsN} logs, ${notesN} notes, and ${clN} checklists`
        : `${jobsN} jobs and ${logsN} logs`;
      if (!confirm(`Import ${summary}? This replaces current data on this device.`)) {
        return;
      }
      const res = await Store.importBackup(parsed);
      state.prefs = Store.getPrefs();
      closeDrawer();
      showToast(`Imported ${res.jobs} jobs, ${res.notes} notes & ${res.checklists} lists`);
      await refreshData();
    } catch {
      showToast('Invalid backup JSON file');
    } finally {
      els.inputImport.value = '';
    }
  }

  function bindEvents() {
    els.btnNavLeft.addEventListener('click', () => {
      if (state.currentNav === 'job_tracker' && state.selectedJobId !== null) {
        state.selectedJobId = null;
        render();
      } else if (state.currentNav === 'checklists' && state.selectedChecklistId !== null) {
        state.selectedChecklistId = null;
        render();
      } else {
        openDrawer();
      }
    });

    els.drawerBackdrop.addEventListener('click', closeDrawer);
    els.modalRoot.addEventListener('click', (e) => {
      if (e.target === els.modalRoot) closeModal();
    });

    document.querySelectorAll('.drawer-item').forEach((btn) => {
      btn.addEventListener('click', () => {
        state.currentNav = btn.dataset.nav;
        state.selectedJobId = null;
        state.selectedChecklistId = null;
        closeDrawer();
        render();
      });
    });

    els.btnToggleCompact.addEventListener('click', () => {
      state.prefs.compactView = !state.prefs.compactView;
      Store.savePrefs(state.prefs);
      showToast(state.prefs.compactView ? 'Compact view on' : 'Detailed view on');
      render();
    });

    els.btnToggleGroup.addEventListener('click', () => {
      state.prefs.groupByStatus = !state.prefs.groupByStatus;
      Store.savePrefs(state.prefs);
      showToast(state.prefs.groupByStatus ? 'Grouped by status' : 'Flat list view');
      render();
    });

    els.searchInput.addEventListener('input', () => {
      state.searchQuery = els.searchInput.value;
      els.btnClearSearch.hidden = !state.searchQuery;
      renderJobList();
    });

    els.btnClearSearch.addEventListener('click', () => {
      state.searchQuery = '';
      els.searchInput.value = '';
      els.btnClearSearch.hidden = true;
      renderJobList();
      els.searchInput.focus();
    });

    els.fab.addEventListener('click', () => {
      if (state.currentNav === 'notes') {
        features.openNoteModal(null);
      } else if (state.currentNav === 'checklists') {
        features.openChecklistModal(null);
      } else {
        openJobModal(null);
      }
    });
    els.btnExport.addEventListener('click', handleExportBackup);
    els.btnImport.addEventListener('click', () => els.inputImport.click());
    els.inputImport.addEventListener('change', () => handleImportBackup(els.inputImport.files[0]));

    els.btnReminderOpen.addEventListener('click', async () => {
      if (!state.dueReminderJobId) return;
      await Store.markReminderFired(state.dueReminderJobId);
      state.currentNav = 'job_tracker';
      state.selectedJobId = state.dueReminderJobId;
      state.detailTab = 'details';
      await refreshData();
    });

    els.btnReminderDismiss.addEventListener('click', async () => {
      if (!state.dueReminderJobId) return;
      await Store.markReminderFired(state.dueReminderJobId);
      await refreshData();
    });
  }

  async function init() {
    cacheElements();
    features = window.OneTrackerFeatures.createFeatures({
      state,
      els,
      escapeHtml,
      showToast,
      openModal,
      closeModal,
      refreshData,
      render,
      openJobById
    });
    bindEvents();

    const persisted = await Store.requestPersistence();
    els.storageStatus.textContent = persisted
      ? 'Local device storage (persistent)'
      : 'Local device storage — export backups regularly';

    await refreshData();

    // Hide splash smoothly
    setTimeout(() => {
      els.splash.classList.add('is-hidden');
    }, 650);

    // Check reminders every 30s while app stays open
    setInterval(checkDueReminders, 30000);

    // Register service worker for offline use
    if ('serviceWorker' in navigator) {
      navigator.serviceWorker.register('./sw.js').catch(() => {
        // Ignore registration errors on non-HTTPS previews
      });
    }
  }

  document.addEventListener('DOMContentLoaded', init);
})();
