package com.movierec.platform.rooms;

import com.movierec.platform.resilience.SessionVotePartitionManager;
import com.movierec.platform.support.AbstractPostgresIntegrationTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("session_votes partition retention tests")
class SessionVotePartitionManagerTest extends AbstractPostgresIntegrationTest {

    private static final String OLD_PARTITION = "session_votes_y2024m01";

    @Autowired
    private SessionVotePartitionManager partitionManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void cleanupOldPartition() {
        jdbcTemplate.execute("DROP TABLE IF EXISTS " + OLD_PARTITION);
    }

    @Test
    @DisplayName("ensurePartitions is idempotent and keeps monthly partitions available")
    void ensurePartitionsIsIdempotent() {
        partitionManager.ensurePartitions();
        Integer firstCount = partitionCount();
        partitionManager.ensurePartitions();

        assertThat(partitionCount()).isEqualTo(firstCount);
        assertThat(firstCount).isGreaterThanOrEqualTo(5);
    }

    @Test
    @DisplayName("dropExpiredPartitions drops a monthly partition older than the cutoff")
    void dropsExpiredPartition() {
        jdbcTemplate.execute("DROP TABLE IF EXISTS " + OLD_PARTITION);
        jdbcTemplate.execute("""
                CREATE TABLE %s PARTITION OF session_votes
                FOR VALUES FROM ('2024-01-01 00:00:00+00') TO ('2024-02-01 00:00:00+00')
                """.formatted(OLD_PARTITION));
        assertThat(tableExists(OLD_PARTITION)).isTrue();

        List<String> dropped = partitionManager.dropExpiredPartitions(LocalDate.of(2024, 3, 1));

        assertThat(dropped).contains(OLD_PARTITION);
        assertThat(tableExists(OLD_PARTITION)).isFalse();
    }

    @Test
    @DisplayName("Partitions within the retention window are not dropped")
    void keepsRecentPartitions() {
        partitionManager.ensurePartitions();
        String currentPartition = currentPartitionName();
        assertThat(tableExists(currentPartition)).isTrue();

        List<String> dropped = partitionManager.dropExpiredPartitions(
                LocalDate.now().minusDays(90));

        assertThat(dropped).doesNotContain(currentPartition);
        assertThat(tableExists(currentPartition)).isTrue();
    }

    private Integer partitionCount() {
        return jdbcTemplate.queryForObject("""
                SELECT count(*)
                FROM pg_inherits
                JOIN pg_class parent ON parent.oid = pg_inherits.inhparent
                JOIN pg_class child ON child.oid = pg_inherits.inhrelid
                WHERE parent.relname = 'session_votes'
                """, Integer.class);
    }

    private String currentPartitionName() {
        LocalDate now = LocalDate.now();
        String modern = "session_votes_y" + now.getYear() + "m" + String.format("%02d", now.getMonthValue());
        return tableExists(modern)
                ? modern
                : "session_votes_" + now.getYear() + "_" + String.format("%02d", now.getMonthValue());
    }

    private boolean tableExists(String name) {
        String regclass = jdbcTemplate.queryForObject("SELECT to_regclass(?)", String.class, "public." + name);
        return regclass != null;
    }
}
