# Event Volunteer Management System

A Java Swing + MySQL desktop application for managing event volunteers, shifts,
and assignments. Built with the **MVC / DAO** pattern: a Swing UI layer talking
to a JDBC data-access layer through DAO classes, with parameterized queries and
custom exceptions.

---

## Features

- **Login** against the `users` table (default `admin` / `admin123`)
- **Dashboard** with live summary cards (volunteers, active shifts, capacity)
- **Volunteers** — search + Add / Update / Delete
- **Shifts** — Add / Update / Delete
- **Assignments** — DB-backed dropdowns + capacity-checked scheduling
- **Reports** — aggregate summaries (repeating vs. new volunteers, venue use)

---

## Prerequisites

| Requirement | Notes |
|-------------|-------|
| **JDK 8+** | Verified with JDK 24. `java` / `javac` on the PATH. |
| **MySQL Server 8.x** | Running locally on `localhost:3306`. |
| **MySQL Connector/J** | JDBC driver jar — **not** bundled; see step 1. |

---

## ⭐ Easiest way — just double-click `Run.bat`

On Windows you don't have to type anything:

1. Make sure **Java (JDK 8+)** and **MySQL Server** are installed and MySQL is running.
2. Double-click **`Run.bat`** in this folder.
3. The **first time only**, it asks for your MySQL username/password (typing is
   hidden). It then automatically downloads the driver, creates and fills the
   database, compiles the code, and opens the app.
4. Log in with **`admin` / `admin123`**.

Every time after that, double-clicking `Run.bat` just compiles and launches —
no questions asked. (To re-do the database setup from scratch, delete the
`db.properties` file and run it again.)

The manual steps below do the exact same thing by hand, if you prefer.

---

## Setup — Step by Step (Windows)

Follow these in order. Each step says exactly what to type and what you should
see. Commands are written for **PowerShell** (the default Windows terminal).

### Step 0 — Open a terminal in the project folder

1. Open the **`OOP Project`** folder in File Explorer.
2. Click the address bar, type `powershell`, and press **Enter**.
3. A blue terminal window opens, already pointing at this folder. Run every
   command below in this same window.

To confirm you're in the right place, type:

```powershell
ls
```

You should see `README.md`, `schema.sql`, `seed.sql`, and the `src` folder.

---

### Step 1 — Check Java is installed

Type:

```powershell
java -version
```

- ✅ If you see something like `java version "24..."` (any number 8 or higher), you're good.
- ❌ If you see *"not recognized"*, install the JDK from
  https://www.oracle.com/java/technologies/downloads/ , then close and reopen
  PowerShell and try again.

---

### Step 2 — Download the MySQL driver (one file)

The app needs one extra file to talk to MySQL. Copy-paste this whole block and
press **Enter** — it creates a `lib` folder and downloads the driver into it:

```powershell
mkdir lib -Force
curl.exe -L -o "lib/mysql-connector-j-8.4.0.jar" "https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.4.0/mysql-connector-j-8.4.0.jar"
```

✅ Check it worked:

```powershell
ls lib
```

You should see `mysql-connector-j-8.4.0.jar` (about 2.5 MB).

---

### Step 3 — Create the database and load sample data

This uses the MySQL program. On Windows it's usually here:
`C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe`

Run these two commands one at a time. After each, it will **ask for your MySQL
root password** — type it and press Enter (the password stays invisible as you type).

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p < schema.sql
```

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p event_volunteer_db < seed.sql
```

✅ Check it worked (enter your password once more):

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p event_volunteer_db -e "SHOW TABLES;"
```

You should see a list of 7 tables (`location`, `role`, `shift`, `users`, etc.).

> If `mysql.exe` isn't at that path, search the Start menu for "MySQL" to find
> your version number, and replace `8.0` in the path above to match.

---

### Step 4 — Tell the app your MySQL password

1. Open the file **`src/db/DatabaseConnection.java`** in any text editor.
2. Find this line near the top:

   ```java
   private static final String PASSWORD = "password";
   ```

3. Change `"password"` to **your** MySQL root password (keep the quotes).
   If your MySQL username isn't `root`, also change the `USER` line above it.
4. Save the file.

> ⚠️ This password is stored as plain text in the source file. Don't push a real
> password to a public GitHub repo — use a throwaway local password.

---

### Step 5 — Compile the code

This turns the `.java` source files into a runnable program inside a new `out`
folder:

```powershell
javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
```

✅ If it finishes with **no red error text**, it worked. (A blank line means success.)

---

### Step 6 — Run the app

```powershell
java -cp "out;lib/mysql-connector-j-8.4.0.jar" Main
```

✅ A **login window** appears. Log in with:

- **Username:** `admin`
- **Password:** `admin123`

That's it — you're in. 🎉

---

### Running it again later

You only do Steps 2–5 once. After that, to start the app just open PowerShell in
the project folder and run **Step 6**. If you change any `.java` file, re-run
**Step 5** (compile) first.

> **On Mac or Linux?** The steps are identical except: use a normal terminal,
> run `mysql -u root -p < schema.sql`, compile with
> `javac -d out $(find src -name "*.java")`, and in Step 6 swap the `;` for a
> `:` → `java -cp "out:lib/mysql-connector-j-8.4.0.jar" Main`.

---

## Project structure

```
OOP Project/
├── README.md                 # this file
├── project_specification.md  # full design spec
├── BACKEND_README.md          # data/logic layer docs + DAO contract
├── FRONTEND_README.md         # Swing UI layer docs
├── schema.sql                 # database DDL  (run first)
├── seed.sql                   # sample data   (run second)
├── lib/                       # MySQL Connector/J jar (gitignored)
├── out/                       # compiled .class files (gitignored)
└── src/
    ├── Main.java              # entry point — launches LoginFrame on the EDT
    ├── model/                 # Person (abstract), Volunteer, RoleLead, Role, Location,
    │                          # Shift, VolunteerAssignment, User, Meeting
    ├── db/                    # DatabaseConnection (singleton JDBC factory)
    ├── dao/                   # UserDAO, VolunteerDAO, RoleDAO, RoleLeadDAO, LocationDAO,
    │                          # ShiftDAO, MeetingDAO, AssignmentDAO
    ├── util/                  # ValidationUtil
    ├── exception/             # ValidationException, DataAccessException
    └── view/                  # Swing UI (frames + panels)
```

---

## Troubleshooting

| Symptom | Fix |
|---------|-----|
| `No suitable driver` at runtime | Connector/J jar missing from `-cp`, or MySQL not running. |
| `Access denied for user` | Wrong `USER`/`PASSWORD` in `DatabaseConnection.java`. |
| `Invalid username or password.` | Use the seeded `admin` / `admin123`, or run `seed.sql`. |
| Empty tables | Run `seed.sql`. |
