package com.movierec.platform.resilience;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class DailyQuotaManagerTest {

    @Test
    void onlineBudgetStopsAt450() {
        DailyQuotaManager quota = new DailyQuotaManager(500, 450, fixedClock());

        for (int i = 0; i < 450; i++) {
            assertThat(quota.tryAcquireOnline()).as("request %d", i + 1).isTrue();
        }

        assertThat(quota.tryAcquireOnline()).isFalse();
        assertThat(quota.isOnlineQuotaExhausted()).isTrue();
        assertThat(quota.usedToday()).isEqualTo(450);
        assertThat(quota.remainingOnline()).isZero();
        assertThat(quota.remainingTotal()).isEqualTo(50);
    }

    @Test
    void reservedBudgetAllowsFiftyMoreCalls() {
        DailyQuotaManager quota = new DailyQuotaManager(500, 450, fixedClock());
        for (int i = 0; i < 450; i++) {
            quota.tryAcquireOnline();
        }

        for (int i = 0; i < 50; i++) {
            assertThat(quota.tryAcquireReserved()).as("reserved %d", i + 1).isTrue();
        }

        assertThat(quota.tryAcquireReserved()).isFalse();
        assertThat(quota.usedToday()).isEqualTo(500);
        assertThat(quota.remainingTotal()).isZero();
    }

    @Test
    void quotaResetsAtUtcMidnight() {
        MutableClock clock = new MutableClock(Instant.parse("2026-05-10T23:59:00Z"));
        DailyQuotaManager quota = new DailyQuotaManager(500, 450, clock);

        for (int i = 0; i < 450; i++) {
            quota.tryAcquireOnline();
        }
        assertThat(quota.tryAcquireOnline()).isFalse();
        assertThat(quota.usedToday()).isEqualTo(450);

        clock.set(Instant.parse("2026-05-11T00:00:01Z"));

        assertThat(quota.usedToday()).isZero();
        assertThat(quota.tryAcquireOnline()).isTrue();
        assertThat(quota.remainingOnline()).isEqualTo(449);
    }

    @Test
    void concurrentCallsCannotExceedTheLimit() throws Exception {
        DailyQuotaManager quota = new DailyQuotaManager(500, 450, fixedClock());
        int threads = 16;
        int attemptsPerThread = 100;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successful = new AtomicInteger();

        try {
            for (int i = 0; i < threads; i++) {
                executor.submit(() -> {
                    try {
                        start.await();
                        for (int attempt = 0; attempt < attemptsPerThread; attempt++) {
                            if (quota.tryAcquireOnline()) {
                                successful.incrementAndGet();
                            }
                        }
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    }
                });
            }
            start.countDown();
            executor.shutdown();
            assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        } finally {
            executor.shutdownNow();
        }

        assertThat(successful.get()).isEqualTo(450);
        assertThat(quota.usedToday()).isEqualTo(450);
    }

    private Clock fixedClock() {
        return Clock.fixed(Instant.parse("2026-05-10T12:00:00Z"), ZoneOffset.UTC);
    }

    private static final class MutableClock extends Clock {

        private final AtomicReference<Instant> instant;

        private MutableClock(Instant instant) {
            this.instant = new AtomicReference<>(instant);
        }

        void set(Instant instant) {
            this.instant.set(instant);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant.get();
        }
    }
}
