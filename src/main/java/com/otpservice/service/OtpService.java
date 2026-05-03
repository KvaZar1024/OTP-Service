package com.otpservice.service;

import com.otpservice.dao.OtpCodeDao;
import com.otpservice.dao.OtpConfigDao;
import com.otpservice.dto.OtpGenerateRequest;
import com.otpservice.dto.OtpValidateRequest;
import com.otpservice.model.OtpCode;
import com.otpservice.model.OtpConfig;
import com.otpservice.service.notification.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

public class OtpService {

    private static final Logger log = LoggerFactory.getLogger(OtpService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OtpCodeDao otpCodeDao;
    private final OtpConfigDao otpConfigDao;
    private final Map<String, NotificationService> channels;

    public OtpService(OtpCodeDao otpCodeDao, OtpConfigDao otpConfigDao,
                      Map<String, NotificationService> channels) {
        this.otpCodeDao = otpCodeDao;
        this.otpConfigDao = otpConfigDao;
        this.channels = channels;
    }

    public void generate(long userId, OtpGenerateRequest req) throws Exception {
        if (req.operationId == null || req.operationId.isBlank()) {
            throw new IllegalArgumentException("operationId is required");
        }
        if (req.channel == null || req.channel.isBlank()) {
            throw new IllegalArgumentException("channel is required");
        }

        String channelKey = req.channel.toLowerCase();
        NotificationService notifier = channels.get(channelKey);
        if (notifier == null) {
            throw new IllegalArgumentException("Unknown channel: " + req.channel + ". Use: email, sms, telegram, file");
        }

        OtpConfig config = otpConfigDao.get();
        String code = generateCode(config.codeLength());
        LocalDateTime expiresAt = LocalDateTime.now().plusSeconds(config.ttlSeconds());

        OtpCode otpCode = otpCodeDao.create(userId, req.operationId, code, expiresAt);
        log.info("OTP generated: userId={}, operationId={}, channel={}", userId, req.operationId, channelKey);

        notifier.send(req.destination, code, req.operationId);
    }

    public boolean validate(long userId, OtpValidateRequest req) throws Exception {
        if (req.operationId == null || req.code == null) {
            throw new IllegalArgumentException("operationId and code are required");
        }

        Optional<OtpCode> found = otpCodeDao.findActiveByOperationAndCode(userId, req.operationId, req.code);
        if (found.isEmpty()) {
            log.info("OTP validation failed: userId={}, operationId={}", userId, req.operationId);
            return false;
        }

        otpCodeDao.markUsed(found.get().id());
        log.info("OTP validated successfully: userId={}, operationId={}", userId, req.operationId);
        return true;
    }

    private String generateCode(int length) {
        int bound = (int) Math.pow(10, length);
        return String.format("%0" + length + "d", RANDOM.nextInt(bound));
    }
}
