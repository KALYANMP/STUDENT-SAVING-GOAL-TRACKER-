package studentsavings;

/**
 * A long-term savings goal.
 */
public class LongTermGoal extends Goal {

    public LongTermGoal(int id, String title, int targetRupees) {
        super(id, title, targetRupees);
    }

    @Override
    public String getGoalType() {
        return "LongTerm";
    }
}
