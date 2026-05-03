package com.otpservice.api.handler;

import com.otpservice.api.middleware.HttpException;
import com.otpservice.dto.LoginRequest;
import com.otpservice.dto.LoginResponse;
import com.otpservice.dto.RegisterRequest;
import com.otpservice.model.User;
import com.otpservice.service.AuthService;
import com.otpservice.util.HttpUtil;
import com.otpservice.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Map;

public class AuthHandler implements HttpHandler {

    private static final Logger log = LoggerFactory.getLogger(AuthHandler.class);

    private final AuthService authService;

    public AuthHandler(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();
        try {
            if ("POST".equals(method) && path.endsWith("/register")) {
                handleRegister(ex);
            } else if ("POST".equals(method) && path.endsWith("/login")) {
                handleLogin(ex);
            } else {
                HttpUtil.sendError(ex, 404, "Not found");
            }
        } catch (HttpException e) {
            HttpUtil.sendError(ex, e.getStatus(), e.getMessage());
        } catch (IllegalArgumentException | IllegalStateException e) {
            HttpUtil.sendError(ex, 400, e.getMessage());
        } catch (Exception e) {
            log.error("Unhandled error in AuthHandler", e);
            HttpUtil.sendError(ex, 500, "Internal server error");
        }
    }

    private void handleRegister(HttpExchange ex) throws Exception {
        RegisterRequest req = JsonUtil.fromJson(ex.getRequestBody(), RegisterRequest.class);
        User user = authService.register(req);
        HttpUtil.sendJson(ex, 201, Map.of(
                "id", user.id(),
                "login", user.login(),
                "role", user.role()
        ));
    }

    private void handleLogin(HttpExchange ex) throws Exception {
        LoginRequest req = JsonUtil.fromJson(ex.getRequestBody(), LoginRequest.class);
        String token = authService.login(req);
        HttpUtil.sendJson(ex, 200, new LoginResponse(token));
    }
}
