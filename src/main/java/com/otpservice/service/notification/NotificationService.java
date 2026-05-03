package com.otpservice.service.notification;

public interface NotificationService {
    void send(String destination, String code, String operationId) throws Exception;
}
