package otp_service.service;

import otp_service.dao.OtpCodeDao;

import java.sql.SQLException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ExpiredOtpScheduler {
    
    private final OtpCodeDao otpCodeDao;
    private final ScheduledExecutorService scheduler;
    
    public ExpiredOtpScheduler() {
        this.otpCodeDao = new OtpCodeDao();
        this.scheduler = Executors.newSingleThreadScheduledExecutor();
    }
    
    public void start() {
        scheduler.scheduleAtFixedRate(() -> {
            try {
                otpCodeDao.expireAllExpiredCodes();
            } catch (SQLException e) {
                System.err.println("[SCHEDULER] Error expiring OTP codes: " + e.getMessage());
            }
        }, 0, 1, TimeUnit.MINUTES);
        
        System.out.println("[SCHEDULER] Started - checking expired OTP codes every minute");
    }
    
    public void stop() {
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
        System.out.println("[SCHEDULER] Stopped");
    }
}
