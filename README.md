# Платформа совместного выбора фильмов

Сервис для совместного подбора фильмов, личного трекинга просмотра и получения
персональных рекомендаций. Проект рассчитан на сетевой хостинг за обратным
прокси Nginx, использует полностью stateless-бэкенд и архитектуру
**Zero-Proxy Media**.

## Структура репозитория

```
backend/    Spring Boot 3 / Java 21, REST API (Maven)
frontend/   React 18 + TypeScript + Vite + Tailwind CSS SPA
load-tests/ k6-сценарии, breakpoint-прогон и агрегатор отчётов (пороги из НФТ)
deploy/     Dockerfile'ы (backend, frontend, тест-раннеры) и nginx.conf
docker-compose.yml   Полный стек (PostgreSQL 16 + backend + frontend) в сети movie-net
Выработка требований.md   User Stories/JTBD, Capacity Planning, отказоустойчивость, НФТ
Архитектура.md            Capacity Planning, C4, контракты API, ER, стратегия масштабирования
.env.example         Шаблон переменных окружения
```

## Требования

- Java 21
- Maven 3.9+
- Node.js 20+ и npm 10+ (для фронтенда)
- Docker и Docker Compose (для PostgreSQL и интеграционных тестов)

## Быстрый запуск

```bash
cp .env.example .env          # при необходимости измените пароли и JWT_SECRET
docker compose up -d postgres

cd backend
mvn spring-boot:run
```

Во втором терминале запустите фронтенд:

```bash
cd frontend
npm install
npm run dev
```

SPA откроется на `http://localhost:5173`; Vite проксирует `/api` на
`http://localhost:8080`.

API доступен по адресу `http://localhost:8080`. Flyway создаёт схему при первом
запуске, Hibernate работает в режиме `validate` и не изменяет структуру БД.

По умолчанию локальный бэкенд подключается к
`jdbc:postgresql://localhost:5432/movie_rec` с пользователем `movie_rec` и
паролем `change-me-in-production`, что совпадает с настройками Docker Compose.
Если вы изменили значения в `.env`, экспортируйте
`SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` (или полный
`SPRING_DATASOURCE_URL`) перед запуском Maven. Переменная `SPRING_DATASOURCE_URL`
в `.env.example` указывает на хост `postgres` внутри Docker-сети и предназначена
для контейнеризованного бэкенда.

### Если порт 5432 уже занят

На некоторых машинах локальный PostgreSQL уже слушает `5432`. Опубликуйте
контейнер на другом порту и укажите его бэкенду:

```bash
POSTGRES_PORT=5433 docker compose up -d postgres
cd backend
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/movie_rec mvn spring-boot:run
```

## Развёртывание одной командой (Docker Compose)

На чистой машине с установленными `docker`, `docker compose` и `bash` весь стек
поднимается одной командой:

```bash
cp .env.example .env      # при необходимости задайте JWT_SECRET и ключи API
docker compose up -d
```

- `postgres` — PostgreSQL 16; миграции Flyway накатывает бэкенд при старте;
- `backend` — Spring Boot (`deploy/backend.Dockerfile`), стартует после того, как
  БД станет healthy;
- `frontend` — Nginx с собранным SPA (`deploy/frontend.Dockerfile`,
  `deploy/nginx/nginx.conf`), проксирует `/api/*` на `backend:8080`.

Приложение доступно на `http://localhost:${FRONTEND_PORT:-80}`. Изолированный
прогон тестов — через профиль `test` (см. раздел «Тесты»).

## Переменные окружения

