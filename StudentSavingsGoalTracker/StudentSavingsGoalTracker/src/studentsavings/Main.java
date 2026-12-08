package studentsavings;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Scanner;

/**
 * Console user interface. All input is read using Scanner.nextLine().
 */
public class Main {
    private final Scanner scanner;
    private final SavingsService savingsService;

    public Main(SavingsService savingsService) {
        this.scanner = new Scanner(System.in);
        this.savingsService = savingsService;
    }

    public static void main(String[] args) {
        try {
            Path dataPath = Path.of("data");
            FileManager fileManager = new FileManager(dataPath);
            SavingsService service = new SavingsService(fileManager);

            Main application = new Main(service);
            application.run();
        } catch (IOException | IllegalArgumentException ex) {
            System.out.println("Application could not start: " + ex.getMessage());
            System.out.println("Correct the data file or file-access problem and restart.");
        }
    }

    private void run() {
        System.out.println("Welcome to Student Savings Goal Tracker!");

        boolean running = true;
        while (running) {
            showMenu();
            int choice = readInteger("Enter your choice: ");

            switch (choice) {
                case 1:
                    addGoal("ShortTerm");
                    break;
                case 2:
                    addGoal("LongTerm");
                    break;
                case 3:
                    savingsService.showGoals();
                    savingsService.showProgress();
                    break;
                case 4:
                    addContribution();
                    break;
                case 5:
                    savingsService.showContributionHistory();
                    break;
                case 6:
                    viewReports();
                    break;
                case 0:
                    running = false;
                    System.out.println("Thank you for using Student Savings Goal Tracker.");
                    break;
                default:
                    System.out.println("Invalid menu choice. Please try again.");
            }
        }
        scanner.close();
    }

    public void showMenu() {
        System.out.println("\n========== SAVINGS GOAL MENU ==========");
        System.out.println("1. Add short-term goal");
        System.out.println("2. Add long-term goal");
        System.out.println("3. View goals and progress");
        System.out.println("4. Add contribution");
        System.out.println("5. View contribution history");
        System.out.println("6. View reports");
        System.out.println("0. Exit");
    }

    private void addGoal(String type) {
        System.out.println("\n========== " + type + " GOAL ENTRY ==========");

        String title;
        while (true) {
            System.out.print("Title (0 to cancel): ");
            title = scanner.nextLine().trim();

            if (title.equals("0")) {
                System.out.println("Goal entry cancelled.");
                return;
            }
            if (title.isEmpty()) {
                System.out.println("Goal title is required.");
                continue;
            }
            if (title.contains("|") || title.contains("\n") || title.contains("\r")) {
                System.out.println("Title cannot contain | or line breaks.");
                continue;
            }
            if (savingsService.isTitleDuplicate(title)) {
                System.out.println("Goal title already exists. Enter a different title.");
                continue;
            }
            break;
        }

        int target = readIntegerInRange("Target in whole rupees (1-1000000): ",
                1, 1_000_000);
        try {
            boolean added = savingsService.addGoal(type, title, target);
            if (added) {
                System.out.println("Goal saved successfully.");
            } else {
                System.out.println("Goal title already exists.");
            }
        } catch (IOException | IllegalArgumentException | IllegalStateException ex) {
            System.out.println("Could not add goal: " + ex.getMessage());
        }
    }

    private void addContribution() {
        if (savingsServiceHasNoGoals()) {
            System.out.println("No goals found. Add a goal before recording a contribution.");
            return;
        }

        System.out.println("\n========== CONTRIBUTION ENTRY ==========");
        int goalId;

        while (true) {
            goalId = readInteger("Goal ID (0 to cancel): ");
            if (goalId == 0) {
                System.out.println("Contribution entry cancelled.");
                return;
            }
            if (goalId < 0 || !savingsService.hasGoal(goalId)) {
                System.out.println("Goal not found. Please enter an existing Goal ID.");
                continue;
            }
            break;
        }

        int amount = readIntegerInRange("Amount in whole rupees: ", 1, Integer.MAX_VALUE);

        String note;
        while (true) {
            System.out.print("Note: ");
            note = scanner.nextLine().trim();

            if (note.isEmpty()) {
                System.out.println("Note is required.");
            } else if (note.contains("|") || note.contains("\n") || note.contains("\r")) {
                System.out.println("Note cannot contain | or line breaks.");
            } else {
                break;
            }
        }

        try {
            savingsService.addContribution(goalId, amount, note);
            System.out.println("Contribution saved successfully.");
        } catch (IOException | IllegalArgumentException | IllegalStateException ex) {
            System.out.println("Could not add contribution: " + ex.getMessage());
        }
    }

    private boolean savingsServiceHasNoGoals() {
        // An empty goal list is represented by the absence of any valid positive ID.
        return !savingsService.hasGoal(1) && savingsService.getGoalCount() == 0;
    }

    private void viewReports() {
        savingsService.showReport();

        System.out.print("\nSave report to report.txt? (Y/N): ");
        String answer = scanner.nextLine().trim();

        if (answer.equalsIgnoreCase("Y")) {
            try {
                savingsService.saveReport();
                System.out.println("Report saved successfully to data/report.txt.");
            } catch (IOException ex) {
                System.out.println("Could not save report: " + ex.getMessage());
            }
        } else {
            System.out.println("Report was not saved.");
        }
    }

    private int readInteger(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();

            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException ex) {
                System.out.println("Please enter a valid whole number.");
            }
        }
    }

    private int readIntegerInRange(String prompt, int minimum, int maximum) {
        while (true) {
            int value = readInteger(prompt);
            if (value < minimum || value > maximum) {
                System.out.println("Enter a value from " + minimum + " to " + maximum + ".");
            } else {
                return value;
            }
        }
    }
}
