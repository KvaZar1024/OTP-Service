package com.otpservice.api.middleware;

public record AuthContext(long userId, String login, String role) {}
