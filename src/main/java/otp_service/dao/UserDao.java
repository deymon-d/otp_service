package otp_service.dao;

import otp_service.model.User;
import otp_service.model.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDao {
    
    private static final Logger logger = LoggerFactory.getLogger(UserDao.class);
    
    public User save(User user) throws SQLException {
        String sql = "INSERT INTO users (username, password_hash, role, email, phone, telegram_chat_id) " +
                     "VALUES (?, ?, ?, ?, ?, ?) RETURNING id";
        
        logger.debug("Saving user: {}", user.getUsername());
        long startTime = System.currentTimeMillis();
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, user.getUsername());
            stmt.setString(2, user.getPasswordHash());
            stmt.setString(3, user.getRole().name());
            stmt.setString(4, user.getEmail());
            stmt.setString(5, user.getPhone());
            stmt.setString(6, user.getTelegramChatId());
            
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                user.setId(rs.getLong(1));
            }
            
            long duration = System.currentTimeMillis() - startTime;
            logger.info("User saved successfully: id={}, username={}, duration={}ms", 
                user.getId(), user.getUsername(), duration);
            
            return user;
        } catch (SQLException e) {
            logger.error("Failed to save user: username={}, error={}", user.getUsername(), e.getMessage(), e);
            throw e;
        }
    }
    
    public Optional<User> findByUsername(String username) throws SQLException {
        String sql = "SELECT * FROM users WHERE username = ?";
        logger.debug("Finding user by username: {}", username);
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                User user = mapRowToUser(rs);
                logger.debug("User found: id={}, username={}, role={}", 
                    user.getId(), user.getUsername(), user.getRole());
                return Optional.of(user);
            }
            
            logger.debug("User not found: {}", username);
            return Optional.empty();
        }
    }
    
    public Optional<User> findById(Long id) throws SQLException {
        String sql = "SELECT * FROM users WHERE id = ?";
        logger.debug("Finding user by id: {}", id);
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setLong(1, id);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                User user = mapRowToUser(rs);
                logger.debug("User found: id={}, username={}", user.getId(), user.getUsername());
                return Optional.of(user);
            }
            
            logger.warn("User not found with id: {}", id);
            return Optional.empty();
        }
    }
    
    public boolean existsAdmin() throws SQLException {
        String sql = "SELECT COUNT(*) FROM users WHERE role = 'ADMIN'";
        logger.debug("Checking if admin exists");
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            boolean exists = rs.next() && rs.getInt(1) > 0;
            logger.debug("Admin exists: {}", exists);
            return exists;
        }
    }
    
    public List<User> findAllNonAdmins() throws SQLException {
        String sql = "SELECT * FROM users WHERE role = 'USER' ORDER BY id";
        logger.debug("Fetching all non-admin users");
        long startTime = System.currentTimeMillis();
        
        List<User> users = new ArrayList<>();
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                users.add(mapRowToUser(rs));
            }
            
            long duration = System.currentTimeMillis() - startTime;
            logger.info("Fetched {} non-admin users in {}ms", users.size(), duration);
        }
        
        return users;
    }
    
    public void deleteById(Long id) throws SQLException {
        String sql = "DELETE FROM users WHERE id = ?";
        logger.warn("Deleting user with id: {}", id);
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setLong(1, id);
            int affected = stmt.executeUpdate();
            logger.info("User deleted: id={}, affectedRows={}", id, affected);
        }
    }
    
    private User mapRowToUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setUsername(rs.getString("username"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setRole(Role.valueOf(rs.getString("role")));
        user.setEmail(rs.getString("email"));
        user.setPhone(rs.getString("phone"));
        user.setTelegramChatId(rs.getString("telegram_chat_id"));
        user.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return user;
    }
}
