package com.otpservice.config;

import org.postgresql.ds.PGSimpleDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseConfig {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConfig.class);

    public static DataSource createDataSource(AppConfig config) {
        PGSimpleDataSource ds = new PGSimpleDataSource();
        ds.setUrl(config.getDbUrl());
        ds.setUser(config.getDbUser());
        ds.setPassword(config.getDbPassword());
        return ds;
    }

    public static void runInit(DataSource dataSource) throws SQLException, IOException {
        String sql = readClasspathResource("/db/init.sql");
        try (Connection conn = dataSource.getConnection();
             Statement st = conn.createStatement()) {
            st.execute(sql);
            log.info("Database schema initialized successfully");
        }
    }

    private static String readClasspathResource(String path) throws IOException {
        try (InputStream is = DatabaseConfig.class.getResourceAsStream(path)) {
            if (is == null) throw new IOException("Resource not found: " + path);
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
