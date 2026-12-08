package studentsavings;

public abstract class Goal {
    private final int id;
    private final String title;
    private final int targetRupees;

    public Goal(int id, String title, int targetRupees) {
        this.id = id;
        this.title = title;
        this.targetRupees = targetRupees;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public int getTargetRupees() {
        return targetRupees;
    }

    public abstract String getGoalType();
}
