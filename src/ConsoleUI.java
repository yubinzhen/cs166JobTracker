import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class ConsoleUI {
    private final Database db;
    private final Scanner input = new Scanner(System.in);

    // store the database used by the console
    public ConsoleUI(Database db) {
        this.db = db;
    }

    // show the main menu until the user chooses to exit
    public void start() {
        System.out.println("Connected to PostgreSQL.");

        while (true) {
            System.out.println(
                "\n========== JOB APPLICATION TRACKER =========="
            );

            for (int i = 0; i < TableInfo.TABLES.length; i++) {
                System.out.println(
                    (i + 1) + ". Manage " + TableInfo.TABLES[i].name
                );
            }

            System.out.println("10. SQL Reports");
            System.out.println("0. Exit");

            int choice = readChoice("Choose: ", 0, 10);

            if (choice == 0) {
                System.out.println("You have exited the application. Goodbye!");
                return;
            }

            if (choice == 10) {
                reportsMenu();
            } else {
                tableMenu(TableInfo.TABLES[choice - 1]);
            }
        }
    }

    // show the available actions for the selected table
    private void tableMenu(TableInfo table) {
        while (true) {
            System.out.println(
                "\n------ " + table.name.toUpperCase() + " ------"
            );
            System.out.println("1. View all");
            System.out.println("2. Find by primary key");
            System.out.println("3. Search by field");
            System.out.println("4. Add record");
            System.out.println("5. Update record");
            System.out.println("6. Delete record");
            System.out.println("0. Back");

            int choice = readChoice("Choose: ", 0, 6);

            if (choice == 0) {
                return;
            }

            try {
                switch (choice) {
                    case 1:
                        printRows(db.list(table));
                        break;
                    case 2:
                        printRows(db.find(table, askKeys(table)));
                        break;
                    case 3:
                        search(table);
                        break;
                    case 4:
                        add(table);
                        break;
                    case 5:
                        update(table);
                        break;
                    case 6:
                        delete(table);
                        break;
                    default:
                        break;
                }
            } catch (Exception e) {
                System.out.println(
                    "Operation failed: " + e.getMessage()
                );
            }
        }
    }

    // ask for a column and search text then display the results
    private void search(TableInfo table) throws Exception {
        int number = chooseField(
            "Search by", table.columns
        );

        String field = table.columns[number];
        String text = ask("Enter search text: ");

        printRows(db.search(table, field, text));
    }

    // collect the values for a new record and save it after confirmation
    private void add(TableInfo table) throws Exception {
        System.out.println("\nAdd " + table.name + ":");

        LinkedHashMap<String, String> values =
            new LinkedHashMap<>();

        for (String field : table.columns) {
            values.put(
                field,
                readField(field, table.isOptional(field))
            );
        }

        String reviewer = null;

        // every application must have a reviewer
        if (table.name.equals("Applications")) {
            reviewer = readField("interviewerID", false);
        }

        if (!confirm("Save this record?")) {
            return;
        }

        if (table.name.equals("Applications")) {
            db.addApplicationWithReviewer(values, reviewer);
        } else {
            db.add(table, values);
        }

        System.out.println("Record added successfully.");
    }

    // choose a field that can be edited and save the new value
    private void update(TableInfo table) throws Exception {
        List<String> editable = new ArrayList<>();

        for (String field : table.columns) {
            if (!table.isKey(field)) {
                editable.add(field);
            }
        }

        if (editable.isEmpty()) {
            System.out.println(
                "No editable fields. Delete and re-add instead."
            );
            return;
        }

        LinkedHashMap<String, String> keys = askKeys(table);

        int number = chooseField(
            "Field to update",
            editable.toArray(new String[0])
        );

        String field = editable.get(number);
        String value = readField(
            field, table.isOptional(field)
        );

        if (!confirm("Save this change?")) {
            return;
        }

        int changed = db.update(table, keys, field, value);

        if (changed == 0) {
            System.out.println("Record not found.");
        } else {
            System.out.println("Record updated successfully.");
        }
    }

    // ask for the primary key and confirm before deleting the record
    private void delete(TableInfo table) throws Exception {
        LinkedHashMap<String, String> keys = askKeys(table);

        if (!confirm("Delete this record permanently?")) {
            return;
        }

        int changed = db.delete(table, keys);

        if (changed == 0) {
            System.out.println("Record not found.");
        } else {
            System.out.println("Record deleted successfully.");
        }
    }

    // ask for the values that make up the primary key
    private LinkedHashMap<String, String> askKeys(
        TableInfo table
    ) {
        LinkedHashMap<String, String> keys =
            new LinkedHashMap<>();

        for (String field : table.keys) {
            keys.put(field, readField(field, false));
        }

        return keys;
    }

    // let the user choose a report and display the results
    private void reportsMenu() {
        String[] names = {
            "Application history by user",
            "Companies ranked by applications",
            "Job postings without requirements",
            "Applications without interviews",
            "Interviewer activity report",
            "Companies where every posting has requirements"
        };

        while (true) {
            System.out.println("\n------ SQL REPORTS ------");

            for (int i = 0; i < names.length; i++) {
                System.out.println(
                    (i + 1) + ". " + names[i]
                );
            }

            System.out.println("0. Back");

            int choice = readChoice(
                "Choose: ", 0, names.length
            );

            if (choice == 0) {
                return;
            }

            try {
                String userId = null;

                if (choice == 1) {
                    userId = readField("userID", false);
                }

                printRows(db.report(choice, userId));

            } catch (Exception e) {
                System.out.println(
                    "Report failed: " + e.getMessage()
                );
            }
        }
    }

    // ask for a value until it passes the input checks
    private String readField(
        String field, boolean optional
    ) {
        while (true) {
            String message = field;

            if (optional) {
                message += " (optional)";
            }

            String value = ask(message + ": ");

            if (value.isEmpty()) {
                if (optional) {
                    return null;
                }
                System.out.println("This field is required.");
                continue;
            }

            // check numeric ids
            if (isNumericField(field)) {
                try {
                    long number = Long.parseLong(value);
                    long max = field.equals("requirementNo")
                        ? 999 : 999999999;

                    if (number < 1 || number > max) {
                        throw new NumberFormatException();
                    }
                } catch (NumberFormatException e) {
                    System.out.println(
                        "Enter a valid positive numeric ID."
                    );
                    continue;
                }
            }

            // check dates
            if (field.equals("applicationDate") ||
                field.equals("postingDate")) {
                try {
                    LocalDate.parse(value);
                } catch (DateTimeParseException e) {
                    System.out.println(
                        "Use YYYY-MM-DD format."
                    );
                    continue;
                }
            }

            // check email format
            if (field.equals("email")) {
                if (!value.matches(
                    "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
                )) {
                    System.out.println("Invalid email address.");
                    continue;
                }
            }

            // check application status
            if (field.equals("status")) {
                String[] statuses = {
                    "Applied",
                    "Under Review",
                    "Interviewing",
                    "Offered",
                    "Rejected",
                    "Withdrawn"
                };

                if (!contains(statuses, value)) {
                    System.out.println(
                        "Allowed: Applied, Under Review, " +
                        "Interviewing, Offered, Rejected, Withdrawn"
                    );
                    continue;
                }
            }

            // check work arrangement
            if (field.equals("workArrangement")) {
                String[] options = {
                    "Remote", "Hybrid", "On-site"
                };

                if (!contains(options, value)) {
                    System.out.println(
                        "Allowed: Remote, Hybrid, On-site"
                    );
                    continue;
                }
            }

            return value;
        }
    }

    // check whether the list contains the given value
    private boolean contains(
        String[] allowed, String value
    ) {
        for (String item : allowed) {
            if (item.equals(value)) {
                return true;
            }
        }
        return false;
    }

    // check whether the field expects a number
    private boolean isNumericField(String field) {
        return 
            field.equals("userID") ||
            field.equals("companyID") ||
            field.equals("jobID") ||
            field.equals("compID") ||
            field.equals("appID") ||
            field.equals("interviewerID") ||
            field.equals("requirementNo");
    }

    // show the field choices and return the selected index
    private int chooseField(
        String title, String[] fields
    ) {
        System.out.println("\n" + title + ":");

        for (int i = 0; i < fields.length; i++) {
            System.out.println(
                (i + 1) + ". " + fields[i]
            );
        }

        return readChoice(
            "Choose field: ", 1, fields.length
        ) - 1;
    }

    // read a menu choice within the allowed range
    private int readChoice(
        String prompt, int min, int max
    ) {
        while (true) {
            String value = ask(prompt);

            try {
                int number = Integer.parseInt(value);

                if (number >= min && number <= max) {
                    return number;
                }
            } catch (NumberFormatException e) {
                // ask again
            }

            System.out.println(
                "Enter a number from " + min + " to " + max
            );
        }
    }

    // check whether the user confirmed the action
    private boolean confirm(String message) {
        String answer = ask(message + " (y/n): ");
        return answer.equalsIgnoreCase("y");
    }

    // show a prompt and read one line of input
    private String ask(String prompt) {
        System.out.print(prompt);

        if (!input.hasNextLine()) {
            System.out.println("Input ended.");
            System.exit(0);
        }

        return input.nextLine().trim();
    }

    // display the results as a text table
    private void printRows(
        List<LinkedHashMap<String, String>> rows
    ) {
        if (rows.isEmpty()) {
            System.out.println("No records found.");
            return;
        }

        List<String> headers =
            new ArrayList<>(rows.get(0).keySet());

        for (String header : headers) {
            System.out.printf("%-23.23s", header);
        }
        System.out.println();

        for (String header : headers) {
            System.out.print("-----------------------");
        }
        System.out.println();

        for (Map<String, String> row : rows) {
            for (String header : headers) {
                String value = row.get(header);

                System.out.printf(
                    "%-23.23s",
                    value == null ? "(null)" : value
                );
            }
            System.out.println();
        }

        System.out.println("Rows shown: " + rows.size());
    }
}
