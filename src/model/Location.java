package model;

/** Plain POJO mapping the {@code location} table. */
public class Location {

    private String locationId;
    private String venueName;
    private int maxCapacity;

    public Location() {
    }

    public Location(String locationId, String venueName, int maxCapacity) {
        this.locationId = locationId;
        this.venueName = venueName;
        this.maxCapacity = maxCapacity;
    }

    public String getLocationId() {
        return locationId;
    }

    public void setLocationId(String locationId) {
        this.locationId = locationId;
    }

    public String getVenueName() {
        return venueName;
    }

    public void setVenueName(String venueName) {
        this.venueName = venueName;
    }

    public int getMaxCapacity() {
        return maxCapacity;
    }

    public void setMaxCapacity(int maxCapacity) {
        this.maxCapacity = maxCapacity;
    }

    @Override
    public String toString() {
        return locationId + " - " + venueName + " (cap " + maxCapacity + ")";
    }
}
