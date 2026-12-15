// Сценарий: регистрация и логин (JWT access + refresh).
// Endpoints: /auth/register, /auth/login
// В НФТ нет отдельного лимита по времени отклика аутентификации (пароли
// хешируются BCrypt cost 12), поэтому здесь проверяется только доступность
// (SLA 99.5% -> доля ошибок < 0.5%). Каждая итерация создаёт уникального
// пользователя, поэтому коллизий по email и ошибок 409 не возникает.
// VU-бюджет уменьшен (0.3x): BCrypt нагружает CPU раннера.
import { sleep, check } from 'k6';
import { vuOptions, THINK_TIME, ERROR_THRESHOLD } from '../config.js';
import { register, login, uniqueEmail, DEFAULT_PASSWORD } from '../lib/auth.js';
import { makeSummary } from '../lib/summary.js';

export const options = {
  ...vuOptions(0.3),
  thresholds: {
    ...ERROR_THRESHOLD,
  },
};

export default function () {
  const email = uniqueEmail();
  const registration = register(email, DEFAULT_PASSWORD, 'LoadTest User');
  check(registration, {
    'register created': (r) => r.status === 201 || r.status === 200,
  });

  const authentication = login(email, DEFAULT_PASSWORD);
  check(authentication, {
    'login ok': (r) => r.status === 200,
  });

  sleep(THINK_TIME);
}

export const handleSummary = makeSummary('auth');
