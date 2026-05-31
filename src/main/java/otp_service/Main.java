package otp_service;

import otp_service.dao.DatabaseConnection;
import otp_service.handlers.AdminHandler;
import otp_service.handlers.AuthHandler;
import otp_service.handlers.UserHandler;
import otp_service.service.ExpiredOtpScheduler;
import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.bridge.SLF4JBridgeHandler;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.util.Properties;
import java.util.concurrent.Executors;

public class Main {
    
    private static final Logger logger = LoggerFactory.getLogger(Main.class);
    
    public static void main(String[] args) {
        SLF4JBridgeHandler.removeHandlersForRootLogger();
        SLF4JBridgeHandler.install();
        Properties props = loadConfig();

        try {
            DatabaseConnection.getInstance(
                props.getProperty("otp_service.postgres_url"),
                props.getProperty("otp_service.postgres_user"),
                props.getProperty("otp_service.postgres_password")
            );
            HttpServer server = HttpServer.create(new InetSocketAddress(Integer.parseInt(props.getProperty("otp_service.port"))), 0);
            server.setExecutor(Executors.newCachedThreadPool());
            
            server.createContext("/api/auth", new AuthHandler());
            server.createContext("/api/admin", new AdminHandler());
            server.createContext("/api/user", new UserHandler());
            
            server.start();
            logger.info("HTTP Server started on port 8080");
            
            ExpiredOtpScheduler scheduler = new ExpiredOtpScheduler();
            scheduler.start();
            logger.info("Expired OTP scheduler started");
                        
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                logger.info("=== Shutting down ===");
                scheduler.stop();
                server.stop(0);
                logger.info("Server stopped");
            }));
            
            logger.info("=== OTP Service Ready ===");
            
        } catch (IOException e) {
            logger.error("Failed to start server: {}", e.getMessage(), e);
            System.exit(1);
        }
    }

    private static Properties loadConfig() {
        Properties props = new Properties();
        try (InputStream input = Main.class.getClassLoader().getResourceAsStream("otp_service.properties")) {
            if (input == null) {
                logger.warn("otp_service.properties not found, using default values.");
                props.setProperty("otp_service.port", "8080");
                props.setProperty("otp_service.postgres_user", "admin");
                props.setProperty("otp_service.postgres_password", "admin");
                props.setProperty("otp_service.postgres_url", "jdbc:postgresql://postgres:5432/otp");
                return props;
            }
            props.load(input);
            logger.debug("OTP service configuration loaded successfully");
            return props;
        } catch (Exception e) {
            logger.error("Failed to load OTP service configuration: {}", e.getMessage(), e);
            return props;
        }
    }
}
