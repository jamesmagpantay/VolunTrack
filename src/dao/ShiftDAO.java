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
import model.Shift;
import util.ValidationUtil;

/** Data-access object for the {@code shift} table. */
public class ShiftDAO {

    private final DatabaseConnection db = DatabaseConnection.getInstance();

    public List<Shift> getAll() throws DataAccessException {
        String sql = "SELECT shift_id, event_date, shift_start_time, shift_end_time "
                + "FROM shift ORDER BY shift_id";
        List<Shift> shifts = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                shifts.add(mapRow(rs));
            }
            return shifts;
        } catch (SQLException ex) {
            throw new DataAccessException("Could not load shifts.", ex);
        }
    }

    public Shift getById(String shiftId) throws DataAccessException {
        String sql = "SELECT shift_id, event_date, shift_start_time, shift_end_time "
                + "FROM shift WHERE shift_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, shiftId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not load shift '" + shiftId + "'.", ex);
        }
    }

    public void insert(Shift shift) throws ValidationException, DataAccessException {
        validate(shift);
        if (getById(shift.getShiftId()) != null) {
            throw new ValidationException("Shift ID already exists: " + shift.getShiftId());
        }
        String sql = "INSERT INTO shift (shift_id, event_date, shift_start_time, shift_end_time) "
                + "VALUES (?, ?, ?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, shift.getShiftId());
            ps.setString(2, shift.getDate());
            ps.setString(3, shift.getStartTime());
            ps.setString(4, shift.getEndTime());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Could not insert shift.", ex);
        }
    }

    public void update(Shift shift) throws ValidationException, DataAccessException {
        validate(shift);
        String sql = "UPDATE shift SET event_date = ?, shift_start_time = ?, shift_end_time = ? "
                + "WHERE shift_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, shift.getDate());
            ps.setString(2, shift.getStartTime());
            ps.setString(3, shift.getEndTime());
            ps.setString(4, shift.getShiftId());
            if (ps.executeUpdate() == 0) {
                throw new DataAccessException("No shift found to update: " + shift.getShiftId());
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not update shift.", ex);
        }
    }

    public void delete(String shiftId) throws DataAccessException {
        String sql = "DELETE FROM shift WHERE shift_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, shiftId);
            if (ps.executeUpdate() == 0) {
                throw new DataAccessException("No shift found to delete: " + shiftId);
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not delete shift '" + shiftId + "'.", ex);
        }
    }

    private void validate(Shift shift) throws ValidationException {
        if (shift == null) {
            throw new ValidationException("Shift data is missing.");
        }
        ValidationUtil.requireNonEmpty(shift.getShiftId(), "Shift ID");
        ValidationUtil.requireNonEmpty(shift.getDate(), "Event date");
        ValidationUtil.requireNonEmpty(shift.getStartTime(), "Start time");
        ValidationUtil.requireNonEmpty(shift.getEndTime(), "End time");
    }

    private Shift mapRow(ResultSet rs) throws SQLException {
        return new Shift(
                rs.getString("shift_id"),
                rs.getString("event_date"),
                rs.getString("shift_start_time"),
                rs.getString("shift_end_time"));
    }
}