| Переменная | Назначение | Значение по умолчанию |
|---|---|---|
| `POSTGRES_DB` | Имя базы данных | `movie_rec` |
| `POSTGRES_USER` | Пользователь PostgreSQL | `movie_rec` |
| `POSTGRES_PASSWORD` | Пароль PostgreSQL | `change-me-in-production` |
| `POSTGRES_PORT` | Публикуемый порт PostgreSQL | `5432` |
| `SPRING_DATASOURCE_URL` | JDBC-URL для бэкенда | `jdbc:postgresql://localhost:5432/movie_rec` |
| `SPRING_DATASOURCE_USERNAME` | Пользователь БД для бэкенда | `movie_rec` |
| `SPRING_DATASOURCE_PASSWORD` | Пароль БД для бэкенда | `change-me-in-production` |
| `JWT_SECRET` | Base64-секрет HMAC, не менее 256 бит | локальный dev-секрет |
| `JWT_ACCESS_EXPIRATION_MS` | Время жизни access-токена | `900000` |
| `JWT_REFRESH_EXPIRATION_MS` | Время жизни refresh-токена | `604800000` |
| `CORS_ALLOWED_ORIGINS` | Разрешённые origin через запятую | `*` |
| `TMDB_API_KEY` | Ключ TMDB API v3 (основной источник) | не задан |
| `TMDB_BASE_URL` | Базовый URL TMDB API | `https://api.themoviedb.org/3` |
| `KP_API_KEY` | Ключ Kinopoisk Unofficial API (резерв) | не задан |
| `KP_BASE_URL` | Базовый URL Kinopoisk API | `https://kinopoiskapiunofficial.tech` |
| `KP_DAILY_LIMIT` | Общий дневной лимит Kinopoisk | `500` |
| `KP_ONLINE_LIMIT` | Лимит онлайн-запросов Kinopoisk | `450` |
| `CATALOG_SEED_ENABLED` | Заполнять пустой каталог русским сидом | `true` |
| `CATALOG_REFRESH_ON_STARTUP` | Разово обновить кэш фильмов из TMDB при старте | `false` |

Секрет JWT можно сгенерировать командой `openssl rand -base64 48`. Значение по
умолчанию предназначено только для локальной разработки и должно быть заменено
во всех развёрнутых окружениях.

Для локальных переопределений без экспорта переменных создайте `.env.local` в
корне проекта — Spring Boot подхватит его автоматически (файл исключён из Git):

```bash
cat > .env.local <<'EOF'
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/movie_rec
TMDB_API_KEY=ваш_ключ_tmdb
KP_API_KEY=ваш_ключ_kinopoisk
EOF
```

Без `TMDB_API_KEY`/`KP_API_KEY` приложение работает в локальном режиме: поиск
идёт по PostgreSQL и возвращает `X-Degraded-Mode: true`. Это не ошибка —
внешний каталог просто не сконфигурирован. После добавления ключа перезапустите
backend. В URL кириллицу нужно передавать в percent-encoded виде; браузер и
фронтенд делают это автоматически, а для `curl` используйте `--data-urlencode`.

> `docker compose` читает корневой `.env`, а Spring Boot — `.env.local`.
> Ключи `TMDB_API_KEY` и `KP_API_KEY` для локального запуска backend добавляйте
> именно в `.env.local`, затем перезапустите `mvn spring-boot:run`. Если ранее
> был показан баннер деградации, перезагрузите страницу после перезапуска
> backend.

## Реализованные эндпоинты

### Аутентификация

```bash
curl -i -X POST http://localhost:8080/api/v1/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"email":"user@example.com","password":"password123","nickname":"Алиса"}'
```

`201 Created` возвращает пользователя и пару токенов:

```json
{
  "accessToken": "<jwt>",
  "refreshToken": "<jwt>",
  "user": {
    "id": "0f6f...",
    "email": "user@example.com",
    "nickname": "Алиса",
    "role": "ROLE_USER"
  }
}
```

- `400 Bad Request` — ошибка валидации (`code: VALIDATION_ERROR`, `fieldErrors`)
- `409 Conflict` — email уже зарегистрирован (`code: EMAIL_ALREADY_EXISTS`)

```bash
curl -i -X POST http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"user@example.com","password":"password123"}'
```

`200 OK` возвращает ту же пару токенов; неверные учётные данные дают `401` с
кодом `INVALID_CREDENTIALS`.

### Защищённые запросы

```bash
curl http://localhost:8080/api/v1/rooms \
  -H "Authorization: Bearer <accessToken>"
```

Только **access**-токен аутентифицирует запросы. Refresh-токен отклоняется
JWT-фильтром и предназначен для отдельного эндпоинта обновления в следующих
этапах.

### Каталог, подборки и персоны

Все эндпоинты каталога доступны без JWT. Нумерация страниц начинается с `0`.

