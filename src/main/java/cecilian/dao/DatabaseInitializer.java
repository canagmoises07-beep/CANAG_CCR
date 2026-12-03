package cecilian.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseInitializer {

    public static void initializeDatabase() {

        String usersTable = """
                CREATE TABLE IF NOT EXISTS USERS_TBL (
                    user_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    school_id TEXT NOT NULL UNIQUE,
                    full_name TEXT NOT NULL,
                    username TEXT NOT NULL UNIQUE,
                    password_hash TEXT NOT NULL,
                    role TEXT NOT NULL,
                    department_id INTEGER,
                    status TEXT NOT NULL DEFAULT 'PENDING'
                )
                """;

        String auditTable = """
                CREATE TABLE IF NOT EXISTS AUDIT_LOGS (
                    log_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER,
                    action TEXT NOT NULL,
                    description TEXT,
                    timestamp TEXT DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id)
                        REFERENCES USERS_TBL(user_id)
                )
                """;

        String activityLogsTable = """
                CREATE TABLE IF NOT EXISTS activity_logs (
                    log_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    action_type TEXT NOT NULL,
                    description TEXT,
                    timestamp TEXT DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id)
                        REFERENCES USERS_TBL(user_id)
                )
                """;

        // TABLE 2: DEPARTMENTS_TBL
        String departmentsTable = """
                CREATE TABLE IF NOT EXISTS DEPARTMENTS_TBL (
                    department_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    department_name TEXT NOT NULL UNIQUE,
                    description TEXT,
                    status TEXT NOT NULL DEFAULT 'ACTIVE'
                )
                """;

        // TABLE 3: CLEARANCE_REQUESTS
        String clearanceRequestsTable = """
                CREATE TABLE IF NOT EXISTS CLEARANCE_REQUESTS (
                    clearance_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    student_id INTEGER NOT NULL,
                    request_date TEXT DEFAULT CURRENT_TIMESTAMP,
                    overall_status TEXT NOT NULL DEFAULT 'PENDING',
                    completion_date TEXT,
                    FOREIGN KEY (student_id) REFERENCES USERS_TBL(user_id)
                )
                """;

        // TABLE 4: CLEARANCE_VERIFICATIONS
        String clearanceVerificationsTable = """
                CREATE TABLE IF NOT EXISTS CLEARANCE_VERIFICATIONS (
                    verification_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    clearance_id INTEGER NOT NULL,
                    department_id INTEGER NOT NULL,
                    staff_id INTEGER,
                    verification_status TEXT NOT NULL DEFAULT 'PENDING',
                    remarks TEXT,
                    verification_date TEXT,
                    FOREIGN KEY (clearance_id) REFERENCES CLEARANCE_REQUESTS(clearance_id),
                    FOREIGN KEY (department_id) REFERENCES DEPARTMENTS_TBL(department_id),
                    FOREIGN KEY (staff_id) REFERENCES USERS_TBL(user_id)
                )
                """;

        String seedDepartments = """
                INSERT OR IGNORE INTO DEPARTMENTS_TBL (department_name, description, status) VALUES
                    ('Library', 'Book returns and library obligation check', 'ACTIVE'),
                    ('Registrar', 'Academic records and enrollment clearance', 'ACTIVE'),
                    ('Accounting / Finance', 'Account balance and clearance validation', 'ACTIVE'),
                    ('Dean''s Office', 'College/program clearance sign-off', 'ACTIVE'),
                    ('Student Affairs', 'Student conduct and organization clearance', 'ACTIVE')
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             Statement statement = connection.createStatement()) {

            statement.execute(usersTable);
            statement.execute(auditTable);
            statement.execute(activityLogsTable);
            statement.execute(departmentsTable);
            statement.execute(clearanceRequestsTable);
            statement.execute(clearanceVerificationsTable);
            statement.execute(seedDepartments);

            System.out.println("SQLite database connected!");
            System.out.println("Database tables and clearance modules initialized.");

        } catch (SQLException e) {
            System.out.println("Database error during initialization: " + e.getMessage());
        }
    }
}