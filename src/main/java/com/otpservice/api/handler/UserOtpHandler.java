package com.otpservice.api.handler;

import com.otpservice.api.middleware.AuthContext;
import com.otpservice.api.middleware.AuthMiddleware;
import com.otpservice.api.middleware.HttpException;
import com.otpservice.dto.OtpGenerateRequest;
import com.otpservice.dto.OtpValidateRequest;
import com.otpservice.service.OtpService;
import com.otpservice.util.HttpUtil;
import com.otpservice.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Map;

public class UserOtpHandler implements HttpHandler {

    private static final Logger log = LoggerFactory.getLogger(UserOtpHandler.class);

    private final OtpService otpService;
    private final AuthMiddleware authMiddleware;

    public UserOtpHandler(OtpService otpService, AuthMiddleware authMiddleware) {
        this.otpService = otpService;
        this.authMiddleware = authMiddleware;
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();
        try {
            AuthContext ctx = authMiddleware.authenticate(ex, "USER");

            if ("POST".equals(method) && path.endsWith("/generate")) {
                handleGenerate(ex, ctx);
            } else if ("POST".equals(method) && path.endsWith("/validate")) {
                handleValidate(ex, ctx);
            } else {
                HttpUtil.sendError(ex, 404, "Not found");
            }
        } catch (HttpException e) {
            HttpUtil.sendError(ex, e.getStatus(), e.getMessage());
        } catch (IllegalArgumentException e) {
            HttpUtil.sendError(ex, 400, e.getMessage());
        } catch (Exception e) {
            log.error("Unhandled error in UserOtpHandler", e);
            HttpUtil.sendError(ex, 500, "Internal server error");
        }
    }

    private void handleGenerate(HttpExchange ex, AuthContext ctx) throws Exception {
        OtpGenerateRequest req = JsonUtil.fromJson(ex.getRequestBody(), OtpGenerateRequest.class);
        otpService.generate(ctx.userId(), req);
        HttpUtil.sendJson(ex, 200, Map.of("message", "OTP sent via " + req.channel));
    }

    private void handleValidate(HttpExchange ex, AuthContext ctx) throws Exception {
        OtpValidateRequest req = JsonUtil.fromJson(ex.getRequestBody(), OtpValidateRequest.class);
        boolean valid = otpService.validate(ctx.userId(), req);
        HttpUtil.sendJson(ex, 200, Map.of("valid", valid));
    }
}
