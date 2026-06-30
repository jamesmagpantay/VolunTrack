# Project Specification: Event Volunteer Management System

This document serves as the complete technical blueprint and developer specification for building the **Event Volunteer Management System**. It aligns the school's project requirements with the selected design choices and the normalized volunteer management dataset.

---

## 1. Project Overview & Tech Stack
*   **System Name:** Event Volunteer Management System
*   **Language:** Java (JDK 8 or higher)
*   **User Interface:** Java Swing (`JFrame` / `JPanel` / `JTable` / `JOptionPane` - standard Swing GUI layout)
*   **Database:** MySQL (connected via JDBC Connector/J)
*   **Architecture Pattern:** MVC (Model-View-Controller) / DAO (Data Access Object) to decouple UI layout from database logic.

---

## 2. Database Schema (MySQL)

Based on the 3NF sheets from the normalized event dataset, the database contains the following tables.

### 2.1 Table Structure & DDL

```sql
CREATE DATABASE IF NOT EXISTS event_volunteer_db;
USE event_volunteer_db;

-- 1. Users Table (For Authentication)
CREATE TABLE users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) DEFAULT 'Admin'
);

-- Insert default admin account
INSERT INTO users (username, password, role) VALUES ('admin', 'admin123', 'Admin');

-- 2. Volunteer Table
CREATE TABLE volunteer (
    volunteer_id VARCHAR(20) PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    phone VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'Active',
    category VARCHAR(20) NOT NULL DEFAULT 'Repeater'
);

-- 3. Role Table
CREATE TABLE role (
    role_id VARCHAR(20) PRIMARY KEY,
    role_name VARCHAR(50) NOT NULL,
    role_description TEXT
);

-- 4. Location Table
CREATE TABLE location (
    location_id VARCHAR(20) PRIMARY KEY,
    venue_name VARCHAR(100) NOT NULL,
    max_capacity INT NOT NULL
);

-- 5. Shift Table
CREATE TABLE shift (
    shift_id VARCHAR(20) PRIMARY KEY,
    event_date VARCHAR(30) NOT NULL,
    shift_start_time VARCHAR(20) NOT NULL,
    shift_end_time VARCHAR(20) NOT NULL
);

-- 6. Role Lead Table (lead/supervisor per role)
CREATE TABLE role_lead (
    lead_id VARCHAR(20) PRIMARY KEY,
    role_id VARCHAR(20),
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100),
    phone VARCHAR(20),
    FOREIGN KEY (role_id) REFERENCES role(role_id) ON DELETE SET NULL
);

-- 7. Meeting Details Table (orientation / briefing dates)
CREATE TABLE meeting_details (
    meeting_id VARCHAR(20) PRIMARY KEY,
    meeting_date VARCHAR(30) NOT NULL,
    location_id VARCHAR(20),
    FOREIGN KEY (location_id) REFERENCES location(location_id) ON DELETE SET NULL
);

-- 8. Volunteer Assignment Table
CREATE TABLE volunteer_assignment (
    assignment_id VARCHAR(20) PRIMARY KEY,
    volunteer_id VARCHAR(20),
    shift_id VARCHAR(20),
    role_id VARCHAR(20),
    lead_id VARCHAR(20),
    location_id VARCHAR(20),
    FOREIGN KEY (volunteer_id) REFERENCES volunteer(volunteer_id) ON DELETE CASCADE,
    FOREIGN KEY (shift_id) REFERENCES shift(shift_id) ON DELETE SET NULL,
    FOREIGN KEY (role_id) REFERENCES role(role_id) ON DELETE SET NULL,
    FOREIGN KEY (lead_id) REFERENCES role_lead(lead_id) ON DELETE SET NULL,
    FOREIGN KEY (location_id) REFERENCES location(location_id) ON DELETE SET NULL
);
```

---

## 3. Required Object-Oriented Programming (OOP) Design

To fulfill the final project constraints, the code must implement the following OOP principles and minimum class requirements (minimum 5 classes):

### 3.1 Class Blueprint

```mermaid
classDiagram
    class DatabaseConnection {
        +getConnection() Connection
    }
    class Person {
        <<abstract>>
        -String id
        -String name
        -String email
        -String phone
        +getId() String
        +getName() String
    }
    class Volunteer {
        -String status
        -String category
        +getStatus() String
        +getCategory() String
    }
    class Role {
        -String roleId
        -String roleName
        -String description
    }
    class Location {
        -String locationId
        -String venueName
        -int maxCapacity
    }
    class Shift {
        -String shiftId
        -String date
        -String startTime
        -String endTime
    }
    class VolunteerAssignment {
        -String assignmentId
        -Volunteer volunteer
        -Shift shift
        -Role role
        -Location location
    }

    Person <|-- Volunteer
    VolunteerAssignment --> Volunteer
    VolunteerAssignment --> Shift
    VolunteerAssignment --> Role
    VolunteerAssignment --> Location
```

