package model;

/** A volunteer. INHERITANCE: extends {@link Person}, adding status and category. */
public class Volunteer extends Person {

    private String status;
    private String category;

    public Volunteer() {
        super();
    }

    public Volunteer(String id, String fullName, String email, String phone,
                     String status, String category) {
        super(id, fullName, email, phone);
        this.status = status;
        this.category = category;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    @Override
    public String toString() {
        return getId() + " - " + getFullName() + " (" + category + ", " + status + ")";
    }
}
