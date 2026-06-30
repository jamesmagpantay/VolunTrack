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
import model.Meeting;
import util.ValidationUtil;

/** Data-access object for the {@code meeting_details} table. */
public class MeetingDAO {

    private final DatabaseConnection db = DatabaseConnection.getInstance();

    private static final String SELECT =
            "SELECT meeting_id, meeting_date, location_id FROM meeting_details ";

    public List<Meeting> getAll() throws DataAccessException {
        String sql = SELECT + "ORDER BY meeting_id";
        List<Meeting> meetings = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                meetings.add(mapRow(rs));
            }
            return meetings;
        } catch (SQLException ex) {
            throw new DataAccessException("Could not load meetings.", ex);
        }
    }

    public Meeting getById(String meetingId) throws DataAccessException {
        String sql = SELECT + "WHERE meeting_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, meetingId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not load meeting '" + meetingId + "'.", ex);
        }
    }

    public void insert(Meeting meeting) throws ValidationException, DataAccessException {
        validate(meeting);
        if (getById(meeting.getMeetingId()) != null) {
            throw new ValidationException("Meeting ID already exists: " + meeting.getMeetingId());
        }
        String sql = "INSERT INTO meeting_details (meeting_id, meeting_date, location_id) "
                + "VALUES (?, ?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, meeting.getMeetingId());
            ps.setString(2, meeting.getMeetingDate());
            ps.setString(3, meeting.getLocationId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Could not insert meeting. "
                    + "Verify the referenced location exists.", ex);
        }
    }

    public void update(Meeting meeting) throws ValidationException, DataAccessException {
        validate(meeting);
        String sql = "UPDATE meeting_details SET meeting_date = ?, location_id = ? "
                + "WHERE meeting_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, meeting.getMeetingDate());
            ps.setString(2, meeting.getLocationId());
            ps.setString(3, meeting.getMeetingId());
            if (ps.executeUpdate() == 0) {
                throw new DataAccessException("No meeting found to update: " + meeting.getMeetingId());
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not update meeting.", ex);
        }
    }

    public void delete(String meetingId) throws DataAccessException {
        String sql = "DELETE FROM meeting_details WHERE meeting_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, meetingId);
            if (ps.executeUpdate() == 0) {
                throw new DataAccessException("No meeting found to delete: " + meetingId);
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not delete meeting '" + meetingId + "'.", ex);
        }
    }

    private void validate(Meeting meeting) throws ValidationException {
        if (meeting == null) {
            throw new ValidationException("Meeting data is missing.");
        }
        ValidationUtil.requireNonEmpty(meeting.getMeetingId(), "Meeting ID");
        ValidationUtil.requireNonEmpty(meeting.getMeetingDate(), "Meeting date");
    }

    private Meeting mapRow(ResultSet rs) throws SQLException {
        return new Meeting(
                rs.getString("meeting_id"),
                rs.getString("meeting_date"),
                rs.getString("location_id"));
    }
}
