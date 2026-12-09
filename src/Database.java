import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.StringJoiner;

public class Database implements AutoCloseable {
    private final Connection connection;
    private final String passwordSecret;

    // open a connection to the database
    public Database(
        String url,
        String user,
        String password
    ) throws SQLException {
        if (url == null || url.trim().isEmpty()) {
            throw new SQLException("Database URL cannot be empty.");
        }
        this.passwordSecret = password;
        try {
            connection = DriverManager.getConnection(url.trim(), user, password);
        } catch (SQLException e) {
            throw new SQLException(
                "Could not connect to PostgreSQL. Check the JDBC driver and connection settings.",
                e.getSQLState()
            );
        }
    }

    // list every row in primary key order
    public List<LinkedHashMap<String, String>> list(
        TableInfo table
    ) throws SQLException {
        TableInfo validTable = resolveTable(table);
        String sql = selectColumns(validTable)
            + " ORDER BY " + buildOrderByKeys(validTable);

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            return readResults(ps);
        } catch (SQLException e) {
            throw translateSqlException(e, "list " + validTable.name);
        }
    }

    // find a row by its primary key
    public List<LinkedHashMap<String, String>> find(
        TableInfo table,
        LinkedHashMap<String, String> keys
    ) throws SQLException {
        TableInfo validTable = resolveTable(table);
        LinkedHashMap<String, String> validKeys =
            Validation.normalizeFields(validTable, validTable.keys, keys);

        String sql = selectColumns(validTable)
            + " WHERE " + buildKeyWhereClause(validTable);

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bindFields(ps, 1, validTable.keys, validKeys);
            return readResults(ps);
        } catch (SQLException e) {
            throw translateSqlException(e, "find in " + validTable.name);
        }
    }

    // look for an exact numeric match or a case insensitive text match
    public List<LinkedHashMap<String, String>> search(
        TableInfo table,
        String field,
        String text
    ) throws SQLException {
        TableInfo validTable = resolveTable(table);
        Validation.requireValidColumn(validTable, field);

        if (text == null || text.trim().isEmpty()) {
            throw new SQLException("Search text cannot be empty.");
        }

        String cleanText = text.trim();
        String condition;
        Object parameter;
        if (Validation.isNumericField(field)) {
            condition = field + " = ?";
            parameter = Validation.parsePositiveId(field, cleanText);
        } else {
            condition = "LOWER(CAST(" + field + " AS TEXT)) LIKE LOWER(?) ESCAPE '\\'";
            parameter = "%" + escapeLike(cleanText) + "%";
        }
        String sql = selectColumns(validTable) + " WHERE " + condition
            + " ORDER BY " + buildOrderByKeys(validTable);

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setObject(1, parameter);
            return readResults(ps);
        } catch (SQLException e) {
            throw translateSqlException(e, "search " + validTable.name);
        }
    }

    // add a record after checking the rules for its table
    public void add(
        TableInfo table,
        LinkedHashMap<String, String> values
    ) throws SQLException {
        TableInfo validTable = resolveTable(table);
        if (validTable.name.equals("Applications")) {
            throw new SQLException(
                "Applications must include an initial reviewer via "
                + "addApplicationWithReviewer."
            );
        }

        LinkedHashMap<String, String> cleanValues =
            Validation.normalizeFields(validTable, validTable.columns, values);

        try {
            if (validTable.name.equals("Users")) {
                requireUniqueEmail(cleanValues.get("email"), null);
            }
            if (validTable.name.equals("Review") || validTable.name.equals("Interview")) {
                requireCompanyMatch(cleanValues.get("appID"), cleanValues.get("interviewerID"));
            }
            executeInsert(validTable, cleanValues);
        } catch (SQLException e) {
            throw translateSqlException(e, "add to " + validTable.name);
        }
    }

    // save the application and its first review in one transaction
    public void addApplicationWithReviewer(
        LinkedHashMap<String, String> values,
        String reviewer
    ) throws SQLException {
        TableInfo appTable = Validation.getTableByName("Applications");
        TableInfo reviewTable = Validation.getTableByName("Review");

        LinkedHashMap<String, String> cleanValues =
            Validation.normalizeFields(appTable, appTable.columns, values);
        String cleanReviewer = Validation.normalizeField(
            reviewTable,
            "interviewerID",
            reviewer
        );

        String appId = cleanValues.get("appID");
        LinkedHashMap<String, String> reviewValues = new LinkedHashMap<>();
        reviewValues.put("appID", appId);
        reviewValues.put("interviewerID", cleanReviewer);

        String action = "add application with reviewer";
        beginTransaction(action);
        try {
            executeInsert(appTable, cleanValues);
            requireCompanyMatch(appId, cleanReviewer);
            executeInsert(reviewTable, reviewValues);
            connection.commit();
        } catch (SQLException e) {
            rollbackAfterFailure(e);
            throw translateSqlException(e, action);
        } catch (RuntimeException | Error e) {
            rollbackAfterFailure(e);
            throw e;
        }
        finishTransaction(true);
    }

    // change one field after checking the rules that apply
    public int update(
        TableInfo table,
        LinkedHashMap<String, String> keys,
        String field,
        String value
    ) throws SQLException {
        TableInfo validTable = resolveTable(table);
        LinkedHashMap<String, String> validKeys =
            Validation.normalizeFields(validTable, validTable.keys, keys);
        Validation.requireValidColumn(validTable, field);
        if (validTable.isKey(field)) {
            throw new SQLException("Primary key column '" + field + "' cannot be updated.");
        }

        String cleanValue = Validation.normalizeField(validTable, field, value);

        String sql = "UPDATE " + validTable.name + " SET " + field + " = ?"
            + " WHERE " + buildKeyWhereClause(validTable);
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            if (validTable.name.equals("Users") && field.equals("email")) {
                requireUniqueEmail(cleanValue, validKeys.get("userID"));
            }
            checkCompanyChange(validTable, validKeys, field, cleanValue);
            bindParameter(ps, 1, field, cleanValue);
            bindFields(ps, 2, validTable.keys, validKeys);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw translateSqlException(e, "update " + validTable.name);
        }
    }

    // delete a row and roll back if it would remove the last review
    public int delete(
        TableInfo table,
        LinkedHashMap<String, String> keys
    ) throws SQLException {
        TableInfo validTable = resolveTable(table);
        LinkedHashMap<String, String> validKeys =
            Validation.normalizeFields(validTable, validTable.keys, keys);
        String action = "delete from " + validTable.name;

        if (validTable.name.equals("Review")) {
            int appId = Integer.parseInt(validKeys.get("appID"));
            beginTransaction(action);
            int deleted;
            try {
                hasRow("SELECT 1 FROM Applications WHERE appID = ? FOR UPDATE", appId);
                deleted = deleteByKey(validTable, validKeys);
                if (deleted != 0 && !hasRow("SELECT 1 FROM Review WHERE appID = ?", appId)) {
                    throw new SQLException(
                        "Cannot delete the last review for application " + appId + "."
                    );
                }
                connection.commit();
            } catch (SQLException e) {
                rollbackAfterFailure(e);
                throw translateSqlException(e, action);
            } catch (RuntimeException | Error e) {
                rollbackAfterFailure(e);
                throw e;
            }
            finishTransaction(true);
            return deleted;
        }
        try {
            return deleteByKey(validTable, validKeys);
        } catch (SQLException e) {
            throw translateSqlException(e, action);
        }
    }

    // delete a row by its primary key and return the number of rows deleted
    private int deleteByKey(TableInfo table, LinkedHashMap<String, String> keys)
        throws SQLException {
        String sql = "DELETE FROM " + table.name + " WHERE " + buildKeyWhereClause(table);
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bindFields(ps, 1, table.keys, keys);
            return ps.executeUpdate();
        }
    }

    // run the selected report and bind the user id when needed
    public List<LinkedHashMap<String, String>> report(
        int choice,
        String userId
    ) throws SQLException {
        String sql = buildReportSql(choice);
        Integer parsedUserId = null;

        if (choice == 1) {
            if (userId == null || userId.trim().isEmpty()) {
                throw new SQLException("userID is required for this report.");
            }
            parsedUserId = Validation.parsePositiveId("userID", userId.trim());
        }

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            if (choice == 1) {
                ps.setInt(1, parsedUserId);
            }
            return readResults(ps);
        } catch (SQLException e) {
            throw translateSqlException(e, "run report " + choice);
        }
    }

    // close the database connection
    @Override
    public void close() throws SQLException {
        connection.close();
    }

    // get the sql for the selected report
    public static String buildReportSql(int choice) throws SQLException {
        return Reports.buildReportSql(choice);
    }

    // look up the table in the list of supported tables
    public static TableInfo resolveTable(TableInfo table) throws SQLException {
        return Validation.resolveTable(table);
    }

    // check and clean the primary key values
    public static LinkedHashMap<String, String> validateKeys(
        TableInfo table,
        LinkedHashMap<String, String> keys
    ) throws SQLException {
        return Validation.validateKeys(table, keys);
    }

    // check and clean one field value
    public static String validateSingleField(
        TableInfo table,
        String field,
        String rawValue
    ) throws SQLException {
        return Validation.validateSingleField(table, field, rawValue);
    }

    // escape wildcard characters so text searches treat them literally
    private static String escapeLike(String text) {
        return text
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_");
    }

    // build the select and from clauses for the table
    private static String selectColumns(TableInfo table) {
        return "SELECT " + String.join(", ", table.columns) + " FROM " + table.name;
    }

    // sort rows by their primary key columns
    private static String buildOrderByKeys(TableInfo table) {
        return String.join(" ASC, ", table.keys) + " ASC";
    }

    // build the filters for all primary key columns
    private static String buildKeyWhereClause(TableInfo table) {
        StringJoiner conditions = new StringJoiner(" AND ");
        for (String key : table.keys) {
            conditions.add(key + " = ?");
        }
        return conditions.toString();
    }

    // bind values in column order starting at the given position
    private static void bindFields(
        PreparedStatement ps, int startIndex, String[] fields, LinkedHashMap<String, String> values
    ) throws SQLException {
        for (String field : fields) {
            bindParameter(ps, startIndex++, field, values.get(field));
        }
    }

    // bind a value using the database type for its field
    private static void bindParameter(
        PreparedStatement ps,
        int index,
        String field,
        String value
    ) throws SQLException {
        if (Validation.isNumericField(field)) {
            ps.setInt(index, Integer.parseInt(value));
        } else if (Validation.isDateField(field)) {
            ps.setDate(index, Validation.parseDate(field, value));
        } else {
            ps.setString(index, value);
        }
    }

    // insert a row using the values for each column
    private void executeInsert(
        TableInfo table,
        LinkedHashMap<String, String> values
    ) throws SQLException {
        String placeholders = String.join(", ", Collections.nCopies(table.columns.length, "?"));

        String sql = "INSERT INTO " + table.name + " ("
            + String.join(", ", table.columns)
            + ") VALUES (" + placeholders + ")";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bindFields(ps, 1, table.columns, values);
            ps.executeUpdate();
        }
    }

    // reject an email used by another account even if the letter case differs
    private void requireUniqueEmail(String email, String userId) throws SQLException {
        boolean duplicate;
        if (userId == null) {
            duplicate = hasRow("SELECT 1 FROM Users WHERE LOWER(email) = LOWER(?)", email);
        } else {
            String sql = "SELECT 1 FROM Users other "
                + "JOIN Users target ON target.userID = ? "
                + "WHERE LOWER(other.email) = LOWER(?) AND other.userID <> target.userID";
            duplicate = hasRow(sql, Integer.parseInt(userId), email);
        }
        if (duplicate) {
            throw new SQLException("A user with that email already exists.");
        }
    }

    // check that the interviewer works for the company offering the job
    private void requireCompanyMatch(String appId, String interviewerId) throws SQLException {
        String sql = "SELECT 1 FROM Applications a "
            + "JOIN JobPosting j ON j.jobID = a.jobID "
            + "JOIN Interviewer iv ON iv.compID = j.compID "
            + "WHERE a.appID = ? AND iv.interviewerID = ?";
        if (!hasRow(sql, Integer.parseInt(appId), Integer.parseInt(interviewerId))) {
            throw new SQLException(
                "The application and interviewer must exist and belong to the same company."
            );
        }
    }

    // reject changes that would leave a reviewer or interviewer tied to a different company
    private void checkCompanyChange(
        TableInfo table, LinkedHashMap<String, String> keys, String field, String value
    ) throws SQLException {
        String condition;
        if (table.name.equals("JobPosting") && field.equals("compID")) {
            condition = "a.jobID = ? AND iv.compID <> ?";
        } else if (table.name.equals("Interviewer") && field.equals("compID")) {
            condition = "iv.interviewerID = ? AND j.compID <> ?";
        } else if (table.name.equals("Applications") && field.equals("jobID")) {
            condition = "a.appID = ? AND iv.compID <> (SELECT compID FROM JobPosting WHERE jobID = ?)";
        } else {
            return;
        }

        String sql = "SELECT 1 FROM ("
            + "SELECT appID, interviewerID FROM Review UNION ALL "
            + "SELECT appID, interviewerID FROM Interview"
            + ") related JOIN Applications a ON a.appID = related.appID "
            + "JOIN JobPosting j ON j.jobID = a.jobID "
            + "JOIN Interviewer iv ON iv.interviewerID = related.interviewerID "
            + "WHERE " + condition + " LIMIT 1";
        int id = Integer.parseInt(keys.get(table.keys[0]));
        if (hasRow(sql, id, Integer.parseInt(value))) {
            throw new SQLException(
                "This change would leave an existing reviewer or interviewer in a different company."
            );
        }
    }

    // run a query and check whether it returns a row
    private boolean hasRow(String sql, Object... parameters) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) {
                ps.setObject(i + 1, parameters[i]);
            }
            try (ResultSet rows = ps.executeQuery()) {
                return rows.next();
            }
        }
    }

    // read the results into maps that keep the column order
    private List<LinkedHashMap<String, String>> readResults(PreparedStatement ps)
        throws SQLException {
        List<LinkedHashMap<String, String>> rows = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            ResultSetMetaData meta = rs.getMetaData();
            int columnCount = meta.getColumnCount();

            while (rs.next()) {
                LinkedHashMap<String, String> row = new LinkedHashMap<>();
                for (int i = 1; i <= columnCount; i++) {
                    String label = meta.getColumnLabel(i);
                    Object value = rs.getObject(i);
                    row.put(label, value == null ? null : value.toString());
                }
                rows.add(row);
            }
        }
        return rows;
    }

    // turn off automatic commits before writing
    private void beginTransaction(String action) throws SQLException {
        try {
            connection.setAutoCommit(false);
        } catch (SQLException e) {
            throw translateSqlException(e, action);
        }
    }

    // roll back the write and keep the original error if cleanup also fails
    private void rollbackAfterFailure(Throwable failure) throws SQLException {
        try {
            finishTransaction(false);
        } catch (SQLException cleanupFailure) {
            cleanupFailure.addSuppressed(failure);
            throw cleanupFailure;
        }
    }

    // roll back if needed and turn automatic commits back on
    private void finishTransaction(boolean committed) throws SQLException {
        try {
            if (!committed) {
                connection.rollback();
            }
            connection.setAutoCommit(true);
        } catch (SQLException e) {
            String message;
            if (committed) {
                message = "Changes were saved, but the connection could not be reset. Reconnect before continuing.";
            } else {
                message = "Transaction cleanup failed. Reconnect before continuing.";
            }
            SQLException error = new SQLException(message, e.getSQLState());
            discardConnection(error);
            throw error;
        }
    }

    // close a connection that could not be safely reset
    private void discardConnection(SQLException error) {
        try {
            connection.close();
        } catch (SQLException e) {
            error.addSuppressed(translateSqlException(e, "close the database connection"));
        }
    }

    // turn a database error into a message the user can understand
    private SQLException translateSqlException(SQLException e, String action) {
        String state = e.getSQLState();
        if (state == null) {
            String message = e.getMessage();
            if (message == null) {
                message = "Database error while attempting to " + action + ".";
            }
            if (passwordSecret != null && !passwordSecret.isEmpty()) {
                message = message.replace(passwordSecret, "***");
            }
            return new SQLException(message);
        }

        String message;
        if (state.equals("23505")) {
            message = "A record with that key or unique value already exists.";
        } else if (state.equals("23503")) {
            if (action.startsWith("delete")) {
                message = "Cannot delete this record because other records reference it.";
            } else {
                message = "A referenced record does not exist.";
            }
        } else if (state.equals("23502") || state.equals("23514")) {
            message = "A required value is missing or a value violates a database constraint.";
        } else if (state.equals("40001") || state.equals("40P01")) {
            message = "The transaction conflicted with another operation. Try again.";
        } else if (state.startsWith("08")) {
            message = "The PostgreSQL connection failed. Reconnect before continuing.";
        } else if (state.startsWith("22")) {
            message = "A value has an invalid format, is too long, or is out of range.";
        } else {
            message = "Database error while attempting to " + action + " (SQLSTATE " + state + ").";
        }
        return new SQLException(message, state);
    }
}
