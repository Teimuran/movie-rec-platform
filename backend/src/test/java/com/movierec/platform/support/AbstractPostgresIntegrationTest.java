package com.movierec.platform.support;

import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base class for integration tests backed by a real PostgreSQL 16 instance.
 * Flyway migrations run against the container, so the schema under test is the
 * exact production schema.
 *
 * <p>The container is a JVM-wide singleton: Spring caches the application
 * context across test classes, so the database must outlive individual classes.
 * Testcontainers' Ryuk reaper removes it when the JVM exits.</p>
 */
@SpringBootTest(properties = {
        "app.tmdb.api-key=",
        "app.kinopoisk.api-key=",
        "app.catalog.seed-enabled=true"
})
@AutoConfigureMockMvc
public abstract class AbstractPostgresIntegrationTest {

    @ServiceConnection
    protected static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("movie_rec_test")
                    .withUsername("movie_rec")
                    .withPassword("movie_rec");

    static {
        POSTGRES.start();
    }
}
