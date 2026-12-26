/* Local IndexedDB storage layer mirroring Android Room JobEntity & JobLogEntity */
(function (global) {
  'use strict';

  const DB_NAME = 'one_tracker_web_db';
  const DB_VERSION = 2;
  const STORE_JOBS = 'jobs';
  const STORE_LOGS = 'job_logs';
  const STORE_NOTES = 'notes';
  const STORE_CHECKLISTS = 'checklists';
  const STORE_CHECKLIST_ITEMS = 'checklist_items';
  const PREFS_KEY = 'one_tracker_prefs_v1';

  let dbPromise = null;

  function openDB() {
    if (dbPromise) return dbPromise;
    dbPromise = new Promise((resolve, reject) => {
      if (!('indexedDB' in window)) {
        reject(new Error('IndexedDB unavailable'));
        return;
      }
      const req = indexedDB.open(DB_NAME, DB_VERSION);
      req.onupgradeneeded = (event) => {
        const db = event.target.result;
        if (!db.objectStoreNames.contains(STORE_JOBS)) {
          db.createObjectStore(STORE_JOBS, { keyPath: 'id', autoIncrement: true });
        }
        if (!db.objectStoreNames.contains(STORE_LOGS)) {
          const logs = db.createObjectStore(STORE_LOGS, { keyPath: 'id', autoIncrement: true });
          logs.createIndex('jobId', 'jobId', { unique: false });
        }
        if (!db.objectStoreNames.contains(STORE_NOTES)) {
          const notes = db.createObjectStore(STORE_NOTES, { keyPath: 'id', autoIncrement: true });
          notes.createIndex('linkedJobId', 'linkedJobId', { unique: false });
        }
        if (!db.objectStoreNames.contains(STORE_CHECKLISTS)) {
          db.createObjectStore(STORE_CHECKLISTS, { keyPath: 'id', autoIncrement: true });
        }
        if (!db.objectStoreNames.contains(STORE_CHECKLIST_ITEMS)) {
          const items = db.createObjectStore(STORE_CHECKLIST_ITEMS, { keyPath: 'id', autoIncrement: true });
          items.createIndex('checklistId', 'checklistId', { unique: false });
        }
      };
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error);
    });
    return dbPromise;
  }

  function txDone(tx) {
    return new Promise((resolve, reject) => {
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
      tx.onabort = () => reject(tx.error);
    });
  }

  function reqToPromise(req) {
    return new Promise((resolve, reject) => {
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error);
    });
  }

  function formatShortDate(millis) {
    return new Date(millis).toLocaleDateString(undefined, {
      month: 'short',
      day: 'numeric',
      year: 'numeric'
    });
  }

  function formatDateTime(millis) {
    return new Date(millis).toLocaleString(undefined, {
      month: 'short',
      day: 'numeric',
      year: 'numeric',
      hour: 'numeric',
      minute: '2-digit'
    });
  }

  const STATUS_META = {
    BACKLOG: { key: 'BACKLOG', label: 'Backlog', color: '#64748B' },
    IN_PROGRESS: { key: 'IN_PROGRESS', label: 'In Progress', color: '#1976D2' },
    ON_HOLD: { key: 'ON_HOLD', label: 'On Hold', color: '#F57C00' },
    COMPLETED: { key: 'COMPLETED', label: 'Completed', color: '#388E3C' }
  };

  function normalizeStatus(val) {
    if (!val) return 'BACKLOG';
    const upper = String(val).toUpperCase();
    if (upper === 'BLOCKED') return 'ON_HOLD';
    return STATUS_META[upper] ? upper : 'BACKLOG';
  }

  const TAG_COLORS = ['#6750A4', '#004A77', '#006874', '#2E6C44', '#B58300', '#B3261E'];

  const JobStore = {
    STATUS_META,
    STATUS_ORDER: ['IN_PROGRESS', 'ON_HOLD', 'BACKLOG', 'COMPLETED'],
    TAG_COLORS,
    formatShortDate,
    formatDateTime,
    normalizeStatus,

    getPrefs() {
      try {
        const raw = localStorage.getItem(PREFS_KEY);
        return raw ? JSON.parse(raw) : { groupByStatus: true, compactView: false };
      } catch {
        return { groupByStatus: true, compactView: false };
      }
    },

    savePrefs(prefs) {
      try {
        localStorage.setItem(PREFS_KEY, JSON.stringify(prefs));
      } catch {
        // Ignore quota errors on private browsing
      }
    },

    async requestPersistence() {
      if (navigator.storage && navigator.storage.persist) {
        try {
          return await navigator.storage.persist();
        } catch {
          return false;
        }
      }
      return false;
    },

    async getAllJobs() {
      const db = await openDB();
      const tx = db.transaction(STORE_JOBS, 'readonly');
      const items = await reqToPromise(tx.objectStore(STORE_JOBS).getAll());
      return items.map((j) => ({ ...j, status: normalizeStatus(j.status) }));
    },

    async getAllLogs() {
      const db = await openDB();
      const tx = db.transaction(STORE_LOGS, 'readonly');
      return reqToPromise(tx.objectStore(STORE_LOGS).getAll());
    },

    async getJobById(id) {
      const db = await openDB();
      const tx = db.transaction(STORE_JOBS, 'readonly');
      const job = await reqToPromise(tx.objectStore(STORE_JOBS).get(Number(id)));
      return job ? { ...job, status: normalizeStatus(job.status) } : null;
    },

    async getMaxRankForStatus(status) {
      const jobs = await this.getAllJobs();
      return jobs
        .filter((j) => j.status === status)
        .reduce((max, j) => Math.max(max, Number(j.rank) || 0), 0);
    },

    async createJob(data) {
      const db = await openDB();
      const status = normalizeStatus(data.status);
      const maxRank = await this.getMaxRankForStatus(status);
      const now = Date.now();
      const job = {
        title: String(data.title || '').trim(),
        companyOrTeam: String(data.companyOrTeam || '').trim(),
        description: String(data.description || '').trim(),
        status,
        startDateMillis: data.startDateMillis || now,
        targetEndDateMillis: data.targetEndDateMillis || null,
        completedDateMillis: status === 'COMPLETED' ? now : null,
        colorTag: Number.isInteger(data.colorTag) ? data.colorTag : 0,
        createdAtMillis: now,
        holdDueDate: status === 'ON_HOLD' ? (data.holdDueDate || null) : null,
        rank: maxRank + 1,
        reminderTimeMillis: null,
        reminderReason: '',
        isReminderFired: false
      };

      const tx = db.transaction([STORE_JOBS, STORE_LOGS], 'readwrite');
      const jobId = await reqToPromise(tx.objectStore(STORE_JOBS).add(job));
      const logStore = tx.objectStore(STORE_LOGS);
      const dateString = formatShortDate(now);

      logStore.add({
        jobId,
        dateMillis: now,
        dateString,
        summary: 'Issue has been created',
        blockers: '',
        nextSteps: '',
        statusUpdate: 'ON_TRACK',
        createdAtMillis: now
      });

      const holdReason = String(data.holdReason || '').trim();
      if (status === 'ON_HOLD' && holdReason) {
        const holdSummary = job.holdDueDate
          ? `Hold reason: ${holdReason} (Hold until ${formatShortDate(job.holdDueDate)})`
          : `Hold reason: ${holdReason}`;
        logStore.add({
          jobId,
          dateMillis: now + 1,
          dateString,
          summary: holdSummary,
          blockers: holdReason,
          nextSteps: '',
          statusUpdate: 'BLOCKED',
          createdAtMillis: now + 1
        });
      }

      await txDone(tx);
      return jobId;
    },

    async updateJob(job) {
      const db = await openDB();
      const tx = db.transaction(STORE_JOBS, 'readwrite');
      await reqToPromise(tx.objectStore(STORE_JOBS).put({ ...job, status: normalizeStatus(job.status) }));
      await txDone(tx);
    },

    async changeJobStatus(jobId, toStatus, reason = '', holdDueDate = null) {
      const job = await this.getJobById(jobId);
      if (!job) return;
      const from = normalizeStatus(job.status);
      const to = normalizeStatus(toStatus);
      if (from === to) return;

      const now = Date.now();
      const dateString = formatShortDate(now);
      const maxRank = await this.getMaxRankForStatus(to);
      const db = await openDB();
      const tx = db.transaction([STORE_JOBS, STORE_LOGS], 'readwrite');

      job.status = to;
      job.rank = maxRank + 1;
      job.completedDateMillis = to === 'COMPLETED' ? now : null;
      job.holdDueDate = to === 'ON_HOLD' ? (holdDueDate || null) : null;
      tx.objectStore(STORE_JOBS).put(job);

      const logStore = tx.objectStore(STORE_LOGS);
      const statusUpdate = to === 'ON_HOLD' ? 'BLOCKED' : to === 'COMPLETED' ? 'RESOLVED' : 'ON_TRACK';
      const cleanReason = String(reason || '').trim();

      if (!(from === 'BACKLOG' && to === 'IN_PROGRESS') && cleanReason) {
        let reasonSummary = `Reason: ${cleanReason}`;
        if (to === 'ON_HOLD') {
          reasonSummary = holdDueDate
            ? `Hold reason: ${cleanReason} (Hold until ${formatShortDate(holdDueDate)})`
            : `Hold reason: ${cleanReason}`;
        }
        logStore.add({
          jobId: job.id,
          dateMillis: now,
          dateString,
          summary: reasonSummary,
          blockers: to === 'ON_HOLD' ? cleanReason : '',
          nextSteps: '',
          statusUpdate,
          createdAtMillis: now
        });
      }

      logStore.add({
        jobId: job.id,
        dateMillis: now + 1,
        dateString,
        summary: `Status changed from ${STATUS_META[from].label} to ${STATUS_META[to].label}`,
        blockers: '',
        nextSteps: '',
        statusUpdate,
        createdAtMillis: now + 1
      });

      await txDone(tx);
    },

    async checkAndRevertOverdueOnHoldJobs() {
      const jobs = await this.getAllJobs();
      const now = Date.now();
      const overdue = jobs.filter((j) => j.status === 'ON_HOLD' && j.holdDueDate && j.holdDueDate < now);
      if (overdue.length === 0) return 0;

      const db = await openDB();
      const tx = db.transaction([STORE_JOBS, STORE_LOGS], 'readwrite');
      const jobStore = tx.objectStore(STORE_JOBS);
      const logStore = tx.objectStore(STORE_LOGS);
      const dateString = formatShortDate(now);

      for (const job of overdue) {
        jobStore.put({ ...job, status: 'BACKLOG', holdDueDate: null });
        logStore.add({
          jobId: job.id,
          dateMillis: now,
          dateString,
          summary: '[System] Auto-reverted from On Hold to Backlog — hold due date passed.',
          blockers: '',
          nextSteps: '',
          statusUpdate: 'ON_TRACK',
          createdAtMillis: now
        });
      }
      await txDone(tx);
      return overdue.length;
    },

    async deleteJob(jobId) {
      const id = Number(jobId);
      const db = await openDB();
      const tx = db.transaction([STORE_JOBS, STORE_LOGS, STORE_NOTES], 'readwrite');
      tx.objectStore(STORE_JOBS).delete(id);
      const logsIdx = tx.objectStore(STORE_LOGS).index('jobId');
      const logs = await reqToPromise(logsIdx.getAllKeys(IDBKeyRange.only(id)));
      const logStore = tx.objectStore(STORE_LOGS);
      logs.forEach((key) => logStore.delete(key));

      // Mirror Room SET_NULL: preserve notes as standalone when a job is deleted
      const noteStore = tx.objectStore(STORE_NOTES);
      const linkedNotes = await reqToPromise(noteStore.index('linkedJobId').getAll(IDBKeyRange.only(id)));
      linkedNotes.forEach((note) => noteStore.put({ ...note, linkedJobId: null }));
      await txDone(tx);
    },

    async reorderJobs(orderedIds) {
      const db = await openDB();
      const tx = db.transaction(STORE_JOBS, 'readwrite');
      const store = tx.objectStore(STORE_JOBS);
      for (let i = 0; i < orderedIds.length; i++) {
        const job = await reqToPromise(store.get(Number(orderedIds[i])));
        if (job) {
          job.rank = i + 1;
          store.put(job);
        }
      }
      await txDone(tx);
    },

    async addLog(data) {
      const now = Date.now();
      const dateMillis = data.dateMillis || now;
      const log = {
        jobId: Number(data.jobId),
        dateMillis,
        dateString: formatShortDate(dateMillis),
        summary: String(data.summary || '').trim(),
        blockers: String(data.blockers || '').trim(),
        nextSteps: String(data.nextSteps || '').trim(),
        statusUpdate: data.statusUpdate || 'ON_TRACK',
        createdAtMillis: now
      };
      const db = await openDB();
      const tx = db.transaction(STORE_LOGS, 'readwrite');
      const logId = await reqToPromise(tx.objectStore(STORE_LOGS).add(log));
      await txDone(tx);

      // Mirror Android status side-effect
      const job = await this.getJobById(log.jobId);
      if (job) {
        if (log.statusUpdate === 'BLOCKED' && job.status === 'IN_PROGRESS') {
          await this.changeJobStatus(job.id, 'ON_HOLD', log.blockers || 'Blocked via daily log', null);
        } else if (log.statusUpdate === 'RESOLVED' && job.status === 'ON_HOLD') {
          await this.changeJobStatus(job.id, 'IN_PROGRESS', 'Blocker resolved via log', null);
        }
      }
      return logId;
    },

    async updateLog(log) {
      const db = await openDB();
      const tx = db.transaction(STORE_LOGS, 'readwrite');
      await reqToPromise(tx.objectStore(STORE_LOGS).put({
        ...log,
        dateString: formatShortDate(log.dateMillis)
      }));
      await txDone(tx);
    },

    async deleteLog(logId) {
      const db = await openDB();
      const tx = db.transaction(STORE_LOGS, 'readwrite');
      tx.objectStore(STORE_LOGS).delete(Number(logId));
      await txDone(tx);
    },

    async setJobReminder(jobId, reminderTimeMillis, reason) {
      const job = await this.getJobById(jobId);
      if (!job) return;
      const cleanReason = String(reason || '').trim();
      job.reminderTimeMillis = reminderTimeMillis;
      job.reminderReason = cleanReason;
      job.isReminderFired = false;
      await this.updateJob(job);

      const now = Date.now();
      const db = await openDB();
      const tx = db.transaction(STORE_LOGS, 'readwrite');
      tx.objectStore(STORE_LOGS).add({
        jobId: job.id,
        dateMillis: now,
        dateString: formatShortDate(now),
        summary: `Reminder scheduled for ${formatDateTime(reminderTimeMillis)}`,
        blockers: '',
        nextSteps: cleanReason ? `Reminder note: ${cleanReason}` : 'In-app reminder scheduled',
        statusUpdate: 'ON_TRACK',
        createdAtMillis: now
      });
      await txDone(tx);
    },

    async clearJobReminder(jobId, recordLog = true) {
      const job = await this.getJobById(jobId);
      if (!job) return;
      job.reminderTimeMillis = null;
      job.reminderReason = '';
      job.isReminderFired = false;
      await this.updateJob(job);

      if (recordLog) {
        const now = Date.now();
        const db = await openDB();
        const tx = db.transaction(STORE_LOGS, 'readwrite');
        tx.objectStore(STORE_LOGS).add({
          jobId: job.id,
          dateMillis: now,
          dateString: formatShortDate(now),
          summary: 'Reminder cleared',
          blockers: '',
          nextSteps: '',
          statusUpdate: 'ON_TRACK',
          createdAtMillis: now
        });
        await txDone(tx);
      }
    },

    async markReminderFired(jobId) {
      const job = await this.getJobById(jobId);
      if (!job || job.isReminderFired) return;
      job.isReminderFired = true;
      await this.updateJob(job);
    },

    // ---- Notes CRUD ----
    async getAllNotes() {
      const db = await openDB();
      const tx = db.transaction(STORE_NOTES, 'readonly');
      return reqToPromise(tx.objectStore(STORE_NOTES).getAll());
    },

    async createNote(data) {
      const now = Date.now();
      const note = {
        title: String(data.title || '').trim(),
        content: String(data.content || '').trim(),
        colorTag: data.colorTag === null || data.colorTag === undefined ? null : Number(data.colorTag),
        isPinned: Boolean(data.isPinned),
        linkedJobId: data.linkedJobId ? Number(data.linkedJobId) : null,
        createdAt: now,
        updatedAt: now
      };
      const db = await openDB();
      const tx = db.transaction(STORE_NOTES, 'readwrite');
      const id = await reqToPromise(tx.objectStore(STORE_NOTES).add(note));
      await txDone(tx);
      return id;
    },

    async updateNote(note) {
      const db = await openDB();
      const tx = db.transaction(STORE_NOTES, 'readwrite');
      await reqToPromise(tx.objectStore(STORE_NOTES).put({
        ...note,
        title: String(note.title || '').trim(),
        content: String(note.content || '').trim(),
        colorTag: note.colorTag === null || note.colorTag === undefined ? null : Number(note.colorTag),
        isPinned: Boolean(note.isPinned),
        linkedJobId: note.linkedJobId ? Number(note.linkedJobId) : null,
        updatedAt: Date.now()
      }));
      await txDone(tx);
    },

    async toggleNotePin(noteId, nextPinned) {
      const db = await openDB();
      const tx = db.transaction(STORE_NOTES, 'readwrite');
      const store = tx.objectStore(STORE_NOTES);
      const note = await reqToPromise(store.get(Number(noteId)));
      if (note) {
        note.isPinned = Boolean(nextPinned);
        note.updatedAt = Date.now();
        store.put(note);
      }
      await txDone(tx);
    },

    async deleteNote(noteId) {
      const db = await openDB();
      const tx = db.transaction(STORE_NOTES, 'readwrite');
      tx.objectStore(STORE_NOTES).delete(Number(noteId));
      await txDone(tx);
    },

    // ---- Checklists CRUD ----
    async getAllChecklists() {
      const db = await openDB();
      const tx = db.transaction(STORE_CHECKLISTS, 'readonly');
      return reqToPromise(tx.objectStore(STORE_CHECKLISTS).getAll());
    },

    async getAllChecklistItems() {
      const db = await openDB();
      const tx = db.transaction(STORE_CHECKLIST_ITEMS, 'readonly');
      return reqToPromise(tx.objectStore(STORE_CHECKLIST_ITEMS).getAll());
    },

    async createChecklist(data) {
      const checklist = {
        title: String(data.title || '').trim(),
        description: String(data.description || '').trim(),
        colorTag: Number.isInteger(data.colorTag) ? data.colorTag : 0,
        createdAt: Date.now()
      };
      const db = await openDB();
      const tx = db.transaction(STORE_CHECKLISTS, 'readwrite');
      const id = await reqToPromise(tx.objectStore(STORE_CHECKLISTS).add(checklist));
      await txDone(tx);
      return id;
    },

    async updateChecklist(checklist) {
      const db = await openDB();
      const tx = db.transaction(STORE_CHECKLISTS, 'readwrite');
      await reqToPromise(tx.objectStore(STORE_CHECKLISTS).put({
        ...checklist,
        title: String(checklist.title || '').trim(),
        description: String(checklist.description || '').trim(),
        colorTag: Number.isInteger(checklist.colorTag) ? checklist.colorTag : 0
      }));
      await txDone(tx);
    },

    async deleteChecklist(checklistId) {
      const id = Number(checklistId);
      const db = await openDB();
      const tx = db.transaction([STORE_CHECKLISTS, STORE_CHECKLIST_ITEMS], 'readwrite');
      tx.objectStore(STORE_CHECKLISTS).delete(id);
      const itemStore = tx.objectStore(STORE_CHECKLIST_ITEMS);
      const keys = await reqToPromise(itemStore.index('checklistId').getAllKeys(IDBKeyRange.only(id)));
      keys.forEach((k) => itemStore.delete(k));
      await txDone(tx);
    },

    async addChecklistItem(checklistId, text, position = 0) {
      const item = {
        checklistId: Number(checklistId),
        text: String(text || '').trim(),
        isChecked: false,
        position: Number(position) || 0,
        createdAt: Date.now()
      };
      const db = await openDB();
      const tx = db.transaction(STORE_CHECKLIST_ITEMS, 'readwrite');
      const id = await reqToPromise(tx.objectStore(STORE_CHECKLIST_ITEMS).add(item));
      await txDone(tx);
      return id;
    },

    async updateChecklistItem(item) {
      const db = await openDB();
      const tx = db.transaction(STORE_CHECKLIST_ITEMS, 'readwrite');
      await reqToPromise(tx.objectStore(STORE_CHECKLIST_ITEMS).put({
        ...item,
        text: String(item.text || '').trim()
      }));
      await txDone(tx);
    },

    async toggleChecklistItem(itemId, isChecked) {
      const db = await openDB();
      const tx = db.transaction(STORE_CHECKLIST_ITEMS, 'readwrite');
      const store = tx.objectStore(STORE_CHECKLIST_ITEMS);
      const item = await reqToPromise(store.get(Number(itemId)));
      if (item) {
        item.isChecked = Boolean(isChecked);
        store.put(item);
      }
      await txDone(tx);
    },

    async deleteChecklistItem(itemId) {
      const db = await openDB();
      const tx = db.transaction(STORE_CHECKLIST_ITEMS, 'readwrite');
      tx.objectStore(STORE_CHECKLIST_ITEMS).delete(Number(itemId));
      await txDone(tx);
    },

    async reorderChecklistItems(orderedIds) {
      const db = await openDB();
      const tx = db.transaction(STORE_CHECKLIST_ITEMS, 'readwrite');
      const store = tx.objectStore(STORE_CHECKLIST_ITEMS);
      for (let i = 0; i < orderedIds.length; i++) {
        const item = await reqToPromise(store.get(Number(orderedIds[i])));
        if (item) {
          item.position = i;
          store.put(item);
        }
      }
      await txDone(tx);
    },

    async setAllChecklistItemsChecked(checklistId, checked) {
      const id = Number(checklistId);
      const db = await openDB();
      const tx = db.transaction(STORE_CHECKLIST_ITEMS, 'readwrite');
      const store = tx.objectStore(STORE_CHECKLIST_ITEMS);
      const items = await reqToPromise(store.index('checklistId').getAll(IDBKeyRange.only(id)));
      items.forEach((item) => store.put({ ...item, isChecked: Boolean(checked) }));
      await txDone(tx);
    },

    async deleteCompletedChecklistItems(checklistId) {
      const id = Number(checklistId);
      const db = await openDB();
      const tx = db.transaction(STORE_CHECKLIST_ITEMS, 'readwrite');
      const store = tx.objectStore(STORE_CHECKLIST_ITEMS);
      const items = await reqToPromise(store.index('checklistId').getAll(IDBKeyRange.only(id)));
      items.filter((i) => i.isChecked).forEach((i) => store.delete(i.id));
      await txDone(tx);
    },

    async exportBackup() {
      const [jobs, jobLogs, notes, checklists, checklistItems] = await Promise.all([
        this.getAllJobs(),
        this.getAllLogs(),
        this.getAllNotes(),
        this.getAllChecklists(),
        this.getAllChecklistItems()
      ]);
      return {
        app: 'One Tracker Web',
        schemaVersion: 2,
        exportedAt: new Date().toISOString(),
        prefs: this.getPrefs(),
        jobs,
        jobLogs,
        notes,
        checklists,
        checklistItems
      };
    },

    async importBackup(payload) {
      if (!payload || !Array.isArray(payload.jobs) || !Array.isArray(payload.jobLogs)) {
        throw new Error('Invalid backup file format.');
      }
      const hasV2 = Array.isArray(payload.notes) || Array.isArray(payload.checklists) || Array.isArray(payload.checklistItems);
      const stores = hasV2
        ? [STORE_JOBS, STORE_LOGS, STORE_NOTES, STORE_CHECKLISTS, STORE_CHECKLIST_ITEMS]
        : [STORE_JOBS, STORE_LOGS];

      const db = await openDB();
      const tx = db.transaction(stores, 'readwrite');
      const jobStore = tx.objectStore(STORE_JOBS);
      const logStore = tx.objectStore(STORE_LOGS);
      jobStore.clear();
      logStore.clear();
      payload.jobs.forEach((j) => jobStore.put({ ...j, status: normalizeStatus(j.status) }));
      payload.jobLogs.forEach((l) => logStore.put(l));

      let notesCount = 0;
      let checklistsCount = 0;
      if (hasV2) {
        const noteStore = tx.objectStore(STORE_NOTES);
        const clStore = tx.objectStore(STORE_CHECKLISTS);
        const itemStore = tx.objectStore(STORE_CHECKLIST_ITEMS);
        noteStore.clear();
        clStore.clear();
        itemStore.clear();
        if (Array.isArray(payload.notes)) {
          payload.notes.forEach((n) => noteStore.put(n));
          notesCount = payload.notes.length;
        }
        if (Array.isArray(payload.checklists)) {
          payload.checklists.forEach((c) => clStore.put(c));
          checklistsCount = payload.checklists.length;
        }
        if (Array.isArray(payload.checklistItems)) {
          payload.checklistItems.forEach((it) => itemStore.put(it));
        }
      }
      await txDone(tx);

      if (payload.prefs && typeof payload.prefs === 'object') {
        this.savePrefs({
          groupByStatus: Boolean(payload.prefs.groupByStatus),
          compactView: Boolean(payload.prefs.compactView)
        });
      }
      return {
        jobs: payload.jobs.length,
        logs: payload.jobLogs.length,
        notes: notesCount,
        checklists: checklistsCount
      };
    }
  };

  global.JobStore = JobStore;
})(window);
