package org.uz.ratelimit;

import org.springframework.stereotype.Component;
import org.uz.ratelimit.RequestLimits.Limit;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

@Component
class FixedWindowLimiter {
    private record Key(String address, Limit limit) {}
    private record Window(long startedAt, int count) {}

    private static final long CLEANUP_INTERVAL = TimeUnit.MINUTES.toNanos(1);

    private final Map<Key, Window> windows = new HashMap<>();
    private final LongSupplier nanoTime;
    private long lastCleanup;

    FixedWindowLimiter() {
        this(System::nanoTime);
    }

    FixedWindowLimiter(LongSupplier nanoTime) {
        this.nanoTime = nanoTime;
        lastCleanup = nanoTime.getAsLong();
    }

    // Check and debit every applicable rule together, so rejected requests consume no quota.
    synchronized long retryAfterNanos(String address, List<Limit> limits) {
        long now = nanoTime.getAsLong();
        if (now - lastCleanup >= CLEANUP_INTERVAL) {
            windows.entrySet().removeIf(entry -> expired(entry.getValue(), entry.getKey().limit(), now));
            lastCleanup = now;
        }

        long retryAfter = 0;
        for (Limit limit : limits) {
            Window window = windows.get(new Key(address, limit));
            if (window != null && window.count() >= limit.requests()) {
                retryAfter = Math.max(retryAfter, limit.durationNanos() - (now - window.startedAt()));
            }
        }
        if (retryAfter > 0) {
            return retryAfter;
        }

        for (Limit limit : limits) {
            windows.compute(new Key(address, limit), (key, window) ->
                    window == null || expired(window, limit, now)
                            ? new Window(now, 1)
                            : new Window(window.startedAt(), window.count() + 1));
        }
        return 0;
    }

    private boolean expired(Window window, Limit limit, long now) {
        return now - window.startedAt() >= limit.durationNanos();
    }
}
