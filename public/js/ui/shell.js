// SPDX-License-Identifier: MIT
// App chrome: toast, modal dialogs, vibration preference, theme, PWA install
// prompt, service worker registration, and the update and sync banners.

import { t } from '../core/i18n.js';
import { on } from '../core/events.js';
import { pendingOutboxCount } from '../core/sync.js';
import { html } from '../core/dom.js';

const VIBRATION_KEY = 'couplecards:vibrations-enabled';
const SOUND_KEY = 'couplecards:sounds-enabled';
let vibrationsEnabled = true;
let soundsEnabled = true;
try {
  vibrationsEnabled = localStorage.getItem(VIBRATION_KEY) !== '0';
} catch {}
try {
  soundsEnabled = localStorage.getItem(SOUND_KEY) !== '0';
} catch {}

export function vibrate(pattern) {
  if (!vibrationsEnabled) return;
  try {
    if (navigator.vibrate) navigator.vibrate(pattern);
  } catch {}
}

export function areVibrationsEnabled() {
  return vibrationsEnabled;
}

export function setVibrationsEnabled(on) {
  vibrationsEnabled = !!on;
  try {
    localStorage.setItem(VIBRATION_KEY, on ? '1' : '0');
  } catch {}
}

export function areSoundsEnabled() {
  return soundsEnabled;
}

export function setSoundsEnabled(on) {
  soundsEnabled = !!on;
  try {
    localStorage.setItem(SOUND_KEY, on ? '1' : '0');
  } catch {}
}

// Swipe a toast left or right to dismiss it, as in most mobile apps. Bound
// once on the single #toast element: repeated toast() calls repaint it and
// must not stack listeners.
let toastSwipeBound = false;
function bindToastSwipe(el) {
  let pointerId = null;
  let dragging = false;
  let startX = 0;
  let startY = 0;
  let dx = 0;
  let samples = [];

  el.addEventListener('pointerdown', (e) => {
    // The Undo and close buttons keep their taps.
    if (e.target.closest('button')) return;
    pointerId = e.pointerId;
    startX = e.clientX;
    startY = e.clientY;
    dx = 0;
    dragging = false;
    samples = [{ x: e.clientX, t: e.timeStamp }];
    el.style.transition = '';
    try {
      el.setPointerCapture(e.pointerId);
    } catch {}
  });

  el.addEventListener('pointermove', (e) => {
    if (e.pointerId !== pointerId) return;
    const moveX = e.clientX - startX;
    const moveY = e.clientY - startY;
    if (!dragging) {
      // Only a clearly horizontal move takes the gesture: past 8 px and
      // beating the vertical travel, or a tap stays a tap.
      if (Math.abs(moveX) <= 8 || Math.abs(moveX) <= Math.abs(moveY)) return;
      dragging = true;
      // From here the swipe owns the toast: the auto-hide timer is cancelled
      // and never restarted, so a dismissed toast stays dismissed.
      clearTimeout(toast._timer);
    }
    samples.push({ x: e.clientX, t: e.timeStamp });
    samples = samples.filter((s) => e.timeStamp - s.t < 120);
    dx = moveX;
    el.style.transform = `translateX(${dx}px)`;
    el.style.opacity = String(Math.max(0.2, 1 - Math.abs(dx) / 240));
  });

  const release = (e) => {
    if (e.pointerId !== pointerId) return;
    pointerId = null;
    const wasDragging = dragging;
    const recent = samples;
    samples = [];
    dragging = false;
    if (!wasDragging) return;
    const first = recent[0];
    const last = recent[recent.length - 1];
    const velocity =
      first && last && last.t > first.t ? (last.x - first.x) / (last.t - first.t) : 0;
    if (Math.abs(dx) <= 72 && Math.abs(velocity) <= 0.5) {
      el.style.transition = 'transform 0.18s var(--ease-out), opacity 0.18s var(--ease-out)';
      el.style.transform = '';
      el.style.opacity = '';
      return;
    }
    // Dismiss: hand the release position to the swipe-out keyframes so the
    // slide starts where the finger let go, then run the shared dismissal.
    el.style.setProperty('--swipe-from-x', `${dx}px`);
    el.style.setProperty('--swipe-from-o', el.style.opacity || '1');
    el.style.setProperty('--swipe-x', dx >= 0 ? '1' : '-1');
    el.style.transition = '';
    el.style.transform = '';
    el.style.opacity = '';
    toast._current('swipe-leaving', 180);
    toast._dismiss = null;
  };

  el.addEventListener('pointerup', release);
  el.addEventListener('pointercancel', release);
}

