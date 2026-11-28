package org.uz.ratelimit;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Component
class RateLimitFilter extends OncePerRequestFilter {
    private final RequestLimits policies;
    private final FixedWindowLimiter limiter;

    RateLimitFilter(RequestLimits policies, FixedWindowLimiter limiter) {
        this.policies = policies;
        this.limiter = limiter;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String address = request.getRemoteAddr();
        long retryAfter = limiter.retryAfterNanos(address, policies.forAddress(address));
        if (retryAfter == 0) {
            chain.doFilter(request, response);
            return;
        }

        long seconds = TimeUnit.NANOSECONDS.toSeconds(retryAfter - 1) + 1;
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader(HttpHeaders.RETRY_AFTER, Long.toString(seconds));
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"code\":\"429\",\"message\":\"Too many requests\"}");
    }
}
