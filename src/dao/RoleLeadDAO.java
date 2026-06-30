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
import model.RoleLead;
import util.ValidationUtil;

/** Data-access object for the {@code role_lead} table. */
public class RoleLeadDAO {

    private final DatabaseConnection db = DatabaseConnection.getInstance();

    private static final String SELECT =
            "SELECT lead_id, role_id, full_name, email, phone FROM role_lead ";

    public List<RoleLead> getAll() throws DataAccessException {
        String sql = SELECT + "ORDER BY lead_id";
        List<RoleLead> leads = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                leads.add(mapRow(rs));
            }
            return leads;
        } catch (SQLException ex) {
            throw new DataAccessException("Could not load role leads.", ex);
        }
    }

    public RoleLead getById(String leadId) throws DataAccessException {
        String sql = SELECT + "WHERE lead_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, leadId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not load role lead '" + leadId + "'.", ex);
        }
    }

    /** @return the lead assigned to a role, or {@code null} if none. */
    public RoleLead getByRoleId(String roleId) throws DataAccessException {
        String sql = SELECT + "WHERE role_id = ? ORDER BY lead_id LIMIT 1";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, roleId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not load lead for role '" + roleId + "'.", ex);
        }
    }

    public void insert(RoleLead lead) throws ValidationException, DataAccessException {
        validate(lead);
        if (getById(lead.getLeadId()) != null) {
            throw new ValidationException("Lead ID already exists: " + lead.getLeadId());
        }
        String sql = "INSERT INTO role_lead (lead_id, role_id, full_name, email, phone) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, lead.getLeadId());
            ps.setString(2, lead.getRoleId());
            ps.setString(3, lead.getFullName());
            ps.setString(4, lead.getEmail());
            ps.setString(5, lead.getPhone());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Could not insert role lead. "
                    + "Verify the referenced role exists.", ex);
        }
    }

    public void update(RoleLead lead) throws ValidationException, DataAccessException {
        validate(lead);
        String sql = "UPDATE role_lead SET role_id = ?, full_name = ?, email = ?, phone = ? "
                + "WHERE lead_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, lead.getRoleId());
            ps.setString(2, lead.getFullName());
            ps.setString(3, lead.getEmail());
            ps.setString(4, lead.getPhone());
            ps.setString(5, lead.getLeadId());
            if (ps.executeUpdate() == 0) {
                throw new DataAccessException("No role lead found to update: " + lead.getLeadId());
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not update role lead.", ex);
        }
    }

    public void delete(String leadId) throws DataAccessException {
        String sql = "DELETE FROM role_lead WHERE lead_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, leadId);
            if (ps.executeUpdate() == 0) {
                throw new DataAccessException("No role lead found to delete: " + leadId);
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not delete role lead '" + leadId + "'.", ex);
        }
    }

    private void validate(RoleLead lead) throws ValidationException {
        if (lead == null) {
            throw new ValidationException("Role lead data is missing.");
        }
        ValidationUtil.requireNonEmpty(lead.getLeadId(), "Lead ID");
        ValidationUtil.requireNonEmpty(lead.getFullName(), "Full name");
    }

    private RoleLead mapRow(ResultSet rs) throws SQLException {
        return new RoleLead(
                rs.getString("lead_id"),
                rs.getString("role_id"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("phone"));
    }
}
