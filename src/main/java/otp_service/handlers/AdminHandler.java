package otp_service.handlers;

import otp_service.dto.OtpConfigRequest;
import otp_service.service.AdminService;
import otp_service.service.AuthService;
import otp_service.model.User;
import otp_service.utils.JsonUtil;
import com.sun.net.httpserver.HttpExchange;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class AdminHandler extends BaseHandler {
    
    private final AdminService adminService;
    private final AuthService authService;
    
    public AdminHandler() {
        this.adminService = new AdminService();
        this.authService = new AuthService();
    }
    
    @Override
    protected void handleInternal(HttpExchange exchange) throws Exception {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        
        String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
        if (!authService.validateAdminToken(authHeader)) {
            logger.warn("Access denied to admin endpoint from IP: {}", exchange.getRemoteAddress());
            sendErrorResponse(exchange, 403, "Access denied. Admin privileges required.");
            return;
        }
        
        if (method.equals("PUT") && path.equals("/api/admin/otp-config")) {
            handleUpdateConfig(exchange);
        } else if (method.equals("GET") && path.equals("/api/admin/users")) {
            handleGetUsers(exchange);
        } else if (method.equals("DELETE") && path.matches("/api/admin/users/\\d+")) {
            handleDeleteUser(exchange);
        } else {
            sendErrorResponse(exchange, 404, "Not found");
        }
    }
    
    private void handleUpdateConfig(HttpExchange exchange) throws Exception {
        String body = readRequestBody(exchange);
        logger.debug("Update OTP config request body: {}", body);
        
        OtpConfigRequest request = JsonUtil.fromJson(body, OtpConfigRequest.class);
        
        try {
            adminService.updateOtpConfig(request);
            logger.info("OTP configuration updated successfully");
            sendResponse(exchange, 200, Map.of("message", "OTP configuration updated"));
        } catch (RuntimeException e) {
            logger.warn("Failed to update OTP config: {}", e.getMessage());
            sendErrorResponse(exchange, 400, e.getMessage());
        }
    }
    
    private void handleGetUsers(HttpExchange exchange) throws Exception {
        logger.debug("Fetching all non-admin users");
        List<User> users = adminService.getAllNonAdminUsers();
        
        List<Map<String, Object>> responseUsers = users.stream().map(user -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", user.getId());
            map.put("username", user.getUsername());
            map.put("role", user.getRole());
            map.put("email", user.getEmail());
            map.put("phone", user.getPhone());
            map.put("telegramChatId", user.getTelegramChatId());
            map.put("createdAt", user.getCreatedAt());
            return map;
        }).collect(Collectors.toList());
        
        logger.info("Returning {} non-admin users", responseUsers.size());
        sendResponse(exchange, 200, responseUsers);
    }
    
    private void handleDeleteUser(HttpExchange exchange) throws Exception {
        String path = exchange.getRequestURI().getPath();
        String[] parts = path.split("/");
        Long userId = Long.parseLong(parts[parts.length - 1]);
        
        logger.warn("Deleting user: {}", userId);
        adminService.deleteUser(userId);
        
        sendResponse(exchange, 200, Map.of("message", "User deleted successfully"));
    }
}
