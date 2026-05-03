package com.otpservice.service.notification;

import com.otpservice.config.AppConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public class TelegramNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(TelegramNotificationService.class);

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final String botToken;
    private final String defaultChatId;

    public TelegramNotificationService(AppConfig config) {
        this.botToken = config.getTelegramBotToken();
        this.defaultChatId = config.getTelegramChatId();
    }

    @Override
    public void send(String destination, String code, String operationId) throws Exception {
        String chatId = (destination != null && !destination.isBlank()) ? destination : defaultChatId;
        String text = URLEncoder.encode(
                "Your OTP for operation [" + operationId + "]: " + code,
                StandardCharsets.UTF_8
        );
        String url = "https://api.telegram.org/bot" + botToken +
                     "/sendMessage?chat_id=" + chatId + "&text=" + text;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            log.error("Telegram API error {}: {}", response.statusCode(), response.body());
            throw new RuntimeException("Telegram API returned status " + response.statusCode());
        }
        log.info("Telegram OTP sent to chatId={}", chatId);
    }
}
