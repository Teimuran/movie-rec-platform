package com.movierec.platform.resilience;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Thread-safe daily request budget for the Kinopoisk fallback.
 *
 * <p>The default budget is 500 requests per UTC day: 450 are available for
 * online search/hydration, and 50 are reserved for system tasks. Once the online
 * threshold is reached, callers must fall back to the local PostgreSQL catalog.</p>
 */
@Component
public class DailyQuotaManager {

    public static final int DEFAULT_DAILY_LIMIT = 500;
    public static final int DEFAULT_ONLINE_LIMIT = 450;

    private final int dailyLimit;
    private final int onlineLimit;
    private final Clock clock;
    private final AtomicInteger usedToday = new AtomicInteger();
    private final AtomicReference<LocalDate> currentDay;

    @Autowired
    public DailyQuotaManager(
            @Value("${app.quota.daily-limit:500}") int dailyLimit,
            @Value("${app.quota.online-limit:450}") int onlineLimit) {
        this(dailyLimit, onlineLimit, Clock.systemUTC());
    }

    DailyQuotaManager(int dailyLimit, int onlineLimit, Clock clock) {
        if (dailyLimit <= 0 || onlineLimit < 0 || onlineLimit > dailyLimit) {
            throw new IllegalArgumentException("Invalid daily quota configuration");
        }
        this.dailyLimit = dailyLimit;
        this.onlineLimit = onlineLimit;
        this.clock = clock;
        this.currentDay = new AtomicReference<>(LocalDate.now(clock));
    }

    /**
     * Reserves one request for online search/hydration.
     *
     * @return {@code false} when the 450-request online budget is exhausted
     */
    public synchronized boolean tryAcquireOnline() {
        resetIfNewDay();
        if (usedToday.get() >= onlineLimit) {
            return false;
        }
        usedToday.incrementAndGet();
        return true;
    }

    /**
     * Reserves one request from the 50-request system reserve.
     */
    public synchronized boolean tryAcquireReserved() {
        resetIfNewDay();
        if (usedToday.get() >= dailyLimit) {
            return false;
        }
        usedToday.incrementAndGet();
        return true;
    }

    public synchronized int usedToday() {
        resetIfNewDay();
        return usedToday.get();
    }

    public synchronized int remainingOnline() {
        resetIfNewDay();
        return Math.max(0, onlineLimit - usedToday.get());
    }

    public synchronized int remainingTotal() {
        resetIfNewDay();
        return Math.max(0, dailyLimit - usedToday.get());
    }

    public synchronized boolean isOnlineQuotaExhausted() {
        resetIfNewDay();
        return usedToday.get() >= onlineLimit;
    }

    public int dailyLimit() {
        return dailyLimit;
    }

    public int onlineLimit() {
        return onlineLimit;
    }

    private void resetIfNewDay() {
        LocalDate today = LocalDate.now(clock);
        if (!today.equals(currentDay.get())) {
            usedToday.set(0);
            currentDay.set(today);
        }
    }
}
