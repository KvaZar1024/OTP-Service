package com.otpservice.model;

import java.time.LocalDateTime;

public record OtpCode(
        Long id,
        Long userId,
        String operationId,
        String code,
        String status,
        LocalDateTime createdAt,
        LocalDateTime expiresAt
) {}