// The theme is read before the first paint by js/theme-boot.js, which uses
// the same key and the same default.
const THEME_KEY = 'couplecards.theme';
const THEMES = ['dark', 'light', 'system'];

export function getTheme() {
  try {
    const stored = localStorage.getItem(THEME_KEY);
    if (THEMES.includes(stored)) return stored;
  } catch {}
  return 'system';
}

// Whether the light palette is showing right now (Auto follows the system).
export function isLightTheme() {
  const theme = document.documentElement.dataset.theme;
  return (
    theme === 'light' || (theme === 'system' && matchMedia('(prefers-color-scheme: light)').matches)
  );
}

export function setTheme(theme) {
  if (!THEMES.includes(theme)) return;
  document.documentElement.dataset.theme = theme;
  try {
    localStorage.setItem(THEME_KEY, theme);
  } catch {}
}

// Optional `action` is { label, onClick } and renders a trailing button;
// clicking it dismisses the toast and invokes onClick. A toast with an action
// has no timer: it stays until the user reacts, closes it, or another toast
// replaces it.
export function toast(message, options = {}) {
  const el = document.getElementById('toast');
  if (!el) return;
  clearTimeout(toast._timer);
  clearTimeout(toast._hideTimer);
  el.classList.remove('leaving', 'swipe-leaving');
  el.style.transition = '';
  el.style.transform = '';
  el.style.opacity = '';
  // Animated dismissal; the timeout (not animationend) hides the element so
  // reduced motion, where the animation is disabled, still ends hidden.
  const dismiss = (exitClass = 'leaving', hideDelay = 200) => {
    clearTimeout(toast._timer);
    el.classList.add(exitClass);
    toast._hideTimer = setTimeout(() => {
      el.hidden = true;
      el.classList.remove('leaving', 'swipe-leaving');
      el.style.transform = '';
      el.style.opacity = '';
      el.style.removeProperty('--swipe-from-x');
      el.style.removeProperty('--swipe-from-o');
      el.style.removeProperty('--swipe-x');
    }, hideDelay);
  };
  // The swipe handler is bound once but the dismiss closure is fresh on every
  // toast: keep the latest one reachable from there.
  toast._current = dismiss;
  if (!toastSwipeBound) {
    toastSwipeBound = true;
    bindToastSwipe(el);
  }
  const action = options.action || null;
  const duration = options.duration ?? (action ? 0 : 1800);
  el.replaceChildren(document.createTextNode(message));
  if (action) {
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.className = 'toast-action';
    btn.textContent = action.label;
    btn.addEventListener('click', () => {
      dismiss();
      try {
        action.onClick();
      } catch {}
    });
    el.appendChild(btn);
  }
  if (duration <= 0) {
    const close = document.createElement('button');
    close.type = 'button';
    close.className = 'toast-close';
    close.setAttribute('aria-label', t('common.dismiss'));
    close.innerHTML = html`<svg
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      stroke-width="2.4"
      stroke-linecap="round"
      aria-hidden="true"
    >
      <path d="M6 6l12 12M18 6L6 18" />
    </svg>`;
    close.addEventListener('click', () => dismiss());
    el.appendChild(close);
  }
  el.hidden = false;
  if (duration > 0) toast._timer = setTimeout(dismiss, duration);
  toast._dismiss = duration > 0 ? null : dismiss;
}

// A toast that waits for the user must not outlive its screen: on the next
// one it would cover the controls with a stale "Undo". Callers that toast
// right after navigating wait for route:mounted, so the fresh toast survives.
window.addEventListener('hashchange', () => {
  if (toast._dismiss) {
    toast._dismiss();
    toast._dismiss = null;
  }
});

