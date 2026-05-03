package com.otpservice.dao;

import com.otpservice.model.OtpCode;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.Optional;

public class OtpCodeDao {

    private final DataSource dataSource;

    public OtpCodeDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public OtpCode create(long userId, String operationId, String code, LocalDateTime expiresAt) throws SQLException {
        String sql = """
                INSERT INTO otp_codes (user_id, operation_id, code, status, created_at, expires_at)
                VALUES (?, ?, ?, 'ACTIVE', NOW(), ?)
                RETURNING id, user_id, operation_id, code, status, created_at, expires_at
                """;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, operationId);
            ps.setString(3, code);
            ps.setTimestamp(4, Timestamp.valueOf(expiresAt));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return mapRow(rs);
            }
        }
    }

    public Optional<OtpCode> findActiveByOperationAndCode(long userId, String operationId, String code) throws SQLException {
        String sql = """
                SELECT id, user_id, operation_id, code, status, created_at, expires_at
                FROM otp_codes
                WHERE user_id = ? AND operation_id = ? AND code = ?
                  AND status = 'ACTIVE' AND expires_at > NOW()
                LIMIT 1
                """;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, operationId);
            ps.setString(3, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
                return Optional.empty();
            }
        }
    }

    public void markUsed(long id) throws SQLException {
        String sql = "UPDATE otp_codes SET status = 'USED' WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    public int expireOverdueCodes() throws SQLException {
        String sql = "UPDATE otp_codes SET status = 'EXPIRED' WHERE status = 'ACTIVE' AND expires_at < NOW()";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            return ps.executeUpdate();
        }
    }

    private OtpCode mapRow(ResultSet rs) throws SQLException {
        return new OtpCode(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("operation_id"),
                rs.getString("code"),
                rs.getString("status"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("expires_at").toLocalDateTime()
        );
    }
}
