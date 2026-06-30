package model;

/** Maps the {@code meeting_details} table (orientation / briefing sessions). */
public class Meeting {

    private String meetingId;
    private String meetingDate;
    private String locationId;

    public Meeting() {
    }

    public Meeting(String meetingId, String meetingDate, String locationId) {
        this.meetingId = meetingId;
        this.meetingDate = meetingDate;
        this.locationId = locationId;
    }

    public String getMeetingId() {
        return meetingId;
    }

    public void setMeetingId(String meetingId) {
        this.meetingId = meetingId;
    }

    public String getMeetingDate() {
        return meetingDate;
    }

    public void setMeetingDate(String meetingDate) {
        this.meetingDate = meetingDate;
    }

    public String getLocationId() {
        return locationId;
    }

    public void setLocationId(String locationId) {
        this.locationId = locationId;
    }

    @Override
    public String toString() {
        return meetingId + " - " + meetingDate;
    }
}
