package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import db.DatabaseConnection;
import exception.DataAccessException;
import exception.ValidationException;
import model.User;
import util.ValidationUtil;

/** Data-access object for the {@code users} table (authentication). */
public class UserDAO {

    private final DatabaseConnection db = DatabaseConnection.getInstance();

    /** Authenticates a login attempt, returning the matching {@link User} on success. */
    public User authenticate(String username, String password)
            throws ValidationException, DataAccessException {
        ValidationUtil.requireNonEmpty(username, "Username");
        ValidationUtil.requireNonEmpty(password, "Password");

        String sql = "SELECT user_id, username, password, role FROM users "
                + "WHERE username = ? AND password = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                throw new DataAccessException("Invalid username or password.");
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Login failed due to a database error.", ex);
        }
    }

    public User getByUsername(String username) throws DataAccessException {
        String sql = "SELECT user_id, username, password, role FROM users WHERE username = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not load user '" + username + "'.", ex);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        return new User(
                rs.getInt("user_id"),
                rs.getString("username"),
                rs.getString("password"),
                rs.getString("role"));
    }
}
