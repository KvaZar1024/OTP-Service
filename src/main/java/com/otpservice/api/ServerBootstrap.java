package com.otpservice.api;

import com.otpservice.api.handler.AdminHandler;
import com.otpservice.api.handler.AuthHandler;
import com.otpservice.api.handler.UserOtpHandler;
import com.otpservice.api.middleware.LoggingFilter;
import com.otpservice.config.AppConfig;
import com.otpservice.util.JwtUtil;
import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class ServerBootstrap {

    private static final Logger log = LoggerFactory.getLogger(ServerBootstrap.class);

    private final AuthHandler authHandler;
    private final AdminHandler adminHandler;
    private final UserOtpHandler otpHandler;
    private final JwtUtil jwtUtil;
    private final int port;

    public ServerBootstrap(AuthHandler authHandler, AdminHandler adminHandler,
                           UserOtpHandler otpHandler, JwtUtil jwtUtil, AppConfig config) {
        this.authHandler = authHandler;
        this.adminHandler = adminHandler;
        this.otpHandler = otpHandler;
        this.jwtUtil = jwtUtil;
        this.port = config.getServerPort();
    }

    public void start() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/api/auth/",  new LoggingFilter(authHandler, jwtUtil));
        server.createContext("/api/admin/", new LoggingFilter(adminHandler, jwtUtil));
        server.createContext("/api/user/",  new LoggingFilter(otpHandler, jwtUtil));

        server.setExecutor(Executors.newCachedThreadPool());
        server.start();
        log.info("OTP Service started on port {}", port);
    }
}
