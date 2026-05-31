package otp_service.handlers;

import otp_service.dto.LoginRequest;
import otp_service.dto.RegisterRequest;
import otp_service.service.AuthService;
import otp_service.utils.JsonUtil;
import com.sun.net.httpserver.HttpExchange;

import java.util.Map;

public class AuthHandler extends BaseHandler {
    
    private final AuthService authService;
    
    public AuthHandler() {
        this.authService = new AuthService();
    }
    
    @Override
    protected void handleInternal(HttpExchange exchange) throws Exception {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        
        if (method.equals("POST") && path.equals("/api/auth/register")) {
            handleRegister(exchange);
        } else if (method.equals("POST") && path.equals("/api/auth/login")) {
            handleLogin(exchange);
        } else {
            sendErrorResponse(exchange, 404, "Not found");
        }
    }
    
    private void handleRegister(HttpExchange exchange) throws Exception {
        String body = readRequestBody(exchange);
        logger.debug("Register request body: {}", body);
        
        RegisterRequest request = JsonUtil.fromJson(body, RegisterRequest.class);
        
        if (request.getUsername() == null || request.getPassword() == null) {
            logger.warn("Register request missing required fields");
            sendErrorResponse(exchange, 400, "Username and password are required");
            return;
        }
        
        try {
            String token = authService.register(request);
            logger.info("User registered successfully: {}", request.getUsername());
            sendResponse(exchange, 200, Map.of("token", token));
        } catch (RuntimeException e) {
            logger.warn("Registration failed: {}", e.getMessage());
            sendErrorResponse(exchange, 400, e.getMessage());
        }
    }
    
    private void handleLogin(HttpExchange exchange) throws Exception {
        String body = readRequestBody(exchange);
        logger.debug("Login request body: {}", body);
        
        LoginRequest request = JsonUtil.fromJson(body, LoginRequest.class);
        
        if (request.getUsername() == null || request.getPassword() == null) {
            logger.warn("Login request missing required fields");
            sendErrorResponse(exchange, 400, "Username and password are required");
            return;
        }
        
        try {
            String token = authService.login(request.getUsername(), request.getPassword());
            logger.info("User logged in successfully: {}", request.getUsername());
            sendResponse(exchange, 200, Map.of("token", token));
        } catch (RuntimeException e) {
            logger.warn("Login failed for user {}: {}", request.getUsername(), e.getMessage());
            sendErrorResponse(exchange, 401, e.getMessage());
        }
    }
}
