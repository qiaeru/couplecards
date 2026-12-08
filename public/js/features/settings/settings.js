// SPDX-License-Identifier: MIT
// User settings: language, vibrations, change password, logout, install PWA.

import {
  areVibrationsEnabled,
  setVibrationsEnabled,
  areSoundsEnabled,
  setSoundsEnabled,
  canInstall,
  triggerInstall,
  toast,
  showConfirm,
  getTheme,
  setTheme,
  withModal,
} from '../../ui/shell.js';
import {
  logout,
  setPreferences,
  getCachedUser,
  me,
  changePassword,
  getPasswordPolicy,
} from '../../core/auth.js';
import { errorMessage } from '../../core/api.js';
import { resetUserData, clearAllLocalState } from '../../core/sync.js';
import { setLocale, getLocale, supportedLocales, t } from '../../core/i18n.js';
import { navigate } from '../../core/router.js';
import { bindPasswordStrength } from '../../ui/password-strength.js';
import { html } from '../../core/dom.js';

// Document-level listener, removed on unmount (view-local listeners die with
// the view's DOM, but document survives navigation).
let refreshInstall = null;

export async function mount() {
  document.getElementById('btn-back-home')?.addEventListener('click', () => navigate('home'));

  // Replays the tour over Home. The listener outlives this screen, which
  // unmounts before Home mounts, and removes itself once Home is up.
  document.getElementById('btn-tutorial')?.addEventListener('click', () => {
    const onMounted = (event) => {
      if (event.detail.route !== 'home') return;
      document.removeEventListener('route:mounted', onMounted);
      import('../../ui/tutorial.js').then(({ startTutorial }) => startTutorial());
    };
    document.addEventListener('route:mounted', onMounted);
    navigate('home');
  });

  // Language selector.
  const langSelect = document.getElementById('setting-language');
  if (langSelect) {
    // Sort by native language name so the picker order is stable across UI
    // locales and predictable for users (Deutsch, English, Español, ...).
    const options = supportedLocales()
      .map((l) => ({ code: l, label: t(`settings.language.${l}`) }))
      .sort((a, b) => a.label.localeCompare(b.label));
    langSelect.replaceChildren(
      ...options.map(({ code, label }) => {
        const opt = document.createElement('option');
        opt.value = code;
        opt.textContent = label;
        return opt;
      }),
    );
    langSelect.value = getLocale();
    langSelect.addEventListener('change', async () => {
      await setLocale(langSelect.value);
      try {
        await setPreferences({ locale: langSelect.value });
      } catch {}
    });
  }

  const current = getTheme();
  for (const radio of document.querySelectorAll('input[name="theme"]')) {
    radio.checked = radio.value === current;
    radio.addEventListener('change', () => {
      if (radio.checked) setTheme(radio.value);
    });
  }

  // Sound-effects toggle. Listed before vibrations on purpose: audio carries
  // the most obvious feedback of the draw flow.
  const snd = document.getElementById('setting-sounds');
  if (snd) {
    snd.checked = areSoundsEnabled();
    snd.addEventListener('change', () => setSoundsEnabled(snd.checked));
  }

  // Vibrations toggle.
  const vib = document.getElementById('setting-vibrations');
  if (vib) {
    vib.checked = areVibrationsEnabled();
    vib.addEventListener('change', () => setVibrationsEnabled(vib.checked));
  }

  // Install row: visibility driven by the PWA install prompt.
  const installRow = document.getElementById('install-row');
  const installBtn = document.getElementById('install-btn');
  refreshInstall = () => {
    if (installRow) installRow.hidden = !canInstall();
  };
  refreshInstall();
  document.addEventListener('pwa-install-available', refreshInstall);
  document.addEventListener('pwa-installed', refreshInstall);
  installBtn?.addEventListener('click', async () => {
    await triggerInstall();
    refreshInstall();
  });

  // Reset data (history + bans). Hidden for the shared demo account: its
  // state is already wiped server-side at each sign-in.
  const resetRow = document.getElementById('reset-data-row');
  const resetBtn = document.getElementById('btn-reset-data');
  const cachedUser = getCachedUser();
  if (cachedUser?.isDemo) {
    resetRow?.setAttribute('hidden', '');
  } else {
    resetBtn?.addEventListener('click', async () => {
      const ok = await showConfirm({
        title: t('settings.resetData'),
        body: t('settings.resetData.confirm'),
        confirmLabel: t('settings.resetData.action'),
        cancelLabel: t('common.cancel'),
        danger: true,
      });
      if (!ok) return;
      resetBtn.disabled = true;
      try {
        await resetUserData();
        toast(t('settings.resetData.toast'));
      } catch (err) {
        // An error toast waits for the user instead of fading out.
        toast(errorMessage(err), { duration: 0 });
      } finally {
        resetBtn.disabled = false;
      }
    });
  }

  // Logout.
  document.getElementById('btn-logout')?.addEventListener('click', async () => {
    const ok = await showConfirm({
      title: t('settings.logout'),
      body: t('settings.logout.confirm'),
      confirmLabel: t('settings.logout'),
      cancelLabel: t('common.cancel'),
    });
    if (!ok) return;
    try {
      await logout();
    } catch (err) {
      toast(errorMessage(err));
      return;
    }
    // Login refills these from /api/state, but falls back to the cache when
    // that call fails, which would hand the next account this one's data.
    // Never block the redirect on it: the session is already gone server-side.
    await clearAllLocalState().catch(() => {});
    location.replace('/login.html');
  });

  // Change password modal (hidden for the shared demo account, which must
  // keep the well-known `demo` password for the next visitor).
  const user = getCachedUser();
  const changeBtn = document.getElementById('btn-change-password');
  if (user?.isDemo) {
    changeBtn?.closest('.setting-row')?.setAttribute('hidden', '');
  } else {
    changeBtn?.addEventListener('click', () => openChangePasswordDialog());
  }
}

