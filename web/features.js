/* One Tracker Web App (PWA) - Notes, Checklists & About Me */
(function (global) {
  'use strict';

  const Store = global.JobStore;

  function createFeatures(ctx) {
    const { state, els, escapeHtml, showToast, openModal, closeModal, refreshData, openJobById } = ctx;

    // ================== NOTES ==================
    function getFilteredNotes() {
      const q = (state.noteSearch || '').trim().toLowerCase();
      const jobsMap = new Map(state.jobs.map((j) => [j.id, j]));

      const filtered = state.notes.filter((note) => {
        const filter = state.noteFilter || 'ALL';
        const matchFilter =
          filter === 'ALL' ||
          (filter === 'STANDALONE' && !note.linkedJobId) ||
          (filter === 'LINKED_JOB' && Boolean(note.linkedJobId));

        const linkedJob = note.linkedJobId ? jobsMap.get(note.linkedJobId) : null;
        const matchSearch =
          !q ||
          note.title.toLowerCase().includes(q) ||
          note.content.toLowerCase().includes(q) ||
          (linkedJob && linkedJob.title.toLowerCase().includes(q));

        return matchFilter && matchSearch;
      });

      const sortMode = state.noteSort || 'UPDATED';
      filtered.sort((a, b) => {
        if (a.isPinned !== b.isPinned) return a.isPinned ? -1 : 1;
        if (sortMode === 'CREATED') return (b.createdAt || 0) - (a.createdAt || 0);
        return (b.updatedAt || 0) - (a.updatedAt || 0);
      });
      return { filtered, jobsMap };
    }

    function renderNotesView() {
      const { filtered, jobsMap } = getFilteredNotes();
      const allCount = state.notes.length;
      const standaloneCount = state.notes.filter((n) => !n.linkedJobId).length;
      const linkedCount = state.notes.filter((n) => Boolean(n.linkedJobId)).length;

      const filters = [
        { key: 'ALL', label: `All (${allCount})` },
        { key: 'STANDALONE', label: `Standalone (${standaloneCount})` },
        { key: 'LINKED_JOB', label: `Linked (${linkedCount})` }
      ];

      const listHtml = filtered.length
        ? `<div class="notes-list">${filtered.map((n) => renderNoteCard(n, jobsMap)).join('')}</div>`
        : `<div class="empty-state">
            <span class="empty-icon" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="8" y1="13" x2="16" y2="13"/><line x1="8" y1="17" x2="13" y2="17"/></svg>
            </span>
            <h2>${allCount ? 'No matching notes' : 'No notes yet'}</h2>
            <p>${allCount ? 'Try clearing your search or switching filter.' : 'Tap "New Note" below to write a standalone memo or link one to a job.'}</p>
            ${allCount
              ? '<button id="btn-notes-reset" class="btn btn-tonal" type="button">Reset Filters</button>'
              : '<button id="btn-notes-empty-add" class="btn btn-primary" type="button">Create First Note</button>'}
          </div>`;

      els.viewNotes.innerHTML = `
        <div class="chip-row" role="tablist" aria-label="Filter notes">
          ${filters.map((f) => `<button type="button" class="filter-chip ${state.noteFilter === f.key ? 'is-active' : ''}" data-note-filter="${f.key}">${escapeHtml(f.label)}</button>`).join('')}
          <button type="button" id="btn-note-sort" class="filter-chip chip-sort">Sort: ${state.noteSort === 'CREATED' ? 'Created' : 'Updated'}</button>
        </div>
        <div class="search-row">
          <div class="search-box">
            <svg class="search-icon" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
            <input id="notes-search-input" type="search" placeholder="Search notes or linked jobs..." value="${escapeHtml(state.noteSearch || '')}" autocomplete="off" />
            <button id="btn-clear-note-search" class="search-clear" type="button" aria-label="Clear search" ${state.noteSearch ? '' : 'hidden'}>&times;</button>
          </div>
        </div>
        ${listHtml}
      `;

      els.viewNotes.querySelectorAll('[data-note-filter]').forEach((btn) => {
        btn.addEventListener('click', () => {
          state.noteFilter = btn.dataset.noteFilter;
          renderNotesView();
        });
      });

      document.getElementById('btn-note-sort').addEventListener('click', () => {
        state.noteSort = state.noteSort === 'CREATED' ? 'UPDATED' : 'CREATED';
        renderNotesView();
      });

      const searchEl = document.getElementById('notes-search-input');
      const clearEl = document.getElementById('btn-clear-note-search');
      searchEl.addEventListener('input', () => {
        state.noteSearch = searchEl.value;
        clearEl.hidden = !state.noteSearch;
        const { filtered: nextFiltered, jobsMap: nextMap } = getFilteredNotes();
        const container = els.viewNotes.querySelector('.notes-list');
        if (container) {
          container.innerHTML = nextFiltered.map((n) => renderNoteCard(n, nextMap)).join('');
          bindNoteCardEvents();
        } else {
          renderNotesView();
          const newInput = document.getElementById('notes-search-input');
          if (newInput) {
            newInput.focus();
            newInput.setSelectionRange(newInput.value.length, newInput.value.length);
          }
        }
      });

      clearEl.addEventListener('click', () => {
        state.noteSearch = '';
        renderNotesView();
      });

      const resetBtn = document.getElementById('btn-notes-reset');
      if (resetBtn) {
        resetBtn.addEventListener('click', () => {
          state.noteFilter = 'ALL';
          state.noteSearch = '';
          renderNotesView();
        });
      }
      const addEmptyBtn = document.getElementById('btn-notes-empty-add');
      if (addEmptyBtn) addEmptyBtn.addEventListener('click', () => openNoteModal(null));

      bindNoteCardEvents();
    }

    function renderNoteCard(note, jobsMap) {
      const color = note.colorTag !== null && note.colorTag !== undefined
        ? Store.TAG_COLORS[note.colorTag % Store.TAG_COLORS.length]
        : null;
      const linkedJob = note.linkedJobId ? jobsMap.get(note.linkedJobId) : null;
      return `
        <article class="note-card" data-note-id="${note.id}" style="${color ? `border-left: 5px solid ${color};` : ''}">
          <div class="note-card-header">
            <h3 class="note-card-title">${escapeHtml(note.title || 'Untitled Note')}</h3>
            <button type="button" class="icon-btn icon-btn-sm ${note.isPinned ? 'is-pinned' : ''}" data-pin-note="${note.id}" data-pinned="${note.isPinned}" aria-label="${note.isPinned ? 'Unpin note' : 'Pin note'}" title="${note.isPinned ? 'Unpin' : 'Pin'}">
              <svg viewBox="0 0 24 24" width="18" height="18" fill="${note.isPinned ? 'currentColor' : 'none'}" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 17v5"/><path d="M9 10.76a2 2 0 0 1-1.11 1.79l-1.78.9A2 2 0 0 0 5 15.24V16a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1v-.76a2 2 0 0 0-1.11-1.79l-1.78-.9A2 2 0 0 1 15 10.76V7a1 1 0 0 1 1-1 1 1 0 0 0 1-1V4a1 1 0 0 0-1-1H8a1 1 0 0 0-1 1v1a1 1 0 0 0 1 1 1 1 0 0 1 1 1z"/></svg>
            </button>
          </div>
          ${note.content ? `<p class="note-card-content">${escapeHtml(note.content)}</p>` : ''}
          <div class="note-card-meta">
            <span class="pill">${escapeHtml(Store.formatShortDate(note.updatedAt || note.createdAt))}</span>
            ${linkedJob ? `<button type="button" class="pill pill-link" data-open-linked-job="${linkedJob.id}">Job: ${escapeHtml(linkedJob.title)}</button>` : '<span class="pill">Standalone</span>'}
          </div>
        </article>`;
    }

    function bindNoteCardEvents() {
      els.viewNotes.querySelectorAll('.note-card').forEach((card) => {
        card.addEventListener('click', (e) => {
          if (e.target.closest('[data-pin-note]') || e.target.closest('[data-open-linked-job]')) return;
          const note = state.notes.find((n) => n.id === Number(card.dataset.noteId));
          if (note) openNoteModal(note);
        });
      });

      els.viewNotes.querySelectorAll('[data-pin-note]').forEach((btn) => {
        btn.addEventListener('click', async (e) => {
          e.stopPropagation();
          const next = btn.dataset.pinned !== 'true';
          await Store.toggleNotePin(Number(btn.dataset.pinNote), next);
          showToast(next ? 'Note pinned' : 'Note unpinned');
          await refreshData();
        });
      });

      els.viewNotes.querySelectorAll('[data-open-linked-job]').forEach((btn) => {
        btn.addEventListener('click', (e) => {
          e.stopPropagation();
          openJobById(Number(btn.dataset.openLinkedJob));
        });
      });
    }

    function openNoteModal(existingNote, presetJobId = null) {
      const isEdit = Boolean(existingNote);
      const selectedColor = existingNote ? existingNote.colorTag : null;
      const linkedJobId = existingNote ? existingNote.linkedJobId : (presetJobId || null);
      const isPinned = existingNote ? Boolean(existingNote.isPinned) : false;

      const html = `
        <h2 class="modal-title">${isEdit ? 'Edit Note' : 'New Note'}</h2>
        <p class="modal-subtitle">${isEdit ? 'Update your memo or linked job.' : 'Write a standalone memo or link it to a job.'}</p>
        <form id="note-form">
          <div class="form-field">
            <label class="form-label" for="note-title">Title</label>
            <input id="note-title" class="form-input" maxlength="140" value="${escapeHtml(existingNote ? existingNote.title : '')}" placeholder="Note title" />
          </div>
          <div class="form-field">
            <label class="form-label" for="note-content">Content</label>
            <textarea id="note-content" class="form-textarea" style="min-height:130px" placeholder="Write your thoughts...">${escapeHtml(existingNote ? existingNote.content : '')}</textarea>
          </div>
          <div class="form-field">
            <label class="form-label" for="note-linked-job">Link to Job (optional)</label>
            <select id="note-linked-job" class="form-select">
              <option value="">Standalone (no job linked)</option>
              ${state.jobs.map((j) => `<option value="${j.id}" ${linkedJobId === j.id ? 'selected' : ''}>${escapeHtml(j.title)} (${escapeHtml(Store.STATUS_META[j.status].label)})</option>`).join('')}
            </select>
          </div>
          <div class="form-field">
            <span class="form-label">Color Tag</span>
            <div class="color-picker-row">
              <button type="button" class="color-swatch color-swatch-none ${selectedColor === null || selectedColor === undefined ? 'is-selected' : ''}" data-note-color="" aria-label="No color">&times;</button>
              ${Store.TAG_COLORS.map((c, i) => `<button type="button" class="color-swatch ${selectedColor === i ? 'is-selected' : ''}" data-note-color="${i}" style="background:${c}" aria-label="Color tag ${i + 1}"></button>`).join('')}
            </div>
          </div>
          <label class="checkbox-row">
            <input id="note-pinned" type="checkbox" ${isPinned ? 'checked' : ''} />
            <span>Pin this note to the top</span>
          </label>
          <div class="modal-actions" style="justify-content:${isEdit ? 'space-between' : 'flex-end'}">
            ${isEdit ? '<button type="button" id="btn-delete-note" class="btn btn-danger">Delete</button>' : ''}
            <div style="display:flex;gap:8px">
              <button type="button" class="btn btn-outlined" data-close-modal>Cancel</button>
              <button type="submit" class="btn btn-primary">${isEdit ? 'Save' : 'Create Note'}</button>
            </div>
          </div>
        </form>
      `;

      openModal(html, (root) => {
        let chosenColor = selectedColor === undefined ? null : selectedColor;
        root.querySelectorAll('[data-note-color]').forEach((sw) => {
          sw.addEventListener('click', () => {
            chosenColor = sw.dataset.noteColor === '' ? null : Number(sw.dataset.noteColor);
            root.querySelectorAll('[data-note-color]').forEach((x) => x.classList.toggle('is-selected', x === sw));
          });
        });

        root.querySelector('[data-close-modal]').addEventListener('click', closeModal);
        const delBtn = root.querySelector('#btn-delete-note');
        if (delBtn) {
          delBtn.addEventListener('click', async () => {
            if (!confirm('Delete this note?')) return;
            await Store.deleteNote(existingNote.id);
            closeModal();
            showToast('Note deleted');
            await refreshData();
          });
        }

        root.querySelector('#note-form').addEventListener('submit', async (e) => {
          e.preventDefault();
          const title = root.querySelector('#note-title').value.trim();
          const content = root.querySelector('#note-content').value.trim();
          if (!title && !content) {
            showToast('Enter a title or content');
            return;
          }
          const jobVal = root.querySelector('#note-linked-job').value;
          const payload = {
            title: title || 'Untitled Note',
            content,
            colorTag: chosenColor,
            isPinned: root.querySelector('#note-pinned').checked,
            linkedJobId: jobVal ? Number(jobVal) : null
          };

          if (isEdit) {
            await Store.updateNote({ ...existingNote, ...payload });
            showToast('Note updated');
          } else {
            await Store.createNote(payload);
            showToast('Note saved');
          }
          closeModal();
          await refreshData();
        });
      });
    }

    // ================== CHECKLISTS ==================
    function renderChecklistsView() {
      if (state.selectedChecklistId !== null) {
        const cl = state.checklists.find((c) => c.id === state.selectedChecklistId);
        if (cl) {
          renderChecklistDetail(cl);
          return;
        }
        state.selectedChecklistId = null;
      }

      if (state.checklists.length === 0) {
        els.viewChecklists.innerHTML = `
          <div class="empty-state">
            <span class="empty-icon" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="9 11 12 14 22 4"/><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"/></svg>
            </span>
            <h2>No checklists yet</h2>
            <p>Create reusable checklists you can check off, reset, and repeat anytime.</p>
            <button id="btn-cl-empty-add" class="btn btn-primary" type="button">Create First Checklist</button>
          </div>`;
        document.getElementById('btn-cl-empty-add').addEventListener('click', () => openChecklistModal(null));
        return;
      }

      const itemsByCl = new Map();
      state.checklistItems.forEach((it) => {
        if (!itemsByCl.has(it.checklistId)) itemsByCl.set(it.checklistId, []);
        itemsByCl.get(it.checklistId).push(it);
      });

      const sorted = [...state.checklists].sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
      els.viewChecklists.innerHTML = `
        <div class="checklist-grid">
          ${sorted.map((cl) => {
            const items = itemsByCl.get(cl.id) || [];
            const done = items.filter((i) => i.isChecked).length;
            const total = items.length;
            const pct = total ? Math.round((done / total) * 100) : 0;
            const color = Store.TAG_COLORS[(cl.colorTag || 0) % Store.TAG_COLORS.length];
            return `
              <article class="checklist-card" data-checklist-id="${cl.id}">
                <div class="job-card-accent" style="background:${color}"></div>
                <div class="checklist-card-body">
                  <div class="job-card-top">
                    <div style="min-width:0;flex:1">
                      <h3 class="job-card-title">${escapeHtml(cl.title)}</h3>
                      ${cl.description ? `<p class="job-card-desc">${escapeHtml(cl.description)}</p>` : ''}
                    </div>
                    <span class="pill" style="color:${color};font-weight:700">${done}/${total}</span>
                  </div>
                  <div class="progress-track" aria-hidden="true">
                    <div class="progress-fill" style="width:${pct}%;background:${color}"></div>
                  </div>
                  <div class="checklist-card-foot">
                    <span>${total === 0 ? 'No items yet' : `${pct}% complete`}</span>
                    ${done > 0 ? `<button type="button" class="btn btn-text btn-sm" data-quick-reset="${cl.id}">Reset</button>` : ''}
                  </div>
                </div>
              </article>`;
          }).join('')}
        </div>`;

      els.viewChecklists.querySelectorAll('.checklist-card').forEach((card) => {
        card.addEventListener('click', (e) => {
          if (e.target.closest('[data-quick-reset]')) return;
          state.selectedChecklistId = Number(card.dataset.checklistId);
          ctx.render();
          window.scrollTo({ top: 0, behavior: 'instant' });
        });
      });

      els.viewChecklists.querySelectorAll('[data-quick-reset]').forEach((btn) => {
        btn.addEventListener('click', async (e) => {
          e.stopPropagation();
          await Store.setAllChecklistItemsChecked(Number(btn.dataset.quickReset), false);
          showToast('Checklist reset');
          await refreshData();
        });
      });
    }

    function renderChecklistDetail(cl) {
      const items = state.checklistItems
        .filter((i) => i.checklistId === cl.id)
        .sort((a, b) => (a.position - b.position) || (a.createdAt - b.createdAt));
      const done = items.filter((i) => i.isChecked).length;
      const total = items.length;
      const pct = total ? Math.round((done / total) * 100) : 0;
      const color = Store.TAG_COLORS[(cl.colorTag || 0) % Store.TAG_COLORS.length];

      els.viewChecklists.innerHTML = `
        <div class="detail-hero">
          <div class="detail-header-row">
            <div style="min-width:0;flex:1">
              <h2 class="detail-title">${escapeHtml(cl.title)}</h2>
              ${cl.description ? `<div class="detail-team">${escapeHtml(cl.description)}</div>` : ''}
            </div>
            <span class="pill" style="color:${color};font-weight:700">${done}/${total}</span>
          </div>
          <div class="progress-track" style="margin-top:12px;height:8px">
            <div class="progress-fill" style="width:${pct}%;background:${color}"></div>
          </div>
          <div class="detail-toolbar">
            <button id="btn-cl-edit" class="btn btn-tonal btn-sm" type="button">Edit</button>
            <button id="btn-cl-check-all" class="btn btn-outlined btn-sm" type="button" ${total === 0 || done === total ? 'disabled' : ''}>Check All</button>
            <button id="btn-cl-reset-all" class="btn btn-outlined btn-sm" type="button" ${done === 0 ? 'disabled' : ''}>Reset All</button>
            <button id="btn-cl-clear-done" class="btn btn-outlined btn-sm" type="button" ${done === 0 ? 'disabled' : ''}>Clear Done</button>
            <button id="btn-cl-delete" class="btn btn-danger btn-sm" type="button">Delete</button>
          </div>
        </div>

        <form id="cl-add-item-form" class="add-item-row">
          <input id="cl-new-item-input" class="form-input" type="text" placeholder="Add checklist item..." maxlength="180" autocomplete="off" />
          <button class="btn btn-primary" type="submit">Add</button>
        </form>

        ${items.length === 0
          ? `<div class="empty-state"><h2>No items yet</h2><p>Type an item above and tap Add to start building this checklist.</p></div>`
          : `<div class="checklist-items">
              ${items.map((it, idx) => `
                <div class="cl-item ${it.isChecked ? 'is-checked' : ''}" data-item-id="${it.id}">
                  <button type="button" class="cl-check-btn" data-toggle-item="${it.id}" data-checked="${it.isChecked}" aria-label="${it.isChecked ? 'Uncheck item' : 'Check item'}" style="${it.isChecked ? `background:${color};border-color:${color}` : ''}">
                    ${it.isChecked ? '<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="#fff" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg>' : ''}
                  </button>
                  <button type="button" class="cl-item-text" data-edit-item="${it.id}">${escapeHtml(it.text)}</button>
                  <div class="cl-item-actions">
                    <button type="button" class="move-btn" data-move-item="up" data-item-id="${it.id}" ${idx === 0 ? 'disabled' : ''} aria-label="Move item up">
                      <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2"><polyline points="18 15 12 9 6 15"/></svg>
                    </button>
                    <button type="button" class="move-btn" data-move-item="down" data-item-id="${it.id}" ${idx === items.length - 1 ? 'disabled' : ''} aria-label="Move item down">
                      <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2"><polyline points="6 9 12 15 18 9"/></svg>
                    </button>
                    <button type="button" class="move-btn" data-del-item="${it.id}" aria-label="Delete item" style="color:var(--danger)">&times;</button>
                  </div>
                </div>`).join('')}
            </div>`}`;

      document.getElementById('cl-add-item-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        const input = document.getElementById('cl-new-item-input');
        const text = input.value.trim();
        if (!text) return;
        await Store.addChecklistItem(cl.id, text, items.length);
        await refreshData();
        document.getElementById('cl-new-item-input')?.focus();
      });

      document.getElementById('btn-cl-edit').addEventListener('click', () => openChecklistModal(cl));
      document.getElementById('btn-cl-check-all').addEventListener('click', async () => {
        await Store.setAllChecklistItemsChecked(cl.id, true);
        showToast('All items checked');
        await refreshData();
      });
      document.getElementById('btn-cl-reset-all').addEventListener('click', async () => {
        await Store.setAllChecklistItemsChecked(cl.id, false);
        showToast('Checklist reset');
        await refreshData();
      });
      document.getElementById('btn-cl-clear-done').addEventListener('click', async () => {
        if (!confirm('Remove all completed items from this checklist?')) return;
        await Store.deleteCompletedChecklistItems(cl.id);
        showToast('Completed items removed');
        await refreshData();
      });
      document.getElementById('btn-cl-delete').addEventListener('click', async () => {
        if (!confirm(`Delete checklist "${cl.title}" and all its items?`)) return;
        await Store.deleteChecklist(cl.id);
        state.selectedChecklistId = null;
        showToast('Checklist deleted');
        await refreshData();
      });

      els.viewChecklists.querySelectorAll('[data-toggle-item]').forEach((btn) => {
        btn.addEventListener('click', async () => {
          const next = btn.dataset.checked !== 'true';
          await Store.toggleChecklistItem(Number(btn.dataset.toggleItem), next);
          await refreshData();
        });
      });

      els.viewChecklists.querySelectorAll('[data-edit-item]').forEach((btn) => {
        btn.addEventListener('click', () => {
          const item = items.find((i) => i.id === Number(btn.dataset.editItem));
          if (!item) return;
          openModal(`
            <h2 class="modal-title">Edit Item</h2>
            <form id="cl-edit-item-form">
              <div class="form-field">
                <input id="cl-item-edit-input" class="form-input" required maxlength="180" value="${escapeHtml(item.text)}" />
              </div>
              <div class="modal-actions">
                <button type="button" class="btn btn-outlined" data-close-modal>Cancel</button>
                <button type="submit" class="btn btn-primary">Save</button>
              </div>
            </form>
          `, (root) => {
            root.querySelector('[data-close-modal]').addEventListener('click', closeModal);
            root.querySelector('#cl-edit-item-form').addEventListener('submit', async (e) => {
              e.preventDefault();
              const txt = root.querySelector('#cl-item-edit-input').value.trim();
              if (!txt) return;
              await Store.updateChecklistItem({ ...item, text: txt });
              closeModal();
              await refreshData();
            });
          });
        });
      });

      els.viewChecklists.querySelectorAll('[data-move-item]').forEach((btn) => {
        btn.addEventListener('click', async () => {
          const ids = items.map((i) => i.id);
          const idx = ids.indexOf(Number(btn.dataset.itemId));
          if (idx === -1) return;
          if (btn.dataset.moveItem === 'up' && idx > 0) {
            [ids[idx - 1], ids[idx]] = [ids[idx], ids[idx - 1]];
          } else if (btn.dataset.moveItem === 'down' && idx < ids.length - 1) {
            [ids[idx + 1], ids[idx]] = [ids[idx], ids[idx + 1]];
          }
          await Store.reorderChecklistItems(ids);
          await refreshData();
        });
      });

      els.viewChecklists.querySelectorAll('[data-del-item]').forEach((btn) => {
        btn.addEventListener('click', async () => {
          await Store.deleteChecklistItem(Number(btn.dataset.delItem));
          await refreshData();
        });
      });
    }

    function openChecklistModal(existing) {
      const isEdit = Boolean(existing);
      const colorTag = existing ? (existing.colorTag || 0) : 0;

      openModal(`
        <h2 class="modal-title">${isEdit ? 'Edit Checklist' : 'New Checklist'}</h2>
        <p class="modal-subtitle">${isEdit ? 'Update checklist title, description, or color.' : 'Create a reusable checklist for routines or reviews.'}</p>
        <form id="cl-form">
          <div class="form-field">
            <label class="form-label" for="cl-title">Title *</label>
            <input id="cl-title" class="form-input" required maxlength="100" value="${escapeHtml(existing ? existing.title : '')}" placeholder="e.g. Weekly Release Checklist" />
          </div>
          <div class="form-field">
            <label class="form-label" for="cl-desc">Description</label>
            <textarea id="cl-desc" class="form-textarea" placeholder="Optional">${escapeHtml(existing ? existing.description : '')}</textarea>
          </div>
          <div class="form-field">
            <span class="form-label">Color Tag</span>
            <div class="color-picker-row">
              ${Store.TAG_COLORS.map((c, i) => `<button type="button" class="color-swatch ${colorTag === i ? 'is-selected' : ''}" data-cl-color="${i}" style="background:${c}" aria-label="Color tag ${i + 1}"></button>`).join('')}
            </div>
          </div>
          <div class="modal-actions">
            <button type="button" class="btn btn-outlined" data-close-modal>Cancel</button>
            <button type="submit" class="btn btn-primary">${isEdit ? 'Save' : 'Create'}</button>
          </div>
        </form>
      `, (root) => {
        let chosenColor = colorTag;
        root.querySelectorAll('[data-cl-color]').forEach((sw) => {
          sw.addEventListener('click', () => {
            chosenColor = Number(sw.dataset.clColor);
            root.querySelectorAll('[data-cl-color]').forEach((x) => x.classList.toggle('is-selected', x === sw));
          });
        });
        root.querySelector('[data-close-modal]').addEventListener('click', closeModal);
        root.querySelector('#cl-form').addEventListener('submit', async (e) => {
          e.preventDefault();
          const title = root.querySelector('#cl-title').value.trim();
          if (!title) return;
          const payload = {
            title,
            description: root.querySelector('#cl-desc').value.trim(),
            colorTag: chosenColor
          };
          if (isEdit) {
            await Store.updateChecklist({ ...existing, ...payload });
            showToast('Checklist updated');
          } else {
            const newId = await Store.createChecklist(payload);
            state.selectedChecklistId = newId;
            showToast('Checklist created');
          }
          closeModal();
          await refreshData();
        });
      });
    }

    // ================== ABOUT ME ==================
    function copyText(label, value) {
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(value)
          .then(() => showToast(`${label} copied`))
          .catch(() => showToast(value));
      } else {
        showToast(value);
      }
    }

    function renderAboutView() {
      const contacts = [
        {
          id: 'github',
          label: 'GITHUB',
          value: 'RajeshKilladi',
          copyVal: 'https://github.com/RajeshKilladi',
          href: 'https://github.com/RajeshKilladi',
          external: true,
          icon: '<svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="16 18 22 12 16 6"/><polyline points="8 6 2 12 8 18"/></svg>'
        },
        {
          id: 'linkedin',
          label: 'LINKEDIN',
          value: 'rajesh-killadi',
          copyVal: 'https://www.linkedin.com/in/rajesh-killadi/',
          href: 'https://www.linkedin.com/in/rajesh-killadi/',
          external: true,
          icon: '<svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="7" width="20" height="14" rx="2"/><path d="M16 7V5a2 2 0 0 0-2-2h-4a2 2 0 0 0-2 2v2"/></svg>'
        },
        {
          id: 'email',
          label: 'EMAIL',
          value: 'rkilladi@gmail.com',
          copyVal: 'rkilladi@gmail.com',
          href: 'mailto:rkilladi@gmail.com?subject=One%20Tracker%20Feedback',
          external: false,
          icon: '<svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="4" width="20" height="16" rx="2"/><polyline points="22 6 12 13 2 6"/></svg>'
        }
      ];

      els.viewAbout.innerHTML = `
        <div class="about-container">
          <div class="about-avatar-wrap">
            <img src="./assets/profile.jpg" alt="Profile Photo of Rajesh Killadi" class="about-avatar" />
          </div>
          <h2 class="about-name">Rajesh Killadi</h2>
          <span class="about-version">Version 0.1</span>

          <div class="about-card">
            ${contacts.map((c, idx) => `
              ${idx > 0 ? '<div class="about-divider"></div>' : ''}
              <div class="about-row">
                <a class="about-row-main" href="${escapeHtml(c.href)}" ${c.external ? 'target="_blank" rel="noopener noreferrer"' : ''}>
                  <span class="about-row-icon" aria-hidden="true">${c.icon}</span>
                  <span class="about-row-text">
                    <span class="about-row-label">${escapeHtml(c.label)}</span>
                    <span class="about-row-value">${escapeHtml(c.value)}</span>
                  </span>
                </a>
                <button type="button" class="icon-btn icon-btn-sm" data-copy-label="${escapeHtml(c.label)}" data-copy-val="${escapeHtml(c.copyVal)}" aria-label="Copy ${escapeHtml(c.label)}">
                  <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></svg>
                </button>
                <a class="icon-btn icon-btn-sm" href="${escapeHtml(c.href)}" ${c.external ? 'target="_blank" rel="noopener noreferrer"' : ''} aria-label="Open ${escapeHtml(c.label)}">
                  <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6"/><polyline points="15 3 21 3 21 9"/><line x1="10" y1="14" x2="21" y2="3"/></svg>
                </a>
              </div>`).join('')}
          </div>

          <div class="about-info-card">
            <h3>About One Tracker</h3>
            <p>A single-user personal work tracker combining job progress logs, lightweight task management, daily work reflections, and reusable checklists in a single streamlined workspace.</p>
          </div>
        </div>
      `;

      els.viewAbout.querySelectorAll('[data-copy-val]').forEach((btn) => {
        btn.addEventListener('click', () => {
          copyText(btn.dataset.copyLabel, btn.dataset.copyVal);
        });
      });
    }

    return {
      renderNotesView,
      openNoteModal,
      renderChecklistsView,
      openChecklistModal,
      renderAboutView
    };
  }

  global.OneTrackerFeatures = { createFeatures };
})(window);
