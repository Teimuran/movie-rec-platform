# Deployment

Network-hosting configuration for the movie recommendation platform.

## Layout (planned)

```
deploy/
  nginx/
    nginx.conf        # reverse proxy, SPA serving, gzip/brotli, rate limiting
  backend.Dockerfile  # Spring Boot image (multi-stage Maven build)
```

## Topology

```
Internet
   │  :80 / :443
   ▼
Nginx (Alpine, reverse proxy + static SPA)
   │  /api/*  ──────────────►  backend:8080   (stateless JWT)
   │  /*      ──────────────►  SPA static files
   ▼
PostgreSQL 16 (private `movie-net` bridge network, never published publicly)
```

## Principles

- The backend is **stateless** — no HTTP sessions, JWT Bearer authentication only.
- PostgreSQL is reachable only over the internal Docker `movie-net` network in production.
- TLS terminates at Nginx; the backend honours `X-Forwarded-*` headers.
- All secrets and environment-specific values come from `.env` (never committed).