export function unmount() {
  if (refreshInstall) {
    document.removeEventListener('pwa-install-available', refreshInstall);
    document.removeEventListener('pwa-installed', refreshInstall);
    refreshInstall = null;
  }
}

async function openChangePasswordDialog() {
  const user = getCachedUser() || (await me());
  if (!user) {
    navigate('home');
    return;
  }
  const policy = await getPasswordPolicy().catch(() => null);
  const minScore =
    user.role === 'admin' ? (policy?.zxcvbnMinScoreAdmin ?? 4) : (policy?.zxcvbnMinScoreUser ?? 3);

  withModal({
    title: t('changePassword.title'),
    bodyHtml: html`
      <form id="cp-form" class="change-password-form" novalidate>
        <label class="field">
          <span>${t('changePassword.current')}</span>
          <input type="password" id="cp-current" autocomplete="current-password" required />
        </label>
        <label class="field">
          <span>${t('changePassword.new')}</span>
          <input type="password" id="cp-new" autocomplete="new-password" required minlength="12" />
        </label>
        <div id="cp-strength"></div>
        <label class="field">
          <span>${t('changePassword.confirm')}</span>
          <input
            type="password"
            id="cp-confirm"
            autocomplete="new-password"
            required
            minlength="12"
          />
        </label>
        <div class="cp-error" id="cp-error" role="alert"></div>
      </form>
    `,
    confirmLabel: t('changePassword.submit'),
    cancelLabel: t('common.cancel'),
    onBodyReady: () => {
      bindPasswordStrength({
        input: document.getElementById('cp-new'),
        host: document.getElementById('cp-strength'),
        userInputs: [user.username],
        minScore,
      });
    },
    onConfirm: async ({ close, confirmBtn }) => {
      const current = document.getElementById('cp-current').value;
      const next = document.getElementById('cp-new').value;
      const confirm = document.getElementById('cp-confirm').value;
      const err = document.getElementById('cp-error');
      err.textContent = '';
      if (next !== confirm) {
        err.textContent = t('changePassword.mismatch');
        document.getElementById('cp-confirm').focus();
        return;
      }
      confirmBtn.disabled = true;
      try {
        await changePassword(current, next);
        close();
        toast(t('changePassword.success'));
      } catch (e) {
        err.textContent = errorMessage(e);
      } finally {
        confirmBtn.disabled = false;
      }
    },
  });
}
