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
import model.Location;
import model.Role;
import model.RoleLead;
import model.Shift;
import model.Volunteer;
import model.VolunteerAssignment;
import util.ValidationUtil;

/** Data-access object for the {@code volunteer_assignment} table. */
public class AssignmentDAO {

    private final DatabaseConnection db = DatabaseConnection.getInstance();
    private final ShiftDAO shiftDAO = new ShiftDAO();

    private static final String SELECT_BASE =
            "SELECT a.assignment_id, "
            + "v.volunteer_id, v.full_name, v.email, v.phone, v.status, v.category, "
            + "s.shift_id, s.event_date, s.shift_start_time, s.shift_end_time, "
            + "r.role_id, r.role_name, r.role_description, "
            + "ld.lead_id, ld.role_id AS lead_role_id, ld.full_name AS lead_name, "
            + "ld.email AS lead_email, ld.phone AS lead_phone, "
            + "l.location_id, l.venue_name, l.max_capacity "
            + "FROM volunteer_assignment a "
            + "LEFT JOIN volunteer v ON a.volunteer_id = v.volunteer_id "
            + "LEFT JOIN shift s ON a.shift_id = s.shift_id "
            + "LEFT JOIN role r ON a.role_id = r.role_id "
            + "LEFT JOIN role_lead ld ON a.lead_id = ld.lead_id "
            + "LEFT JOIN location l ON a.location_id = l.location_id ";