// Animated modal dismissal shared by showConfirm and withModal. The timeout
// (not animationend) closes the dialog so reduced motion, where the
// animations are disabled, still ends closed. showModal() traps focus and
// makes the page inert. closedby="none" keeps Escape and the Android back
// gesture off a dialog whose loss is unrecoverable; Safari ignores the
// attribute, so the keydown handlers also cancel Escape.
let modalCloseTimer = 0;
// The page behind a modal dialog is inert, the toast included: a "Copied"
// raised from inside the dialog would be skipped by screen readers and its
// close button unreachable. The toast lives inside the dialog while it is open.
let toastSlot = null;
function adoptToast(host) {
  const el = document.getElementById('toast');
  if (!el || el.parentElement === host) return;
  toastSlot = { parent: el.parentElement, next: el.nextSibling };
  host.append(el);
}
function releaseToast(host) {
  const el = document.getElementById('toast');
  if (!el || el.parentElement !== host || !toastSlot) return;
  toastSlot.parent.insertBefore(el, toastSlot.next);
  toastSlot = null;
}
function openModalHost(host, dismissable = true) {
  clearTimeout(modalCloseTimer);
  host.classList.remove('closing');
  host.setAttribute('closedby', dismissable ? 'closerequest' : 'none');
  adoptToast(host);
  if (!host.open) host.showModal();
}
function closeModalHost(host) {
  host.classList.add('closing');
  clearTimeout(modalCloseTimer);
  modalCloseTimer = setTimeout(() => {
    releaseToast(host);
    host.close();
    host.classList.remove('closing');
  }, 170);
}

// Generic confirmation modal. Resolves to true/false.
export function showConfirm({ title, body, confirmLabel, cancelLabel, danger = false } = {}) {
  return new Promise((resolve) => {
    const modal = document.getElementById('modal');
    if (!modal) {
      resolve(false);
      return;
    }
    const previouslyFocused = document.activeElement;
    const titleEl = document.getElementById('modal-title');
    const bodyEl = document.getElementById('modal-body');
    const confirmBtn = document.getElementById('modal-confirm');
    const cancelBtn = document.getElementById('modal-cancel');

    titleEl.textContent = title ?? t('common.confirm');
    bodyEl.textContent = body ?? '';
    confirmBtn.textContent = confirmLabel ?? t('common.confirm');
    cancelBtn.textContent = cancelLabel ?? t('common.cancel');
    confirmBtn.classList.toggle('btn-danger', danger);
    confirmBtn.classList.toggle('btn-primary', !danger);
    confirmBtn.disabled = false;
    cancelBtn.hidden = cancelLabel === '';

    const close = (result) => {
      closeModalHost(modal);
      confirmBtn.removeEventListener('click', onConfirm);
      cancelBtn.removeEventListener('click', onCancel);
      modal.querySelector('[data-modal-close]')?.removeEventListener('click', onCancel);
      modal.removeEventListener('cancel', onNativeCancel);
      modal.removeEventListener('close', onCancel);
      document.removeEventListener('keydown', onKey);
      if (previouslyFocused && typeof previouslyFocused.focus === 'function') {
        try {
          previouslyFocused.focus();
        } catch {}
      }
      resolve(result);
    };
    const onConfirm = () => close(true);
    const onCancel = () => close(false);
    // Close requests (back gesture) take the animated path too.
    const onNativeCancel = (e) => {
      e.preventDefault();
      onCancel();
    };
    const onKey = (e) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        onCancel();
        return;
      }
      if (e.key === 'Enter' && document.activeElement !== cancelBtn) {
        onConfirm();
      }
    };

    confirmBtn.addEventListener('click', onConfirm);
    cancelBtn.addEventListener('click', onCancel);
    modal.querySelector('[data-modal-close]')?.addEventListener('click', onCancel);
    modal.addEventListener('cancel', onNativeCancel);
    // A close request the browser refuses to let us cancel closes the dialog
    // natively: settle the promise and drop the listeners all the same.
    modal.addEventListener('close', onCancel);
    document.addEventListener('keydown', onKey);

    openModalHost(modal);
    // A destructive dialog opens on Cancel, so a key still held down from the
    // button that opened it cannot confirm the loss.
    setTimeout(() => (danger && !cancelBtn.hidden ? cancelBtn : confirmBtn).focus(), 50);
  });
}

