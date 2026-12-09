# Frontend — React + TypeScript + Vite

Каталог зарезервирован для клиентского приложения (этап 2+).

## Планируемый стек

- **React 18+** и **TypeScript**
- **Vite** для разработки и production-сборки
- **Tailwind CSS** для стилей
- Прямая загрузка медиа с CDN TMDB (архитектура Zero-Proxy):
  - постеры: `https://image.tmdb.org/t/p/w500/{poster_path}`;
  - кадры и лайтбокс: `https://image.tmdb.org/t/p/w780/{file_path}` и
    `https://image.tmdb.org/t/p/original/{file_path}`;
  - профили персон: `https://image.tmdb.org/t/p/w185/{profile_path}` или
    `https://image.tmdb.org/t/p/w300/{profile_path}`;
  - трейлеры: `https://www.youtube.com/embed/{trailer_youtube_id}`.

## Взаимодействие с бэкендом

- REST API бэкенда доступен по префиксу `/api/v1`.
- Аутентификация — stateless JWT Bearer:
  `Authorization: Bearer <accessToken>`.
- В production Nginx раздаёт собранное SPA и проксирует `/api/*` на бэкенд.
- Если API вернул `X-Degraded-Mode: true`, интерфейс должен показать уведомление
  о работе с локальным кэшем каталога.

## Язык интерфейса

Все компоненты, подписи, поля ввода, экраны онбординга и уведомления должны быть
на **русском языке (`ru-RU`)**. Технические идентификаторы и имена полей JSON
остаются на английском.

Не добавляйте в этот каталог серверную логику, бинарные медиафайлы или секреты.