    public List<VolunteerAssignment> getAll() throws DataAccessException {
        String sql = SELECT_BASE + "ORDER BY a.assignment_id";
        List<VolunteerAssignment> list = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Could not load assignments.", ex);
        }
    }

    public List<VolunteerAssignment> search(String keyword) throws DataAccessException {
        String sql = SELECT_BASE
                + "WHERE a.assignment_id LIKE ? OR v.full_name LIKE ? "
                + "ORDER BY a.assignment_id";
        String like = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        List<VolunteerAssignment> list = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Assignment search failed.", ex);
        }
    }

    public VolunteerAssignment getById(String assignmentId) throws DataAccessException {
        String sql = SELECT_BASE + "WHERE a.assignment_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, assignmentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not load assignment '" + assignmentId + "'.", ex);
        }
    }

    /** Capacity-checked insert; alias for {@link #insert} that expresses intent. */
    public void schedule(VolunteerAssignment assignment)
            throws ValidationException, DataAccessException {
        insert(assignment);
    }

    public void insert(VolunteerAssignment assignment)
            throws ValidationException, DataAccessException {
        validate(assignment);
        if (getById(assignment.getAssignmentId()) != null) {
            throw new ValidationException(
                    "Assignment ID already exists: " + assignment.getAssignmentId());
        }
        verifyNoDuplicate(assignment, null);
        verifyNoShiftOverlap(assignment, null);
        String locationId = assignment.getLocationId();
        if (locationId != null && !locationId.trim().isEmpty()) {
            verifyCapacity(locationId, null);
        }

        String sql = "INSERT INTO volunteer_assignment "
                + "(assignment_id, volunteer_id, shift_id, role_id, lead_id, location_id) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, assignment.getAssignmentId());
            ps.setString(2, assignment.getVolunteerId());
            ps.setString(3, assignment.getShiftId());
            ps.setString(4, assignment.getRoleId());
            ps.setString(5, assignment.getLeadId());
            ps.setString(6, assignment.getLocationId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Could not schedule the assignment. "
                    + "Verify the referenced volunteer, shift, role and location exist.", ex);
        }
    }

    public void update(VolunteerAssignment assignment)
            throws ValidationException, DataAccessException {
        validate(assignment);
        verifyNoDuplicate(assignment, assignment.getAssignmentId());
        verifyNoShiftOverlap(assignment, assignment.getAssignmentId());
        String locationId = assignment.getLocationId();
        if (locationId != null && !locationId.trim().isEmpty()) {
            verifyCapacity(locationId, assignment.getAssignmentId());
        }
        String sql = "UPDATE volunteer_assignment SET volunteer_id = ?, shift_id = ?, "
                + "role_id = ?, lead_id = ?, location_id = ? WHERE assignment_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, assignment.getVolunteerId());
            ps.setString(2, assignment.getShiftId());
            ps.setString(3, assignment.getRoleId());
            ps.setString(4, assignment.getLeadId());
            ps.setString(5, assignment.getLocationId());
            ps.setString(6, assignment.getAssignmentId());
            if (ps.executeUpdate() == 0) {
                throw new DataAccessException(
                        "No assignment found to update: " + assignment.getAssignmentId());
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not update the assignment.", ex);
        }
    }

    public void delete(String assignmentId) throws DataAccessException {
        String sql = "DELETE FROM volunteer_assignment WHERE assignment_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, assignmentId);
            if (ps.executeUpdate() == 0) {
                throw new DataAccessException("No assignment found to delete: " + assignmentId);
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not delete assignment '" + assignmentId + "'.", ex);
        }
    }

    public int countByLocation(String locationId) throws DataAccessException {
        String sql = "SELECT COUNT(*) AS cnt FROM volunteer_assignment WHERE location_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, locationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("cnt") : 0;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not count assignments for location '"
                    + locationId + "'.", ex);
        }
    }

    /** Verifies that scheduling one more volunteer at the location stays within max_capacity. */
    private void verifyCapacity(String locationId, String excludeAssignmentId)
            throws ValidationException, DataAccessException {
        int capacity;
        String capSql = "SELECT max_capacity FROM location WHERE location_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(capSql)) {
            ps.setString(1, locationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new ValidationException("Location does not exist: " + locationId);
                }
                capacity = rs.getInt("max_capacity");
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not read capacity for location '"
                    + locationId + "'.", ex);
        }

        int current;
        String countSql = excludeAssignmentId == null
                ? "SELECT COUNT(*) AS cnt FROM volunteer_assignment WHERE location_id = ?"
                : "SELECT COUNT(*) AS cnt FROM volunteer_assignment "
                        + "WHERE location_id = ? AND assignment_id <> ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(countSql)) {
            ps.setString(1, locationId);
            if (excludeAssignmentId != null) {
                ps.setString(2, excludeAssignmentId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                current = rs.next() ? rs.getInt("cnt") : 0;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not count assignments for location '"
                    + locationId + "'.", ex);
        }

        if (current >= capacity) {
            throw new ValidationException("Location " + locationId
                    + " is at full capacity (" + current + "/" + capacity
                    + "). Cannot schedule another volunteer here.");
        }
    }

    /** Ensures no other assignment pairs the same volunteer with the same shift and location. */
    private void verifyNoDuplicate(VolunteerAssignment a, String excludeAssignmentId)
            throws ValidationException, DataAccessException {
        String sql = "SELECT COUNT(*) AS cnt FROM volunteer_assignment "
                + "WHERE volunteer_id = ? AND shift_id = ? AND location_id = ?"
                + (excludeAssignmentId == null ? "" : " AND assignment_id <> ?");
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.getVolunteerId());
            ps.setString(2, a.getShiftId());
            ps.setString(3, a.getLocationId());
            if (excludeAssignmentId != null) {
                ps.setString(4, excludeAssignmentId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt("cnt") > 0) {
                    throw new ValidationException(
                            "This volunteer is already assigned to that shift and location. "
                            + "Duplicate scheduling is not allowed.");
                }
            }
        } catch (SQLException ex) {
            throw new DataAccessException(
                    "Could not check for duplicate assignments.", ex);
        }
    }

    /** Ensures the volunteer is not already scheduled for a time-overlapping shift. */
    private void verifyNoShiftOverlap(VolunteerAssignment a, String excludeAssignmentId)
            throws ValidationException, DataAccessException {
        Shift newShift = shiftDAO.getById(a.getShiftId());
        if (newShift == null) {
            return; // unknown shift; the insert/update will surface the FK error
        }

        String sql = "SELECT s.shift_id, s.event_date, s.shift_start_time, s.shift_end_time "
                + "FROM volunteer_assignment a "
                + "JOIN shift s ON a.shift_id = s.shift_id "
                + "WHERE a.volunteer_id = ?"
                + (excludeAssignmentId == null ? "" : " AND a.assignment_id <> ?");
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.getVolunteerId());
            if (excludeAssignmentId != null) {
                ps.setString(2, excludeAssignmentId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    if (ValidationUtil.shiftsOverlap(
                            newShift.getDate(), newShift.getStartTime(), newShift.getEndTime(),
                            rs.getString("event_date"),
                            rs.getString("shift_start_time"),
                            rs.getString("shift_end_time"))) {
                        throw new ValidationException(
                                "This volunteer is already scheduled for shift "
                                + rs.getString("shift_id") + " on "
                                + rs.getString("event_date") + " ("
                                + rs.getString("shift_start_time") + " to "
                                + rs.getString("shift_end_time")
                                + "), which overlaps the selected shift. "
                                + "A volunteer cannot work two shifts at the same time.");
                    }
                }
            }
        } catch (SQLException ex) {
            throw new DataAccessException(
                    "Could not check for overlapping shifts.", ex);
        }
    }

    private void validate(VolunteerAssignment a) throws ValidationException {
        if (a == null) {
            throw new ValidationException("Assignment data is missing.");
        }
        ValidationUtil.requireNonEmpty(a.getAssignmentId(), "Assignment ID");
        ValidationUtil.requireNonEmpty(a.getVolunteerId(), "Volunteer");
        ValidationUtil.requireNonEmpty(a.getShiftId(), "Shift");
        ValidationUtil.requireNonEmpty(a.getRoleId(), "Role");
        ValidationUtil.requireNonEmpty(a.getLocationId(), "Location");
    }

    private VolunteerAssignment mapRow(ResultSet rs) throws SQLException {
        Volunteer volunteer = null;
        if (rs.getString("volunteer_id") != null) {
            volunteer = new Volunteer(
                    rs.getString("volunteer_id"),
                    rs.getString("full_name"),
                    rs.getString("email"),
                    rs.getString("phone"),
                    rs.getString("status"),
                    rs.getString("category"));
        }
        Shift shift = null;
        if (rs.getString("shift_id") != null) {
            shift = new Shift(
                    rs.getString("shift_id"),
                    rs.getString("event_date"),
                    rs.getString("shift_start_time"),
                    rs.getString("shift_end_time"));
        }
        Role role = null;
        if (rs.getString("role_id") != null) {
            role = new Role(
                    rs.getString("role_id"),
                    rs.getString("role_name"),
                    rs.getString("role_description"));
        }
        RoleLead lead = null;
        if (rs.getString("lead_id") != null) {
            lead = new RoleLead(
                    rs.getString("lead_id"),
                    rs.getString("lead_role_id"),
                    rs.getString("lead_name"),
                    rs.getString("lead_email"),
                    rs.getString("lead_phone"));
        }
        Location location = null;
        if (rs.getString("location_id") != null) {
            location = new Location(
                    rs.getString("location_id"),
                    rs.getString("venue_name"),
                    rs.getInt("max_capacity"));
        }
        return new VolunteerAssignment(
                rs.getString("assignment_id"),
                volunteer, shift, role, lead, location);
    }
}
