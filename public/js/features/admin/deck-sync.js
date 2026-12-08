// SPDX-License-Identifier: MIT
// Deck maintenance flows: export (ZIP), sync from server-side JSON files,
// import an uploaded backup. fflate is loaded lazily when importing.

import { request, errorMessage } from '../../core/api.js';
import { t, supportedLocales } from '../../core/i18n.js';
import { toast, withModal, showConfirm } from '../../ui/shell.js';
import { html } from '../../core/dom.js';

const MAX_IMPORT_BYTES = 2 * 1024 * 1024;
const DECK_ENTRY = /^cards\.([a-z]{2})\.json$/i;
const SUPPORTED_LOCALES = supportedLocales();
let fflatePromise = null;

async function loadFflate() {
  if (!fflatePromise) {
    // A failed load is not kept, so the next import retries it.
    fflatePromise = import('/vendor/fflate.js').catch((err) => {
      fflatePromise = null;
      throw err;
    });
  }
  return fflatePromise;
}

async function exportDeck() {
  const resp = await fetch('/api/admin/cards/export', { credentials: 'same-origin' });
  // Thrown, not toasted: the backup button would announce a failed export as
  // done. Both callers show the error.
  if (!resp.ok) throw new Error('EXPORT_FAILED');
  const blob = await resp.blob();
  const disposition = resp.headers.get('content-disposition') || '';
  const match = /filename="([^"]+)"/.exec(disposition);
  const filename = match
    ? match[1]
    : `couplecards-deck-${new Date().toISOString().slice(0, 10)}.zip`;
  triggerDownload(blob, filename);
}

function triggerDownload(blob, filename) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

// Switch the Apply button between btn-primary and btn-danger to telegraph
// that the next confirm will remove rows. Called after every preview.
function markApplyDanger(btn, danger) {
  if (!btn) return;
  btn.classList.toggle('btn-danger', !!danger);
  btn.classList.toggle('btn-primary', !danger);
}

function renderSummary(result) {
  if (!result) return html``;
  const { added, updated, removed, unchanged, keptOutsideFile } = result;
  if (added === 0 && updated === 0 && removed === 0) {
    return html`<div class="deck-sync-summary is-quiet">
      ${t('admin.deckSync.summary.noChange')}
    </div>`;
  }
  const parts = [];
  parts.push(
    html`<div><strong>${t('admin.deckSync.summary.added', { count: added })}</strong></div>`,
  );
  parts.push(
    html`<div><strong>${t('admin.deckSync.summary.updated', { count: updated })}</strong></div>`,
  );
  if (removed > 0) {
    parts.push(
      html`<div class="is-danger">
        <strong>${t('admin.deckSync.summary.removed', { count: removed })}</strong>
      </div>`,
    );
  }
  parts.push(html`<div>${t('admin.deckSync.summary.unchanged', { count: unchanged })}</div>`);
  if (keptOutsideFile > 0) {
    parts.push(html`<div>${t('admin.deckSync.summary.kept', { count: keptOutsideFile })}</div>`);
  }
  return html`<div class="deck-sync-summary">
    <h3>${t('admin.deckSync.summary.title')}</h3>
    ${parts}
  </div>`;
}

function renderModeOptions(selectedMode) {
  return html`
    <fieldset class="field-group">
      <legend>${t('admin.deckSync.mode')}</legend>
      <label class="radio-row">
        <input
          type="radio"
          name="deck-sync-mode"
          value="mirror"
          ${selectedMode === 'mirror' ? 'checked' : ''}
        />
        <span>
          <strong>${t('admin.deckSync.mode.mirror')}</strong>
          <small>${t('admin.deckSync.mode.mirror.hint')}</small>
        </span>
      </label>
      <label class="radio-row">
        <input
          type="radio"
          name="deck-sync-mode"
          value="upsert"
          ${selectedMode === 'upsert' ? 'checked' : ''}
        />
        <span>
          <strong>${t('admin.deckSync.mode.upsert')}</strong>
          <small>${t('admin.deckSync.mode.upsert.hint')}</small>
        </span>
      </label>
    </fieldset>
  `;
}

