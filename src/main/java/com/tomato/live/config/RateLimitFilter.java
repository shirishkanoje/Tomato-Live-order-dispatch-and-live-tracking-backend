package com.tomato.live.config;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class RateLimitFilter extends OncePerRequestFilter {
    private record Window(long minute, int count) { }

    private final ConcurrentHashMap<String, Window> hits = new ConcurrentHashMap<>();
    private final int userLimit;
    private final int authLimit;

    public RateLimitFilter(int userLimit, int authLimit) {
        this.userLimit = userLimit;
        this.authLimit = authLimit;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        if (req.getContentLengthLong() > 65_536) {
            SecurityConfig.write(res, 413, "TOO_LARGE", "Request body too large");
            return;
        }
        var auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAuthPath = req.getRequestURI().startsWith("/api/auth/");
        String key = isAuthPath ? "auth:" + req.getRemoteAddr()
                : auth != null ? "user:" + auth.getName() : "ip:" + req.getRemoteAddr();
        long minute = System.currentTimeMillis() / 60_000;
        if (hits.size() > 10_000) hits.values().removeIf(w -> w.minute() < minute);
        Window w = hits.compute(key, (k, old) -> old == null || old.minute() != minute
                ? new Window(minute, 1) : new Window(minute, old.count() + 1));
        if (w.count() > (isAuthPath ? authLimit : userLimit)) {
            SecurityConfig.write(res, 429, "RATE_LIMITED", "Too many requests");
            return;
        }
        chain.doFilter(req, res);
    }
}