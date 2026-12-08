// SPDX-License-Identifier: MIT
// Guided tour (coach marks) over the Home screen. It replaced the static
// Rules page: the nav link and old #/rules bookmarks land here instead.

import { html } from '../core/dom.js';
import { t } from '../core/i18n.js';

const SEEN_KEY = 'couplecards.tutorialSeen';
const HOLE_PADDING = 10;
const BUBBLE_GAP = 16;

let active = null;

// The step copy is read at render time, so a language switch between steps
// is picked up without restarting the tour.
function buildSteps() {
  return [
    {
      target: null,
      content: () =>
        html`<h2 class="tutorial-title">${t('tutorial.welcome.title')}</h2>
          <p>${t('tutorial.welcome.text')}</p>`,
    },
    {
      target: '.pile-home',
      content: () => html`<p>${t('tutorial.home', { pile: t('piles.home.label') })}</p>`,
    },
    {
      target: '.pile-outdoor',
      content: () => html`<p>${t('tutorial.outdoor', { pile: t('piles.outdoor.label') })}</p>`,
    },
    {
      target: '.piles',
      content: () => html`<p>${t('tutorial.draw')}</p>`,
    },
    {
      target: null,
      content: () => html`<p>${t('tutorial.choices')}</p>`,
    },
    {
      // The bar sits on the screen edge: lit as it is, with no margin or
      // rounded corners that would show a strip of page around it.
      target: '.app-bottom-nav',
      flush: true,
      content: () => html`<p>${t('tutorial.nav')}</p>`,
    },
  ];
}

