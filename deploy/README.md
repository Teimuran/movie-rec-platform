# Развёртывание

Конфигурация сетевого хостинга платформы подбора фильмов.

## Структура

```
deploy/
  nginx/nginx.conf          # обратный прокси, раздача SPA, gzip, прокси /api/*
  backend.Dockerfile        # образ Spring Boot (multi-stage Maven build)
  frontend.Dockerfile       # сборка SPA + Nginx
  backend-tests.Dockerfile  # изолированный прогон backend-тестов (Testcontainers + JaCoCo)
  frontend-tests.Dockerfile # изолированный прогон frontend-тестов (Vitest + V8)
```

## Развёртывание одной командой

```bash
cp .env.example .env      # задайте JWT_SECRET, при необходимости TMDB/KP ключи
docker compose up -d      # postgres + backend + frontend
```

Изолированный прогон тестов (профиль `test`, одноразовые контейнеры):

```bash
docker compose --profile test run --rm backend-tests    # Maven + Testcontainers + JaCoCo
docker compose --profile test run --rm frontend-tests   # Vitest + покрытие
```

## Топология

```
Интернет
   │  :80 / :443
   ▼
Nginx (Alpine, обратный прокси + статическое SPA)
   │  /api/*  ──────────────►  backend:8080   (stateless JWT)
   │  /*      ──────────────►  статические файлы SPA
   ▼
PostgreSQL 16 (приватная bridge-сеть `movie-net`, порт наружу не публикуется)
```

## Принципы

- Бэкенд **stateless** — никаких HTTP-сессий, только JWT Bearer.
- В production PostgreSQL доступен только внутри сети Docker `movie-net`.
- TLS завершается на Nginx; бэкенд учитывает заголовки `X-Forwarded-*`.
- Все секреты и параметры окружения берутся из `.env` и не коммитятся в Git.
- Медиафайлы (постеры, кадры, трейлеры) не проходят через бэкенд: клиент
  загружает их напрямую с CDN TMDB и YouTube.
- Публикация PostgreSQL на хосте нужна только для локальной разработки. Если
  порт `5432` занят, используйте `POSTGRES_PORT=5433`.

## Переменные окружения

Переменные описаны в корневом `.env.example`. Для production обязательно
задайте собственные `POSTGRES_PASSWORD`, `JWT_SECRET`, `TMDB_API_KEY` и
`KP_API_KEY`. JWT-секрет должен быть Base64-строкой не короче 256 бит после
декодирования.

## Язык документации и интерфейсов

Вся документация, сообщения API и пользовательский интерфейс проекта должны быть
на русском языке (`ru-RU`). Технические идентификаторы, HTTP-коды, ключи JSON,
JWT-claims и имена колонок БД остаются на английском.