1.  **Abstraction:** Use an abstract base class `Person` containing common fields (`id`, `fullName`, `email`, `phone`) and abstract methods if needed.
2.  **Inheritance:** Make `Volunteer` inherit from `Person`, adding fields like `status` and `category`.
3.  **Encapsulation:** Ensure all fields in model classes are `private`, accessible only via `getters` and `setters`.
4.  **Polymorphism:** Method overriding (e.g., overriding `toString()` or custom display methods inside subclass models).
5.  **Exception Handling:** Database and file operations must be enclosed inside robust `try-catch` blocks, using specific exceptions like `SQLException` and custom application exceptions.

---

## 4. UI/UX Frame Structure (Java Swing - Option B)

The application will use a standard, well-designed **`JFrame` workspace** consisting of:

### 4.1 Window Layout
*   **Window Size:** Recommended 1024x600 pixels.
*   **Sidebar Navigation (Left Panel):**
    *   Buttons to switch views: "Dashboard", "Volunteers", "Shifts", "Assignments", "Reports".
    *   "Logout" button at the bottom of the sidebar.
*   **Content Panel (Right Panel):** Uses `CardLayout` to swap panels dynamically when clicking sidebar buttons.
*   **Interaction Modals:** Use `JOptionPane` for dialog actions (confirming deletes, error popups, login alerts).

### 4.2 Screens & Components
1.  **Login Frame:** A standalone window centered on the screen. It has input fields for username and password, login button, and standard error labels.
2.  **Main Frame (The Dashboard container):**
    *   **Dashboard View:** Visual summary cards showing stats (e.g., Total Volunteers, Active Shifts, Capacity Statuses).
    *   **Volunteers Panel:** A split pane or table-heavy view showing list of volunteers in a `JTable`, search bar, and action buttons (Add, Update, Delete).
    *   **Shifts Panel:** Table of shifts with add/update options.
    *   **Assignments Panel:** Combines dropdown select lists (`JComboBox`) for Volunteer ID, Shift ID, Role ID, and Location ID to facilitate assignments.
    *   **Reports Panel:** Displays text summaries and aggregate lists (e.g., listing volunteers assigned per venue) inside scrollable lists or formatted text areas.

---

## 5. System Features & CRUD Requirements

1.  **Login Module:**
    *   Validate user input against the `users` table.
    *   Display `JOptionPane.showMessageDialog` for invalid credentials.
2.  **Add Record Module:**
    *   Forms for adding Volunteers, Shifts, and Assignments.
    *   **Input Validation:** Required check (ensure fields aren't empty), format checking (valid email, numeric capacities).
3.  **View Records Module:**
    *   Use `JTable` paired with `JScrollPane`.
    *   Retrieve records from the database using SQL SELECT queries and bind them into a table model (`DefaultTableModel`).
4.  **Search Record Module:**
    *   Allow search filters (by Name, ID, or Date).
    *   Highlight matches, or show a popup if no match is found.
5.  **Update Record Module:**
    *   Verify the selected record exists (pull details from double-clicking a table row or entering an ID).
    *   Perform SQL UPDATE and refresh the UI table.
6.  **Delete Record Module:**
    *   Show confirmation dialog: `JOptionPane.showConfirmDialog(null, "Are you sure you want to delete?", ...)`.
    *   Execute SQL DELETE if confirmed.
7.  **Report Generation Module:**
    *   Provide query-based summaries. E.g., showing a breakdown of how many repeating vs. new volunteers are registered, or venue capacities.

---

## 6. Guidelines for the Backend Agent (Data Access & Logic)

*   **Database Utility:** Create a singleton class `DatabaseConnection` using JDBC. Ensure the driver (`com.mysql.cj.jdbc.Driver`) is properly loaded.
*   **Parameterized Queries:** **NEVER** concatenate strings to build SQL queries. Always use `PreparedStatement` to prevent SQL Injection.
*   **Resource Management:** Use try-with-resources blocks to automatically close `Connection`, `PreparedStatement`, and `ResultSet` instances.
*   **DAO Pattern:** Group DB actions into individual DAO classes:
    *   `VolunteerDAO.java` (methods: `getAll()`, `getById()`, `insert()`, `update()`, `delete()`)
    *   `AssignmentDAO.java` (methods to schedule volunteers, verify capacity limits)
*   **Data Validation:** Return meaningful validation errors (e.g. "Email format is invalid", "Volunteer ID already exists") from the backend methods to the UI layer.

---

## 7. Guidelines for the Frontend Agent (Swing & Interaction)

*   **Standard Component Setup:** Use core layout managers (`BorderLayout`, `GridLayout`, `FlowLayout`, and nested containers). Do not use absolute positioning (`null` layout) unless strictly required for custom overlay designs, to ensure clean resize behavior.
*   **Dynamic Data Sync:** Ensure tables refresh automatically after any Add, Update, or Delete operation is saved.
*   **Modal Usage:** Use standard Swing inputs like `JComboBox` populated directly from the database (e.g., matching actual `Role` IDs and `Location` IDs) to avoid human typing mistakes.
*   **Exception Popups:** Catch exceptions bubbles from the backend DAO layer and format them into readable popups for the user instead of letting the application crash or output silently to the console.
