package util;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.regex.Pattern;

import exception.ValidationException;

public final class ValidationUtil {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private static final Pattern ASSIGNMENT_ID_PATTERN =
            Pattern.compile("^ASN-\\d{3}$");

    private static final Pattern SHIFT_ID_PATTERN =
            Pattern.compile("^SHF-\\d{3}$");

    private static final Pattern LEAD_ID_PATTERN =
            Pattern.compile("^LED-\\d{3}$");

    private static final Pattern VOLUNTEER_ID_PATTERN =
            Pattern.compile("^\\d{8}$");

    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^09\\d{9}$");

    private static final Pattern FULL_NAME_PATTERN =
            Pattern.compile("^[A-Za-z][A-Za-z .'-]*$");

    private static final DateTimeFormatter EVENT_DATE_FORMAT =
            DateTimeFormatter.ofPattern("MMMM d", Locale.ENGLISH);

    private static final DateTimeFormatter SHIFT_TIME_FORMAT =
            DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

    private ValidationUtil() {
    }

    public static void requireNonEmpty(String value, String fieldName) throws ValidationException {
        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException(fieldName + " is required.");
        }
    }

    public static void validateAssignmentId(String id) throws ValidationException {
        requireNonEmpty(id, "Assignment ID");
        if (!ASSIGNMENT_ID_PATTERN.matcher(id.trim()).matches()) {
            throw new ValidationException(
                    "Assignment ID must be in the format ASN-### (e.g. ASN-001).");
        }
    }

    public static void validateVolunteerId(String id) throws ValidationException {
        requireNonEmpty(id, "Volunteer ID");
        if (!VOLUNTEER_ID_PATTERN.matcher(id.trim()).matches()) {
            throw new ValidationException(
                    "Volunteer ID has an invalid format. Use 8 digits (e.g. 10009302).");
        }
    }

    public static void validateFullName(String name) throws ValidationException {
        requireNonEmpty(name, "Full name");
        if (!FULL_NAME_PATTERN.matcher(name.trim()).matches()) {
            throw new ValidationException(
                    "Full name has an invalid format. Use letters only (e.g. Jorge Camama).");
        }
    }

    public static void validatePhone(String phone) throws ValidationException {
        requireNonEmpty(phone, "Phone");
        if (!PHONE_PATTERN.matcher(phone.trim()).matches()) {
            throw new ValidationException(
                    "Phone has an invalid format. Use 11 digits starting with 09 "
                    + "(e.g. 09156390467).");
        }
    }

    public static void validateEmail(String email) throws ValidationException {
        requireNonEmpty(email, "Email");
        if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new ValidationException("Email format is invalid.");
        }
    }

    public static void validateShiftId(String id) throws ValidationException {
        requireNonEmpty(id, "Shift ID");
        if (!SHIFT_ID_PATTERN.matcher(id.trim()).matches()) {
            throw new ValidationException(
                    "Shift ID has an invalid format. Use SHF-### (e.g. SHF-001).");
        }
    }

    public static void validateLeadId(String id) throws ValidationException {
        requireNonEmpty(id, "Lead ID");
        if (!LEAD_ID_PATTERN.matcher(id.trim()).matches()) {
            throw new ValidationException(
                    "Lead ID must be in the format LED-### (e.g. LED-001).");
        }
    }

    public static String validateEventDate(String value) throws ValidationException {
        requireNonEmpty(value, "Event date");
        try {
            // Pattern has no year, so resolve against the current year.
            LocalDate date = LocalDate.parse(
                    value.trim() + " " + Year.now().getValue(),
                    DateTimeFormatter.ofPattern("MMMM d yyyy", Locale.ENGLISH));
            return date.format(EVENT_DATE_FORMAT);
        } catch (DateTimeParseException ex) {
            throw new ValidationException(
                    "Event date has an invalid format. Use \"Month Day\" (e.g. April 9).");
        }
    }

    public static String validateShiftTime(String value, String fieldName)
            throws ValidationException {
        requireNonEmpty(value, fieldName);
        try {
            LocalTime time = LocalTime.parse(value.trim().toUpperCase(Locale.ENGLISH),
                    SHIFT_TIME_FORMAT);
            return time.format(SHIFT_TIME_FORMAT);
        } catch (DateTimeParseException ex) {
            throw new ValidationException(
                    fieldName + " has an invalid format. Use \"hh:mm AM/PM\" (e.g. 07:30 PM).");
        }
    }

    /**
     * Whether two shifts on the same event date overlap in time. A shift whose
     * end is not strictly after its start is treated as running past midnight.
     * Different dates never overlap; back-to-back shifts are not overlapping.
     */
    public static boolean shiftsOverlap(String dateA, String startA, String endA,
                                        String dateB, String startB, String endB)
            throws ValidationException {
        if (dateA == null || dateB == null
                || !dateA.trim().equalsIgnoreCase(dateB.trim())) {
            return false;
        }
        int startMinA = toMinutes(startA, "Start time");
        int endMinA = toMinutes(endA, "End time");
        int startMinB = toMinutes(startB, "Start time");
        int endMinB = toMinutes(endB, "End time");
        // Overnight shifts wrap past midnight; push the end into the next day.
        if (endMinA <= startMinA) {
            endMinA += 24 * 60;
        }
        if (endMinB <= startMinB) {
            endMinB += 24 * 60;
        }
        return startMinA < endMinB && startMinB < endMinA;
    }

    private static int toMinutes(String value, String fieldName) throws ValidationException {
        requireNonEmpty(value, fieldName);
        try {
            LocalTime time = LocalTime.parse(value.trim().toUpperCase(Locale.ENGLISH),
                    SHIFT_TIME_FORMAT);
            return time.getHour() * 60 + time.getMinute();
        } catch (DateTimeParseException ex) {
            throw new ValidationException(
                    fieldName + " has an invalid format. Use \"hh:mm AM/PM\" (e.g. 07:30 PM).");
        }
    }

    public static int validateCapacity(String value, String fieldName) throws ValidationException {
        requireNonEmpty(value, fieldName);
        final int parsed;
        try {
            parsed = Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            throw new ValidationException(fieldName + " must be a valid number.");
        }
        if (parsed < 0) {
            throw new ValidationException(fieldName + " cannot be negative.");
        }
        return parsed;
    }

    public static void validateCapacity(int value, String fieldName) throws ValidationException {
        if (value < 0) {
            throw new ValidationException(fieldName + " cannot be negative.");
        }
    }
}
