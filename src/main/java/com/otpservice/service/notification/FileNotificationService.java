package com.otpservice.service.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class FileNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(FileNotificationService.class);
    private static final Path FILE_PATH = Path.of("otp_codes.txt");
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public synchronized void send(String destination, String code, String operationId) throws IOException {
        String line = String.format("%s | operationId=%s | code=%s | destination=%s%n",
                LocalDateTime.now().format(FMT), operationId, code, destination);
        Files.writeString(FILE_PATH, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        log.info("OTP written to file: operationId={}", operationId);
    }
}