// Lower-level modal helper for richer dialogs (custom body, async confirm,
// optional cancel button). Like showConfirm but caller-driven: returns
// { close } and the body can hold any markup. Pass cancelLabel: null to
// hide the cancel button for one-button dialogs. Pass dismissable: false
// to disable Escape and backdrop-click closing (used when accidental
// dismissal would lose unrecoverable state, e.g. a generated password
// shown only once).
// Optional initialFocus: a function returning the element to focus on open,
// for dialogs whose natural starting field is not the first focusable one.
export function withModal({
  title,
  bodyHtml,
  confirmLabel,
  cancelLabel,
  danger,
  neutral,
  onConfirm,
  onBodyReady,
  dismissable = true,
  initialFocus,
}) {
  const host = document.getElementById('modal');
  const titleEl = document.getElementById('modal-title');
  const bodyEl = document.getElementById('modal-body');
  const confirmBtn = document.getElementById('modal-confirm');
  const cancelBtn = document.getElementById('modal-cancel');
  const backdrop = host?.querySelector('[data-modal-close]');
  if (!host) return { close: () => {} };

  const previouslyFocused = document.activeElement;

  titleEl.textContent = title;
  bodyEl.innerHTML = bodyHtml;
  confirmBtn.textContent = confirmLabel;
  confirmBtn.classList.toggle('btn-danger', !!danger);
  confirmBtn.classList.toggle('btn-primary', !danger && !neutral);
  confirmBtn.disabled = false;
  const showCancel = cancelLabel != null;
  cancelBtn.hidden = !showCancel;
  if (showCancel) cancelBtn.textContent = cancelLabel;
  openModalHost(host, dismissable);

  const FOCUSABLE =
    'a[href], button:not([disabled]), input:not([disabled]):not([type="hidden"]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])';
  const getFocusables = () =>
    Array.from(host.querySelectorAll(FOCUSABLE)).filter(
      (el) => !el.hidden && el.offsetParent !== null,
    );

  const close = () => {
    closeModalHost(host);
    confirmBtn.removeEventListener('click', handler);
    cancelBtn.removeEventListener('click', cancel);
    backdrop?.removeEventListener('click', cancel);
    host.removeEventListener('cancel', onNativeCancel);
    host.removeEventListener('close', cancel);
    document.removeEventListener('keydown', onKey);
    if (previouslyFocused && typeof previouslyFocused.focus === 'function') {
      try {
        previouslyFocused.focus();
      } catch {}
    }
  };
  const cancel = () => close();
  const handler = async () => {
    try {
      await onConfirm?.({ close, confirmBtn });
    } catch {}
  };
  const onNativeCancel = (event) => {
    event.preventDefault();
    if (dismissable) cancel();
  };
  const onKey = (event) => {
    // With a Japanese, Chinese or Korean IME, Enter commits the word being
    // composed and Escape drops it: neither may reach the dialog. Safari
    // clears isComposing before that keydown, hence the 229 keyCode.
    if (event.isComposing || event.keyCode === 229) return;
    if (event.key === 'Escape') {
      event.preventDefault();
      if (dismissable) cancel();
      return;
    }
    // The dialog forms have no submit button, so Enter in a field would do
    // nothing: route it to the confirm action like a regular form.
    if (event.key === 'Enter' && event.target?.tagName === 'INPUT') {
      event.preventDefault();
      if (!confirmBtn.disabled) confirmBtn.click();
    }
  };

  confirmBtn.addEventListener('click', handler);
  cancelBtn.addEventListener('click', cancel);
  if (dismissable) backdrop?.addEventListener('click', cancel);
  host.addEventListener('cancel', onNativeCancel);
  host.addEventListener('close', cancel);
  document.addEventListener('keydown', onKey);
  onBodyReady?.({ close });

  setTimeout(() => {
    const preferred = typeof initialFocus === 'function' ? initialFocus() : null;
    const [first] = getFocusables();
    (preferred || first || confirmBtn).focus();
  }, 50);

  return { close };
}

// Under Trusted Types, register() only takes a script URL from a policy; this
// one can name nothing but the app's own worker.
const swPolicy = globalThis.trustedTypes?.createPolicy('couplecards-sw', {
  createScriptURL: (url) => {
    if (url !== '/sw.js') throw new TypeError(`unexpected service worker URL ${url}`);
    return url;
  },
});
const SW_URL = swPolicy ? swPolicy.createScriptURL('/sw.js') : '/sw.js';

// Screen-wake lock while a draw animation is in progress.
let wakeLockSentinel = null;
// Bumped by every request and release: a request that resolves after a newer
// call (the user left the draw screen while the lock was being granted) lets
// its lock go at once instead of keeping the screen on.
let wakeLockTurn = 0;
export async function requestWakeLock() {
  // "Draw another" asks again while the lock is held: overwriting the sentinel
  // orphaned the first lock, and the screen stayed on until the tab was hidden.
  if (wakeLockSentinel || !('wakeLock' in navigator)) return;
  const turn = ++wakeLockTurn;
  try {
    const sentinel = await navigator.wakeLock.request('screen');
    if (turn !== wakeLockTurn) {
      sentinel.release().catch(() => {});
      return;
    }
    sentinel.addEventListener('release', () => {
      if (wakeLockSentinel === sentinel) wakeLockSentinel = null;
    });
    wakeLockSentinel = sentinel;
  } catch {}
}
export async function releaseWakeLock() {
  wakeLockTurn++;
  try {
    if (wakeLockSentinel) {
      await wakeLockSentinel.release();
      wakeLockSentinel = null;
    }
  } catch {}
}

