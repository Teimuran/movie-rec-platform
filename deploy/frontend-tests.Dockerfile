# Isolated frontend test runner (docker-compose profile "test").
# Runs the Vitest suite with V8 coverage and prints the coverage table to STDOUT.
FROM node:22-alpine
WORKDIR /workspace
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
CMD ["npm", "run", "coverage"]
