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
      // The pile rules start lowercase because they followed the pile tag on
      // the old Rules page: pill and sentence share one line.
      target: '.pile-home',
      content: () =>
        html`<div class="tutorial-line">
          <span class="tag tag-home">${t('piles.home.label')}</span>
          <span>${t('rules.home.text')}</span>
        </div>`,
    },
    {
      target: '.pile-outdoor',
      content: () =>
        html`<div class="tutorial-line">
          <span class="tag tag-outdoor">${t('piles.outdoor.label')}</span>
          <span>${t('rules.outdoor.text')}</span>
        </div>`,
    },
    {
      target: '.piles',
      content: () =>
        html`<p>${t('rules.draw')}</p>
          <p>${t('rules.foil')}</p>`,
    },
    {
      target: null,
      content: () =>
        html`<p>${t('rules.reveal')}</p>
          <ul class="tutorial-list">
            <li>${t('rules.return')}</li>
            <li>${t('rules.ban')}</li>
          </ul>
          <p>${t('rules.swipe')}</p>`,
    },
    {
      target: '.app-bottom-nav',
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
      hole = {
        x: rect.left - HOLE_PADDING,
        y: rect.top - HOLE_PADDING,
        w: rect.width + HOLE_PADDING * 2,
        h: rect.height + HOLE_PADDING * 2,
      };
      spotlight.classList.remove('tutorial-spotlight-bare');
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
    bubble.innerHTML = html`<div class="tutorial-content" id="tutorial-bubble-text">
        ${step.content()}
      </div>
      <div class="tutorial-footer">
        <div class="tutorial-dots" aria-hidden="true">${dots()}</div>
        <span class="sr-only">${t('tutorial.step', { current: i + 1, total: steps.length })}</span>
        <div class="tutorial-actions">
          <button type="button" class="btn btn-ghost" data-tutorial-skip>
            ${t('tutorial.skip')}
          </button>
          <button type="button" class="btn btn-primary" data-tutorial-next>
            ${i === steps.length - 1 ? t('tutorial.done') : t('tutorial.next')}
          </button>
        </div>
      </div>`;
    bubble.querySelector('[data-tutorial-skip]').addEventListener('click', () => close(true));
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

  active = {};
  showStep(0);
  // The first geometry lands in place instead of sliding in from the corner.
  void spotlight.offsetWidth;
  spotlight.classList.remove('tutorial-spotlight-instant');
}

export function maybeStartTutorial() {
  try {
    if (localStorage.getItem(SEEN_KEY) === '1') return;
  } catch {}
  startTutorial();
}
