package com.otpservice.model;

public record OtpConfig(Long id, int codeLength, int ttlSeconds) {}
