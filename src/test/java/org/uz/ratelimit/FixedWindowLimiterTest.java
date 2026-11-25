package org.uz.ratelimit;

import org.junit.jupiter.api.Test;
import org.uz.ratelimit.RequestLimits.Limit;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FixedWindowLimiterTest {
    @Test
    void renewsQuotaWhenTheWindowExpires() {
        AtomicLong time = new AtomicLong();
        FixedWindowLimiter limiter = new FixedWindowLimiter(time::get);
        List<Limit> limits = List.of(new Limit(1, 1, 5));
        long duration = TimeUnit.SECONDS.toNanos(5);

        assertEquals(0, limiter.retryAfterNanos("192.0.2.1", limits));
        time.set(duration - 1);
        assertEquals(1, limiter.retryAfterNanos("192.0.2.1", limits));
        time.incrementAndGet();
        assertEquals(0, limiter.retryAfterNanos("192.0.2.1", limits));
        assertEquals(duration, limiter.retryAfterNanos("192.0.2.1", limits));
    }

    @Test
    void admitsExactlyTheQuotaUnderConcurrentRequests() {
        FixedWindowLimiter limiter = new FixedWindowLimiter(() -> 0);
        List<Limit> limits = List.of(new Limit(1, 10, 5));
        long accepted = IntStream.range(0, 100).parallel()
                .filter(ignored -> limiter.retryAfterNanos("192.0.2.1", limits) == 0)
                .count();

        assertEquals(10, accepted);
    }
}
