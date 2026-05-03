package com.otpservice.api.middleware;

import com.otpservice.util.JwtUtil;
import com.sun.net.httpserver.HttpExchange;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

public class AuthMiddleware {

    private final JwtUtil jwtUtil;

    public AuthMiddleware(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    public AuthContext authenticate(HttpExchange ex, String requiredRole) {
        String authHeader = ex.getRequestHeaders().getFirst("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new HttpException(401, "Missing or invalid Authorization header");
        }
        String token = authHeader.substring(7).trim();
        try {
            Claims claims = jwtUtil.parseToken(token);
            String role = jwtUtil.getRole(claims);
            if (requiredRole != null && !requiredRole.equals(role)) {
                throw new HttpException(403, "Insufficient permissions");
            }
            return new AuthContext(jwtUtil.getUserId(claims), jwtUtil.getLogin(claims), role);
        } catch (JwtException e) {
            throw new HttpException(401, "Invalid or expired token");
        }
    }
}
