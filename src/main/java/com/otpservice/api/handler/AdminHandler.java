package com.otpservice.api.handler;

import com.otpservice.api.middleware.AuthContext;
import com.otpservice.api.middleware.AuthMiddleware;
import com.otpservice.api.middleware.HttpException;
import com.otpservice.dto.OtpConfigUpdateRequest;
import com.otpservice.model.OtpConfig;
import com.otpservice.model.User;
import com.otpservice.service.AdminService;
import com.otpservice.util.HttpUtil;
import com.otpservice.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class AdminHandler implements HttpHandler {

    private static final Logger log = LoggerFactory.getLogger(AdminHandler.class);

    private final AdminService adminService;
    private final AuthMiddleware authMiddleware;

    public AdminHandler(AdminService adminService, AuthMiddleware authMiddleware) {
        this.adminService = adminService;
        this.authMiddleware = authMiddleware;
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();
        try {
            AuthContext ctx = authMiddleware.authenticate(ex, "ADMIN");
            log.debug("Admin request by '{}': {} {}", ctx.login(), method, path);

            if ("PUT".equals(method) && path.endsWith("/otp-config")) {
                handleUpdateConfig(ex);
            } else if ("GET".equals(method) && path.endsWith("/users")) {
                handleGetUsers(ex);
            } else if ("DELETE".equals(method) && path.contains("/users/")) {
                handleDeleteUser(ex, path);
            } else {
                HttpUtil.sendError(ex, 404, "Not found");
            }
        } catch (HttpException e) {
            HttpUtil.sendError(ex, e.getStatus(), e.getMessage());
        } catch (IllegalArgumentException | IllegalStateException e) {
            HttpUtil.sendError(ex, 400, e.getMessage());
        } catch (Exception e) {
            log.error("Unhandled error in AdminHandler", e);
            HttpUtil.sendError(ex, 500, "Internal server error");
        }
    }

    private void handleUpdateConfig(HttpExchange ex) throws Exception {
        OtpConfigUpdateRequest req = JsonUtil.fromJson(ex.getRequestBody(), OtpConfigUpdateRequest.class);
        OtpConfig config = adminService.updateOtpConfig(req);
        HttpUtil.sendJson(ex, 200, Map.of(
                "id", config.id(),
                "codeLength", config.codeLength(),
                "ttlSeconds", config.ttlSeconds()
        ));
    }

    private void handleGetUsers(HttpExchange ex) throws Exception {
        List<User> users = adminService.getAllUsers();
        List<Map<String, Object>> result = users.stream()
                .map(u -> Map.<String, Object>of("id", u.id(), "login", u.login(), "role", u.role()))
                .collect(Collectors.toList());
        HttpUtil.sendJson(ex, 200, result);
    }

    private void handleDeleteUser(HttpExchange ex, String path) throws Exception {
        // path: /api/admin/users/{id} → split gives ["","api","admin","users","{id}"]
        String[] parts = path.split("/");
        if (parts.length < 5) {
            HttpUtil.sendError(ex, 400, "Missing user id");
            return;
        }
        long userId;
        try {
            userId = Long.parseLong(parts[4]);
        } catch (NumberFormatException e) {
            HttpUtil.sendError(ex, 400, "Invalid user id");
            return;
        }
        adminService.deleteUser(userId);
        HttpUtil.sendJson(ex, 200, Map.of("message", "User deleted"));
    }
}
