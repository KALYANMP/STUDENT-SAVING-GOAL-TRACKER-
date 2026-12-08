package studentsavings;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;

public class SavingsService {
    private final ArrayList<Goal> goals;
    private final ArrayList<Contribution> contributions;
    private final HashSet<String> titleKeys;
    private final FileManager fileManager;
    private int nextGoalId;
    private int nextContributionId;

    public SavingsService(FileManager fileManager) throws IOException {
        this.fileManager = fileManager;

        // Load into temporary lists. They are assigned only after all validation succeeds.
        ArrayList<Goal> loadedGoals = fileManager.loadGoals();
        ArrayList<Contribution> loadedContributions =
                fileManager.loadContributions(loadedGoals);

        this.goals = loadedGoals;
        this.contributions = loadedContributions;
        this.titleKeys = new HashSet<>();

        for (Goal goal : goals) {
            titleKeys.add(normalizeTitle(goal.getTitle()));
        }

        nextGoalId = findNextGoalId();
        nextContributionId = findNextContributionId();
    }

    public boolean addGoal(String type, String title, int targetRupees) throws IOException {
        String cleanTitle = title == null ? "" : title.trim();

        validateText(cleanTitle, "Goal title");
        if (targetRupees < 1 || targetRupees > 1_000_000) {
            throw new IllegalArgumentException("Target must be from 1 to 1000000 rupees.");
        }
        if (!type.equals("ShortTerm") && !type.equals("LongTerm")) {
            throw new IllegalArgumentException("Invalid goal type.");
        }

        String key = normalizeTitle(cleanTitle);
        if (titleKeys.contains(key)) {
            return false;
        }
        if (nextGoalId <= 0) {
            throw new IllegalStateException("No more goal IDs are available.");
        }

        Goal newGoal;
        if (type.equals("ShortTerm")) {
            newGoal = new ShortTermGoal(nextGoalId, cleanTitle, targetRupees);
        } else {
            newGoal = new LongTermGoal(nextGoalId, cleanTitle, targetRupees);
        }

        ArrayList<Goal> updatedGoals = new ArrayList<>(goals);
        updatedGoals.add(newGoal);

        // Update memory only after the file has been saved successfully.
        fileManager.saveGoals(updatedGoals);
        goals.add(newGoal);
        titleKeys.add(key);
        nextGoalId = nextGoalId == Integer.MAX_VALUE ? -1 : nextGoalId + 1;
        return true;
    }

    public boolean addContribution(int goalId, int amountRupees, String note)
            throws IOException {
        Goal goal = findGoal(goalId);
        if (goal == null) {
            throw new IllegalArgumentException("Goal not found.");
        }
        if (amountRupees <= 0) {
            throw new IllegalArgumentException("Contribution amount must be positive.");
        }

        String cleanNote = note == null ? "" : note.trim();
        validateText(cleanNote, "Contribution note");

        long saved = getSaved(goalId);
        if (saved == goal.getTargetRupees()) {
            throw new IllegalArgumentException("This goal is already complete.");
        }

        long remaining = goal.getTargetRupees() - saved;
        if (amountRupees > remaining) {
            throw new IllegalArgumentException("Amount exceeds the remaining target.");
        }
        if (nextContributionId <= 0) {
            throw new IllegalStateException("No more contribution IDs are available.");
        }

        Contribution newContribution = new Contribution(
                nextContributionId, goalId, amountRupees, cleanNote);

        ArrayList<Contribution> updatedContributions = new ArrayList<>(contributions);
        updatedContributions.add(newContribution);

        fileManager.saveContributions(updatedContributions);
        contributions.add(newContribution);
        nextContributionId = nextContributionId == Integer.MAX_VALUE
                ? -1 : nextContributionId + 1;
        return true;
    }

    public long getSaved(int goalId) {
        long saved = 0;
        for (Contribution contribution : contributions) {
            if (contribution.getGoalId() == goalId) {
                saved += contribution.getAmountRupees();
            }
        }
        return saved;
    }