function openSyncDialog() {
  let mode = 'upsert';
  let lastPreview = null;

  const renderBody = () => html`
    <p class="deck-sync-intro">${t('admin.deckSync.intro')}</p>
    ${renderModeOptions(mode)}
    <div class="deck-sync-backup">
      <p class="deck-sync-backup-hint">${t('admin.deckSync.backupHint')}</p>
      <button type="button" class="btn" id="deck-sync-backup-btn">
        ${t('admin.cards.tools.export')}
      </button>
    </div>
    <div class="deck-sync-actions">
      <button type="button" class="btn" id="deck-sync-preview-btn">
        ${t('admin.deckSync.preview')}
      </button>
    </div>
    <div id="deck-sync-summary-host">
      <p class="deck-sync-backup-hint">${t('admin.deckSync.previewHint')}</p>
    </div>
    <div class="cp-error" id="deck-sync-error" role="alert"></div>
  `;

  const ctrl = withModal({
    title: t('admin.deckSync.title'),
    bodyHtml: renderBody(),
    confirmLabel: t('admin.deckSync.apply'),
    cancelLabel: t('common.cancel'),
    onBodyReady: () => wireBody(),
    onConfirm: async ({ close, confirmBtn }) => {
      confirmBtn.disabled = true;
      try {
        const result = await request('/api/admin/cards/sync', {
          method: 'POST',
          body: { mode, dryRun: false },
        });
        close();
        toast(t('admin.deckSync.toast.done'));
        window.dispatchEvent(new CustomEvent('admin:cards-refresh'));
        return result;
      } catch (err) {
        const host = document.getElementById('deck-sync-error');
        if (host) host.textContent = errorMessage(err);
        confirmBtn.disabled = false;
        throw err;
      }
    },
  });

  function wireBody() {
    const confirmBtn = document.getElementById('modal-confirm');
    confirmBtn.disabled = true;
    markApplyDanger(confirmBtn, false);

    document.querySelectorAll('input[name="deck-sync-mode"]').forEach((el) => {
      el.addEventListener('change', () => {
        mode = el.value;
        lastPreview = null;
        rebuild();
      });
    });
    document.getElementById('deck-sync-backup-btn')?.addEventListener('click', async () => {
      try {
        await exportDeck();
        toast(t('admin.deckSync.backupDone'));
      } catch {
        toast(t('errors.generic'), { duration: 0 });
      }
    });
    document.getElementById('deck-sync-preview-btn')?.addEventListener('click', async () => {
      const errHost = document.getElementById('deck-sync-error');
      errHost.textContent = '';
      try {
        const summary = await request('/api/admin/cards/sync', {
          method: 'POST',
          body: { mode, dryRun: true },
        });
        lastPreview = summary;
        document.getElementById('deck-sync-summary-host').innerHTML = renderSummary(summary);
        markApplyDanger(confirmBtn, summary?.removed > 0);
        confirmBtn.disabled = false;
      } catch (err) {
        errHost.textContent = errorMessage(err);
        confirmBtn.disabled = true;
      }
    });

    function rebuild() {
      document.getElementById('modal-body').innerHTML = renderBody();
      if (lastPreview) {
        document.getElementById('deck-sync-summary-host').innerHTML = renderSummary(lastPreview);
      }
      wireBody();
    }
  }

  return ctrl;
}

function openImportDialog(deck, filename) {
  let mode = 'upsert';
  let lastPreview = null;

  const renderBody = () => html`
    <p class="deck-sync-intro">${t('admin.deckImport.intro')}</p>
    <p class="deck-sync-filename">${t('admin.deckImport.selected', { name: filename })}</p>
    ${renderModeOptions(mode)}
    <div class="deck-sync-actions">
      <button type="button" class="btn" id="deck-sync-preview-btn">
        ${t('admin.deckSync.preview')}
      </button>
    </div>
    <div id="deck-sync-summary-host">
      <p class="deck-sync-backup-hint">${t('admin.deckSync.previewHint')}</p>
    </div>
    <div class="cp-error" id="deck-sync-error" role="alert"></div>
  `;

  const ctrl = withModal({
    title: t('admin.deckImport.title'),
    bodyHtml: renderBody(),
    confirmLabel: t('admin.deckSync.apply'),
    cancelLabel: t('common.cancel'),
    onBodyReady: () => wireBody(),
    onConfirm: async ({ close, confirmBtn }) => {
      confirmBtn.disabled = true;
      try {
        const result = await request('/api/admin/cards/import', {
          method: 'POST',
          body: { deck, mode, dryRun: false },
        });
        close();
        toast(t('admin.deckImport.toast.done'));
        window.dispatchEvent(new CustomEvent('admin:cards-refresh'));
        return result;
      } catch (err) {
        const host = document.getElementById('deck-sync-error');
        if (host) host.textContent = errorMessage(err);
        confirmBtn.disabled = false;
        throw err;
      }
    },
  });

  function wireBody() {
    const confirmBtn = document.getElementById('modal-confirm');
    confirmBtn.disabled = true;
    markApplyDanger(confirmBtn, false);

    document.querySelectorAll('input[name="deck-sync-mode"]').forEach((el) => {
      el.addEventListener('change', () => {
        mode = el.value;
        lastPreview = null;
        rebuild();
      });
    });
    document.getElementById('deck-sync-preview-btn')?.addEventListener('click', async () => {
      const errHost = document.getElementById('deck-sync-error');
      errHost.textContent = '';
      try {
        const summary = await request('/api/admin/cards/import', {
          method: 'POST',
          body: { deck, mode, dryRun: true },
        });
        lastPreview = summary;
        document.getElementById('deck-sync-summary-host').innerHTML = renderSummary(summary);
        markApplyDanger(confirmBtn, summary?.removed > 0);
        confirmBtn.disabled = false;
      } catch (err) {
        errHost.textContent = errorMessage(err);
        confirmBtn.disabled = true;
      }
    });

    function rebuild() {
      document.getElementById('modal-body').innerHTML = renderBody();
      if (lastPreview) {
        document.getElementById('deck-sync-summary-host').innerHTML = renderSummary(lastPreview);
      }
      wireBody();
    }
  }

  return ctrl;
}

