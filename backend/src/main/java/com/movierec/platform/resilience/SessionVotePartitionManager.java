package com.movierec.platform.resilience;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Keeps monthly {@code session_votes} partitions ahead of the current month and
 * drops partitions whose upper bound is older than the 90-day retention window.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SessionVotePartitionManager {

    private static final Pattern NEW_PARTITION = Pattern.compile("session_votes_y(\\d{4})m(\\d{2})");
    private static final Pattern LEGACY_PARTITION = Pattern.compile("session_votes_(\\d{4})_(\\d{2})");
    private static final int PARTITIONS_AHEAD = 3;

    private final JdbcTemplate jdbcTemplate;

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        try {
            ensurePartitions();
        } catch (RuntimeException ex) {
            log.error("Unable to ensure session_votes partitions at startup", ex);
        }
    }

    @Scheduled(cron = "0 15 3 * * *", zone = "UTC")
    public void scheduledMaintenance() {
        try {
            ensurePartitions();
            dropExpiredPartitions(LocalDate.now(ZoneOffset.UTC).minusDays(90));
        } catch (RuntimeException ex) {
            log.error("Unable to run session_votes partition maintenance", ex);
        }
    }

    /**
     * Creates the current month and the next three months. Existing legacy
     * {@code session_votes_YYYY_MM} partitions from V4 are detected by range name
     * and are not duplicated.
     */
    public void ensurePartitions() {
        YearMonth firstMonth = YearMonth.now(ZoneOffset.UTC);
        for (int offset = 0; offset <= PARTITIONS_AHEAD; offset++) {
            YearMonth month = firstMonth.plusMonths(offset);
            String newName = partitionName(month);
            String legacyName = legacyPartitionName(month);
            if (partitionExists(newName) || partitionExists(legacyName)) {
                continue;
            }
            LocalDate start = month.atDay(1);
            LocalDate end = month.plusMonths(1).atDay(1);
            String sql = "CREATE TABLE IF NOT EXISTS " + newName
                    + " PARTITION OF session_votes FOR VALUES FROM ('" + start + " 00:00:00+00') TO ('"
                    + end + " 00:00:00+00')";
            jdbcTemplate.execute(sql);
            log.info("Created session_votes partition {}", newName);
        }
    }

    /**
     * Drops monthly partitions whose exclusive upper bound is older than the
     * cutoff date. The default partition is never dropped.
     *
     * @return names of dropped partitions
     */
    public List<String> dropExpiredPartitions(LocalDate cutoffDate) {
        List<String> partitions = jdbcTemplate.queryForList("""
                SELECT child.relname
                FROM pg_inherits
                JOIN pg_class parent ON parent.oid = pg_inherits.inhparent
                JOIN pg_class child ON child.oid = pg_inherits.inhrelid
                WHERE parent.relname = 'session_votes'
                """, String.class);

        List<String> dropped = new ArrayList<>();
        for (String partition : partitions) {
            YearMonth month = parsePartitionMonth(partition);
            if (month == null) {
                continue;
            }
            LocalDate upperBound = month.plusMonths(1).atDay(1);
            if (upperBound.isBefore(cutoffDate)) {
                jdbcTemplate.execute("DROP TABLE IF EXISTS " + partition);
                dropped.add(partition);
                log.info("Dropped expired session_votes partition {}", partition);
            }
        }
        return dropped;
    }

    private boolean partitionExists(String name) {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT count(*)
                FROM pg_class c
                JOIN pg_namespace n ON n.oid = c.relnamespace
                WHERE c.relname = ?
                  AND n.nspname = current_schema()
                """, Integer.class, name);
        return count != null && count > 0;
    }

    private YearMonth parsePartitionMonth(String name) {
        Matcher modern = NEW_PARTITION.matcher(name);
        if (modern.matches()) {
            return YearMonth.of(Integer.parseInt(modern.group(1)), Integer.parseInt(modern.group(2)));
        }
        Matcher legacy = LEGACY_PARTITION.matcher(name);
        if (legacy.matches()) {
            return YearMonth.of(Integer.parseInt(legacy.group(1)), Integer.parseInt(legacy.group(2)));
        }
        return null;
    }

    private String partitionName(YearMonth month) {
        return "session_votes_y" + month.getYear() + "m" + String.format("%02d", month.getMonthValue());
    }

    private String legacyPartitionName(YearMonth month) {
        return "session_votes_" + month.getYear() + "_" + String.format("%02d", month.getMonthValue());
    }
}