| Метод и путь | Назначение |
|---|---|
| `GET /api/v1/movies/search?query=...&page=0&size=20` | Поиск: L1/L2, TMDB, локальный русский FTS |
| `GET /api/v1/movies/top?limit=20` | Фильмы с наибольшим рейтингом (L1) |
| `GET /api/v1/movies/{id}` | Карточка фильма с постером, жанрами, возрастным рейтингом и актёрами |
| `GET /api/v1/movies/{id}/credits` | Полный актёрский состав и категоризированная съёмочная группа |
| `GET /api/v1/movies/{id}/images` | Кадры в размерах `w780` и `original` |
| `GET /api/v1/collections/{id}` | Франшиза/подборка, фильмы по году выпуска |
| `GET /api/v1/persons/{id}` | Профиль персоны и топ-фильмы |
| `GET /api/v1/persons/{id}/movies` | Полная фильмография; для JWT-пользователя — со статусами |

Примеры:

```bash
curl -G 'http://localhost:8080/api/v1/movies/search' \
  --data-urlencode 'query=Интерстеллар' \
  --data 'page=0' \
  --data 'size=10'
curl 'http://localhost:8080/api/v1/movies/top?limit=5'
curl 'http://localhost:8080/api/v1/movies/157336'
curl 'http://localhost:8080/api/v1/movies/157336/credits'
curl 'http://localhost:8080/api/v1/movies/157336/images'
curl 'http://localhost:8080/api/v1/collections/119'
curl 'http://localhost:8080/api/v1/persons/525'
curl 'http://localhost:8080/api/v1/persons/525/movies'
```

Для персонализированной фильмографии передайте access-токен:

```bash
curl 'http://localhost:8080/api/v1/persons/525/movies' \
  -H "Authorization: Bearer <accessToken>"
```

#### Кэширование и деградация

- **L1**: Caffeine, TTL 1 час, до 2000 записей на кэш (`searchResults`,
  `topMovies`, `persons`, `personMovies`, `collections`, `movieImages`, `genres`).
- **L2**: PostgreSQL (`cached_movies`, `movie_credits`) с русским GIN FTS.
- **Каталог**: при первом запуске с пустой БД загружается русскоязычный сид из
  30 фильмов, 30 кредитов и профилей персон. Все восемь эндпоинтов работают без
  ключей внешних API.
- **TMDB**: основной провайдер с `language=ru-RU`, ограничением 40 req/s,
  повторами 200/400/800 мс и Circuit Breaker.
- **Kinopoisk**: резервный провайдер с дневной квотой 500 запросов (450 онлайн +
  50 резерв).
- При недоступности провайдера, отсутствии ключа или исчерпании квоты ответ
  формируется из локального каталога и содержит заголовки:
  - `X-Degraded-Mode: true`;
  - `X-Degraded-Message` — URL-encoded русское пояснение.

CORS открывает оба заголовка браузерному клиенту.

#### Обновление устаревших данных каталога

Топ-250 и подборки читают L2-кэш PostgreSQL (`cached_movies`). Если постеры,
рейтинги или титры устарели, выполните разовый refresh из TMDB:

```bash
# в .env.local
CATALOG_REFRESH_ON_STARTUP=true

cd backend
mvn spring-boot:run
```

В логе появится `Catalog refresh finished: ... movies updated from TMDB and L1
cleared`. После успешного обновления верните `CATALOG_REFRESH_ON_STARTUP=false`,
чтобы не расходовать лимит TMDB при каждом перезапуске. Refresh обновляет
`cached_movies`, `movie_credits`, русский FTS-вектор и очищает Caffeine L1.
Для работы нужен `TMDB_API_KEY`.

### Личные списки, онбординг и отзывы

Все маршруты ниже требуют JWT, кроме публичного чтения отзывов.

| Метод и путь | Назначение |
|---|---|
| `GET /api/v1/users/me/lists?status=FAVORITE` | Списки пользователя; фильтр по статусу необязателен |
| `POST /api/v1/users/me/lists` | Создать или обновить запись в списке (`201 Created`) |
| `DELETE /api/v1/users/me/lists/{movieId}` | Удалить фильм из списка (`204 No Content`) |
| `GET /api/v1/users/me/onboarding-genres` | Получить любимые жанры |
| `PUT /api/v1/users/me/onboarding-genres` | Сохранить любимые жанры для холодного старта |
| `GET /api/v1/movies/{id}/reviews` | Публичный список отзывов |
| `POST /api/v1/movies/{id}/reviews` | Создать подробный отзыв (`201 Created`) |

