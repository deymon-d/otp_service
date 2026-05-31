package otp_service.service;

import org.jsmpp.bean.*;
import org.jsmpp.extra.NegativeResponseException;
import org.jsmpp.extra.ResponseTimeoutException;
import org.jsmpp.session.BindParameter;
import org.jsmpp.session.SMPPSession;
import org.jsmpp.session.SubmitSmResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class SmsService {
    
    private static final Logger logger = LoggerFactory.getLogger(SmsService.class);
    
    private final String host;
    private final int port;
    private final String systemId;
    private final String password;
    private final String systemType;
    private final String sourceAddress;
    private boolean available = true;
    
    public SmsService() {
        Properties props = loadConfig();
        this.host = props.getProperty("smpp.host", "localhost");
        this.port = Integer.parseInt(props.getProperty("smpp.port", "2775"));
        this.systemId = props.getProperty("smpp.system_id", "smppclient1");
        this.password = props.getProperty("smpp.password", "password");
        this.systemType = props.getProperty("smpp.system_type", "OTP");
        this.sourceAddress = props.getProperty("smpp.source_addr", "OTPService");
        
        logger.info("SmsService initialized with host: {}, port: {}, systemId: {}", 
            host, port, systemId);
    }
    
    private Properties loadConfig() {
        Properties props = new Properties();
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("sms.properties")) {
            if (input == null) {
                logger.warn("sms.properties not found, using default values. SMS service may not work properly.");
                available = false;
                props.setProperty("smpp.host", "localhost");
                props.setProperty("smpp.port", "2775");
                props.setProperty("smpp.system_id", "smppclient1");
                props.setProperty("smpp.password", "password");
                props.setProperty("smpp.system_type", "OTP");
                props.setProperty("smpp.source_addr", "OTPService");
                return props;
            }
            props.load(input);
            logger.debug("SMS configuration loaded successfully");
            available = true;
            return props;
        } catch (Exception e) {
            logger.error("Failed to load SMS configuration: {}", e.getMessage(), e);
            available = false;
            return props;
        }
    }
    
    public void sendCode(String phoneNumber, String code) {
        if (!available) {
            logger.warn("SMS service is not available (configuration missing), skipping SMS send to: {}", phoneNumber);
            return;
        }
        
        long startTime = System.currentTimeMillis();
        logger.info("Sending OTP code via SMS to: {}", phoneNumber);
        
        SMPPSession session = new SMPPSession();
        try {
            BindParameter bindParameter = new BindParameter(
                BindType.BIND_TX,
                systemId,
                password,
                systemType,
                TypeOfNumber.UNKNOWN,
                NumberingPlanIndicator.UNKNOWN,
                sourceAddress
            );
            
            session.connectAndBind(host, port, bindParameter);
            logger.debug("SMPP session connected and bound to {}:{}", host, port);
            
            String message = "Your OTP code: " + code;
            
            SubmitSmResult submitSmResult = session.submitShortMessage(
                systemType,
                TypeOfNumber.UNKNOWN,
                NumberingPlanIndicator.UNKNOWN,
                sourceAddress,
                TypeOfNumber.UNKNOWN,
                NumberingPlanIndicator.UNKNOWN,
                phoneNumber,
                new ESMClass(),
                (byte) 0,
                (byte) 1,
                null,
                null,
                new RegisteredDelivery(SMSCDeliveryReceipt.DEFAULT),
                (byte) 0,
                new GeneralDataCoding(Alphabet.ALPHA_DEFAULT),
                (byte) 0,
                message.getBytes()
            );
            
            String messageId = submitSmResult.getMessageId();
            
            long duration = System.currentTimeMillis() - startTime;
            logger.info("OTP code sent successfully via SMS to: {}, messageId={}, duration={}ms", 
                phoneNumber, messageId, duration);
            
            session.unbindAndClose();
            logger.debug("SMPP session closed");
            
        } catch (NegativeResponseException e) {
            long duration = System.currentTimeMillis() - startTime;
            logger.error("SMPP negative response for phone {}: commandStatus={}, duration={}ms", 
                phoneNumber, e.getCommandStatus(), duration, e);
            throw new RuntimeException("SMPP error: " + e.getMessage(), e);
        } catch (ResponseTimeoutException e) {
            long duration = System.currentTimeMillis() - startTime;
            logger.error("SMPP response timeout for phone {}: duration={}ms", phoneNumber, duration, e);
            throw new RuntimeException("SMPP timeout: " + e.getMessage(), e);
        } catch (IOException e) {
            long duration = System.currentTimeMillis() - startTime;
            logger.error("IO error sending SMS to {}: {}, duration={}ms", phoneNumber, e.getMessage(), duration, e);
            throw new RuntimeException("Failed to send SMS: " + e.getMessage(), e);
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            logger.error("Unexpected error sending SMS to {}: {}, duration={}ms", phoneNumber, e.getMessage(), duration, e);
            throw new RuntimeException("Unexpected error: " + e.getMessage(), e);
        } finally {
            if (session != null && session.getSessionState().isBound()) {
                try {
                    session.unbindAndClose();
                } catch (Exception e) {
                    logger.warn("Error closing SMPP session: {}", e.getMessage());
                }
            }
        }
    }
    
    public boolean isAvailable() {
        return available;
    }

    public boolean testConnection() {
        if (!available) {
            logger.warn("SMS service not available for testing");
            return false;
        }
        
        SMPPSession session = new SMPPSession();
        try {
            BindParameter bindParameter = new BindParameter(
                BindType.BIND_TX,
                systemId,
                password,
                systemType,
                TypeOfNumber.UNKNOWN,
                NumberingPlanIndicator.UNKNOWN,
                sourceAddress
            );
            
            session.connectAndBind(host, port, bindParameter);
            logger.info("SMS service connection test successful");
            session.unbindAndClose();
            return true;
        } catch (Exception e) {
            logger.error("SMS service connection test failed: {}", e.getMessage());
            return false;
        }
    }
}
