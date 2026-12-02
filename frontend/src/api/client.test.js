import test from 'node:test';
import assert from 'node:assert/strict';
import { api, query, clearSession } from './client.js';

test('query preserves false and zero and omits empty filters', () => {
  assert.equal(query({ archived: false, page: 0, search: '', tag: null }), 'archived=false&page=0');
});

test('parallel expired requests share one refresh and retry with new token', async () => {
  clearSession();
  const originalFetch = globalThis.fetch;
  let refreshes = 0;
  globalThis.fetch = async (url, options = {}) => {
    if (url === '/api/auth/csrf')
      return Response.json({ headerName: 'X-XSRF-TOKEN', token: 'csrf' });
    if (url === '/api/auth/refresh') {
      refreshes++;
      assert.equal(options.headers['X-XSRF-TOKEN'], 'csrf');
      await new Promise((resolve) => setTimeout(resolve, 10));
      return Response.json({ accessToken: 'new-token' });
    }
    if (options.headers.Authorization !== 'Bearer new-token')
      return Response.json({}, { status: 401 });
    return Response.json({ ok: true });
  };
  try {
    const result = await Promise.all([api('/bookings'), api('/pets')]);
    assert.equal(refreshes, 1);
    assert.deepEqual(result, [{ ok: true }, { ok: true }]);
  } finally {
    globalThis.fetch = originalFetch;
    clearSession();
  }
});