Поддерживаются три системных статуса: `WATCHED` («Просмотрено»),
`WATCHING_LATER` («Буду смотреть») и `FAVORITE` («Любимое»). Пара
`(user_id, movie_id)` уникальна: повторный `POST` обновляет существующую запись,
а не создаёт дубль.

```bash
curl -X POST http://localhost:8080/api/v1/users/me/lists \
  -H "Authorization: Bearer <accessToken>" \
  -H 'Content-Type: application/json' \
  -d '{
        "movieId": 157336,
        "status": "WATCHED",
        "rating": 10,
        "review": "Шедевр научной фантастики, пересматриваю каждый год!"
      }'
```

Ответ содержит `interactionId`, `movieId`, название, постер, глобальный рейтинг,
жанры, режиссёра, `status`, русский `statusLabel`, `userRating`, `review` и
`updatedAt`. Непустая заметка синхронизируется в `movie_reviews`, поэтому
публичные отзывы остаются актуальными.

Онбординг нормализует жанры к нижнему регистру и сохраняет их в JSONB:

```bash
curl -X PUT http://localhost:8080/api/v1/users/me/onboarding-genres \
  -H "Authorization: Bearer <accessToken>" \
  -H 'Content-Type: application/json' \
  -d '{"preferredGenres":["фантастика","триллер","драма"]}'
```

```json
{
  "preferredGenres": ["фантастика", "триллер", "драма"],
  "message": "Любимые жанры успешно сохранены"
}
```

Для авторизованного пользователя фильмография персоны дополняется текущими
`userStatus` и `userRating`; анонимные запросы этих полей не содержат.

### Рекомендации

`GET /api/v1/movies/recommendations?limit=20` требует JWT, лимит — от 1 до 50.
Фильмы, с которыми пользователь уже взаимодействовал в любом статусе, исключаются.
Внешние HTTP-вызовы не выполняются: рекомендации считаются детерминированно по
локальному каталогу PostgreSQL.

Вкус извлекается **неявно**, без ручных подписок на режиссёров или актёров:

- положительные взаимодействия: `rating >= 8` или `status = FAVORITE`;
- жанры онбординга из `users.preferred_genres`;
- любимые режиссёры и до пяти ведущих актёров из позитивных фильмов.

Формула:

$$
\text{Score}(M) = 0.40 \cdot \text{Jaccard}(G_U, G_M)
+ 0.25 \cdot \text{DirectorMatch}
+ 0.15 \cdot \min(1, |A_U \cap A_M| / 2)
+ 0.20 \cdot \text{NormRating}(M)
$$

`matchScore` округляется до 4 знаков, а `matchReason` объясняет выбор по-русски,
например: «Любимый режиссёр: Кристофер Нолан • Совпадение по жанрам: фантастика,
драма».

Для нового пользователя без позитивных взаимодействий и жанров онбординга
включается холодный старт: сначала до 10 шедевров с рейтингом `>= 8.0`, затем
высокооценённые новинки. В ответе выставляется `coldStart: true`, а карточки
получают причины «Шедевр мирового кино (Топ рейтинга)» и «Высокооценённая
новинка».

```bash
curl 'http://localhost:8080/api/v1/movies/recommendations?limit=10' \
  -H "Authorization: Bearer <accessToken>"
```

### Совместные комнаты

Комнаты позволяют группе из 2–6 человек выбрать фильм свайп-голосованием.
Создатель становится хостом и первым участником; комната живёт 2 часа.
PIN-код состоит из 4 символов без неоднозначных `0/O` и `1/I`, например `K7B2`.

| Метод и путь | Назначение |
|---|---|
| `POST /api/v1/rooms` | Создать комнату и сразу сгенерировать колоду (`201 Created`) |
| `POST /api/v1/rooms/{code}/join` | Войти по PIN-коду (идемпотентно, максимум 6 участников) |
| `GET /api/v1/rooms/{code}` | Состояние комнаты для polling-синхронизации |
| `GET /api/v1/rooms/{code}/deck` | Колода с карточками и текущими голосами участника |
| `POST /api/v1/rooms/{code}/vote` | Лайк или дизлайк карточки |
| `GET /api/v1/rooms/{code}/result` | Итог: `204` до совпадения, `200` после |

