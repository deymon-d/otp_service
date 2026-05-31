package otp_service.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.util.UUID;

public class LoggingUtil {
    
    private static final Logger auditLogger = LoggerFactory.getLogger("AUDIT");
    private static final Logger apiLogger = LoggerFactory.getLogger("API");
    private static final Logger securityLogger = LoggerFactory.getLogger("SECURITY");
    
    public static String generateCorrelationId() {
        String correlationId = UUID.randomUUID().toString().substring(0, 8);
        MDC.put("correlationId", correlationId);
        return correlationId;
    }
    
    public static void clearMdc() {
        MDC.clear();
    }
    
    public static void audit(String action, String username, String details) {
        auditLogger.info("AUDIT | Action: {} | User: {} | Details: {} | IP: {}", 
            action, username, details, MDC.get("clientIp"));
    }
    
    public static void apiLog(String method, String path, int statusCode, long durationMs) {
        apiLogger.info("API | {} {} | Status: {} | Duration: {}ms | CorrelationId: {}", 
            method, path, statusCode, durationMs, MDC.get("correlationId"));
    }
    
    public static void securityEvent(String event, String username, String outcome, String details) {
        securityLogger.warn("SECURITY | Event: {} | User: {} | Outcome: {} | Details: {} | IP: {}", 
            event, username, outcome, details, MDC.get("clientIp"));
    }
    
    public static void businessOperation(Logger logger, String operation, String userId, String details) {
        logger.info("BUSINESS | Operation: {} | UserId: {} | Details: {}", operation, userId, details);
    }
}
