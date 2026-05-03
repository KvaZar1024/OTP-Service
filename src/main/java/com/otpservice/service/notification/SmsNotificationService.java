package com.otpservice.service.notification;

import com.otpservice.config.AppConfig;
import org.jsmpp.bean.*;
import org.jsmpp.session.BindParameter;
import org.jsmpp.session.SMPPSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.Properties;

public class SmsNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(SmsNotificationService.class);

    private final String host;
    private final int port;
    private final String systemId;
    private final String password;
    private final String sourceAddr;

    public SmsNotificationService(AppConfig config) {
        Properties p = config.getSmsProperties();
        this.host = p.getProperty("smpp.host");
        this.port = Integer.parseInt(p.getProperty("smpp.port", "2775"));
        this.systemId = p.getProperty("smpp.system.id");
        this.password = p.getProperty("smpp.password");
        this.sourceAddr = p.getProperty("smpp.source.addr");
    }

    @Override
    public void send(String destination, String code, String operationId) throws Exception {
        SMPPSession session = new SMPPSession();
        try {
            session.connectAndBind(
                    host, port,
                    new BindParameter(
                            BindType.BIND_TX,
                            systemId,
                            password,
                            "cp",
                            TypeOfNumber.UNKNOWN,
                            NumberingPlanIndicator.UNKNOWN,
                            null
                    )
            );

            String text = "OTP: " + code + " (op: " + operationId + ")";
            session.submitShortMessage(
                    "CMT",
                    TypeOfNumber.UNKNOWN,
                    NumberingPlanIndicator.UNKNOWN,
                    sourceAddr,
                    TypeOfNumber.UNKNOWN,
                    NumberingPlanIndicator.UNKNOWN,
                    destination,
                    new ESMClass(),
                    (byte) 0,
                    (byte) 1,
                    null,
                    null,
                    new RegisteredDelivery(SMSCDeliveryReceipt.DEFAULT),
                    (byte) 0,
                    new GeneralDataCoding(Alphabet.ALPHA_DEFAULT),
                    (byte) 0,
                    text.getBytes(StandardCharsets.UTF_8)
            );
            log.info("SMS OTP sent to {}", destination);
        } finally {
            session.unbindAndClose();
        }
    }
}
