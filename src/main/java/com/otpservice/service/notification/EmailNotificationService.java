package com.otpservice.service.notification;

import com.otpservice.config.AppConfig;
import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Properties;

public class EmailNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);

    private final Properties mailProps;
    private final String from;
    private final String password;
    private final boolean authEnabled;

    public EmailNotificationService(AppConfig config) {
        Properties p = config.getEmailProperties();
        this.from = p.getProperty("mail.from");
        this.password = p.getProperty("mail.password", "");
        this.authEnabled = Boolean.parseBoolean(p.getProperty("mail.smtp.auth", "false"));

        this.mailProps = new Properties();
        mailProps.put("mail.smtp.host", p.getProperty("mail.smtp.host"));
        mailProps.put("mail.smtp.port", p.getProperty("mail.smtp.port"));
        mailProps.put("mail.smtp.auth", p.getProperty("mail.smtp.auth", "false"));
        mailProps.put("mail.smtp.starttls.enable", p.getProperty("mail.smtp.starttls.enable", "false"));
    }

    @Override
    public void send(String destination, String code, String operationId) throws Exception {
        Session session;
        if (authEnabled) {
            session = Session.getInstance(mailProps, new Authenticator() {
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(from, password);
                }
            });
        } else {
            session = Session.getInstance(mailProps);
        }

        Message message = new MimeMessage(session);
        message.setFrom(new InternetAddress(from));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destination));
        message.setSubject("OTP Code — operation: " + operationId);
        message.setText("Your verification code is: " + code + "\n\nThis code expires shortly.");

        Transport.send(message);
        log.info("Email OTP sent to {}", destination);
    }
}
