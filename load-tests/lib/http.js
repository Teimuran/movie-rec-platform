// Thin HTTP helpers that tag every request by class and feed the custom metrics.
import http from 'k6/http';
import { BASE_URL } from '../config.js';
import { track } from './metrics.js';

const JSON_HEADERS = { 'Content-Type': 'application/json' };

function authHeaders(auth) {
  return auth ? { Authorization: `Bearer ${auth}` } : {};
}

export function get(path, opts = {}) {
  const { kind = 'read', auth, tags = {} } = opts;
  const res = http.get(`${BASE_URL}${path}`, {
    headers: authHeaders(auth),
    tags: { kind, ...tags },
  });
  return track(kind, res);
}

export function postJson(path, body, opts = {}) {
  const { kind = 'write', auth, tags = {} } = opts;
  const res = http.post(`${BASE_URL}${path}`, JSON.stringify(body), {
    headers: { ...JSON_HEADERS, ...authHeaders(auth) },
    tags: { kind, ...tags },
  });
  return track(kind, res);
}

export function putJson(path, body, opts = {}) {
  const { kind = 'write', auth, tags = {} } = opts;
  const res = http.put(`${BASE_URL}${path}`, JSON.stringify(body), {
    headers: { ...JSON_HEADERS, ...authHeaders(auth) },
    tags: { kind, ...tags },
  });
  return track(kind, res);
}

export function del(path, opts = {}) {
  const { kind = 'write', auth, tags = {} } = opts;
  const res = http.del(`${BASE_URL}${path}`, null, {
    headers: authHeaders(auth),
    tags: { kind, ...tags },
  });
  return track(kind, res);
}
