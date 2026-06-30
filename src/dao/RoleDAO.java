package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import db.DatabaseConnection;
import exception.DataAccessException;
import exception.ValidationException;
import model.Role;
import util.ValidationUtil;

/** Data-access object for the {@code role} table. */
public class RoleDAO {

    private final DatabaseConnection db = DatabaseConnection.getInstance();

    public List<Role> getAll() throws DataAccessException {
        String sql = "SELECT role_id, role_name, role_description FROM role ORDER BY role_id";
        List<Role> roles = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                roles.add(mapRow(rs));
            }
            return roles;
        } catch (SQLException ex) {
            throw new DataAccessException("Could not load roles.", ex);
        }
    }

    public Role getById(String roleId) throws DataAccessException {
        String sql = "SELECT role_id, role_name, role_description FROM role WHERE role_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, roleId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not load role '" + roleId + "'.", ex);
        }
    }

    public void insert(Role role) throws ValidationException, DataAccessException {
        validate(role);
        if (getById(role.getRoleId()) != null) {
            throw new ValidationException("Role ID already exists: " + role.getRoleId());
        }
        String sql = "INSERT INTO role (role_id, role_name, role_description) VALUES (?, ?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role.getRoleId());
            ps.setString(2, role.getRoleName());
            ps.setString(3, role.getDescription());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Could not insert role.", ex);
        }
    }

    public void update(Role role) throws ValidationException, DataAccessException {
        validate(role);
        String sql = "UPDATE role SET role_name = ?, role_description = ? WHERE role_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role.getRoleName());
            ps.setString(2, role.getDescription());
            ps.setString(3, role.getRoleId());
            if (ps.executeUpdate() == 0) {
                throw new DataAccessException("No role found to update: " + role.getRoleId());
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not update role.", ex);
        }
    }

    public void delete(String roleId) throws DataAccessException {
        String sql = "DELETE FROM role WHERE role_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, roleId);
            if (ps.executeUpdate() == 0) {
                throw new DataAccessException("No role found to delete: " + roleId);
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not delete role '" + roleId + "'.", ex);
        }
    }

    private void validate(Role role) throws ValidationException {
        if (role == null) {
            throw new ValidationException("Role data is missing.");
        }
        ValidationUtil.requireNonEmpty(role.getRoleId(), "Role ID");
        ValidationUtil.requireNonEmpty(role.getRoleName(), "Role name");
    }

    private Role mapRow(ResultSet rs) throws SQLException {
        return new Role(
                rs.getString("role_id"),
                rs.getString("role_name"),
                rs.getString("role_description"));
    }
}
