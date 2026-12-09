# Frontend — React + TypeScript + Vite SPA

This directory is reserved for the client application (Stage 2+).

## Planned stack

- **React 18+** with **TypeScript**
- **Vite** for development and production builds
- **Tailwind CSS** for styling
- Direct TMDB CDN media loading (Zero-Proxy Media Architecture):
  - Posters: `https://image.tmdb.org/t/p/w500/{poster_path}`
  - Backdrops / lightbox: `https://image.tmdb.org/t/p/w780/{file_path}` and `original`
  - Person profiles: `https://image.tmdb.org/t/p/w185/{profile_path}`
  - Trailers: embedded from `https://www.youtube.com/embed/{trailer_youtube_id}`

## Backend integration

- REST API is served by the Spring Boot backend under `/api/v1`.
- Authentication uses stateless JWT Bearer tokens (`Authorization: Bearer <accessToken>`).
- In production the Nginx reverse proxy serves the built SPA and forwards `/api/*` to the backend.

Do not add backend logic, media binaries, or secrets to this directory.