Создание комнаты:

```bash
curl -X POST http://localhost:8080/api/v1/rooms \
  -H "Authorization: Bearer <accessToken>" \
  -H 'Content-Type: application/json' \
  -d '{
        "deckSource": "ALGORITHMIC",
        "genreFilters": ["фантастика", "триллер"]
      }'
```

- `COLLECTION` требует непустой `collectionId` существующей подборки.
- `TOP_RATED` собирает высокорейтинговые фильмы, при необходимости с
  жанровыми фильтрами.
- `ALGORITHMIC` использует неявные вкусы всех участников.

Правила генерации колоды:

1. Собираются все участники комнаты.
2. Формируется общий чёрный список: любой фильм со статусом `WATCHED` хотя бы у
   одного участника исключается.
3. Выполняется выбор по режиму:
   - `COLLECTION` — фильмы франшизы по году выпуска; если все просмотрены,
     возвращается полная подборка;
   - `TOP_RATED` — до 35 высокорейтинговых фильмов;
   - `ALGORITHMIC` — до 35 фильмов по Least Misery: `0.6 × средняя оценка
     участников + 0.4 × минимальная оценка`, с приоритетом жанровых фильтров
     хоста.
4. Колода сохраняется с порядком `1..N`.

Если новый участник входит до первого голоса, колода автоматически
перегенерируется с учётом его чёрного списка и вкусов. После начала голосования
колода не меняется.

Голосование:

```bash
curl -X POST http://localhost:8080/api/v1/rooms/K7B2/vote \
  -H "Authorization: Bearer <accessToken>" \
  -H 'Content-Type: application/json' \
  -d '{"deckMovieId":"f47ac10b-58cc-4372-a567-0e02b2c3d479","vote":"LIKE"}'
```

Когда все участники лайкнули одну и ту же карточку, создаётся совпадение,
комната получает статус `FINISHED`, а `GET /result` возвращает полную карточку
победившего фильма. Повторный голос за карточку возвращает `409`.

Колода доступна только участникам комнаты (`403` для посторонних). Сессия
автоматически получает `EXPIRED` после истечения срока; вход и голосование в
завершённую/истёкшую комнату возвращают `410 Gone`.

### Хранение голосов

`session_votes` секционирована по месяцам. `SessionVotePartitionManager`
создаёт секции на текущий и три следующих месяца, а ежедневный процесс
(`03:15 UTC`) удаляет месячные секции, верхняя граница которых старше 90 дней,
мгновенным `DROP TABLE`.

## Безопасность

- Полностью stateless: `SessionCreationPolicy.STATELESS`, без HTTP-сессий и CSRF.
- Пароли хранятся только в виде BCrypt-хэшей (cost 12) и никогда не сериализуются.
- JWT подписываются HMAC-SHA256 секретом не короче 256 бит.
- Публичные маршруты: `/api/v1/auth/**`, `/actuator/health` и `GET`-запросы
  `/api/v1/movies/**` (включая отзывы), `/api/v1/collections/**`,
  `/api/v1/persons/**`.
- Защищённые маршруты: `/api/v1/users/**`, `/api/v1/rooms/**`,
  `GET /api/v1/movies/recommendations` и `POST /api/v1/movies/{id}/reviews`.
- Ошибки безопасности и валидации возвращаются в едином JSON-формате.
- Все сообщения API, предназначенные пользователю, написаны на русском языке.

## Схема базы данных

| Миграция | Содержимое |
|---|---|
| `V1` | `users` с JSONB-жанрами для онбординга |
| `V2` | компактная `cached_movies`, 1-to-1 `movie_credits`, триггер русского FTS + GIN-индекс |
| `V3` | `user_movie_interactions` (уникальность пара пользователь/фильм) и `movie_reviews` |
| `V4` | комнаты, участники, колоды, помесячно секционированная `session_votes`, совпадения |
| `V5` | возрастной рейтинг `cached_movies.age_rating` (сертификат TMDB `release_dates`) |

`session_votes` секционирована по диапазону дат: текущий месяц и следующие три
месяца, плюс резервная секция `session_votes_default`. Это позволяет удалять
устаревшие данные мгновенным `DROP TABLE` и поддерживать 90-дневное хранение.

