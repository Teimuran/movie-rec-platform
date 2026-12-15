# Backend image: multi-stage Maven build -> slim JRE runtime.
# Build context is the repository root (see docker-compose.yml), so paths are
# prefixed with `backend/`.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY backend/pom.xml ./
RUN mvn -B -ntp -q dependency:go-offline || true
COPY backend/src ./src
RUN mvn -B -ntp -Dmaven.test.skip=true package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/target/movie-rec-platform-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
