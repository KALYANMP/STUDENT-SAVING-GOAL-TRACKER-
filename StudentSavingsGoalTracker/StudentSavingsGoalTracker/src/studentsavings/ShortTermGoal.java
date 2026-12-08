package studentsavings;

/**
 * A short-term savings goal.
 */
public class ShortTermGoal extends Goal {

    public ShortTermGoal(int id, String title, int targetRupees) {
        super(id, title, targetRupees);
    }

    @Override
    public String getGoalType() {
        return "ShortTerm";
    }
}
