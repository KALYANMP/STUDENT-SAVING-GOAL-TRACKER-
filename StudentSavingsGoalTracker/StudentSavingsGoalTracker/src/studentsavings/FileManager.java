package studentsavings;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Reads and writes the application's text files.
 */
public class FileManager {
    private final Path dataDirectory;
    private final Path goalsFile;
    private final Path contributionsFile;
    private final Path reportFile;

    public FileManager(Path dataDirectory) throws IOException {
        this.dataDirectory = dataDirectory;
        this.goalsFile = dataDirectory.resolve("goals.txt");
        this.contributionsFile = dataDirectory.resolve("contributions.txt");
        this.reportFile = dataDirectory.resolve("report.txt");

        Files.createDirectories(this.dataDirectory);
        // Missing record files are treated as empty on the first run.
        if (!Files.exists(goalsFile)) {
            Files.createFile(goalsFile);
        }
        if (!Files.exists(contributionsFile)) {
            Files.createFile(contributionsFile);
        }
    }

    public ArrayList<Goal> loadGoals() throws IOException {
        ArrayList<Goal> loadedGoals = new ArrayList<>();
        Set<Integer> ids = new HashSet<>();
        Set<String> titleKeys = new HashSet<>();

        if (!Files.exists(goalsFile)) {
            return loadedGoals;
        }

        try (BufferedReader reader = Files.newBufferedReader(goalsFile, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isEmpty()) {
                    throw invalidRecord("goals.txt", lineNumber, "blank record");
                }

                String[] fields = line.split("\\|", -1);
                if (fields.length != 4) {
                    throw invalidRecord("goals.txt", lineNumber, "expected 4 fields");
                }

                try {
                    int id = parsePositiveInt(fields[0], "goal ID");
                    String type = fields[1];
                    String title = fields[2];
                    int target = Integer.parseInt(fields[3]);

                    if (!ids.add(id)) {
                        throw new IllegalArgumentException("duplicate goal ID");
                    }
                    if (!type.equals("ShortTerm") && !type.equals("LongTerm")) {
                        throw new IllegalArgumentException("goal type must be ShortTerm or LongTerm");
                    }
                    validateText(title, "goal title");
                    if (target < 1 || target > 1_000_000) {
                        throw new IllegalArgumentException("target must be from 1 to 1000000");
                    }

                    String key = title.trim().toLowerCase(Locale.ROOT);
                    if (!titleKeys.add(key)) {
                        throw new IllegalArgumentException("duplicate normalized goal title");
                    }

                    if (type.equals("ShortTerm")) {
                        loadedGoals.add(new ShortTermGoal(id, title, target));
                    } else {
                        loadedGoals.add(new LongTermGoal(id, title, target));
                    }
                } catch (IllegalArgumentException ex) {
                    throw invalidRecord("goals.txt", lineNumber, ex.getMessage());
                }
            }
        } catch (IOException ex) {
            throw new IOException("Could not read goals.txt: " + ex.getMessage(), ex);
        }

        return loadedGoals;
    }

    public ArrayList<Contribution> loadContributions(List<Goal> goals) throws IOException {
        ArrayList<Contribution> loadedContributions = new ArrayList<>();
        Set<Integer> contributionIds = new HashSet<>();
        long[] savedByGoal = new long[goals.size()];

        if (!Files.exists(contributionsFile)) {
            return loadedContributions;
        }

        try (BufferedReader reader = Files.newBufferedReader(contributionsFile, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isEmpty()) {
                    throw invalidRecord("contributions.txt", lineNumber, "blank record");
                }

                String[] fields = line.split("\\|", -1);
                if (fields.length != 4) {
                    throw invalidRecord("contributions.txt", lineNumber, "expected 4 fields");
                }

                try {
                    int id = parsePositiveInt(fields[0], "contribution ID");
                    int goalId = parsePositiveInt(fields[1], "goal ID");
                    int amount = parsePositiveInt(fields[2], "contribution amount");
                    String note = fields[3];

                    if (!contributionIds.add(id)) {
                        throw new IllegalArgumentException("duplicate contribution ID");
                    }
                    validateText(note, "contribution note");

                    int goalIndex = findGoalIndex(goals, goalId);
                    if (goalIndex == -1) {
                        throw new IllegalArgumentException("contribution references unknown goal ID " + goalId);
                    }

                    Goal goal = goals.get(goalIndex);
                    long newSaved = savedByGoal[goalIndex] + amount;
                    if (newSaved > goal.getTargetRupees()) {
                        throw new IllegalArgumentException("contributions exceed target for goal ID " + goalId);
                    }
                    savedByGoal[goalIndex] = newSaved;

                    loadedContributions.add(new Contribution(id, goalId, amount, note));
                } catch (IllegalArgumentException ex) {
                    throw invalidRecord("contributions.txt", lineNumber, ex.getMessage());
                }
            }
        } catch (IOException ex) {
            throw new IOException("Could not read contributions.txt: " + ex.getMessage(), ex);
        }

        return loadedContributions;
    }

    public void saveGoals(List<Goal> goals) throws IOException {
        writeSafely(goalsFile, writer -> {
            for (Goal goal : goals) {
                writer.write(goal.getId() + "|" + goal.getGoalType() + "|"
                        + goal.getTitle() + "|" + goal.getTargetRupees());
                writer.newLine();
            }
        });
    }

    public void saveContributions(List<Contribution> contributions) throws IOException {
        writeSafely(contributionsFile, writer -> {
            for (Contribution contribution : contributions) {
                writer.write(contribution.getId() + "|" + contribution.getGoalId() + "|"
                        + contribution.getAmountRupees() + "|" + contribution.getNote());
                writer.newLine();
            }
        });
    }

    public void saveReport(String reportText) throws IOException {
        writeSafely(reportFile, writer -> {
            writer.write(reportText);
            writer.newLine();
        });
    }

    private interface WriterAction {
        void write(BufferedWriter writer) throws IOException;
    }

    private void writeSafely(Path originalFile, WriterAction action) throws IOException {
        Path temporaryFile = originalFile.resolveSibling(originalFile.getFileName().toString() + ".tmp");

        try {
            try (BufferedWriter writer = Files.newBufferedWriter(
                    temporaryFile, StandardCharsets.UTF_8)) {
                action.write(writer);
            }

            try {
                Files.move(temporaryFile, originalFile,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporaryFile, originalFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            try {
                Files.deleteIfExists(temporaryFile);
            } catch (IOException cleanupError) {
                ex.addSuppressed(cleanupError);
            }
            throw new IOException("Could not save " + originalFile.getFileName()
                    + ": " + ex.getMessage(), ex);
        }
    }

    private static int parsePositiveInt(String value, String fieldName) {
        int parsed = Integer.parseInt(value);
        if (parsed <= 0) {
            throw new IllegalArgumentException(fieldName + " must be positive");
        }
        return parsed;
    }

    private static void validateText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be blank");
        }
        if (value.contains("|") || value.contains("\n") || value.contains("\r")) {
            throw new IllegalArgumentException(fieldName + " cannot contain | or line breaks");
        }
    }

    private static int findGoalIndex(List<Goal> goals, int goalId) {
        for (int i = 0; i < goals.size(); i++) {
            if (goals.get(i).getId() == goalId) {
                return i;
            }
        }
        return -1;
    }

    private static IOException invalidRecord(String filename, int lineNumber, String reason) {
        return new IOException("Invalid data in " + filename + " at line "
                + lineNumber + ": " + reason);
    }
}
