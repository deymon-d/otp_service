package otp_service.dao;

import otp_service.model.OtpConfig;

import java.sql.*;

public class OtpConfigDao {
    
    public OtpConfig getConfig() throws SQLException {
        String sql = "SELECT * FROM otp_config LIMIT 1";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            if (rs.next()) {
                return mapRowToConfig(rs);
            }
            throw new SQLException("OTP config not found");
        }
    }
    
    public void updateConfig(int lifetimeSeconds, int codeLength) throws SQLException {
        String sql = "UPDATE otp_config SET lifetime_seconds = ?, code_length = ?, updated_at = CURRENT_TIMESTAMP";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, lifetimeSeconds);
            stmt.setInt(2, codeLength);
            stmt.executeUpdate();
        }
    }
    
    private OtpConfig mapRowToConfig(ResultSet rs) throws SQLException {
        OtpConfig config = new OtpConfig();
        config.setId(rs.getLong("id"));
        config.setLifetimeSeconds(rs.getInt("lifetime_seconds"));
        config.setCodeLength(rs.getInt("code_length"));
        config.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
        return config;
    }
}
