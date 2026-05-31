package otp_service.service;

import otp_service.dao.OtpCodeDao;
import otp_service.dao.OtpConfigDao;
import otp_service.dao.UserDao;
import otp_service.model.OtpCode;
import otp_service.model.OtpConfig;
import otp_service.model.OtpStatus;
import otp_service.model.User;
import otp_service.utils.LoggingUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.SecureRandom;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public class OtpService {
    
    private static final Logger logger = LoggerFactory.getLogger(OtpService.class);
    
    private final OtpCodeDao otpCodeDao;
    private final OtpConfigDao otpConfigDao;
    private final UserDao userDao;
    private final EmailService emailService;
    private final SmsService smsService;
    private final TelegramService telegramService;
    private final FileService fileService;
    private final SecureRandom random = new SecureRandom();
    
    public OtpService() {
        this.otpCodeDao = new OtpCodeDao();
        this.otpConfigDao = new OtpConfigDao();
        this.userDao = new UserDao();
        this.emailService = new EmailService();
        this.smsService = new SmsService();
        this.telegramService = new TelegramService();
        this.fileService = new FileService();
    }
    
    public String generateOtpCode(Long userId, String channel) throws SQLException {
        logger.info("OTP generation requested: userId={}, channel={}", userId, channel);
        
        User user = userDao.findById(userId).orElseThrow(() -> {
            logger.error("User not found for OTP generation: userId={}", userId);
            return new SQLException("User not found");
        });
        
        OtpConfig config = otpConfigDao.getConfig();
        logger.debug("Using OTP config: lifetime={}s, length={}", 
            config.getLifetimeSeconds(), config.getCodeLength());
        
        String code = generateRandomCode(config.getCodeLength());
        String operationId = UUID.randomUUID().toString();
        
        OtpCode otpCode = new OtpCode();
        otpCode.setUserId(userId);
        otpCode.setCode(code);
        otpCode.setOperationId(operationId);
        otpCode.setStatus(OtpStatus.ACTIVE);
        otpCode.setChannel(channel);
        otpCode.setExpiresAt(LocalDateTime.now().plusSeconds(config.getLifetimeSeconds()));
        
        otpCodeDao.save(otpCode);
        
        try {
            switch (channel.toLowerCase()) {
                case "email":
                    if (user.getEmail() != null) {
                        emailService.sendCode(user.getEmail(), code);
                        logger.info("OTP sent via email to: {}", user.getEmail());
                    } else {
                        logger.warn("Email channel requested but user has no email: userId={}", userId);
                    }
                    break;
                case "sms":
                    if (user.getPhone() != null) {
                        smsService.sendCode(user.getPhone(), code);
                        logger.info("OTP sent via SMS to: {}", user.getPhone());
                    } else {
                        logger.warn("SMS channel requested but user has no phone: userId={}", userId);
                    }
                    break;
                case "telegram":
                    if (user.getTelegramChatId() != null) {
                        telegramService.sendCode(user.getTelegramChatId(), code);
                        logger.info("OTP sent via Telegram to chatId: {}", user.getTelegramChatId());
                    } else {
                        logger.warn("Telegram channel requested but user has no chatId: userId={}", userId);
                    }
                    break;
                case "file":
                    fileService.saveCodeToFile(user.getUsername(), code, channel);
                    break;
                default:
                    logger.error("Unknown channel requested: {}", channel);
            }
        } catch (Exception e) {
            logger.error("Failed to send OTP via {}: {}", channel, e.getMessage(), e);
            throw e;
        }
        
        LoggingUtil.businessOperation(logger, "GENERATE_OTP", String.valueOf(userId), 
            String.format("Channel: %s, OperationId: %s", channel, operationId));
        
        return operationId;
    }
    
    public boolean validateOtpCode(Long userId, String operationId, String code) throws SQLException {
        long startTime = System.currentTimeMillis();
        logger.info("OTP validation requested: userId={}, operationId={}", userId, operationId);
        
        Optional<OtpCode> otpOpt = otpCodeDao.findActiveByUserIdAndOperationId(userId, operationId);
        
        if (otpOpt.isEmpty()) {
            logger.warn("No active OTP found for userId={}, operationId={}", userId, operationId);
            LoggingUtil.securityEvent("OTP_VALIDATION", String.valueOf(userId), "FAILED", 
                String.format("No active OTP found for operationId: %s", operationId));
            return false;
        }
        
        OtpCode otpCode = otpOpt.get();
        
        if (LocalDateTime.now().isAfter(otpCode.getExpiresAt())) {
            otpCodeDao.updateStatus(otpCode.getId(), OtpStatus.EXPIRED);
            logger.warn("OTP expired: userId={}, operationId={}, expiresAt={}", 
                userId, operationId, otpCode.getExpiresAt());
            LoggingUtil.securityEvent("OTP_VALIDATION", String.valueOf(userId), "EXPIRED", 
                String.format("OperationId: %s, ExpiredAt: %s", operationId, otpCode.getExpiresAt()));
            return false;
        }
        
        if (!otpCode.getCode().equals(code)) {
            logger.warn("Invalid OTP code provided: userId={}, operationId={}, providedCode={}, expectedCode={}", 
                userId, operationId, code, otpCode.getCode());
            LoggingUtil.securityEvent("OTP_VALIDATION", String.valueOf(userId), "FAILED", 
                String.format("Invalid code for operationId: %s", operationId));
            return false;
        }
        
        otpCodeDao.updateStatus(otpCode.getId(), OtpStatus.USED);
        
        long duration = System.currentTimeMillis() - startTime;
        logger.info("OTP validated successfully: userId={}, operationId={}, duration={}ms", 
            userId, operationId, duration);
        
        LoggingUtil.securityEvent("OTP_VALIDATION", String.valueOf(userId), "SUCCESS", 
            String.format("OperationId: %s, Duration: %dms", operationId, duration));
        
        return true;
    }
    
    private String generateRandomCode(int length) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(random.nextInt(10));
        }
        String code = sb.toString();
        logger.debug("Generated random code of length: {}", length);
        return code;
    }
}
