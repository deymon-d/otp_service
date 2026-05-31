package otp_service.service;

import otp_service.dao.OtpCodeDao;
import otp_service.dao.OtpConfigDao;
import otp_service.dao.UserDao;
import otp_service.dto.OtpConfigRequest;
import otp_service.model.User;
import otp_service.utils.LoggingUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;
import java.util.List;

public class AdminService {
    
    private static final Logger logger = LoggerFactory.getLogger(AdminService.class);
    
    private final UserDao userDao;
    private final OtpConfigDao otpConfigDao;
    private final OtpCodeDao otpCodeDao;
    
    public AdminService() {
        this.userDao = new UserDao();
        this.otpConfigDao = new OtpConfigDao();
        this.otpCodeDao = new OtpCodeDao();
    }
    
    public void updateOtpConfig(OtpConfigRequest request) throws SQLException {
        logger.info("Admin updating OTP config: lifetime={}, length={}", 
            request.getLifetimeSeconds(), request.getCodeLength());
        
        if (request.getLifetimeSeconds() == null || request.getCodeLength() == null) {
            logger.error("Invalid config update request: missing parameters");
            throw new RuntimeException("Both lifetimeSeconds and codeLength are required");
        }
        
        if (request.getLifetimeSeconds() < 60 || request.getLifetimeSeconds() > 3600) {
            logger.warn("Invalid lifetime value: {}", request.getLifetimeSeconds());
            throw new RuntimeException("Lifetime must be between 60 and 3600 seconds");
        }
        
        if (request.getCodeLength() < 4 || request.getCodeLength() > 10) {
            logger.warn("Invalid code length value: {}", request.getCodeLength());
            throw new RuntimeException("Code length must be between 4 and 10");
        }
        
        otpConfigDao.updateConfig(request.getLifetimeSeconds(), request.getCodeLength());
        
        logger.info("OTP config updated successfully: lifetime={}s, length={}", 
            request.getLifetimeSeconds(), request.getCodeLength());
        LoggingUtil.audit("UPDATE_OTP_CONFIG", "ADMIN", 
            String.format("Lifetime: %ds, Length: %d", request.getLifetimeSeconds(), request.getCodeLength()));
    }
    
    public List<User> getAllNonAdminUsers() throws SQLException {
        logger.debug("Fetching all non-admin users");
        long startTime = System.currentTimeMillis();
        
        List<User> users = userDao.findAllNonAdmins();
        
        long duration = System.currentTimeMillis() - startTime;
        logger.info("Fetched {} non-admin users in {}ms", users.size(), duration);
        
        return users;
    }
    
    public void deleteUser(Long userId) throws SQLException {
        logger.warn("Admin deleting user: userId={}", userId);
        long startTime = System.currentTimeMillis();
        
        otpCodeDao.deleteByUserId(userId);
        userDao.deleteById(userId);
        
        long duration = System.currentTimeMillis() - startTime;
        
        logger.info("User deleted successfully: userId={}, duration={}ms", userId, duration);
        LoggingUtil.audit("DELETE_USER", "ADMIN", 
            String.format("UserId: %d, Duration: %dms", userId, duration));
    }
}
