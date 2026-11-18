package cecilian.dao;

import cecilian.model.ClearanceRequest;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ClearanceDAO {

    // SUBMIT A NEW CLEARANCE REQUEST
    public boolean createClearanceRequest(int studentId, String semester) throws SQLException {
        String sql = "INSERT INTO CLEARANCE_REQUESTS (student_id, semester, status) VALUES (?, ?, 'PENDING')";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            statement.setString(2, semester);
            return statement.executeUpdate() > 0;
        }
    }

    // GET CLEARANCE REQUESTS BY STUDENT ID
    public List<ClearanceRequest> getRequestsByStudentId(int studentId) throws SQLException {
        List<ClearanceRequest> requests = new ArrayList<>();
        String sql = "SELECT * FROM CLEARANCE_REQUESTS WHERE student_id = ? ORDER BY request_id DESC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    requests.add(new ClearanceRequest(
                            result.getInt("request_id"),
                            result.getInt("student_id"),
                            result.getString("semester"),
                            result.getString("status"),
                            result.getString("submitted_at")
                    ));
                }
            }
        }
        return requests;
    }
    // GET ALL PENDING CLEARANCE REQUESTS (FOR TEACHERS/ADMINS)
    public List<ClearanceRequest> getAllPendingRequests() throws SQLException {
        List<ClearanceRequest> requests = new ArrayList<>();
        String sql = "SELECT * FROM CLEARANCE_REQUESTS WHERE status = 'PENDING' ORDER BY request_id DESC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                requests.add(new ClearanceRequest(
                        result.getInt("request_id"),
                        result.getInt("student_id"),
                        result.getString("semester"),
                        result.getString("status"),
                        result.getString("submitted_at")
                ));
            }
        }
        return requests;
    }

    // APPROVE OR UPDATE A CLEARANCE REQUEST STATUS
    public boolean updateClearanceStatus(int requestId, String newStatus) throws SQLException {
        String sql = "UPDATE CLEARANCE_REQUESTS SET status = ? WHERE request_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, newStatus.toUpperCase());
            statement.setInt(2, requestId);
            return statement.executeUpdate() > 0;
        }
    }
}