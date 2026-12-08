// SPDX-License-Identifier: MIT
// A server fault answers a page load with public/500.html and every other
// request with the JSON error the client code expects.

import { test, before, after } from 'node:test';
import assert from 'node:assert/strict';
import { withDatabase } from './helpers.js';

let base;
let app;

before(async () => {
  base = await withDatabase();
  const { default: buildApp } = await import('../src/app.js');
  app = await buildApp({ logger: false });
  const fail = async () => {
    throw new Error('boom');
  };
  app.get('/boom', fail);
  app.get('/api/boom', fail);
  await app.ready();
});

after(async () => {
  await app.close();
  base.cleanup();
});

test('a page load that fails gets the 500 page', async () => {
  const response = await app.inject({
    method: 'GET',
    url: '/boom',
    headers: { accept: 'text/html' },
  });
  assert.equal(response.statusCode, 500);
  assert.match(response.headers['content-type'], /^text\/html/);
  assert.match(response.body, /error-page/);
});

test('a failing request that is not a page load gets JSON', async () => {
  for (const [url, accept] of [
    ['/boom', 'application/json'],
    ['/api/boom', 'text/html'],
  ]) {
    const response = await app.inject({ method: 'GET', url, headers: { accept } });
    assert.equal(response.statusCode, 500);
    assert.deepEqual(response.json(), { error: 'INTERNAL_ERROR' });
  }
});