## Frontend

Клиент находится в `frontend/` и полностью написан на русском языке.

- **Стек:** React 18, TypeScript, Vite, Tailwind CSS, React Router, Lucide,
  Vitest и Testing Library.
- **Маршруты:**
  - `/` — рекомендации, живой поиск, Top-250 и франшизы;
  - `/movies/:id` — карточка фильма, трейлер, кадры, возрастной рейтинг, актёры,
    отзывы и личный трекинг;
  - `/persons/:id` — профиль персоны и фильмография со статусами;
  - `/collections/:id` — франшиза и создание комнаты по ней;
  - `/lists` — «Буду смотреть», «Просмотрено» и «Любимое»;
  - `/rooms` и `/rooms/:code` — создание комнаты, PIN-вход, свайп-колода и
    экран совпадения;
  - `/login`, `/register` — аутентификация и онбординг жанров.
- **API:** `VITE_API_BASE_URL` по умолчанию равен `/api/v1`. В разработке
  используется Vite proxy `/api` → `http://localhost:8080`; в production тот же
  путь обслуживает Nginx.
- **Zero-Proxy Media:** постеры `w500`, кадры `w780`/`original` и профили
  `w185`/`w300`/`h632` загружаются напрямую с `image.tmdb.org`; трейлеры — через
  `https://www.youtube.com/embed/{id}`. При ошибке CDN показывается стильный
  русский плейсхолдер.
- **Деградация:** клиент читает `X-Degraded-Mode` и показывает баннер
  «Внешний каталог временно недоступен. Поиск работает по ранее сохраненным
  фильмам системы».
- **Комнаты:** состояние опрашивается каждые 2,5 секунды; поддерживаются кнопки
  «Нравится»/«Пропустить» и клавиши `←`/`→`.

Подробности — в `frontend/README.md`.

## Тесты

Backend (нужен запущенный Docker — интеграционные тесты поднимают
`postgres:16-alpine` через Testcontainers):

```bash
cd backend
mvn test                 # юнит- + интеграционные тесты, отчёт JaCoCo
./coverage-summary.sh    # сводка покрытия из target/site/jacoco/jacoco.csv
```

Фронтенд:

```bash
cd frontend
npm test                 # Vitest + Testing Library
npm run coverage         # то же + отчёт покрытия (V8) в frontend/coverage
npm run build            # tsc --noEmit + production Vite build
```

Набор включает модульные тесты (JWT, сервис аутентификации, квоты, клиенты,
рекомендации, колоды, фильтр логирования времени запросов) и интеграционные
тесты на реальном `postgres:16-alpine` через Testcontainers: миграции Flyway,
русский GIN FTS, секционирование, все эндпоинты каталога, трекинг, комнаты и
деградированный режим.

### Покрытие тестами

Покрытие измеряется и выводится в CI на каждом push:

- **Backend — JaCoCo** (`jacoco-maven-plugin`, отчёт `backend/target/site/jacoco`).
  После `mvn test` суммарные метрики печатает `./coverage-summary.sh`. В CI строка
  покрытия попадает в Summary job'а «Backend», а HTML/CSV/XML-отчёт — в артефакт
  `backend-jacoco-report`.
- **Frontend — Vitest + V8** (`@vitest/coverage-v8`, отчёт `frontend/coverage`).
  В CI строка покрытия попадает в Summary job'а «Frontend», отчёт — в артефакт
  `frontend-coverage`.

Актуальные значения (CI, последний успешный прогон): **Backend** — instruction
71.5% (7233/10110), line 71.0% (1462/2059), branch 47.0% (358/762); **Frontend** —
statements/lines 34.91%, branches 54.29%, functions 36%.

Почему показатели именно такие:

- **По бэкенду основной вклад дают интеграционные тесты.** Контроллеры, сервисы,
  репозитории, безопасность и миграции проверяются сквозными тестами на реальном
  PostgreSQL, поэтому их покрытие растёт именно от `*IntegrationTest`. Юнит-тесты
  закрывают «дорогую» и ветвящуюся логику (JWT, BCrypt, дневные квоты, скоринг
  рекомендаций, Least Misery, фильтр времени запроса), где БД не нужна.
