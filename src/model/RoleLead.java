package model;

/** The lead (supervisor) responsible for a {@link Role}. INHERITANCE: extends {@link Person}. */
public class RoleLead extends Person {

    private String roleId;

    public RoleLead() {
        super();
    }

    public RoleLead(String leadId, String roleId, String fullName,
                    String email, String phone) {
        super(leadId, fullName, email, phone);
        this.roleId = roleId;
    }

    public String getLeadId() {
        return getId();
    }

    public void setLeadId(String leadId) {
        setId(leadId);
    }

    public String getRoleId() {
        return roleId;
    }

    public void setRoleId(String roleId) {
        this.roleId = roleId;
    }

    @Override
    public String toString() {
        return getFullName() + " (" + getId() + ")";
    }
}