    public void showProgress() {
        if (goals.isEmpty()) {
            System.out.println("No records found.");
            return;
        }

        System.out.println("\n========== GOAL PROGRESS ==========");
        for (Goal goal : goals) {
            long saved = getSaved(goal.getId());
            long remaining = goal.getTargetRupees() - saved;
            double percentage = saved * 100.0 / goal.getTargetRupees();

            System.out.println("\nGoal ID: " + goal.getId());
            System.out.println("Title: " + goal.getTitle());
            System.out.println("Type: " + goal.getGoalType());
            System.out.println("Target: Rs. " + goal.getTargetRupees());
            System.out.println("Saved: Rs. " + saved);
            System.out.println("Remaining: Rs. " + remaining);
            System.out.printf(Locale.ROOT, "Progress: %.2f%%%n", percentage);
            System.out.println("Status: " + (saved == goal.getTargetRupees()
                    ? "Complete" : "In Progress"));
        }
    }

    public void showGoals() {
        if (goals.isEmpty()) {
            System.out.println("No records found.");
            return;
        }

        System.out.println("\n========== GOALS ==========");
        for (Goal goal : goals) {
            long saved = getSaved(goal.getId());
            long remaining = goal.getTargetRupees() - saved;
            System.out.println("ID: " + goal.getId()
                    + " | " + goal.getTitle()
                    + " | " + goal.getGoalType()
                    + " | Target: Rs. " + goal.getTargetRupees()
                    + " | Saved: Rs. " + saved
                    + " | Remaining: Rs. " + remaining);
        }
    }

    public void showContributionHistory() {
        if (contributions.isEmpty()) {
            System.out.println("No records found.");
            return;
        }

        System.out.println("\n========== CONTRIBUTION HISTORY ==========");
        for (Contribution contribution : contributions) {
            contribution.showDetails();
        }
    }

    public String buildReport() {
        int completedGoals = 0;
        long totalTargets = 0;
        long totalSaved = 0;
        long totalRemaining = 0;

        String[] types = {"ShortTerm", "LongTerm"};
        long[] savedByType = new long[types.length];

        for (Goal goal : goals) {
            long saved = getSaved(goal.getId());
            long remaining = goal.getTargetRupees() - saved;

            totalTargets += goal.getTargetRupees();
            totalSaved += saved;
            totalRemaining += remaining;

            if (saved == goal.getTargetRupees()) {
                completedGoals++;
            }

            int index = goal.getGoalType().equals("ShortTerm") ? 0 : 1;
            savedByType[index] += saved;
        }

        StringBuilder report = new StringBuilder();
        report.append("========== STUDENT SAVINGS REPORT ==========\n");
        report.append("Goal count: ").append(goals.size()).append('\n');
        report.append("Completed goals: ").append(completedGoals).append('\n');
        report.append("Total targets: Rs. ").append(totalTargets).append('\n');
        report.append("Total saved: Rs. ").append(totalSaved).append('\n');
        report.append("Total remaining: Rs. ").append(totalRemaining).append('\n');
        report.append("Saved by goal type:\n");

        for (int i = 0; i < types.length; i++) {
            report.append(types[i]).append(": Rs. ").append(savedByType[i]).append('\n');
        }

        return report.toString();
    }

    public void showReport() {
        System.out.println();
        System.out.print(buildReport());
    }

    public void saveReport() throws IOException {
        fileManager.saveReport(buildReport());
    }

    public boolean hasGoal(int goalId) {
        return findGoal(goalId) != null;
    }

    public int getGoalCount() {
        return goals.size();
    }

    public boolean isTitleDuplicate(String title) {
        return titleKeys.contains(normalizeTitle(title));
    }

    private Goal findGoal(int goalId) {
        for (Goal goal : goals) {
            if (goal.getId() == goalId) {
                return goal;
            }
        }
        return null;
    }

    private int findNextGoalId() {
        int largest = 0;
        for (Goal goal : goals) {
            if (goal.getId() > largest) {
                largest = goal.getId();
            }
        }
        return largest == Integer.MAX_VALUE ? -1 : largest + 1;
    }

    private int findNextContributionId() {
        int largest = 0;
        for (Contribution contribution : contributions) {
            if (contribution.getId() > largest) {
                largest = contribution.getId();
            }
        }
        return largest == Integer.MAX_VALUE ? -1 : largest + 1;
    }

    private static String normalizeTitle(String title) {
        return title.trim().toLowerCase(Locale.ROOT);
    }

    private static void validateText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be blank.");
        }
        if (value.contains("|") || value.contains("\n") || value.contains("\r")) {
            throw new IllegalArgumentException(fieldName
                    + " cannot contain | or line breaks.");
        }
    }
}