- **Часть кода не покрывается намеренно.** DTO/records, `*Properties` и
  конфигурационные классы (Resilience4j, Caffeine) — это объявления без ветвлений;
  исключать их из знаменателя JaCoCo не стали, поэтому они «разбавляют» процент.
  Ветви обработки ошибок внешних API (HTTP 429/5xx, таймауты) в офлайн-режиме CI
  не воспроизводятся и остаются непокрытыми — это осознанный компромисс, а не
  пропущенные тесты.
- **Фронтенд покрыт точечно.** Vitest проверяет то, что ценно и легко проверяется
  в изоляции: клиент API, построение ссылок TMDB, встраивание YouTube, карточку
  фильма, страницы логина/фильма/комнаты и баннер деградации. Тяжёлые
  полностраничные компоненты с сетевыми эффектами (`HomePage`, `RoomsHubPage`,
  `UserListsPage`, `PersonPage`, `GenreOnboardingModal`) покрыты слабо — их
  корректность проверяется на уровне бэкенда и вручную.

Значения выше сняты с CI, где интеграционные тесты идут на реальном PostgreSQL.
Локально без Docker бэкенд покрывается только юнит-частью (~31% instruction),
поэтому в отчёт берутся CI-числа.

### Изолированный запуск тестов через docker-compose

Требование ТЗ «изолированный запуск Unit- и интеграционных тестов с выводом
отчёта о прохождении» закрывает профиль `test`:

```bash
docker compose --profile test run --rm frontend-tests   # Vitest + покрытие
docker compose --profile test run --rm backend-tests     # Maven + Testcontainers + JaCoCo
```

Каждый раннер — одноразовый контейнер (`deploy/backend-tests.Dockerfile`,
`deploy/frontend-tests.Dockerfile`). `backend-tests` использует сокет Docker
хоста, поэтому Testcontainers поднимает свежий PostgreSQL 16 на каждый прогон —
тесты не делят состояние с dev-БД. Обе команды возвращают код выхода тестов,
а отчёт о прохождении печатается в STDOUT. Эти же команды выполняет job
`compose-tests` в CI.

## Логирование

Бэкенд пишет структурированный лог в STDOUT. `RequestTimingFilter` логирует время
выполнения каждого HTTP-запроса одной строкой:

```
http_request method=GET path=/api/v1/movies/top status=200 duration_ms=7
```

Это позволяет валидировать нефункциональные требования (latency) прямо в рантайме
и сопоставлять лог с прогонами k6.

## Нагрузочное тестирование (k6)

Сценарии в `load-tests/` проверяют НФТ из «Выработка требований.md» §4. Пороги
заданы строго по спецификации: чтение из кэша/БД p95 < 150 мс, поиск p95 < 800 мс,
доля ошибок < 0.5% (SLA 99.5%).

- **Пороговые сценарии** (`catalog`, `search`, `recommendations`, `auth`,
  `ratings`) — фиксированное число VU; результат — таблица
  «Метрика / Требование / Факт / Статус».
- **Поиск точки отказа** (`breakpoint`) — прогон с возрастающей нагрузкой
  (по умолчанию 20 → 40 → 80 → 120 → 160 VU). Агрегатор находит первый уровень,
  на котором p95 превышает лимит или появляются ошибки, и выводит его строкой
  «Точка отказа: ~N VU / M req/s». Прогон информационный и не является гейтом.

Локально:

```bash
docker compose up -d postgres
cd backend && CATALOG_SEED_ENABLED=true mvn spring-boot:run   # отдельный терминал
VUS=30 DURATION=2m load-tests/run-scenarios.sh
load-tests/run-breakpoint.sh
python3 load-tests/aggregate-results.py
```

В CI — ручной workflow `.github/workflows/load-test.yml` (`workflow_dispatch`).
Подробности — в `load-tests/README.md`.

## Архитектура Zero-Proxy Media

Бэкенд никогда не хранит и не передаёт бинарные изображения или видео. В БД
сохраняются только относительные пути TMDB и 11-символьный идентификатор
YouTube-трейлера. Клиент самостоятельно формирует ссылки на CDN TMDB
(`w500` — постеры, `w780`/`original` — кадры, `w185`/`h632`/`w300` — профили) и
встраивает трейлер через `https://www.youtube.com/embed/{id}`.
