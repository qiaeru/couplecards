// SPDX-License-Identifier: MIT
// With COOKIE_SECURE on, the first plain-HTTP request logs a one-shot warning
// about the session cookie. The container's own HEALTHCHECK reaches
// /api/health in plain HTTP behind any HTTPS proxy, so it must neither raise
// the warning nor use up the single shot.

import { test, before, after } from 'node:test';
import assert from 'node:assert/strict';
import { Writable } from 'node:stream';
import { withServer } from './helpers.js';

const lines = [];

let context;
let app;

before(async () => {
  const stream = new Writable({
    write(chunk, _encoding, callback) {
      for (const line of chunk.toString().split('\n')) {
        if (line.trim()) lines.push(line);
      }
      callback();
    },
  });
  context = await withServer({
    production: true,
    cookieSecure: true,
    logger: { level: 'info', stream },
  });
  app = context.app;
});

after(() => context.cleanup());

const warnings = () => lines.filter((line) => line.includes('COOKIE_SECURE=true'));

test('the health probe does not raise the plain-HTTP warning', async () => {
  const response = await app.inject({ method: 'GET', url: '/api/health' });
  assert.equal(response.statusCode, 200);
  assert.deepEqual(warnings(), []);
});

test('a plain-HTTP request from a browser still raises it', async () => {
  await app.inject({ method: 'GET', url: '/api/auth/registration' });
  assert.equal(warnings().length, 1);
});
