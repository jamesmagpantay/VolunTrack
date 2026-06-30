package model;

/** Plain POJO mapping the {@code shift} table. */
public class Shift {

    private String shiftId;
    private String date;
    private String startTime;
    private String endTime;

    public Shift() {
    }

    public Shift(String shiftId, String date, String startTime, String endTime) {
        this.shiftId = shiftId;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public String getShiftId() {
        return shiftId;
    }

    public void setShiftId(String shiftId) {
        this.shiftId = shiftId;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }

    @Override
    public String toString() {
        return shiftId + " - " + date + " (" + startTime + " to " + endTime + ")";
    }
}
