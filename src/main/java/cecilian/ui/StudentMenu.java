package cecilian.ui;

import cecilian.dao.ClearanceDAO;
import cecilian.dao.ActivityLogDAO;
import cecilian.model.ClearanceRequest;
import cecilian.model.User;
import cecilian.service.AuthService;

import java.util.List;
import java.util.Scanner;

public class StudentMenu {

    public static void showMenu(User student, AuthService authService, Scanner scanner) {
        ClearanceDAO clearanceDAO = new ClearanceDAO();
        ActivityLogDAO activityLogDAO = new ActivityLogDAO();

        while (true) {
            System.out.println("\n==================================");
            System.out.println(" STUDENT DASHBOARD");
            System.out.println("==================================");
            System.out.println("Welcome, " + student.fullName() + "!");
            System.out.println("1. View Clearance Status");
            System.out.println("2. Submit Clearance Request");
            System.out.println("3. Logout");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine();

            switch (choice) {
                case "1":
                    viewClearanceStatus(clearanceDAO, student);
                    break;

                case "2":
                    submitClearance(clearanceDAO, activityLogDAO, student, scanner);
                    break;

                case "3":
                    authService.logout(student);
                    System.out.println("You have been logged out.");
                    return;

                default:
                    System.out.println("Invalid choice. Please try again.");
            }
        }
    }

    private static void viewClearanceStatus(ClearanceDAO clearanceDAO, User student) {
        try {
            List<ClearanceRequest> requests = clearanceDAO.getRequestsByStudentId(student.userId());
            System.out.println("\n--- YOUR CLEARANCE STATUS ---");

            if (requests.isEmpty()) {
                System.out.println("You have not submitted any clearance requests yet.");
                return;
            }

            for (ClearanceRequest req : requests) {
                System.out.println("Request ID: " + req.requestId()
                        + " | Semester: " + req.semester()
                        + " | Status: " + req.status()
                        + " | Date: " + req.submittedAt());
            }

        } catch (Exception e) {
            System.out.println("Error fetching clearance status: " + e.getMessage());
        }
    }

    private static void submitClearance(ClearanceDAO clearanceDAO, ActivityLogDAO activityLogDAO, User student, Scanner scanner) {
        System.out.println("\n--- SUBMIT CLEARANCE REQUEST ---");
        System.out.print("Enter Semester/School Year (e.g., 2026-2027 1st Semester): ");
        String semester = scanner.nextLine().trim();

        if (semester.isEmpty()) {
            System.out.println("Semester cannot be blank.");
            return;
        }

        try {
            boolean success = clearanceDAO.createClearanceRequest(student.userId(), semester);
            if (success) {
                // LOG THE CLEARANCE SUBMISSION
                activityLogDAO.logAction(
                        student.userId(),
                        "CLEARANCE_REQUESTED",
                        "Submitted clearance request for semester: " + semester
                );

                System.out.println("Clearance request successfully submitted and logged!");
            } else {
                System.out.println("Submission failed. Please try again.");
            }
        } catch (Exception e) {
            System.out.println("Database error during submission: " + e.getMessage());
        }
    }
}