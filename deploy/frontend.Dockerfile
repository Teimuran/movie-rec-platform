# Frontend image: build the Vite SPA, then serve it with Nginx which also
# reverse-proxies /api/* to the backend container.
# Build context is the repository root (see docker-compose.yml).
FROM node:22-alpine AS build
WORKDIR /build
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM nginx:1.27-alpine
COPY deploy/nginx/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /build/dist /usr/share/nginx/html
EXPOSE 80
