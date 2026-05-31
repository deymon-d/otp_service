package otp_service.handlers;

import otp_service.dto.OtpValidationRequest;
import otp_service.service.AuthService;
import otp_service.service.OtpService;
import otp_service.utils.JsonUtil;
import com.sun.net.httpserver.HttpExchange;

import java.util.Map;

public class UserHandler extends BaseHandler {
    
    private final OtpService otpService;
    private final AuthService authService;
    
    public UserHandler() {
        this.otpService = new OtpService();
        this.authService = new AuthService();
    }
    
    @Override
    protected void handleInternal(HttpExchange exchange) throws Exception {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        
        String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
        Long userId = authService.getUserIdFromToken(authHeader);
        
        if (userId == null) {
            logger.warn("Invalid or expired token from IP: {}", exchange.getRemoteAddress());
            sendErrorResponse(exchange, 401, "Invalid or expired token");
            return;
        }
        
        if (method.equals("POST") && path.equals("/api/user/generate-otp")) {
            handleGenerateOtp(exchange, userId);
        } else if (method.equals("POST") && path.equals("/api/user/validate-otp")) {
            handleValidateOtp(exchange, userId);
        } else {
            sendErrorResponse(exchange, 404, "Not found");
        }
    }
    
    private void handleGenerateOtp(HttpExchange exchange, Long userId) throws Exception {
        String query = exchange.getRequestURI().getQuery();
        String channel = null;
        
        if (query != null && query.contains("channel=")) {
            String[] params = query.split("&");
            for (String param : params) {
                if (param.startsWith("channel=")) {
                    channel = param.substring(8);
                    break;
                }
            }
        }
        
        if (channel == null || channel.isEmpty()) {
            logger.warn("Missing channel parameter for user: {}", userId);
            sendErrorResponse(exchange, 400, "Channel parameter is required. Valid values: email, sms, telegram, file");
            return;
        }
        
        if (!channel.matches("email|sms|telegram|file")) {
            logger.warn("Invalid channel parameter: {} for user: {}", channel, userId);
            sendErrorResponse(exchange, 400, "Invalid channel. Valid values: email, sms, telegram, file");
            return;
        }
        
        try {
            String operationId = otpService.generateOtpCode(userId, channel);
            logger.info("OTP generated for user {} via {}: operationId={}", userId, channel, operationId);
            sendResponse(exchange, 200, Map.of("operationId", operationId));
        } catch (RuntimeException e) {
            logger.error("Failed to generate OTP for user {}: {}", userId, e.getMessage());
            sendErrorResponse(exchange, 400, e.getMessage());
        }
    }
    
    private void handleValidateOtp(HttpExchange exchange, Long userId) throws Exception {
        String body = readRequestBody(exchange);
        logger.debug("OTP validation request for user {}: {}", userId, body);
        
        OtpValidationRequest request = JsonUtil.fromJson(body, OtpValidationRequest.class);
        
        if (request.getOperationId() == null || request.getCode() == null) {
            logger.warn("Missing required fields for OTP validation by user: {}", userId);
            sendErrorResponse(exchange, 400, "Operation ID and code are required");
            return;
        }
        
        boolean isValid = otpService.validateOtpCode(userId, request.getOperationId(), request.getCode());
        
        if (isValid) {
            logger.info("OTP validated successfully for user: {}, operationId: {}", userId, request.getOperationId());
            sendResponse(exchange, 200, Map.of("message", "OTP code validated successfully"));
        } else {
            logger.warn("OTP validation failed for user: {}, operationId: {}", userId, request.getOperationId());
            sendErrorResponse(exchange, 400, "Invalid or expired OTP code");
        }
    }
}