// Accepts a ZIP with one cards.<locale>.json per locale, or a single JSON
// in the legacy flat shape (mapped to the English bucket).
async function parseBackup(file) {
  if (file.size > MAX_IMPORT_BYTES) throw new Error('INVALID_DECK');
  const lower = file.name.toLowerCase();
  if (lower.endsWith('.zip') || file.type === 'application/zip') {
    const { unzipSync, strFromU8 } = await loadFflate();
    const bytes = new Uint8Array(await file.arrayBuffer());
    // Only the deck files are inflated, and none past the upload cap: a small
    // archive can otherwise expand to hundreds of MB and freeze the tab.
    let oversized = false;
    const entries = unzipSync(bytes, {
      filter: (entry) => {
        if (!DECK_ENTRY.test(entry.name.split('/').pop())) return false;
        if (entry.originalSize > MAX_IMPORT_BYTES) oversized = true;
        return !oversized;
      },
    });
    if (oversized) throw new Error('INVALID_DECK');
    const cardsByLocale = {};
    for (const [name, data] of Object.entries(entries)) {
      const match = DECK_ENTRY.exec(name.split('/').pop());
      const locale = match[1].toLowerCase();
      if (!SUPPORTED_LOCALES.includes(locale)) continue;
      const payload = JSON.parse(strFromU8(data));
      if (!Array.isArray(payload?.cards)) throw new Error('INVALID_DECK');
      cardsByLocale[locale] = payload.cards;
    }
    if (Object.keys(cardsByLocale).length === 0) throw new Error('INVALID_DECK');
    return { cardsByLocale };
  }
  const text = await file.text();
  const payload = JSON.parse(text);
  if (!Array.isArray(payload?.cards)) throw new Error('INVALID_DECK');
  return { cardsByLocale: { en: payload.cards } };
}

async function pickAndImport() {
  const input = document.getElementById('admin-deck-import-input');
  if (!input) return;
  input.value = '';
  input.onchange = async () => {
    const file = input.files?.[0];
    if (!file) return;
    try {
      const deck = await parseBackup(file);
      openImportDialog(deck, file.name);
    } catch {
      toast(t('errors.INVALID_DECK'), { duration: 0 });
    }
  };
  input.click();
}

async function deleteAllCards() {
  const ok = await showConfirm({
    title: t('admin.cards.deleteAll.confirm'),
    body: t('admin.cards.deleteAll.body'),
    confirmLabel: t('admin.cards.deleteAll.action'),
    cancelLabel: t('common.cancel'),
    danger: true,
  });
  if (!ok) return;
  try {
    await request('/api/cards', { method: 'DELETE' });
    toast(t('admin.cards.deleteAll.toast'));
    window.dispatchEvent(new CustomEvent('admin:cards-refresh'));
  } catch (err) {
    toast(errorMessage(err), { duration: 0 });
  }
}

export function mountDeckTools(onAfterChange) {
  document.getElementById('admin-deck-export')?.addEventListener('click', async () => {
    try {
      await exportDeck();
    } catch {
      toast(t('errors.generic'), { duration: 0 });
    }
  });
  document.getElementById('admin-deck-sync')?.addEventListener('click', () => openSyncDialog());
  document.getElementById('admin-deck-import')?.addEventListener('click', () => pickAndImport());
  document
    .getElementById('admin-deck-delete-all')
    ?.addEventListener('click', () => deleteAllCards());

  window.addEventListener('admin:cards-refresh', () => onAfterChange?.());
}
