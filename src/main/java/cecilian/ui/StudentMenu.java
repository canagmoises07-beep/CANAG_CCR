package cecilian.ui;

import cecilian.dao.ActivityLogDAO;
import cecilian.dao.ClearanceDAO;
import cecilian.model.ClearanceRequest;
import cecilian.model.ClearanceVerification;
import cecilian.model.User;
import cecilian.service.AuthService;

import java.util.List;
import java.util.Scanner;

public class StudentMenu {

    public static void showMenu(User student, AuthService authService, Scanner scanner) {
        ClearanceDAO clearanceDAO = new ClearanceDAO();
        ActivityLogDAO activityLogDAO = new ActivityLogDAO();

        while (true) {
            System.out.println("\n==========================================");
            System.out.println(" STUDENT CLEARANCE DASHBOARD");
            System.out.println("==========================================");
            System.out.println("Welcome, " + student.fullName() + " (" + student.schoolId() + ")!");
            System.out.println("1. Submit Clearance Request");
            System.out.println("2. View Personal Clearance & Dept Status");
            System.out.println("3. Cancel Clearance Request");
            System.out.println("4. View Clearance Status Summary Report");
            System.out.println("5. View / Generate Clearance Certificate");
            System.out.println("6. Logout");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    submitClearanceRequest(clearanceDAO, activityLogDAO, student);
                    break;
                case "2":
                    viewPersonalClearance(clearanceDAO, student, scanner);
                    break;
                case "3":
                    cancelClearanceRequest(clearanceDAO, activityLogDAO, student, scanner);
                    break;
                case "4":
                    viewStatusSummaryReport(clearanceDAO, student, scanner);
                    break;
                case "5":
                    viewClearanceCertificate(clearanceDAO, student, scanner);
                    break;
                case "6":
                    authService.logout(student);
                    System.out.println("You have been logged out.");
                    return;
                default:
                    System.out.println("Invalid choice. Please try again.");
            }
        }
    }

    private static void submitClearanceRequest(
            ClearanceDAO clearanceDAO,
            ActivityLogDAO activityLogDAO,
            User student) {

        System.out.println("\n--- SUBMIT CLEARANCE REQUEST ---");
        try {
            int clearanceId = clearanceDAO.createClearanceRequest(student.userId());
            if (clearanceId > 0) {
                activityLogDAO.logAction(
                        student.userId(),
                        "CLEARANCE_SUBMITTED",
                        "Submitted clearance request #" + clearanceId + " with departmental verifications."
                );
                System.out.println("Success! Clearance Request #" + clearanceId + " submitted.");
                System.out.println("Overall Status: PENDING | Departmental checks initialized.");
            } else {
                System.out.println("Could not submit clearance request.");
            }
        } catch (Exception e) {
            System.out.println("Error submitting clearance request: " + e.getMessage());
        }
    }

    private static void viewPersonalClearance(
            ClearanceDAO clearanceDAO,
            User student,
            Scanner scanner) {

        try {
            List<ClearanceRequest> requests = clearanceDAO.getRequestsByStudentId(student.userId());
            System.out.println("\n--- YOUR CLEARANCE REQUESTS ---");

            if (requests.isEmpty()) {
                System.out.println("No clearance requests found.");
                return;
            }

            for (ClearanceRequest req : requests) {
                System.out.println("Clearance ID: " + req.clearanceId()
                        + " | Requested: " + req.requestDate()
                        + " | Overall Status: " + req.overallStatus()
                        + " | Completed: " + (req.completionDate() == null ? "N/A" : req.completionDate()));
            }

            System.out.print("\nEnter Clearance ID to inspect departmental breakdown (0 to skip): ");
            int id = parseIntSafe(scanner.nextLine());
            if (id <= 0) {
                return;
            }

            boolean ownsRequest = requests.stream().anyMatch(r -> r.clearanceId() == id);
            if (!ownsRequest) {
                System.out.println("Clearance ID not found in your records.");
                return;
            }

            printDepartmentBreakdown(clearanceDAO, id);

        } catch (Exception e) {
            System.out.println("Error loading clearance records: " + e.getMessage());
        }
    }

    private static void cancelClearanceRequest(
            ClearanceDAO clearanceDAO,
            ActivityLogDAO activityLogDAO,
            User student,
            Scanner scanner) {

        try {
            List<ClearanceRequest> requests = clearanceDAO.getRequestsByStudentId(student.userId());
            System.out.println("\n--- CANCEL CLEARANCE REQUEST ---");

            if (requests.isEmpty()) {
                System.out.println("You have no clearance requests to cancel.");
                return;
            }

            for (ClearanceRequest req : requests) {
                System.out.println("Clearance ID: " + req.clearanceId()
                        + " | Requested: " + req.requestDate()
                        + " | Status: " + req.overallStatus());
            }

            System.out.print("Enter Clearance ID to cancel (0 to abort): ");
            int clearanceId = parseIntSafe(scanner.nextLine());
            if (clearanceId == 0) {
                System.out.println("Cancellation aborted.");
                return;
            }

            boolean cancelled = clearanceDAO.cancelClearanceRequest(clearanceId, student.userId());
            if (cancelled) {
                activityLogDAO.logAction(
                        student.userId(),
                        "CLEARANCE_CANCELLED",
                        "Cancelled clearance request #" + clearanceId
                );
                System.out.println("Clearance Request #" + clearanceId + " has been CANCELLED.");
            } else {
                System.out.println("Unable to cancel. Request may already be CLEARED, CANCELLED, or invalid.");
            }

        } catch (Exception e) {
            System.out.println("Error cancelling clearance request: " + e.getMessage());
        }
    }

    private static void viewStatusSummaryReport(
            ClearanceDAO clearanceDAO,
            User student,
            Scanner scanner) {

        try {
            List<ClearanceRequest> requests = clearanceDAO.getRequestsByStudentId(student.userId());
            if (requests.isEmpty()) {
                System.out.println("\nNo clearance requests available for summary report.");
                return;
            }

            ClearanceRequest selected = selectRequest(requests, scanner);
            if (selected == null) {
                return;
            }

            List<ClearanceVerification> verifications =
                    clearanceDAO.getVerificationsByClearanceId(selected.clearanceId());

            List<String> completedDepts = verifications.stream()
                    .filter(v -> "VERIFIED".equalsIgnoreCase(v.verificationStatus()))
                    .map(ClearanceVerification::departmentName)
                    .toList();

            List<String> pendingDepts = verifications.stream()
                    .filter(v -> !"VERIFIED".equalsIgnoreCase(v.verificationStatus()))
                    .map(v -> v.departmentName() + " [" + v.verificationStatus() + "]")
                    .toList();

            System.out.println("\n==========================================");
            System.out.println(" CLEARANCE STATUS SUMMARY REPORT");
            System.out.println("==========================================");
            System.out.println("Student Name   : " + student.fullName());
            System.out.println("Student ID     : " + student.schoolId());
            System.out.println("Clearance ID   : " + selected.clearanceId());
            System.out.println("Request Date   : " + selected.requestDate());
            System.out.println("Overall Status : " + selected.overallStatus());
            System.out.println("Completion Date: " + (selected.completionDate() == null ? "Pending" : selected.completionDate()));
            System.out.println("Completed Depts (" + completedDepts.size() + "): "
                    + (completedDepts.isEmpty() ? "None" : String.join(", ", completedDepts)));
            System.out.println("Pending Depts   (" + pendingDepts.size() + "): "
                    + (pendingDepts.isEmpty() ? "None" : String.join(", ", pendingDepts)));
            System.out.println("==========================================");

        } catch (Exception e) {
            System.out.println("Error generating summary report: " + e.getMessage());
        }
    }

    private static void viewClearanceCertificate(
            ClearanceDAO clearanceDAO,
            User student,
            Scanner scanner) {

        try {
            List<ClearanceRequest> requests = clearanceDAO.getRequestsByStudentId(student.userId());
            if (requests.isEmpty()) {
                System.out.println("\nNo clearance requests found.");
                return;
            }

            ClearanceRequest selected = selectRequest(requests, scanner);
            if (selected == null) {
                return;
            }

            if (!"CLEARED".equalsIgnoreCase(selected.overallStatus())) {
                System.out.println("\nCertificate not yet available.");
                System.out.println("Current Overall Status is: " + selected.overallStatus());
                System.out.println("All departmental requirements must be VERIFIED first.");
                return;
            }

            List<ClearanceVerification> verifications =
                    clearanceDAO.getVerificationsByClearanceId(selected.clearanceId());

            String certRef = "SCC-CLR-" + selected.clearanceId() + "-" + student.schoolId();

            System.out.println("\n==========================================================");
            System.out.println(" ST. CECILIA'S COLLEGE - CEBU, INC.");
            System.out.println(" OFFICIAL STUDENT CLEARANCE CERTIFICATE");
            System.out.println("==========================================================");
            System.out.println("Reference No.  : " + certRef);
            System.out.println("Student ID     : " + student.schoolId());
            System.out.println("Student Name   : " + student.fullName());
            System.out.println("Overall Status : " + selected.overallStatus());
            System.out.println("Completion Date: " + (selected.completionDate() == null ? "N/A" : selected.completionDate()));
            System.out.println("----------------------------------------------------------");
            System.out.println("Departmental Verifications:");
            for (ClearanceVerification v : verifications) {
                System.out.println("  - " + v.departmentName() + ": " + v.verificationStatus()
                        + (v.remarks() != null && !v.remarks().isBlank() ? " (Remarks: " + v.remarks() + ")" : ""));
            }
            System.out.println("==========================================================");

        } catch (Exception e) {
            System.out.println("Error generating clearance certificate: " + e.getMessage());
        }
    }

    private static void printDepartmentBreakdown(ClearanceDAO clearanceDAO, int clearanceId) throws Exception {
        List<ClearanceVerification> list = clearanceDAO.getVerificationsByClearanceId(clearanceId);
        System.out.println("\n--- DEPARTMENTAL VERIFICATION BREAKDOWN (Clearance #" + clearanceId + ") ---");
        if (list.isEmpty()) {
            System.out.println("No department verification records found.");
            return;
        }
        for (ClearanceVerification v : list) {
            System.out.println("Verification ID: " + v.verificationId()
                    + " | Dept: " + v.departmentName()
                    + " | Status: " + v.verificationStatus()
                    + " | Remarks: " + (v.remarks() == null ? "-" : v.remarks())
                    + " | Updated: " + (v.verificationDate() == null ? "-" : v.verificationDate()));
        }
    }

    private static ClearanceRequest selectRequest(List<ClearanceRequest> requests, Scanner scanner) {
        System.out.println("\nSelect a Clearance Request:");
        for (ClearanceRequest req : requests) {
            System.out.println("  ID: " + req.clearanceId()
                    + " | Date: " + req.requestDate()
                    + " | Status: " + req.overallStatus());
        }
        System.out.print("Enter Clearance ID (0 to cancel): ");
        int id = parseIntSafe(scanner.nextLine());
        if (id == 0) {
            return null;
        }
        return requests.stream().filter(r -> r.clearanceId() == id).findFirst().orElseGet(() -> {
            System.out.println("Invalid Clearance ID.");
            return null;
        });
    }

    private static int parseIntSafe(String raw) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}