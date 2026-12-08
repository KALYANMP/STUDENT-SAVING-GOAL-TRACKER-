package studentsavings;

/**
 * One manually entered contribution toward a goal.
 */
public class Contribution {
    private final int id;
    private final int goalId;
    private final int amountRupees;
    private final String note;

    public Contribution(int id, int goalId, int amountRupees, String note) {
        this.id = id;
        this.goalId = goalId;
        this.amountRupees = amountRupees;
        this.note = note;
    }

    public int getId() {
        return id;
    }

    public int getGoalId() {
        return goalId;
    }

    public int getAmountRupees() {
        return amountRupees;
    }

    public String getNote() {
        return note;
    }

    public void showDetails() {
        System.out.println("Contribution ID: " + id
                + " | Goal ID: " + goalId
                + " | Amount: Rs. " + amountRupees
                + " | Note: " + note);
    }
}
