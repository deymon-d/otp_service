package otp_service.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

public class TelegramService {
    
    private static final Logger logger = LoggerFactory.getLogger(TelegramService.class);
    private static final String TELEGRAM_API_URL = "https://api.telegram.org/bot%s/sendMessage";
    
    private final String botToken;
    private boolean available = true;
    
    public TelegramService() {
        this.botToken = loadBotToken();
        if (botToken == null || botToken.isEmpty()) {
            logger.warn("Telegram bot token not configured, Telegram service disabled");
            available = false;
        } else {
            logger.info("TelegramService initialized with bot token: {}", maskToken(botToken));
        }
    }
    
    private String loadBotToken() {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("telegram.properties")) {
            if (input == null) {
                logger.warn("telegram.properties not found, Telegram service will be disabled");
                return null;
            }
            Properties props = new Properties();
            props.load(input);
            String token = props.getProperty("telegram.bot.token");
            logger.debug("Telegram configuration loaded successfully");
            return token;
        } catch (Exception e) {
            logger.error("Failed to load Telegram configuration: {}", e.getMessage(), e);
            return null;
        }
    }
    
    public void sendCode(String chatId, String code) {
        if (!available) {
            logger.warn("Telegram service is not available, skipping message to chatId: {}", chatId);
            return;
        }
        
        long startTime = System.currentTimeMillis();
        logger.info("Sending OTP code via Telegram to chatId: {}", chatId);
        
        String message = String.format("Your OTP verification code is: %s\n\nThis code will expire in 5 minutes.\n\n" +
            "If you didn't request this code, please ignore this message.", code);
        
        String url = String.format(TELEGRAM_API_URL + "?chat_id=%s&text=%s", botToken, chatId, urlEncode(message));
        
        sendTelegramRequest(url, chatId, startTime);
    }
    
    private void sendTelegramRequest(String url, String chatId, long startTime) {
        HttpClient httpClient = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .GET()
            .build();
        
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            int statusCode = response.statusCode();
            long duration = System.currentTimeMillis() - startTime;
            
            if (statusCode != 200) {
                logger.error("Telegram API error: statusCode={}, response={}, duration={}ms", 
                    statusCode, response.body(), duration);
                return;
            }
            
            ObjectMapper mapper = new ObjectMapper();
            JsonNode json = mapper.readTree(response.body());
            
            if (json.has("ok") && json.get("ok").asBoolean()) {
                logger.info("OTP code sent successfully via Telegram to chatId: {}, duration={}ms", chatId, duration);
            } else {
                String errorDesc = json.has("description") ? json.get("description").asText() : "Unknown error";
                logger.error("Telegram API error: {}, duration={}ms", errorDesc, duration);
            }
            
        } catch (InterruptedException e) {
            logger.error("Interrupted while sending Telegram message to chatId: {}", chatId, e);
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            logger.error("Error sending Telegram message to chatId: {}, duration={}ms", chatId, duration, e);
        }
    }
    
    private static String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
    
    private String maskToken(String token) {
        if (token == null || token.length() < 8) return "***";
        return token.substring(0, 4) + "..." + token.substring(token.length() - 4);
    }
}
