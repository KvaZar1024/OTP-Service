package com.otpservice;

import com.otpservice.api.ServerBootstrap;
import com.otpservice.api.handler.AdminHandler;
import com.otpservice.api.handler.AuthHandler;
import com.otpservice.api.handler.UserOtpHandler;
import com.otpservice.api.middleware.AuthMiddleware;
import com.otpservice.config.AppConfig;
import com.otpservice.config.DatabaseConfig;
import com.otpservice.dao.OtpCodeDao;
import com.otpservice.dao.OtpConfigDao;
import com.otpservice.dao.UserDao;
import com.otpservice.scheduler.OtpExpirationScheduler;
import com.otpservice.service.AdminService;
import com.otpservice.service.AuthService;
import com.otpservice.service.OtpService;
import com.otpservice.service.notification.*;
import com.otpservice.util.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.util.Map;

public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) throws Exception {
        log.info("Starting OTP Service...");

        // 1. Load configuration
        AppConfig config = AppConfig.load();

        // 2. Initialize database
        DataSource dataSource = DatabaseConfig.createDataSource(config);
        DatabaseConfig.runInit(dataSource);

        // 3. Wire DAOs
        UserDao userDao = new UserDao(dataSource);
        OtpCodeDao otpCodeDao = new OtpCodeDao(dataSource);
        OtpConfigDao otpConfigDao = new OtpConfigDao(dataSource);

        // 4. Wire utilities
        JwtUtil jwtUtil = new JwtUtil(config);

        // 5. Wire notification services
        Map<String, NotificationService> channels = Map.of(
                "email", new EmailNotificationService(config),
                "sms", new SmsNotificationService(config),
                "telegram", new TelegramNotificationService(config),
                "file", new FileNotificationService()
        );

        // 6. Wire business services
        AuthService authService = new AuthService(userDao, jwtUtil);
        OtpService otpService = new OtpService(otpCodeDao, otpConfigDao, channels);
        AdminService adminService = new AdminService(userDao, otpConfigDao);

        // 7. Wire API layer
        AuthMiddleware authMiddleware = new AuthMiddleware(jwtUtil);
        AuthHandler authHandler = new AuthHandler(authService);
        AdminHandler adminHandler = new AdminHandler(adminService, authMiddleware);
        UserOtpHandler otpHandler = new UserOtpHandler(otpService, authMiddleware);

        // 8. Start expiration scheduler
        new OtpExpirationScheduler(otpCodeDao).start();

        // 9. Start HTTP server
        new ServerBootstrap(authHandler, adminHandler, otpHandler, jwtUtil, config).start();
    }
}
