package otp_service.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class FileService {
    
    private static final Logger logger = LoggerFactory.getLogger(FileService.class);
    private static final String OTP_FILE_PATH = "otp_codes.log";
    
    public void saveCodeToFile(String username, String code, String channel) {
        long startTime = System.currentTimeMillis();
        logger.debug("Saving OTP code to file for user: {}, channel: {}", username, channel);
        
        try {
            Path path = Paths.get(OTP_FILE_PATH);
            if (!Files.exists(path)) {
                Files.createFile(path);
                logger.info("Created OTP log file at: {}", OTP_FILE_PATH);
            }
            
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            String logEntry = String.format("[%s] User: %s | Channel: %s | OTP Code: %s%n", 
                timestamp, username, channel, code);
            
            try (FileWriter writer = new FileWriter(OTP_FILE_PATH, true)) {
                writer.write(logEntry);
            }
            
            long duration = System.currentTimeMillis() - startTime;
            logger.info("OTP code saved to file: user={}, channel={}, duration={}ms", username, channel, duration);
            
        } catch (IOException e) {
            long duration = System.currentTimeMillis() - startTime;
            logger.error("Failed to save OTP code to file: user={}, channel={}, duration={}ms, error={}", 
                username, channel, duration, e.getMessage(), e);
        }
    }
}
