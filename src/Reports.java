import java.sql.SQLException;

final class Reports {
    // prevent creation of a reports object since all methods are static
    private Reports() {
    }

    // return the sql for the selected report number
    static String buildReportSql(int choice) throws SQLException {
        switch (choice) {
            case 1:
                return "SELECT a.appID, u.name AS applicantName, "
                    + "c.name AS companyName, j.position, "
                    + "a.applicationDate, a.status, a.workArrangement "
                    + "FROM Applications a "
                    + "JOIN Users u ON a.userID = u.userID "
                    + "JOIN JobPosting j ON a.jobID = j.jobID "
                    + "JOIN Company c ON j.compID = c.companyID "
                    + "WHERE a.userID = ? "
                    + "ORDER BY a.applicationDate DESC, a.appID ASC";
            case 2:
                return "SELECT c.companyID, c.name AS companyName, "
                    + "c.location, COUNT(a.appID) AS applicationCount "
                    + "FROM Company c "
                    + "LEFT JOIN JobPosting j ON j.compID = c.companyID "
                    + "LEFT JOIN Applications a ON a.jobID = j.jobID "
                    + "GROUP BY c.companyID, c.name, c.location "
                    + "ORDER BY applicationCount DESC, c.companyID ASC";
            case 3:
                return "SELECT j.jobID, j.position, j.postingDate, "
                    + "c.name AS companyName "
                    + "FROM JobPosting j "
                    + "JOIN Company c ON j.compID = c.companyID "
                    + "WHERE NOT EXISTS ("
                    + "SELECT 1 FROM Requirement r WHERE r.jobID = j.jobID"
                    + ") "
                    + "ORDER BY j.jobID ASC";
            case 4:
                return "SELECT a.appID, u.name AS applicantName, "
                    + "c.name AS companyName, j.position, "
                    + "a.applicationDate, a.status "
                    + "FROM Applications a "
                    + "JOIN Users u ON a.userID = u.userID "
                    + "JOIN JobPosting j ON a.jobID = j.jobID "
                    + "JOIN Company c ON j.compID = c.companyID "
                    + "WHERE NOT EXISTS ("
                    + "SELECT 1 FROM Interview i WHERE i.appID = a.appID"
                    + ") "
                    + "ORDER BY a.appID ASC";
            case 5:
                return "SELECT iv.interviewerID, iv.name, iv.position, "
                    + "c.name AS companyName, "
                    + "COALESCE(rv.reviewCount, 0) AS reviewCount, "
                    + "COALESCE(it.interviewCount, 0) AS interviewCount "
                    + "FROM Interviewer iv "
                    + "JOIN Company c ON iv.compID = c.companyID "
                    + "LEFT JOIN ("
                    + "SELECT interviewerID, COUNT(*) AS reviewCount "
                    + "FROM Review GROUP BY interviewerID"
                    + ") rv ON rv.interviewerID = iv.interviewerID "
                    + "LEFT JOIN ("
                    + "SELECT interviewerID, COUNT(*) AS interviewCount "
                    + "FROM Interview GROUP BY interviewerID"
                    + ") it ON it.interviewerID = iv.interviewerID "
                    + "ORDER BY (COALESCE(rv.reviewCount, 0) + "
                    + "COALESCE(it.interviewCount, 0)) DESC, "
                    + "iv.interviewerID ASC";
            case 6:
                return "SELECT c.companyID, c.name AS companyName, "
                    + "c.location "
                    + "FROM Company c "
                    + "WHERE EXISTS ("
                    + "SELECT 1 FROM JobPosting j WHERE j.compID = c.companyID"
                    + ") "
                    + "AND NOT EXISTS ("
                    + "SELECT 1 FROM JobPosting j "
                    + "WHERE j.compID = c.companyID "
                    + "AND NOT EXISTS ("
                    + "SELECT 1 FROM Requirement r WHERE r.jobID = j.jobID"
                    + ")"
                    + ") "
                    + "ORDER BY c.companyID ASC";
            default:
                throw new SQLException("Invalid report choice: " + choice);
        }
    }
}
