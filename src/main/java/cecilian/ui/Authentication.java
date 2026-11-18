package cecilian.ui;

import cecilian.dao.ActivityLogDAO;
import cecilian.dao.ClearanceDAO;
import cecilian.dao.UserDAO;
import cecilian.model.ClearanceRequest;
import cecilian.model.User;
import cecilian.service.AuthService;

import java.util.List;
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
        cecilian.dao.ClearanceDAO clearanceDAO = new cecilian.dao.ClearanceDAO();

        while (true) {
            System.out.println("\n==================================");
            System.out.println(" DEPARTMENT STAFF (TEACHER) DASHBOARD");
            System.out.println("==================================");
            System.out.println("Welcome, " + teacher.fullName() + "!");
            System.out.println("1. View Pending Clearance Requests");
            System.out.println("2. Sign / Approve Clearance Request");
            System.out.println("3. Logout");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine();

            switch (choice) {
                case "1":
                    viewPendingClearanceRequests(clearanceDAO);
                    break;
                case "2":
                    approveClearanceRequest(clearanceDAO, teacher, scanner);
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

    private void viewPendingClearanceRequests(cecilian.dao.ClearanceDAO clearanceDAO) {
        try {
            List<cecilian.model.ClearanceRequest> requests = clearanceDAO.getAllPendingRequests();
            System.out.println("\n--- PENDING CLEARANCE REQUESTS ---");

            if (requests.isEmpty()) {
                System.out.println("No pending clearance requests found.");
                return;
            }

            for (cecilian.model.ClearanceRequest req : requests) {
                System.out.println("Request ID: " + req.requestId()
                        + " | Student ID: " + req.studentId()
                        + " | Semester: " + req.semester()
                        + " | Status: " + req.status()
                        + " | Submitted: " + req.submittedAt());
            }

        } catch (Exception e) {
            System.out.println("Error fetching requests: " + e.getMessage());
        }
    }

    private void approveClearanceRequest(cecilian.dao.ClearanceDAO clearanceDAO, User teacher, Scanner scanner) {
        cecilian.dao.ActivityLogDAO activityLogDAO = new cecilian.dao.ActivityLogDAO();

        try {
            List<cecilian.model.ClearanceRequest> requests = clearanceDAO.getAllPendingRequests();
            System.out.println("\n--- SIGN / APPROVE CLEARANCE ---");

            if (requests.isEmpty()) {
                System.out.println("No pending clearance requests to approve.");
                return;
            }

            for (cecilian.model.ClearanceRequest req : requests) {
                System.out.println("Request ID: " + req.requestId()
                        + " | Student ID: " + req.studentId()
                        + " | Semester: " + req.semester());
            }

            System.out.print("Enter the Request ID to APPROVE (0 to cancel): ");
            String input = scanner.nextLine().trim();
            int requestId = Integer.parseInt(input);

            if (requestId == 0) {
                System.out.println("Approval action cancelled.");
                return;
            }

            boolean updated = clearanceDAO.updateClearanceStatus(requestId, "APPROVED");

            if (updated) {
                // LOG THE CLEARANCE APPROVAL
                activityLogDAO.logAction(
                        teacher.userId(),
                        "CLEARANCE_APPROVED",
                        "Teacher [" + teacher.userId() + "] approved clearance request ID " + requestId
                );

                System.out.println("Success: Clearance Request ID " + requestId + " has been APPROVED and logged!");
            } else {
                System.out.println("Approval failed. Check the Request ID and try again.");
            }

        } catch (NumberFormatException e) {
            System.out.println("Invalid input! Please enter a valid number ID.");
        } catch (Exception e) {
            System.out.println("Database error during approval: " + e.getMessage());
        }
    }
}