// PWA install affordance.
let deferredInstallPrompt = null;
window.addEventListener('beforeinstallprompt', (e) => {
  e.preventDefault();
  deferredInstallPrompt = e;
  document.dispatchEvent(new CustomEvent('pwa-install-available'));
});
window.addEventListener('appinstalled', () => {
  deferredInstallPrompt = null;
  document.dispatchEvent(new CustomEvent('pwa-installed'));
});
export function canInstall() {
  return deferredInstallPrompt !== null;
}
export async function triggerInstall() {
  if (!deferredInstallPrompt) return false;
  deferredInstallPrompt.prompt();
  try {
    const { outcome } = await deferredInstallPrompt.userChoice;
    deferredInstallPrompt = null;
    return outcome === 'accepted';
  } catch {
    return false;
  }
}

// Service worker registration + update-available banner.
export function registerServiceWorker() {
  if (!('serviceWorker' in navigator)) return;
  if (
    location.protocol !== 'https:' &&
    location.hostname !== 'localhost' &&
    location.hostname !== '127.0.0.1'
  )
    return;

  // Boot awaits the network before calling this, so `load` has usually fired
  // already and a plain listener would never run.
  const register = async () => {
    try {
      const reg = await navigator.serviceWorker.register(SW_URL);
      if (reg.waiting) showUpdateBanner(reg.waiting);
      reg.addEventListener('updatefound', () => {
        const installing = reg.installing;
        if (!installing) return;
        installing.addEventListener('statechange', () => {
          if (installing.state === 'installed' && navigator.serviceWorker.controller) {
            showUpdateBanner(installing);
          }
        });
      });
    } catch {}
  };
  if (document.readyState === 'complete') register();
  else window.addEventListener('load', register, { once: true });

  // The first install claims the page too, but the page already runs the
  // current code: only a worker replacing another one warrants a reload.
  let hadController = !!navigator.serviceWorker.controller;
  let reloaded = false;
  navigator.serviceWorker.addEventListener('controllerchange', () => {
    if (!hadController) {
      hadController = true;
      return;
    }
    if (reloaded) return;
    reloaded = true;
    location.reload();
  });
}

function showUpdateBanner(worker) {
  const banner = document.getElementById('update-banner');
  if (!banner) return;
  banner.hidden = false;
  document.getElementById('update-reload')?.addEventListener(
    'click',
    () => {
      worker.postMessage({ type: 'SKIP_WAITING' });
    },
    { once: true },
  );
}

// Sync banner: shows "Offline" when navigator reports no connection, or
// "Syncing your changes…" when the outbox has pending writes that have not
// reached the server yet. Hidden once everything settles.
let syncPending = 0;
let syncBannerHideTimer = 0;

function refreshSyncBanner() {
  const banner = document.getElementById('sync-banner');
  const text = document.getElementById('sync-banner-text');
  if (!banner || !text) return;
  const show = () => {
    clearTimeout(syncBannerHideTimer);
    banner.classList.remove('leaving');
    banner.hidden = false;
  };
  const offline = !navigator.onLine;
  if (offline) {
    text.textContent = t('common.offline');
    banner.classList.remove('is-syncing');
    banner.classList.add('is-offline');
    show();
    return;
  }
  if (syncPending > 0) {
    text.textContent = t('common.syncPending');
    banner.classList.remove('is-offline');
    banner.classList.add('is-syncing');
    show();
    return;
  }
  // Animated exit; the timeout (not animationend) hides the banner so
  // reduced motion, where the animation is disabled, still ends hidden.
  if (!banner.hidden && !banner.classList.contains('leaving')) {
    banner.classList.add('leaving');
    syncBannerHideTimer = setTimeout(() => {
      banner.hidden = true;
      banner.classList.remove('leaving');
    }, 200);
  }
}

export function initSyncBanner() {
  pendingOutboxCount().then((count) => {
    syncPending = count;
    refreshSyncBanner();
  });
  window.addEventListener('online', refreshSyncBanner);
  window.addEventListener('offline', refreshSyncBanner);
  on('sync:outbox-changed', ({ count } = { count: 0 }) => {
    syncPending = count;
    refreshSyncBanner();
  });
  on('i18n:change', refreshSyncBanner);
}
