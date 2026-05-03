package com.otpservice.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class AppConfig {

    private final Properties db;
    private final Properties email;
    private final Properties sms;
    private final Properties telegram;

    private AppConfig(Properties db, Properties email, Properties sms, Properties telegram) {
        this.db = db;
        this.email = email;
        this.sms = sms;
        this.telegram = telegram;
    }

    public static AppConfig load() throws IOException {
        return new AppConfig(
                loadResource("db.properties"),
                loadResource("email.properties"),
                loadResource("sms.properties"),
                loadResource("telegram.properties")
        );
    }

    private static Properties loadResource(String name) throws IOException {
        Properties props = new Properties();
        try (InputStream is = AppConfig.class.getClassLoader().getResourceAsStream(name)) {
            if (is == null) throw new IOException("Resource not found: " + name);
            props.load(is);
        }
        return props;
    }

    public String getDbUrl() {
        return db.getProperty("db.url");
    }

    public String getDbUser() {
        return db.getProperty("db.user");
    }

    public String getDbPassword() {
        return db.getProperty("db.password");
    }

    public String getJwtSecret() {
        return db.getProperty("jwt.secret");
    }

    public long getJwtExpirationMs() {
        return Long.parseLong(db.getProperty("jwt.expiration.ms", "3600000"));
    }

    public int getServerPort() {
        return Integer.parseInt(db.getProperty("server.port", "8080"));
    }

    public Properties getEmailProperties() {
        return email;
    }

    public Properties getSmsProperties() {
        return sms;
    }

    public String getTelegramBotToken() {
        return telegram.getProperty("telegram.bot.token");
    }

    public String getTelegramChatId() {
        return telegram.getProperty("telegram.chat.id");
    }
}
