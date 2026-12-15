// Registration / login helpers and a per-VU user pool for authenticated flows.
import { check } from 'k6';
import { postJson } from './http.js';

export const DEFAULT_PASSWORD = 'LoadTest_pw_12345';

export function uniqueEmail(prefix = 'loadtest') {
  const random = Math.random().toString(36).slice(2, 10);
  return `${prefix}+${Date.now()}_${random}@example.com`;
}

export function register(email, password, nickname) {
  return postJson('/api/v1/auth/register', { email, password, nickname }, { kind: 'auth' });
}

export function login(email, password) {
  return postJson('/api/v1/auth/login', { email, password }, { kind: 'auth' });
}

export function accessToken(res) {
  try {
    return res.json('accessToken');
  } catch (err) {
    return null;
  }
}

// Registers `count` users once in setup(). Returns a pool of { email, token }.
// One pool entry per VU avoids concurrent upserts on the same interaction row
// (the (user_id, movie_id) unique index would otherwise collide).
export function buildUserPool(count) {
  const pool = [];
  for (let i = 0; i < count; i += 1) {
    const email = uniqueEmail();
    const nickname = `Load User ${i}`;
    let res = register(email, DEFAULT_PASSWORD, nickname);
    let token = accessToken(res);
    if (!token) {
      // Fallback: the user may already exist from a previous partial run.
      res = login(email, DEFAULT_PASSWORD);
      token = accessToken(res);
    }
    check(res, { 'user provisioned': (r) => r.status >= 200 && r.status < 300 });
    if (token) {
      pool.push({ email, token });
    }
  }
  if (pool.length === 0) {
    throw new Error('Unable to provision any load-test users');
  }
  return pool;
}

export function userForVU(pool) {
  return pool[(__VU - 1) % pool.length];
}
