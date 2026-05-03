package com.otpservice.dao;

import com.otpservice.model.OtpConfig;

import javax.sql.DataSource;
import java.sql.*;

public class OtpConfigDao {

    private final DataSource dataSource;

    public OtpConfigDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public OtpConfig get() throws SQLException {
        String sql = "SELECT id, code_length, ttl_seconds FROM otp_config WHERE id = 1";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return new OtpConfig(rs.getLong("id"), rs.getInt("code_length"), rs.getInt("ttl_seconds"));
        }
    }

    public OtpConfig update(int codeLength, int ttlSeconds) throws SQLException {
        String sql = """
                UPDATE otp_config SET code_length = ?, ttl_seconds = ?
                WHERE id = 1
                RETURNING id, code_length, ttl_seconds
                """;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, codeLength);
            ps.setInt(2, ttlSeconds);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new OtpConfig(rs.getLong("id"), rs.getInt("code_length"), rs.getInt("ttl_seconds"));
            }
        }
    }
}
