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
import util.ValidationUtil;

/** Data-access object for the {@code location} table. */
public class LocationDAO {

    private final DatabaseConnection db = DatabaseConnection.getInstance();

    public List<Location> getAll() throws DataAccessException {
        String sql = "SELECT location_id, venue_name, max_capacity FROM location ORDER BY location_id";
        List<Location> locations = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                locations.add(mapRow(rs));
            }
            return locations;
        } catch (SQLException ex) {
            throw new DataAccessException("Could not load locations.", ex);
        }
    }

    public Location getById(String locationId) throws DataAccessException {
        String sql = "SELECT location_id, venue_name, max_capacity FROM location WHERE location_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, locationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not load location '" + locationId + "'.", ex);
        }
    }

    public void insert(Location location) throws ValidationException, DataAccessException {
        validate(location);
        if (getById(location.getLocationId()) != null) {
            throw new ValidationException("Location ID already exists: " + location.getLocationId());
        }
        String sql = "INSERT INTO location (location_id, venue_name, max_capacity) VALUES (?, ?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, location.getLocationId());
            ps.setString(2, location.getVenueName());
            ps.setInt(3, location.getMaxCapacity());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Could not insert location.", ex);
        }
    }

    public void update(Location location) throws ValidationException, DataAccessException {
        validate(location);
        String sql = "UPDATE location SET venue_name = ?, max_capacity = ? WHERE location_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, location.getVenueName());
            ps.setInt(2, location.getMaxCapacity());
            ps.setString(3, location.getLocationId());
            if (ps.executeUpdate() == 0) {
                throw new DataAccessException("No location found to update: " + location.getLocationId());
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not update location.", ex);
        }
    }

    public void delete(String locationId) throws DataAccessException {
        String sql = "DELETE FROM location WHERE location_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, locationId);
            if (ps.executeUpdate() == 0) {
                throw new DataAccessException("No location found to delete: " + locationId);
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not delete location '" + locationId + "'.", ex);
        }
    }

    private void validate(Location location) throws ValidationException {
        if (location == null) {
            throw new ValidationException("Location data is missing.");
        }
        ValidationUtil.requireNonEmpty(location.getLocationId(), "Location ID");
        ValidationUtil.requireNonEmpty(location.getVenueName(), "Venue name");
        ValidationUtil.validateCapacity(location.getMaxCapacity(), "Max capacity");
    }

    private Location mapRow(ResultSet rs) throws SQLException {
        return new Location(
                rs.getString("location_id"),
                rs.getString("venue_name"),
                rs.getInt("max_capacity"));
    }
}
