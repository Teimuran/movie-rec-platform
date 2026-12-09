package com.movierec.platform.db;

import com.movierec.platform.support.AbstractPostgresIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Transactional
@DisplayName("PostgreSQL 16 schema integration tests")
class DatabaseSchemaIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("All four Flyway migrations are applied")
    void flywayMigrationsAreApplied() {
        Integer applied = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM flyway_schema_history WHERE success = true", Integer.class);

        assertThat(applied).isEqualTo(4);
    }

    @Test
    @DisplayName("cached_movies has a GIN full-text index and the collection/rating indexes")
    void catalogIndexesExist() {
        String ftsIndex = indexDefinition("idx_movies_fts");
        assertThat(ftsIndex).containsIgnoringCase("using gin").contains("search_vector");

        assertThat(indexDefinition("idx_movies_collection_id")).contains("collection_id");
        assertThat(indexDefinition("idx_movies_rating_desc")).contains("rating DESC");
        assertThat(indexDefinition("idx_user_movie_unique"))
                .contains("UNIQUE INDEX")
                .contains("(user_id, movie_id)");
    }

    @Test
    @DisplayName("The composite user/movie unique index is enforced")
    void userMovieInteractionIsUnique() {
        UUID userId = UUID.randomUUID();
        jdbcTemplate.update("INSERT INTO users (id, email, password_hash, nickname) VALUES (?, ?, ?, ?)",
                userId, "unique@example.com", "hash", "Unique");
        jdbcTemplate.update("INSERT INTO cached_movies (id, title) VALUES (?, ?)", 90_001L, "Unique Movie");

        jdbcTemplate.update("INSERT INTO user_movie_interactions (user_id, movie_id, status) VALUES (?, ?, 'WATCHED')",
                userId, 90_001L);

        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO user_movie_interactions (user_id, movie_id, status) VALUES (?, ?, 'FAVORITE')",
                userId, 90_001L))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("The trigger builds a weighted Russian search vector")
    void searchVectorTriggerWeightsTitleDirectorAndCast() {
        jdbcTemplate.update("""
                INSERT INTO cached_movies (id, title, original_title, director, top_cast)
                VALUES (?, ?, ?, ?, ?::jsonb)
                """, 90_002L, "Матрица", "The Matrix", "Лана Вачовски",
                "[{\"name\":\"Киану Ривз\"}]");

        String vector = jdbcTemplate.queryForObject(
                "SELECT search_vector::text FROM cached_movies WHERE id = ?", String.class, 90_002L);

        assertThat(vector)
                .containsPattern("'матриц':\\d+A")
                .containsPattern("'лан':\\d+B")
                .containsPattern("'вачовск':\\d+B")
                .containsPattern("'киан':\\d+C")
                .containsPattern("'ривз':\\d+C");

        Boolean matches = jdbcTemplate.queryForObject(
                "SELECT search_vector @@ plainto_tsquery('russian', 'матрица') FROM cached_movies WHERE id = ?",
                Boolean.class, 90_002L);
        assertThat(matches).isTrue();
    }

    @Test
    @DisplayName("session_votes is range-partitioned with monthly and default partitions")
    void sessionVotesHasMonthlyAndDefaultPartitions() {
        String relkind = jdbcTemplate.queryForObject(
                "SELECT relkind::text FROM pg_class WHERE relname = 'session_votes'", String.class);
        assertThat(relkind).isEqualTo("p");

        List<String> partitions = jdbcTemplate.queryForList("""
                        SELECT child.relname
                        FROM pg_inherits
                        JOIN pg_class parent ON parent.oid = pg_inherits.inhparent
                        JOIN pg_class child ON child.oid = pg_inherits.inhrelid
                        WHERE parent.relname = 'session_votes'
                        ORDER BY child.relname
                        """, String.class);

        assertThat(partitions)
                .hasSizeGreaterThanOrEqualTo(5)
                .contains("session_votes_default")
                .anyMatch(name -> name.matches("session_votes_\\d{4}_\\d{2}"));
    }

    @Test
    @DisplayName("Votes are routed to monthly partitions and overflow into the default partition")
    void votesRouteToCorrectPartition() {
        UUID hostId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        UUID participantId = UUID.randomUUID();
        UUID deckMovieId = UUID.randomUUID();

        jdbcTemplate.update("INSERT INTO users (id, email, password_hash, nickname) VALUES (?, ?, ?, ?)",
                hostId, "partition@example.com", "hash", "Partition");
        jdbcTemplate.update("""
                INSERT INTO room_sessions (id, pin_code, host_user_id, deck_source, status, expires_at)
                VALUES (?, ?, ?, 'ALGORITHMIC', 'ACTIVE', NOW() + INTERVAL '1 day')
                """, sessionId, "777777", hostId);
        jdbcTemplate.update("INSERT INTO session_participants (id, session_id, user_id) VALUES (?, ?, ?)",
                participantId, sessionId, hostId);
        jdbcTemplate.update("INSERT INTO cached_movies (id, title) VALUES (?, ?)", 90_003L, "Partition Movie");
        jdbcTemplate.update("""
                INSERT INTO session_movie_deck (id, session_id, movie_id, sequence_order)
                VALUES (?, ?, ?, 1)
                """, deckMovieId, sessionId, 90_003L);

        jdbcTemplate.update("""
                INSERT INTO session_votes (participant_id, deck_movie_id, vote, created_at)
                VALUES (?, ?, 'LIKE', NOW())
                """, participantId, deckMovieId);
        jdbcTemplate.update("""
                INSERT INTO session_votes (participant_id, deck_movie_id, vote, created_at)
                VALUES (?, ?, 'DISLIKE', NOW() + INTERVAL '2 years')
                """, participantId, deckMovieId);

        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT tableoid::regclass::text AS partition, count(*) AS votes
                FROM session_votes
                WHERE participant_id = ?
                GROUP BY tableoid
                """, participantId);

        List<String> partitionNames = rows.stream()
                .map(row -> (String) row.get("partition"))
                .toList();

        assertThat(partitionNames)
                .anyMatch(name -> name.matches("session_votes_\\d{4}_\\d{2}"))
                .contains("session_votes_default");
    }

    private String indexDefinition(String indexName) {
        return jdbcTemplate.queryForObject(
                "SELECT indexdef FROM pg_indexes WHERE schemaname = current_schema() AND indexname = ?",
                String.class, indexName);
    }
}
