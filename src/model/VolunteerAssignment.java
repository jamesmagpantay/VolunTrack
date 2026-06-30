package model;

/**
 * Maps the {@code volunteer_assignment} table. COMPOSITION: composed of a
 * {@link Volunteer}, {@link Shift}, {@link Role}, {@link RoleLead} and {@link Location}.
 */
public class VolunteerAssignment {

    private String assignmentId;
    private Volunteer volunteer;
    private Shift shift;
    private Role role;
    private RoleLead lead;
    private Location location;

    public VolunteerAssignment() {
    }

    public VolunteerAssignment(String assignmentId, Volunteer volunteer, Shift shift,
                               Role role, RoleLead lead, Location location) {
        this.assignmentId = assignmentId;
        this.volunteer = volunteer;
        this.shift = shift;
        this.role = role;
        this.lead = lead;
        this.location = location;
    }

    public String getAssignmentId() {
        return assignmentId;
    }

    public void setAssignmentId(String assignmentId) {
        this.assignmentId = assignmentId;
    }

    public Volunteer getVolunteer() {
        return volunteer;
    }

    public void setVolunteer(Volunteer volunteer) {
        this.volunteer = volunteer;
    }

    public Shift getShift() {
        return shift;
    }

    public void setShift(Shift shift) {
        this.shift = shift;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public RoleLead getLead() {
        return lead;
    }

    public void setLead(RoleLead lead) {
        this.lead = lead;
    }

    public Location getLocation() {
        return location;
    }

    public void setLocation(Location location) {
        this.location = location;
    }

    public String getVolunteerId() {
        return volunteer == null ? null : volunteer.getId();
    }

    public String getShiftId() {
        return shift == null ? null : shift.getShiftId();
    }

    public String getRoleId() {
        return role == null ? null : role.getRoleId();
    }

    public String getLeadId() {
        return lead == null ? null : lead.getLeadId();
    }

    public String getLocationId() {
        return location == null ? null : location.getLocationId();
    }

    @Override
    public String toString() {
        String vol = volunteer == null ? "?" : volunteer.getFullName();
        String loc = location == null ? "?" : location.getVenueName();
        return assignmentId + " - " + vol + " @ " + loc;
    }
}