export function startTutorial() {
  if (active) return;
  // Never open over another screen (the draw overlay in particular): every
  // entry point routes through Home first, and a hash change closes the tour.
  const route = location.hash.replace(/^#/, '').split('?')[0] || '/home';
  if (route !== '/home') return;

  const steps = buildSteps();
  const previouslyFocused = document.activeElement;

  const layer = document.createElement('div');
  layer.className = 'tutorial';
  layer.setAttribute('role', 'dialog');
  layer.setAttribute('aria-modal', 'true');
  layer.setAttribute('aria-labelledby', 'tutorial-bubble-text');

  const spotlight = document.createElement('div');
  spotlight.className = 'tutorial-spotlight tutorial-spotlight-instant';
  const bubble = document.createElement('div');
  bubble.className = 'tutorial-bubble';
  layer.append(spotlight, bubble);
  document.body.append(layer);

  let index = 0;

  const dots = () =>
    steps.map(
      (_, i) =>
        html`<span
          class="${i === index ? 'tutorial-dot tutorial-dot-current' : 'tutorial-dot'}"
        ></span>`,
    );

  const placeBubble = (hole) => {
    const width = bubble.offsetWidth;
    const height = bubble.offsetHeight;
    bubble.style.left = `${Math.round((window.innerWidth - width) / 2)}px`;
    let top;
    if (!hole) {
      top = (window.innerHeight - height) / 2;
    } else {
      const below = hole.y + hole.h + BUBBLE_GAP;
      top =
        below + height <= window.innerHeight - BUBBLE_GAP
          ? below
          : Math.max(BUBBLE_GAP, hole.y - BUBBLE_GAP - height);
    }
    bubble.style.top = `${Math.round(Math.max(BUBBLE_GAP, top))}px`;
  };

  const layout = () => {
    const step = steps[index];
    const targetEl = step.target ? document.querySelector(step.target) : null;
    let hole = null;
    if (targetEl) {
      targetEl.scrollIntoView({ block: 'center', behavior: 'instant' });
      const rect = targetEl.getBoundingClientRect();
      const pad = step.flush ? 0 : HOLE_PADDING;
      hole = {
        x: rect.left - pad,
        y: rect.top - pad,
        w: rect.width + pad * 2,
        h: rect.height + pad * 2,
      };
      spotlight.classList.remove('tutorial-spotlight-bare');
      spotlight.classList.toggle('tutorial-spotlight-flush', Boolean(step.flush));
      spotlight.style.transform = `translate(${hole.x}px, ${hole.y}px)`;
      spotlight.style.width = `${hole.w}px`;
      spotlight.style.height = `${hole.h}px`;
    } else {
      spotlight.classList.add('tutorial-spotlight-bare');
      // A hole of no size: its shadow then dims the whole screen.
      spotlight.style.transform = `translate(${window.innerWidth / 2}px, ${window.innerHeight / 2}px)`;
      spotlight.style.width = '0px';
      spotlight.style.height = '0px';
    }
    placeBubble(hole);
  };

  const showStep = (i) => {
    index = i;
    const step = steps[i];
    const last = i === steps.length - 1;
    bubble.innerHTML = html`<div class="tutorial-content" id="tutorial-bubble-text">
        ${step.content()}
      </div>
      <div class="tutorial-footer">
        <div class="tutorial-dots" aria-hidden="true">${dots()}</div>
        <span class="sr-only">${t('tutorial.step', { current: i + 1, total: steps.length })}</span>
        <div class="tutorial-actions">
          ${
            last
              ? ''
              : html`<button type="button" class="btn btn-ghost" data-tutorial-skip>
                  ${t('tutorial.skip')}
                </button>`
          }
          <button type="button" class="btn btn-primary" data-tutorial-next>
            ${last ? t('tutorial.done') : t('tutorial.next')}
          </button>
        </div>
      </div>`;
    bubble.querySelector('[data-tutorial-skip]')?.addEventListener('click', () => close(true));
    bubble.querySelector('[data-tutorial-next]').addEventListener('click', advance);
    layout();
    bubble.classList.remove('tutorial-bubble-enter');
    void bubble.offsetWidth;
    bubble.classList.add('tutorial-bubble-enter');
    bubble.querySelector('[data-tutorial-next]').focus({ preventScroll: true });
  };

  const advance = () => {
    if (index >= steps.length - 1) close(true);
    else showStep(index + 1);
  };

  const close = (seen) => {
    if (!active) return;
    active = null;
    document.removeEventListener('keydown', onKey);
    window.removeEventListener('hashchange', onHashChange);
    window.removeEventListener('resize', onLayout);
    window.removeEventListener('orientationchange', onLayout);
    layer.remove();
    document.getElementById('app')?.removeAttribute('inert');
    if (seen) {
      try {
        localStorage.setItem(SEEN_KEY, '1');
      } catch {}
    }
    if (previouslyFocused && typeof previouslyFocused.focus === 'function') {
      try {
        previouslyFocused.focus();
      } catch {}
    }
  };

  const onKey = (event) => {
    if (event.key === 'Escape') {
      event.preventDefault();
      close(true);
      return;
    }
    // Enter on a focused button already clicks it natively; handling it here
    // too would advance twice.
    if (event.key === 'Enter' && event.target?.closest?.('.tutorial-bubble')) return;
    if (event.key === 'ArrowRight' || event.key === 'Enter') {
      event.preventDefault();
      advance();
    } else if (event.key === 'ArrowLeft') {
      event.preventDefault();
      if (index > 0) showStep(index - 1);
    }
  };

  // A route change while the tour is open (nav tap, browser back) drops it
  // without marking it seen, so the next Home visit offers it again.
  const onHashChange = () => close(false);
  const onLayout = () => layout();

  document.addEventListener('keydown', onKey);
  window.addEventListener('hashchange', onHashChange);
  window.addEventListener('resize', onLayout);
  window.addEventListener('orientationchange', onLayout);
  // Only a tap on the dimmed layer itself: a bubble button re-renders the
  // bubble, so by the time its click bubbles up here the target is detached
  // and closest() no longer finds the bubble.
  layer.addEventListener('click', (event) => {
    if (event.target === layer) advance();
  });

  // aria-modal alone leaves the page reachable by Tab and its keys: the
  // layer lives on body, so making #app inert walls off everything else.
  document.getElementById('app')?.setAttribute('inert', '');
  active = {};
  showStep(0);
  // The first geometry lands in place instead of sliding in from the corner.
  void spotlight.offsetWidth;
  spotlight.classList.remove('tutorial-spotlight-instant');
}

// Returns whether the tour opened, so Home holds other prompts back.
export function maybeStartTutorial() {
  try {
    if (localStorage.getItem(SEEN_KEY) === '1') return false;
  } catch {}
  startTutorial();
  return active !== null;
}
