package otp_service.handlers;

import otp_service.utils.JsonUtil;
import otp_service.utils.LoggingUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Collectors;

public abstract class BaseHandler implements HttpHandler {
    
    protected final Logger logger = LoggerFactory.getLogger(getClass());
    
    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String correlationId = LoggingUtil.generateCorrelationId();
        String clientIp = getClientIp(exchange);
        MDC.put("clientIp", clientIp);
        
        long startTime = System.currentTimeMillis();
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        
        logger.info("Incoming request: {} {} from IP: {}, correlationId: {}", 
            method, path, clientIp, correlationId);
        
        try {
            handleInternal(exchange);
        } catch (Exception e) {
            logger.error("Error handling request: {} {} - {}", method, path, e.getMessage(), e);
            sendErrorResponse(exchange, 500, "Internal server error: " + e.getMessage());
        } finally {
            long duration = System.currentTimeMillis() - startTime;
            int statusCode = exchange.getResponseCode() > 0 ? exchange.getResponseCode() : 500;
            
            LoggingUtil.apiLog(method, path, statusCode, duration);
            logger.info("Request completed: {} {} -> {} in {}ms, correlationId: {}", 
                method, path, statusCode, duration, correlationId);
            
            LoggingUtil.clearMdc();
        }
    }
    
    protected abstract void handleInternal(HttpExchange exchange) throws Exception;
    
    protected void sendResponse(HttpExchange exchange, int statusCode, Object response) throws IOException {
        String jsonResponse = JsonUtil.toJson(response);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(statusCode, jsonResponse.getBytes(StandardCharsets.UTF_8).length);
        
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(jsonResponse.getBytes(StandardCharsets.UTF_8));
        }
        
        logger.debug("Response sent: status={}, body={}", statusCode, 
            jsonResponse.length() > 200 ? jsonResponse.substring(0, 200) + "..." : jsonResponse);
    }
    
    protected void sendErrorResponse(HttpExchange exchange, int statusCode, String message) throws IOException {
        sendResponse(exchange, statusCode, Map.of("error", message));
    }
    
    protected String readRequestBody(HttpExchange exchange) throws IOException {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8))) {
            return reader.lines().collect(Collectors.joining());
        }
    }
    
    private String getClientIp(HttpExchange exchange) {
        String ip = exchange.getRequestHeaders().getFirst("X-Forwarded-For");
        if (ip == null || ip.isEmpty()) {
            ip = exchange.getRemoteAddress().getAddress().getHostAddress();
        }
        return ip;
    }
}
