package otp_service.service;

import otp_service.dao.UserDao;
import otp_service.dto.RegisterRequest;
import otp_service.model.Role;
import otp_service.model.User;
import otp_service.utils.JwtUtil;
import otp_service.utils.PasswordUtil;
import otp_service.utils.LoggingUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.sql.SQLException;
import java.util.Optional;

public class AuthService {
    
    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);
    
    private final UserDao userDao;
    
    public AuthService() {
        this.userDao = new UserDao();
    }
    
    public String register(RegisterRequest request) throws SQLException {
        logger.info("Registration attempt for username: {}", request.getUsername());
        
        Optional<User> existing = userDao.findByUsername(request.getUsername());
        if (existing.isPresent()) {
            logger.warn("Registration failed - username already exists: {}", request.getUsername());
            LoggingUtil.securityEvent("REGISTRATION_ATTEMPT", request.getUsername(), "FAILED", "Username exists");
            throw new RuntimeException("Username already exists");
        }
        
        Role role;
        if (!userDao.existsAdmin()) {
            role = Role.ADMIN;
            logger.info("First user registration - assigning ADMIN role to: {}", request.getUsername());
        } else {
            role = Role.USER;
        }
        
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPasswordHash(PasswordUtil.hashPassword(request.getPassword()));
        user.setRole(role);
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setTelegramChatId(request.getTelegramChatId());
        
        userDao.save(user);
        
        String token = JwtUtil.generateToken(user.getUsername(), role.name());
        
        logger.info("User registered successfully: username={}, role={}, id={}", 
            user.getUsername(), role, user.getId());
        LoggingUtil.audit("REGISTER", user.getUsername(), 
            String.format("Role: %s, Email: %s", role, request.getEmail()));
        LoggingUtil.securityEvent("REGISTRATION_SUCCESS", user.getUsername(), "SUCCESS", 
            String.format("Role: %s", role));
        
        return token;
    }
    
    public String login(String username, String password) throws SQLException {
        logger.info("Login attempt for username: {}", username);
        
        Optional<User> userOpt = userDao.findByUsername(username);
        
        if (userOpt.isEmpty()) {
            logger.warn("Login failed - user not found: {}", username);
            LoggingUtil.securityEvent("LOGIN_ATTEMPT", username, "FAILED", "User not found");
            throw new RuntimeException("Invalid credentials");
        }
        
        User user = userOpt.get();
        
        if (!PasswordUtil.checkPassword(password, user.getPasswordHash())) {
            logger.warn("Login failed - invalid password for user: {}", username);
            LoggingUtil.securityEvent("LOGIN_ATTEMPT", username, "FAILED", "Invalid password");
            throw new RuntimeException("Invalid credentials");
        }
        
        String token = JwtUtil.generateToken(user.getUsername(), user.getRole().name());
        
        logger.info("User logged in successfully: username={}, role={}, id={}", 
            user.getUsername(), user.getRole(), user.getId());
        LoggingUtil.audit("LOGIN", user.getUsername(), 
            String.format("Role: %s", user.getRole()));
        LoggingUtil.securityEvent("LOGIN_SUCCESS", user.getUsername(), "SUCCESS", 
            String.format("Role: %s, IP: %s", user.getRole(), MDC.get("clientIp")));
        
        return token;
    }
    
    public boolean validateAdminToken(String token) {
        if (token == null || !token.startsWith("Bearer ")) {
            logger.debug("Invalid token format");
            return false;
        }
        
        String jwt = token.substring(7);
        
        if (!JwtUtil.validateToken(jwt)) {
            logger.debug("Token validation failed");
            return false;
        }
        
        String role = JwtUtil.extractRole(jwt);
        boolean isAdmin = "ADMIN".equals(role);
        
        if (isAdmin) {
            logger.debug("Admin token validated: username={}", JwtUtil.extractUsername(jwt));
        } else {
            logger.debug("Non-admin token rejected for admin endpoint: role={}", role);
        }
        
        return isAdmin;
    }
    
    public Long getUserIdFromToken(String token) throws SQLException {
        if (token == null || !token.startsWith("Bearer ")) {
            logger.debug("Invalid token format");
            return null;
        }
        
        String jwt = token.substring(7);
        
        if (!JwtUtil.validateToken(jwt)) {
            logger.debug("Token validation failed");
            return null;
        }
        
        String username = JwtUtil.extractUsername(jwt);
        Optional<User> user = userDao.findByUsername(username);
        
        if (user.isPresent()) {
            logger.debug("User ID extracted from token: userId={}, username={}", user.get().getId(), username);
            return user.get().getId();
        } else {
            logger.warn("User not found for token: username={}", username);
            return null;
        }
    }
}
