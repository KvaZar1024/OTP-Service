package com.otpservice.service;

import com.otpservice.dao.UserDao;
import com.otpservice.dto.LoginRequest;
import com.otpservice.dto.RegisterRequest;
import com.otpservice.model.User;
import com.otpservice.util.JwtUtil;
import com.otpservice.util.PasswordUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserDao userDao;
    private final JwtUtil jwtUtil;

    public AuthService(UserDao userDao, JwtUtil jwtUtil) {
        this.userDao = userDao;
        this.jwtUtil = jwtUtil;
    }

    public User register(RegisterRequest req) throws Exception {
        if (req.login == null || req.login.isBlank()) throw new IllegalArgumentException("Login is required");
        if (req.password == null || req.password.isBlank()) throw new IllegalArgumentException("Password is required");

        String role = (req.role != null) ? req.role.toUpperCase() : "USER";
        if (!role.equals("ADMIN") && !role.equals("USER")) {
            throw new IllegalArgumentException("Role must be ADMIN or USER");
        }

        if (role.equals("ADMIN") && userDao.adminExists()) {
            throw new IllegalStateException("Admin already exists");
        }

        if (userDao.findByLogin(req.login).isPresent()) {
            throw new IllegalStateException("Login already taken");
        }

        String hash = PasswordUtil.hash(req.password);
        User user = userDao.create(req.login, hash, role);
        log.info("Registered new user: login={}, role={}", user.login(), user.role());
        return user;
    }

    public String login(LoginRequest req) throws Exception {
        if (req.login == null || req.password == null) throw new IllegalArgumentException("Login and password are required");

        User user = userDao.findByLogin(req.login)
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));

        if (!PasswordUtil.verify(req.password, user.passwordHash())) {
            throw new IllegalArgumentException("Invalid credentials");
        }

        String token = jwtUtil.generateToken(user.id(), user.login(), user.role());
        log.info("User logged in: login={}", user.login());
        return token;
    }
}
