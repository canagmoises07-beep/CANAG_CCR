package cecilian.dao;

import cecilian.model.ClearanceRequest;
import cecilian.model.ClearanceVerification;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ClearanceDAO {

    // READ: Available Departments (id -> name)
    public Map<Integer, String> getAllDepartments() throws SQLException {
        Map<Integer, String> departments = new LinkedHashMap<>();
        String sql = "SELECT department_id, department_name FROM DEPARTMENTS_TBL ORDER BY department_id";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                departments.put(rs.getInt("department_id"), rs.getString("department_name"));
            }
        }
        return departments;
    }

    // UPDATE: Assign or clear department_id for a user (e.g., Teacher / Department Staff)
    public boolean assignDepartmentToUser(int userId, Integer departmentId) throws SQLException {
        String sql = "UPDATE USERS_TBL SET department_id = ? WHERE user_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {
            if (departmentId == null) {
                stmt.setNull(1, Types.INTEGER);
            } else {
                stmt.setInt(1, departmentId);
            }
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        }
    }

    // CREATE: Submit Clearance Request & generate departmental verification rows
    public int createClearanceRequest(int studentId) throws SQLException {
        String insertRequestSql = """
                INSERT INTO CLEARANCE_REQUESTS (student_id, overall_status)
                VALUES (?, 'PENDING')
                """;

        String selectDeptsSql = """
                SELECT department_id FROM DEPARTMENTS_TBL
                WHERE UPPER(status) = 'ACTIVE'
                ORDER BY department_id
                """;

        String insertVerificationSql = """
                INSERT INTO CLEARANCE_VERIFICATIONS (clearance_id, department_id, verification_status)
                VALUES (?, ?, 'PENDING')
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                int generatedClearanceId;

                try (PreparedStatement reqStmt = connection.prepareStatement(
                        insertRequestSql, Statement.RETURN_GENERATED_KEYS)) {
                    reqStmt.setInt(1, studentId);
                    int affected = reqStmt.executeUpdate();
                    if (affected == 0) {
                        connection.rollback();
                        return -1;
                    }

                    try (ResultSet keys = reqStmt.getGeneratedKeys()) {
                        if (keys.next()) {
                            generatedClearanceId = keys.getInt(1);
                        } else {
                            connection.rollback();
                            return -1;
                        }
                    }
                }

                List<Integer> departmentIds = new ArrayList<>();
                try (PreparedStatement deptStmt = connection.prepareStatement(selectDeptsSql);
                     ResultSet rs = deptStmt.executeQuery()) {
                    while (rs.next()) {
                        departmentIds.add(rs.getInt("department_id"));
                    }
                }

                try (PreparedStatement verStmt = connection.prepareStatement(insertVerificationSql)) {
                    for (Integer deptId : departmentIds) {
                        verStmt.setInt(1, generatedClearanceId);
                        verStmt.setInt(2, deptId);
                        verStmt.addBatch();
                    }
                    verStmt.executeBatch();
                }

                connection.commit();
                return generatedClearanceId;

            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    // READ: View Personal Clearance Requests
    public List<ClearanceRequest> getRequestsByStudentId(int studentId) throws SQLException {
        List<ClearanceRequest> list = new ArrayList<>();
        String sql = """
                SELECT clearance_id, student_id, request_date, overall_status, completion_date
                FROM CLEARANCE_REQUESTS
                WHERE student_id = ?
                ORDER BY clearance_id DESC
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, studentId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new ClearanceRequest(
                            rs.getInt("clearance_id"),
                            rs.getInt("student_id"),
                            rs.getString("request_date"),
                            rs.getString("overall_status"),
                            rs.getString("completion_date")
                    ));
                }
            }
        }
        return list;
    }

    // READ: Departmental verifications for a specific clearance request
    public List<ClearanceVerification> getVerificationsByClearanceId(int clearanceId) throws SQLException {
        List<ClearanceVerification> list = new ArrayList<>();
        String sql = """
                SELECT v.verification_id, v.clearance_id, v.department_id,
                       d.department_name, v.staff_id, v.verification_status,
                       v.remarks, v.verification_date
                FROM CLEARANCE_VERIFICATIONS v
                JOIN DEPARTMENTS_TBL d ON v.department_id = d.department_id
                WHERE v.clearance_id = ?
                ORDER BY d.department_id
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, clearanceId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Object staffObj = rs.getObject("staff_id");
                    Integer staffId = staffObj == null ? null : ((Number) staffObj).intValue();

                    list.add(new ClearanceVerification(
                            rs.getInt("verification_id"),
                            rs.getInt("clearance_id"),
                            rs.getInt("department_id"),
                            rs.getString("department_name"),
                            staffId,
                            rs.getString("verification_status"),
                            rs.getString("remarks"),
                            rs.getString("verification_date")
                    ));
                }
            }
        }
        return list;
    }

    // READ: Assigned / Pending verifications strictly for the staff member's department
    public List<ClearanceVerification> getPendingVerificationsForStaff(Integer departmentId) throws SQLException {
        List<ClearanceVerification> list = new ArrayList<>();
        if (departmentId == null || departmentId <= 0) {
            return list;
        }

        String sql = """
                SELECT v.verification_id, v.clearance_id, v.department_id,
                       d.department_name, v.staff_id, v.verification_status,
                       v.remarks, v.verification_date
                FROM CLEARANCE_VERIFICATIONS v
                JOIN DEPARTMENTS_TBL d ON v.department_id = d.department_id
                JOIN CLEARANCE_REQUESTS cr ON v.clearance_id = cr.clearance_id
                WHERE cr.overall_status != 'CANCELLED'
                  AND v.verification_status != 'VERIFIED'
                  AND v.department_id = ?
                ORDER BY v.verification_id ASC
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, departmentId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Object staffObj = rs.getObject("staff_id");
                    Integer staffId = staffObj == null ? null : ((Number) staffObj).intValue();

                    list.add(new ClearanceVerification(
                            rs.getInt("verification_id"),
                            rs.getInt("clearance_id"),
                            rs.getInt("department_id"),
                            rs.getString("department_name"),
                            staffId,
                            rs.getString("verification_status"),
                            rs.getString("remarks"),
                            rs.getString("verification_date")
                    ));
                }
            }
        }
        return list;
    }

    // CREATE / UPDATE: Record or update a departmental verification enforcing staff department ownership
    public boolean recordOrUpdateVerification(
            int verificationId,
            int staffId,
            Integer staffDepartmentId,
            String newStatus,
            String remarks) throws SQLException {

        if (staffDepartmentId == null || staffDepartmentId <= 0) {
            return false;
        }

        String normalizedStatus = newStatus.trim().toUpperCase();
        String findVerSql = """
                SELECT clearance_id, department_id
                FROM CLEARANCE_VERIFICATIONS
                WHERE verification_id = ?
                """;

        String updateVerSql = """
                UPDATE CLEARANCE_VERIFICATIONS
                SET staff_id = ?,
                    verification_status = ?,
                    remarks = ?,
                    verification_date = CURRENT_TIMESTAMP
                WHERE verification_id = ? AND department_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                int clearanceId;
                int targetDepartmentId;

                try (PreparedStatement findStmt = connection.prepareStatement(findVerSql)) {
                    findStmt.setInt(1, verificationId);
                    try (ResultSet rs = findStmt.executeQuery()) {
                        if (!rs.next()) {
                            connection.rollback();
                            return false;
                        }
                        clearanceId = rs.getInt("clearance_id");
                        targetDepartmentId = rs.getInt("department_id");
                    }
                }

                if (targetDepartmentId != staffDepartmentId) {
                    connection.rollback();
                    return false;
                }

                try (PreparedStatement updStmt = connection.prepareStatement(updateVerSql)) {
                    updStmt.setInt(1, staffId);
                    updStmt.setString(2, normalizedStatus);
                    updStmt.setString(3, (remarks == null || remarks.isBlank()) ? null : remarks.trim());
                    updStmt.setInt(4, verificationId);
                    updStmt.setInt(5, staffDepartmentId);

                    if (updStmt.executeUpdate() == 0) {
                        connection.rollback();
                        return false;
                    }
                }

                recalculateOverallStatus(connection, clearanceId);
                connection.commit();
                return true;

            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    // DELETE (Logical / Cancellation): Cancel a student's clearance request if not already CLEARED
    public boolean cancelClearanceRequest(int clearanceId, int studentId) throws SQLException {
        String checkSql = """
                SELECT overall_status FROM CLEARANCE_REQUESTS
                WHERE clearance_id = ? AND student_id = ?
                """;

        String cancelSql = """
                UPDATE CLEARANCE_REQUESTS
                SET overall_status = 'CANCELLED',
                    completion_date = NULL
                WHERE clearance_id = ? AND student_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            try (PreparedStatement checkStmt = connection.prepareStatement(checkSql)) {
                checkStmt.setInt(1, clearanceId);
                checkStmt.setInt(2, studentId);
                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (!rs.next()) {
                        return false;
                    }
                    String currentStatus = rs.getString("overall_status");
                    if ("CLEARED".equalsIgnoreCase(currentStatus) || "CANCELLED".equalsIgnoreCase(currentStatus)) {
                        return false;
                    }
                }
            }

            try (PreparedStatement cancelStmt = connection.prepareStatement(cancelSql)) {
                cancelStmt.setInt(1, clearanceId);
                cancelStmt.setInt(2, studentId);
                return cancelStmt.executeUpdate() > 0;
            }
        }
    }

    private void recalculateOverallStatus(Connection connection, int clearanceId) throws SQLException {
        String statusQuery = """
                SELECT verification_status FROM CLEARANCE_VERIFICATIONS WHERE clearance_id = ?
                """;

        int total = 0;
        int verified = 0;
        int nonPending = 0;

        try (PreparedStatement stmt = connection.prepareStatement(statusQuery)) {
            stmt.setInt(1, clearanceId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    total++;
                    String vStatus = rs.getString("verification_status");
                    if ("VERIFIED".equalsIgnoreCase(vStatus)) {
                        verified++;
                    }
                    if (!"PENDING".equalsIgnoreCase(vStatus)) {
                        nonPending++;
                    }
                }
            }
        }

        String nextOverall;
        boolean setCompleted;

        if (total > 0 && verified == total) {
            nextOverall = "CLEARED";
            setCompleted = true;
        } else if (nonPending == 0) {
            nextOverall = "PENDING";
            setCompleted = false;
        } else {
            nextOverall = "INCOMPLETE";
            setCompleted = false;
        }

        String updateReqSql = setCompleted
                ? "UPDATE CLEARANCE_REQUESTS SET overall_status = ?, completion_date = CURRENT_TIMESTAMP WHERE clearance_id = ?"
                : "UPDATE CLEARANCE_REQUESTS SET overall_status = ?, completion_date = NULL WHERE clearance_id = ?";

        try (PreparedStatement updStmt = connection.prepareStatement(updateReqSql)) {
            updStmt.setString(1, nextOverall);
            updStmt.setInt(2, clearanceId);
            updStmt.executeUpdate();
        }
    }
}