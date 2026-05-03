package com.otpservice.dto;

public class OtpGenerateRequest {
    public String operationId;
    public String channel;      // "email" | "sms" | "telegram" | "file"
    public String destination;  // email address, phone number, telegram chatId, or ignored for file
}
