package com.otpservice.scheduler;

import com.otpservice.dao.OtpCodeDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class OtpExpirationScheduler {

    private static final Logger log = LoggerFactory.getLogger(OtpExpirationScheduler.class);

    private final OtpCodeDao otpCodeDao;
    private final ScheduledExecutorService scheduler;

    public OtpExpirationScheduler(OtpCodeDao otpCodeDao) {
        this.otpCodeDao = otpCodeDao;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "otp-expiration-scheduler");
            t.setDaemon(true);
            return t;
        });
    }

    public void start() {
        scheduler.scheduleAtFixedRate(this::expireOldCodes, 60, 60, TimeUnit.SECONDS);
        log.info("OTP expiration scheduler started (interval: 60s)");
    }

    public void stop() {
        scheduler.shutdownNow();
        log.info("OTP expiration scheduler stopped");
    }

    private void expireOldCodes() {
        try {
            int count = otpCodeDao.expireOverdueCodes();
            if (count > 0) {
                log.info("Expired {} overdue OTP codes", count);
            }
        } catch (Exception e) {
            log.error("Error during OTP expiration job", e);
        }
    }
}
