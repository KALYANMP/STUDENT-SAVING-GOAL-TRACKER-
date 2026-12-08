# Student Savings Goal Tracker

A Java 21 console application for recording short-term and long-term savings goals,
manually entered contributions, goal progress, and savings reports.

## Requirements
- JDK 21
- Eclipse IDE or another Java IDE

## Eclipse setup
1. Extract the ZIP file.
2. Open Eclipse.
3. Select **File > Import > Existing Projects into Workspace**.
4. Select the extracted `StudentSavingsGoalTracker` folder.
5. Ensure the project uses JDK 21.
6. Open `src/studentsavings/Main.java`.
7. Right-click the file and select **Run As > Java Application**.

The project includes Eclipse `.project` and `.classpath` files.

## Console menu
1. Add short-term goal
2. Add long-term goal
3. View goals and progress
4. Add contribution
5. View contribution history
6. View reports
0. Exit

## Data files
The application creates and uses the `data` folder:
- `goals.txt` — `id|type|title|targetRupees`
- `contributions.txt` — `id|goalId|amountRupees|note`
- `report.txt` — readable report output

The record files are created automatically if they are missing. The application
loads and validates existing records at startup. If a record is invalid, it stops
normal operation and reports the filename and line number so the file can be corrected.

Do not add headings or blank lines to `goals.txt` or `contributions.txt`.
The `|` character and line breaks are not allowed in titles or notes.

## Important implementation details
- Exactly seven Java classes are used.
- `Goal` is abstract. `ShortTermGoal` and `LongTermGoal` inherit from it.
- `SavingsService` contains the business rules and record collections.
- `FileManager` handles UTF-8 file reading and writing.
- `Main` contains console input and menus.
- `ArrayList` stores goals and contributions.
- `HashSet<String>` prevents duplicate normalized goal titles.
- `String[2]` and `long[2]` store savings totals by goal type.
- Progress is calculated from contribution records; no duplicate progress counters are stored.
- Each record file is written to a temporary file and then replaced.
- A successful add is reflected in memory only after the file save succeeds.

## Sample data (optional manual test)
To test with the example records, close the application and put these lines into
`data/goals.txt`:

    1|LongTerm|Laptop|15000
    2|ShortTerm|Books|2000

Then put these lines into `data/contributions.txt`:

    1|1|5000|First saving
    2|2|2000|Book fund

Restart the application. The report should show:
- Goal count: 2
- Completed goals: 1
- Total targets: Rs. 17000
- Total saved: Rs. 7000
- Total remaining: Rs. 10000
- ShortTerm: Rs. 2000
- LongTerm: Rs. 5000

The next goal ID and contribution ID will both be 3.

## Basic test checklist
- Enter a nonnumeric menu choice.
- Add a duplicate title using different capitalization.
- Try a target of 0 and a target above 1,000,000.
- Try a contribution for an unknown goal ID.
- Try an amount larger than the remaining target.
- Contribute exactly the remaining amount and check completion.
- Restart and verify that IDs continue correctly.
- Temporarily corrupt a data line and verify that startup reports its file and line.

## Project demonstration (about five minutes)
1. Add a LongTerm Laptop goal and a ShortTerm Books goal.
2. Demonstrate duplicate-title prevention and add contributions.
3. Show progress, complete one goal, and attempt an excessive contribution.
4. View and save the report.
5. Restart the application and explain inheritance, overriding, arrays, ArrayList,
   HashSet, and file handling.
