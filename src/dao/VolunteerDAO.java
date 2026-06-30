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
import model.Volunteer;
import util.ValidationUtil;

/** Data-access object for the {@code volunteer} table. */
public class VolunteerDAO {

    private final DatabaseConnection db = DatabaseConnection.getInstance();

    public List<Volunteer> getAll() throws DataAccessException {
        String sql = "SELECT volunteer_id, full_name, email, phone, status, category "
                + "FROM volunteer ORDER BY volunteer_id";
        List<Volunteer> volunteers = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                volunteers.add(mapRow(rs));
            }
            return volunteers;
        } catch (SQLException ex) {
            throw new DataAccessException("Could not load volunteers.", ex);
        }
    }

    public Volunteer getById(String volunteerId) throws DataAccessException {
        String sql = "SELECT volunteer_id, full_name, email, phone, status, category "
                + "FROM volunteer WHERE volunteer_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, volunteerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not load volunteer '" + volunteerId + "'.", ex);
        }
    }

    /**
     * Searches volunteers by partial name or ID match.
     *
     * @param keyword text to match against ID or full name (case-insensitive)
     */
    public List<Volunteer> search(String keyword) throws DataAccessException {
        String sql = "SELECT volunteer_id, full_name, email, phone, status, category "
                + "FROM volunteer WHERE volunteer_id LIKE ? OR full_name LIKE ? "
                + "ORDER BY volunteer_id";
        String like = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        List<Volunteer> volunteers = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    volunteers.add(mapRow(rs));
                }
            }
            return volunteers;
        } catch (SQLException ex) {
            throw new DataAccessException("Volunteer search failed.", ex);
        }
    }

    public void insert(Volunteer volunteer) throws ValidationException, DataAccessException {
        validate(volunteer);
        if (getById(volunteer.getId()) != null) {
            throw new ValidationException("Volunteer ID already exists: " + volunteer.getId());
        }
        String sql = "INSERT INTO volunteer "
                + "(volunteer_id, full_name, email, phone, status, category) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, volunteer.getId());
            ps.setString(2, volunteer.getFullName());
            ps.setString(3, volunteer.getEmail());
            ps.setString(4, volunteer.getPhone());
            ps.setString(5, volunteer.getStatus());
            ps.setString(6, volunteer.getCategory());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Could not insert volunteer. "
                    + "The email may already be in use.", ex);
        }
    }

    public void update(Volunteer volunteer) throws ValidationException, DataAccessException {
        validate(volunteer);
        String sql = "UPDATE volunteer SET full_name = ?, email = ?, phone = ?, "
                + "status = ?, category = ? WHERE volunteer_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, volunteer.getFullName());
            ps.setString(2, volunteer.getEmail());
            ps.setString(3, volunteer.getPhone());
            ps.setString(4, volunteer.getStatus());
            ps.setString(5, volunteer.getCategory());
            ps.setString(6, volunteer.getId());
            if (ps.executeUpdate() == 0) {
                throw new DataAccessException("No volunteer found to update: " + volunteer.getId());
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not update volunteer. "
                    + "The email may already be in use.", ex);
        }
    }

    public void delete(String volunteerId) throws DataAccessException {
        String sql = "DELETE FROM volunteer WHERE volunteer_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, volunteerId);
            if (ps.executeUpdate() == 0) {
                throw new DataAccessException("No volunteer found to delete: " + volunteerId);
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not delete volunteer '" + volunteerId + "'.", ex);
        }
    }

    private void validate(Volunteer volunteer) throws ValidationException {
        if (volunteer == null) {
            throw new ValidationException("Volunteer data is missing.");
        }
        ValidationUtil.requireNonEmpty(volunteer.getId(), "Volunteer ID");
        ValidationUtil.requireNonEmpty(volunteer.getFullName(), "Full name");
        ValidationUtil.validateEmail(volunteer.getEmail());
        ValidationUtil.requireNonEmpty(volunteer.getPhone(), "Phone");
        ValidationUtil.requireNonEmpty(volunteer.getStatus(), "Status");
        ValidationUtil.requireNonEmpty(volunteer.getCategory(), "Category");
    }

    private Volunteer mapRow(ResultSet rs) throws SQLException {
        return new Volunteer(
                rs.getString("volunteer_id"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("status"),
                rs.getString("category"));
    }
}
