package com.otpservice.api.middleware;

import com.otpservice.util.JwtUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import io.jsonwebtoken.Claims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class LoggingFilter implements HttpHandler {

    private static final Logger log = LoggerFactory.getLogger(LoggingFilter.class);

    private final HttpHandler delegate;
    private final JwtUtil jwtUtil;

    public LoggingFilter(HttpHandler delegate, JwtUtil jwtUtil) {
        this.delegate = delegate;
        this.jwtUtil = jwtUtil;
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        long start = System.currentTimeMillis();

        String method      = ex.getRequestMethod();
        String path        = ex.getRequestURI().getPath();
        String query       = ex.getRequestURI().getQuery();
        String remoteAddr  = ex.getRemoteAddress().toString();
        String contentType = ex.getRequestHeaders().getFirst("Content-Type");
        String userAgent   = ex.getRequestHeaders().getFirst("User-Agent");
        String user        = extractLogin(ex);

        log.info("→ {} {}{} | user={} | ip={} | Content-Type={} | User-Agent={}",
                method,
                path,
                query != null ? "?" + query : "",
                user,
                remoteAddr,
                contentType != null ? contentType : "-",
                userAgent != null ? userAgent : "-");

        StatusTracker.clear();
        try {
            delegate.handle(ex);
        } finally {
            int status = StatusTracker.get();
            long elapsed = System.currentTimeMillis() - start;
            log.info("← {} {}{} → {} | user={} | {}ms",
                    method,
                    path,
                    query != null ? "?" + query : "",
                    status > 0 ? status : "???",
                    user,
                    elapsed);
            StatusTracker.clear();
        }
    }

    private String extractLogin(HttpExchange ex) {
        String authHeader = ex.getRequestHeaders().getFirst("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                Claims claims = jwtUtil.parseToken(authHeader.substring(7).trim());
                return jwtUtil.getLogin(claims);
            } catch (Exception ignored) {
                return "invalid-token";
            }
        }
        return "anonymous";
    }
}
