# Isolated backend test runner (docker-compose profile "test").
#
# Runs the full Maven suite — unit tests plus the Testcontainers-backed
# integration tests — inside a throwaway container and prints the JaCoCo
# coverage summary to STDOUT. Testcontainers reaches the host Docker daemon
# through the mounted /var/run/docker.sock and spins up a fresh PostgreSQL 16
# per run, so the suite is isolated from the development database.
FROM maven:3.9-eclipse-temurin-21
WORKDIR /workspace
COPY backend/pom.xml ./
RUN mvn -B -ntp -q dependency:go-offline || true
COPY backend/src ./src
# Run the tests, then print instruction/branch/line coverage from jacoco.csv.
CMD ["sh", "-c", "mvn -B -ntp test; status=$?; if [ -f target/site/jacoco/jacoco.csv ]; then echo '--- JaCoCo coverage ---'; awk -F, 'NR>1{im+=$4;ic+=$5;bm+=$6;bc+=$7;lm+=$8;lc+=$9} END{printf \"INSTRUCTION %.1f%%  BRANCH %.1f%%  LINE %.1f%%\\n\", 100*ic/(ic+im), 100*bc/(bc+bm), 100*lc/(lc+lm)}' target/site/jacoco/jacoco.csv; fi; exit $status"]
