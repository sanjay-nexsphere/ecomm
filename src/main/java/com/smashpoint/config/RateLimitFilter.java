package com.smashpoint.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.ConcurrentHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Lightweight in-memory fixed-window rate limiter for a single instance. Behind a load
 * balancer or at scale, replace with a Redis-backed limiter (or API gateway policy).
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private final AppProperties properties;
    private final ObjectMapper objectMapper;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final AntPathMatcher matcher = new AntPathMatcher();
    private final List<String> sensitivePaths = List.of(
            "/api/auth/**", "/api/payments/**", "/api/checkout/**", "/api/complaints/**", "/api/uploads/**");
    private volatile long lastCleanup = System.currentTimeMillis();

    public RateLimitFilter(AppProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !properties.getRateLimit().isEnabled()
                || "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String ip = clientIp(request);
        boolean sensitive = sensitivePaths.stream().anyMatch(p -> matcher.match(p, request.getRequestURI()));
        int limit = sensitive ? properties.getRateLimit().getSensitivePerMinute()
                : properties.getRateLimit().getGeneralPerMinute();
        String bucket = (sensitive ? "sensitive:" : "general:") + ip;

        long now = System.currentTimeMillis();
        Window window = windows.computeIfAbsent(bucket, key -> new Window(now, new AtomicInteger()));
        synchronized (window) {
            if (now - window.start > 60_000) {
                window.start = now;
                window.count.set(0);
            }
        }
        int current = window.count.incrementAndGet();
        maybeCleanup(now);
        if (current > limit) {
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setHeader("Retry-After", "60");
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("timestamp", Instant.now().toString());
            body.put("status", 429);
            body.put("code", "RATE_LIMITED");
            body.put("message", "Too many requests. Please slow down and try again shortly.");
            body.put("path", request.getRequestURI());
            objectMapper.writeValue(response.getOutputStream(), body);
            return;
        }
        chain.doFilter(request, response);
    }

    private void maybeCleanup(long now) {
        if (now - lastCleanup > 300_000 && windows.size() > 5_000) {
            windows.entrySet().removeIf(e -> now - e.getValue().start > 300_000);
            lastCleanup = now;
        }
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private static final class Window {
        private volatile long start;
        private final AtomicInteger count;

        private Window(long start, AtomicInteger count) {
            this.start = start;
            this.count = count;
        }
    }
}
