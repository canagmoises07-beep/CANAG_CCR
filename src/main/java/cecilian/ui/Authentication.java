package cecilian.ui;

import cecilian.dao.ActivityLogDAO;
import cecilian.dao.ClearanceDAO;
import cecilian.dao.UserDAO;
import cecilian.model.ClearanceVerification;
import cecilian.model.User;
import cecilian.service.AuthService;

import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class Authentication {

    private final UserDAO userDAO;
    private final Scanner scanner;
    private final AuthService authService;

    public Authentication(UserDAO userDAO, Scanner scanner) {
        this.userDAO = userDAO;
        this.scanner = scanner;
        this.authService = new AuthService(userDAO);
    }

    public void start() {
        while (true) {
            System.out.println("\n==================================");
            System.out.println(" CECILIANS CLEARANCE SYSTEM");
            System.out.println("==================================");
            System.out.println("1. Register Account");
            System.out.println("2. Login");
            System.out.println("3. Initial Admin Setup");
            System.out.println("4. Exit");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine();

            switch (choice) {
                case "1":
                    registerAccount();
                    break;
                case "2":
                    login();
                    break;
                case "3":
                    setupInitialAdmin();
                    break;
                case "4":
                    System.out.println("Thank you for using the system!");
                    return;
                default:
                    System.out.println("Invalid choice. Please try again.");
            }
        }
    }

    private void registerAccount() {
        System.out.println("\n--- ACCOUNT REGISTRATION ---");
        System.out.println("1. Student");
        System.out.println("2. Teacher / Department Staff");
        System.out.print("Select account type: ");

        String roleChoice = scanner.nextLine();
        String role;

        switch (roleChoice) {
            case "1":
                role = "STUDENT";
                break;
            case "2":
                role = "TEACHER";
                break;
            default:
                System.out.println("Invalid account type.");
                return;
        }

        System.out.print("School ID: ");
        String schoolId = scanner.nextLine();

        System.out.print("Full Name: ");
        String fullName = scanner.nextLine();

        System.out.print("Username: ");
        String username = scanner.nextLine();

        System.out.print("Password (minimum 8 characters): ");
        String password = scanner.nextLine();

        System.out.print("Confirm Password: ");
        String confirmPassword = scanner.nextLine();

        String result = authService.registerAccount(
                schoolId, fullName, username, password, confirmPassword, role
        );

        System.out.println(result);
    }

    private void login() {
        System.out.println("\n--- LOGIN ---");

        System.out.print("Username: ");
        String username = scanner.nextLine();

        System.out.print("Password: ");
        String password = scanner.nextLine();

        User user = authService.login(username, password);

        if (user == null) {
            System.out.println("Login failed. Check your credentials or account status.");
            return;
        }

        System.out.println("\nLogin successful!");
        System.out.println("Welcome, " + user.fullName() + "!");
        System.out.println("Role: " + user.role());

        String role = user.role().toUpperCase();
        switch (role) {
            case "ADMIN":
                AdminMenu.showMenu(user, userDAO, authService, scanner);
                break;
            case "STUDENT":
                StudentMenu.showMenu(user, authService, scanner);
                break;
            case "TEACHER":
                showTeacherMenu(user);
                break;
            default:
                System.out.println("Unrecognized account role.");
                authService.logout(user);
        }
    }

    private void setupInitialAdmin() {
        System.out.println("\n--- INITIAL ADMIN SETUP ---");

        System.out.print("School ID: ");
        String schoolId = scanner.nextLine();

        System.out.print("Full Name: ");
        String fullName = scanner.nextLine();

        System.out.print("Admin Username: ");
        String username = scanner.nextLine();

        System.out.print("Password (minimum 8 characters): ");
        String password = scanner.nextLine();

        System.out.print("Confirm Password: ");
        String confirmPassword = scanner.nextLine();

        String result = authService.setupInitialAdmin(
                schoolId, fullName, username, password, confirmPassword
        );

        System.out.println(result);
    }

    private void showTeacherMenu(User teacher) {
        ClearanceDAO clearanceDAO = new ClearanceDAO();
        ActivityLogDAO activityLogDAO = new ActivityLogDAO();

        String departmentLabel = "Unassigned";
        if (teacher.departmentId() != null) {
            try {
                Map<Integer, String> depts = clearanceDAO.getAllDepartments();
                departmentLabel = depts.getOrDefault(teacher.departmentId(), "Department #" + teacher.departmentId());
            } catch (Exception ignored) {
                departmentLabel = "Department #" + teacher.departmentId();
            }
        }

        while (true) {
            System.out.println("\n==========================================");
            System.out.println(" DEPARTMENT STAFF (TEACHER) DASHBOARD");
            System.out.println("==========================================");
            System.out.println("Welcome, " + teacher.fullName() + "!");
            System.out.println("Assigned Department: " + departmentLabel);
            System.out.println("1. View Assigned / Pending Clearance Verifications");
            System.out.println("2. Record / Update Clearance Verification");
            System.out.println("3. Logout");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    viewAssignedVerifications(clearanceDAO, teacher);
                    break;
                case "2":
                    recordOrUpdateVerification(clearanceDAO, activityLogDAO, teacher);
                    break;
                case "3":
                    authService.logout(teacher);
                    System.out.println("You have been logged out.");
                    return;
                default:
                    System.out.println("Invalid choice. Please try again.");
            }
        }
    }

    private void viewAssignedVerifications(ClearanceDAO clearanceDAO, User teacher) {
        if (teacher.departmentId() == null) {
            System.out.println("\nNo department is assigned to your account yet. Please ask an Administrator to assign your department.");
            return;
        }

        try {
            List<ClearanceVerification> list =
                    clearanceDAO.getPendingVerificationsForStaff(teacher.departmentId());

            System.out.println("\n--- ASSIGNED / PENDING CLEARANCE VERIFICATIONS ---");
            if (list.isEmpty()) {
                System.out.println("No pending verifications found for your department.");
                return;
            }

            for (ClearanceVerification v : list) {
                System.out.println("Verification ID: " + v.verificationId()
                        + " | Clearance ID: " + v.clearanceId()
                        + " | Dept: " + v.departmentName()
                        + " | Status: " + v.verificationStatus()
                        + " | Remarks: " + (v.remarks() == null ? "-" : v.remarks()));
            }
        } catch (Exception e) {
            System.out.println("Error loading verifications: " + e.getMessage());
        }
    }

    private void recordOrUpdateVerification(
            ClearanceDAO clearanceDAO,
            ActivityLogDAO activityLogDAO,
            User teacher) {

        if (teacher.departmentId() == null) {
            System.out.println("\nAccess denied: Your account has no assigned department yet.");
            return;
        }

        try {
            List<ClearanceVerification> list =
                    clearanceDAO.getPendingVerificationsForStaff(teacher.departmentId());

            System.out.println("\n--- RECORD / UPDATE CLEARANCE VERIFICATION ---");
            if (list.isEmpty()) {
                System.out.println("No pending verifications to process for your department.");
                return;
            }

            for (ClearanceVerification v : list) {
                System.out.println("Verification ID: " + v.verificationId()
                        + " | Clearance ID: " + v.clearanceId()
                        + " | Dept: " + v.departmentName()
                        + " | Status: " + v.verificationStatus());
            }

            System.out.print("Enter Verification ID to update (0 to cancel): ");
            int verificationId = Integer.parseInt(scanner.nextLine().trim());
            if (verificationId == 0) {
                System.out.println("Action cancelled.");
                return;
            }

            boolean validTarget = list.stream().anyMatch(v -> v.verificationId() == verificationId);
            if (!validTarget) {
                System.out.println("Verification ID not found in your department's pending list.");
                return;
            }

            System.out.println("Select verification status:");
            System.out.println("1. VERIFIED");
            System.out.println("2. REVISION REQUIRED");
            System.out.println("3. REJECTED");
            System.out.print("Choice: ");
            String statusChoice = scanner.nextLine().trim();

            String newStatus = switch (statusChoice) {
                case "1" -> "VERIFIED";
                case "2" -> "REVISION REQUIRED";
                case "3" -> "REJECTED";
                default -> null;
            };

            if (newStatus == null) {
                System.out.println("Invalid status choice.");
                return;
            }

            System.out.print("Enter remarks (optional, press Enter to skip): ");
            String remarks = scanner.nextLine();

            boolean updated = clearanceDAO.recordOrUpdateVerification(
                    verificationId,
                    teacher.userId(),
                    teacher.departmentId(),
                    newStatus,
                    remarks
            );

            if (updated) {
                activityLogDAO.logAction(
                        teacher.userId(),
                        "CLEARANCE_VERIFICATION_UPDATED",
                        "Staff [" + teacher.userId() + "] (Dept ID: " + teacher.departmentId()
                                + ") set verification #" + verificationId + " to " + newStatus
                );
                System.out.println("Verification #" + verificationId + " updated to " + newStatus + " and logged!");
            } else {
                System.out.println("Failed to update verification. Check department assignment.");
            }

        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid numeric ID.");
        } catch (Exception e) {
            System.out.println("Database error updating verification: " + e.getMessage());
        }
    }
}