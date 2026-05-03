package com.otpservice.service;

import com.otpservice.dao.OtpConfigDao;
import com.otpservice.dao.UserDao;
import com.otpservice.dto.OtpConfigUpdateRequest;
import com.otpservice.model.OtpConfig;
import com.otpservice.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class AdminService {

    private static final Logger log = LoggerFactory.getLogger(AdminService.class);

    private final UserDao userDao;
    private final OtpConfigDao otpConfigDao;

    public AdminService(UserDao userDao, OtpConfigDao otpConfigDao) {
        this.userDao = userDao;
        this.otpConfigDao = otpConfigDao;
    }

    public OtpConfig updateOtpConfig(OtpConfigUpdateRequest req) throws Exception {
        if (req.codeLength < 4 || req.codeLength > 8) {
            throw new IllegalArgumentException("codeLength must be between 4 and 8");
        }
        if (req.ttlSeconds <= 0) {
            throw new IllegalArgumentException("ttlSeconds must be positive");
        }
        OtpConfig updated = otpConfigDao.update(req.codeLength, req.ttlSeconds);
        log.info("OTP config updated: codeLength={}, ttlSeconds={}", updated.codeLength(), updated.ttlSeconds());
        return updated;
    }

    public List<User> getAllUsers() throws Exception {
        return userDao.findAllNonAdmin();
    }

    public void deleteUser(long id) throws Exception {
        User user = userDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
        if ("ADMIN".equals(user.role())) {
            throw new IllegalArgumentException("Cannot delete admin user");
        }
        userDao.deleteById(id);
        log.info("User deleted: id={}, login={}", id, user.login());
    }
}
