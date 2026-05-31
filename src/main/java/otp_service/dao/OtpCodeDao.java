package otp_service.dao;

import otp_service.model.OtpCode;
import otp_service.model.OtpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.Optional;

public class OtpCodeDao {
    
    private static final Logger logger = LoggerFactory.getLogger(OtpCodeDao.class);
    
    public void save(OtpCode otpCode) throws SQLException {
        String sql = "INSERT INTO otp_codes (user_id, code, operation_id, status, channel, expires_at) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        
        logger.debug("Saving OTP code for userId: {}, operationId: {}", 
            otpCode.getUserId(), otpCode.getOperationId());
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setLong(1, otpCode.getUserId());
            stmt.setString(2, otpCode.getCode());
            stmt.setString(3, otpCode.getOperationId());
            stmt.setString(4, otpCode.getStatus().name());
            stmt.setString(5, otpCode.getChannel());
            stmt.setTimestamp(6, Timestamp.valueOf(otpCode.getExpiresAt()));
            stmt.executeUpdate();
            
            logger.info("OTP code saved: userId={}, operationId={}, channel={}, expiresAt={}", 
                otpCode.getUserId(), otpCode.getOperationId(), otpCode.getChannel(), otpCode.getExpiresAt());
        }
    }
    
    public Optional<OtpCode> findActiveByUserIdAndOperationId(Long userId, String operationId) throws SQLException {
        String sql = "SELECT * FROM otp_codes WHERE user_id = ? AND operation_id = ? AND status = 'ACTIVE' AND expires_at > NOW()";
        logger.debug("Finding active OTP for userId: {}, operationId: {}", userId, operationId);
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setLong(1, userId);
            stmt.setString(2, operationId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                OtpCode otp = mapRowToOtpCode(rs);
                logger.debug("Active OTP found: id={}, expiresAt={}", otp.getId(), otp.getExpiresAt());
                return Optional.of(otp);
            }
            
            logger.warn("No active OTP found for userId: {}, operationId: {}", userId, operationId);
            return Optional.empty();
        }
    }
    
    public void updateStatus(Long id, OtpStatus status) throws SQLException {
        String sql = "UPDATE otp_codes SET status = ?, validated_at = ? WHERE id = ?";
        logger.debug("Updating OTP status: id={}, status={}", id, status);
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, status.name());
            stmt.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now()));
            stmt.setLong(3, id);
            int affected = stmt.executeUpdate();
            
            logger.info("OTP status updated: id={}, status={}, affectedRows={}", id, status, affected);
        }
    }
    
    public void expireAllExpiredCodes() throws SQLException {
        String sql = "UPDATE otp_codes SET status = 'EXPIRED' WHERE status = 'ACTIVE' AND expires_at <= NOW()";
        logger.debug("Expiring all expired OTP codes");
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             Statement stmt = conn.createStatement()) {
            
            int updated = stmt.executeUpdate(sql);
            if (updated > 0) {
                logger.info("Expired {} OTP codes", updated);
            } else {
                logger.debug("No expired OTP codes to expire");
            }
        }
    }
    
    public void deleteByUserId(Long userId) throws SQLException {
        String sql = "DELETE FROM otp_codes WHERE user_id = ?";
        logger.debug("Deleting all OTP codes for userId: {}", userId);
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setLong(1, userId);
            int deleted = stmt.executeUpdate();
            logger.info("Deleted {} OTP codes for userId: {}", deleted, userId);
        }
    }
    
    private OtpCode mapRowToOtpCode(ResultSet rs) throws SQLException {
        OtpCode otp = new OtpCode();
        otp.setId(rs.getLong("id"));
        otp.setUserId(rs.getLong("user_id"));
        otp.setCode(rs.getString("code"));
        otp.setOperationId(rs.getString("operation_id"));
        otp.setStatus(OtpStatus.valueOf(rs.getString("status")));
        otp.setChannel(rs.getString("channel"));
        otp.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        otp.setExpiresAt(rs.getTimestamp("expires_at").toLocalDateTime());
        if (rs.getTimestamp("validated_at") != null) {
            otp.setValidatedAt(rs.getTimestamp("validated_at").toLocalDateTime());
        }
        return otp;
    }
}
