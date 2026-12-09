import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;

final class Validation {
    private static final String EMAIL_REGEX =
        "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
    private static final List<String> ALLOWED_STATUSES = List.of(
        "Applied", "Under Review", "Interviewing", "Offered", "Rejected", "Withdrawn"
    );
    private static final List<String> ALLOWED_ARRANGEMENTS = List.of("Remote", "Hybrid", "On-site");

    // prevent creation of a validation object since all methods are static
    private Validation() {
    }

    // check the table name and return the definition used by the app
    static TableInfo resolveTable(
        TableInfo table
    ) throws SQLException {
        if (table == null || table.name == null) {
            throw new SQLException("Table cannot be null.");
        }
        return getTableByName(table.name);
    }

    // check and clean all primary key values
    static LinkedHashMap<String, String> validateKeys(
        TableInfo table,
        LinkedHashMap<String, String> keys
    ) throws SQLException {
        TableInfo validTable = resolveTable(table);
        return normalizeFields(validTable, validTable.keys, keys);
    }

    // check the requested fields and store their cleaned values in order
    static LinkedHashMap<String, String> normalizeFields(
        TableInfo table, String[] fields, LinkedHashMap<String, String> values
    ) throws SQLException {
        if (values == null) {
            throw new SQLException("Record values cannot be null.");
        }
        LinkedHashMap<String, String> normalized = new LinkedHashMap<>();
        for (String field : fields) {
            normalized.put(field, normalizeField(table, field, values.get(field)));
        }
        return normalized;
    }

    // check that the field belongs to the table before validating its value
    static String validateSingleField(
        TableInfo table,
        String field,
        String rawValue
    ) throws SQLException {
        TableInfo validTable = resolveTable(table);
        requireValidColumn(validTable, field);
        return normalizeField(validTable, field, rawValue);
    }

    // trim a value and check the rules for its field
    static String normalizeField(
        TableInfo table, String field, String rawValue
    ) throws SQLException {
        String trimmed = rawValue == null ? null : rawValue.trim();
        if (trimmed == null || trimmed.isEmpty()) {
            if (table.isOptional(field)) {
                return null;
            }
            throw new SQLException(field + " is required.");
        }

        if (isNumericField(field)) {
            parsePositiveId(field, trimmed);
        } else if (isDateField(field)) {
            parseDate(field, trimmed);
        } else if (field.equals("email") && !trimmed.matches(EMAIL_REGEX)) {
            throw new SQLException("Invalid email address format.");
        } else if (field.equals("status") && !ALLOWED_STATUSES.contains(trimmed)) {
            throw new SQLException("Allowed statuses: " + String.join(", ", ALLOWED_STATUSES));
        } else if (field.equals("workArrangement") && !ALLOWED_ARRANGEMENTS.contains(trimmed)) {
            throw new SQLException("Allowed work arrangements: " + String.join(", ", ALLOWED_ARRANGEMENTS));
        }

        return trimmed;
    }

    // find the table definition with the given name
    static TableInfo getTableByName(String name) throws SQLException {
        for (TableInfo table : TableInfo.TABLES) {
            if (table.name.equals(name)) {
                return table;
            }
        }
        throw new SQLException("Unknown table: " + name);
    }

    // reject fields that are missing from the table definition
    static void requireValidColumn(
        TableInfo table,
        String field
    ) throws SQLException {
        if (field == null || !Arrays.asList(table.columns).contains(field)) {
            throw new SQLException(
                "Invalid column '" + field + "' for table " + table.name + "."
            );
        }
    }

    // check whether the field stores a number
    static boolean isNumericField(String field) {
        return field.equals("userID")
            || field.equals("companyID")
            || field.equals("jobID")
            || field.equals("compID")
            || field.equals("appID")
            || field.equals("interviewerID")
            || field.equals("requirementNo");
    }

    // check whether the field stores a date
    static boolean isDateField(String field) {
        return field.equals("applicationDate")
            || field.equals("postingDate");
    }

    // read an id and check that it is within the allowed range
    static int parsePositiveId(
        String field,
        String value
    ) throws SQLException {
        int max = field.equals("requirementNo") ? 999 : 999999999;
        try {
            int number = Integer.parseInt(value);
            if (number >= 1 && number <= max) {
                return number;
            }
        } catch (NumberFormatException ignored) {
        }
        throw new SQLException(field + " must be an integer between 1 and " + max + ".");
    }

    // read a date and report a format error if it is invalid
    static Date parseDate(
        String field,
        String value
    ) throws SQLException {
        try {
            return Date.valueOf(LocalDate.parse(value));
        } catch (DateTimeParseException | IllegalArgumentException e) {
            throw new SQLException(
                field + " must be a valid date in YYYY-MM-DD format."
            );
        }
    }
}
