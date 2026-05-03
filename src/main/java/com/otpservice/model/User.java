package com.otpservice.model;

public record User(Long id, String login, String passwordHash, String role) {}
