
package com.tomato.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static class RequestWindow {
        long startTime;
        int count;

        RequestWindow(long startTime) {
            this.startTime = startTime;
            this.count = 1;
        }
    }

    private final ConcurrentHashMap<String, RequestWindow> requests =
            new ConcurrentHashMap<>();

    private static final long WINDOW_MS = 60_000;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String path = request.getServletPath();

        int limit = 0;

        if (HttpMethod.POST.matches(request.getMethod())
                && path.equals("/api/orders")) {
            limit = 10;
        } else if (HttpMethod.POST.matches(request.getMethod())
                && path.matches("/api/riders/\\d+/location")) {
            limit = 60;
        }

        // Other endpoints are not rate limited.
        if (limit == 0) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientIp = request.getRemoteAddr();
        String key = clientIp + ":" + path;
        long now = Instant.now().toEpochMilli();

        RequestWindow window = requests.compute(key, (k, existing) -> {
            if (existing == null || now - existing.startTime >= WINDOW_MS) {
                return new RequestWindow(now);
            }

            existing.count++;
            return existing;
        });

        response.setHeader("X-RateLimit-Limit", String.valueOf(limit));
        response.setHeader(
                "X-RateLimit-Remaining",
                String.valueOf(Math.max(0, limit - window.count))
        );

        if (window.count > limit) {
            response.setStatus(429);
            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"status\":429,\"error\":\"Too Many Requests\","
                            + "\"message\":\"Rate limit exceeded. Try again later.\"}"
            );
            return;
        }

        filterChain.doFilter(request, response);
    }
}
