package otp_service.service;

import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.util.Properties;

public class EmailService {
    
    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);
    
    private final String username;
    private final String password;
    private final String fromEmail;
    private final Session session;
    
    public EmailService() {
        Properties props = loadConfig();
        this.username = props.getProperty("email.username");
        this.password = props.getProperty("email.password");
        this.fromEmail = props.getProperty("email.from");
        
        Properties mailProps = new Properties();
        mailProps.put("mail.smtp.host", props.getProperty("mail.smtp.host"));
        mailProps.put("mail.smtp.port", props.getProperty("mail.smtp.port"));
        mailProps.put("mail.smtp.auth", props.getProperty("mail.smtp.auth"));
        mailProps.put("mail.smtp.starttls.enable", props.getProperty("mail.smtp.starttls.enable"));
        
        this.session = Session.getInstance(mailProps, new Authenticator() {
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });
        
        logger.info("EmailService initialized with host: {}", mailProps.getProperty("mail.smtp.host"));
    }
    
    private Properties loadConfig() {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("email.properties")) {
            if (input == null) {
                logger.error("email.properties not found in classpath");
                throw new RuntimeException("email.properties not found");
            }
            Properties props = new Properties();
            props.load(input);
            logger.debug("Email configuration loaded successfully");
            return props;
        } catch (Exception e) {
            logger.error("Failed to load email configuration: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to load email configuration", e);
        }
    }
    
    public void sendCode(String toEmail, String code) {
        long startTime = System.currentTimeMillis();
        logger.info("Sending OTP code via email to: {}", toEmail);
        
        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(fromEmail));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(toEmail));
            message.setSubject("Your OTP Verification Code");
            message.setText(String.format("Your verification code is: %s\n\nThis code will expire in 5 minutes.\n\n" +
                "If you didn't request this code, please ignore this message.", code));
            
            Transport.send(message);
            
            long duration = System.currentTimeMillis() - startTime;
            logger.info("OTP code sent successfully via email to: {}, duration={}ms", toEmail, duration);
            
        } catch (MessagingException e) {
            long duration = System.currentTimeMillis() - startTime;
            logger.error("Failed to send email to {}: {}, duration={}ms", toEmail, e.getMessage(), duration, e);
            throw new RuntimeException("Failed to send email", e);
        }
    }
}
