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

        // --- NEW CLEARANCE TABLES ---
        String departmentsTable = """
                CREATE TABLE IF NOT EXISTS DEPARTMENTS_TBL (
                    department_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    department_name TEXT NOT NULL UNIQUE
                )
                """;

        String clearanceRequestsTable = """
                CREATE TABLE IF NOT EXISTS CLEARANCE_REQUESTS (
                    request_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    student_id INTEGER NOT NULL,
                    semester TEXT NOT NULL,
                    status TEXT NOT NULL DEFAULT 'PENDING',
                    submitted_at TEXT DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (student_id) REFERENCES USERS_TBL(user_id)
                )
                """;

        String clearanceVerificationsTable = """
                CREATE TABLE IF NOT EXISTS CLEARANCE_VERIFICATIONS (
                    verification_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    request_id INTEGER NOT NULL,
                    department_id INTEGER NOT NULL,
                    teacher_id INTEGER,
                    status TEXT NOT NULL DEFAULT 'PENDING',
                    remarks TEXT,
                    updated_at TEXT DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (request_id) REFERENCES CLEARANCE_REQUESTS(request_id),
                    FOREIGN KEY (department_id) REFERENCES DEPARTMENTS_TBL(department_id),
                    FOREIGN KEY (teacher_id) REFERENCES USERS_TBL(user_id)
                )
                """;

        try (Connection connection =
                     DatabaseConnection.getConnection();
             Statement statement = connection.createStatement()) {

            statement.execute(usersTable);
            statement.execute(auditTable);
            statement.execute(activityLogsTable);
            statement.execute(departmentsTable);
            statement.execute(clearanceRequestsTable);
            statement.execute(clearanceVerificationsTable);

            System.out.println("SQLite database connected!");
            System.out.println("Database tables and clearance modules initialized.");

        } catch (SQLException e) {
            System.out.println(
                    "Database error during initialization: "
                            + e.getMessage()
            );
        }
    }
}