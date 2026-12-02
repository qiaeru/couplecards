// SPDX-License-Identifier: MIT
// A failed sign-in answers the same way, and in about the same time, whether
// the username exists or not, so the login form cannot be used to list users.

import { test, before, after } from 'node:test';
import assert from 'node:assert/strict';
import { withServer } from './helpers.js';

let context;
let app;
let address = 0;

before(async () => {
  context = await withServer({ demo: true });
  app = context.app;
});

after(() => context.cleanup());

// A fresh address per attempt keeps the 5-per-minute login limit out of the way.
async function timedLogin(username) {
  address += 1;
  const start = process.hrtime.bigint();
  const response = await app.inject({
    method: 'POST',
    url: '/api/auth/login',
    payload: { username, password: 'not-the-password' },
    remoteAddress: `10.0.0.${address}`,
  });
  return { response, ms: Number(process.hrtime.bigint() - start) / 1e6 };
}

function median(values) {
  const sorted = [...values].sort((a, b) => a - b);
  return sorted[Math.floor(sorted.length / 2)];
}

test('an unknown username gets the same answer as a wrong password', async () => {
  const unknown = await timedLogin('nobody-here');
  const wrong = await timedLogin('demo');
  assert.equal(unknown.response.statusCode, 401);
  assert.equal(wrong.response.statusCode, 401);
  assert.equal(unknown.response.body, wrong.response.body);
});

test('an unknown username takes about as long as a wrong password', async () => {
  const unknown = [];
  const wrong = [];
  for (let i = 0; i < 3; i += 1) {
    unknown.push((await timedLogin('nobody-here')).ms);
    wrong.push((await timedLogin('demo')).ms);
  }
  // The password hash dominates both paths; without it the unknown-user
  // answer came back in about a millisecond. The margin absorbs CI jitter.
  assert.ok(
    median(unknown) > median(wrong) * 0.3,
    `unknown ${median(unknown).toFixed(1)} ms vs wrong password ${median(wrong).toFixed(1)} ms`,
  );
});
