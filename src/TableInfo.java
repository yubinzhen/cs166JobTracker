import java.util.Arrays;

public class TableInfo {
    public final String name;
    public final String[] columns;
    public final String[] keys;
    public final String[] optional;

    // store the table name and its column rules
    public TableInfo(String name, String[] columns,
                     String[] keys, String[] optional) {
        this.name = name;
        this.columns = columns;
        this.keys = keys;
        this.optional = optional;
    }

    // check whether the field is part of the primary key
    public boolean isKey(String field) {
        return Arrays.asList(keys).contains(field);
    }

    // check whether the field can be left blank
    public boolean isOptional(String field) {
        return Arrays.asList(optional).contains(field);
    }

    public static final TableInfo[] TABLES = {
        new TableInfo(
            "Users",
            new String[]{"userID", "name", "email", "degree"},
            new String[]{"userID"},
            new String[]{"degree"}
        ),

        new TableInfo(
            "Company",
            new String[]{"companyID", "name", "location"},
            new String[]{"companyID"},
            new String[]{}
        ),

        new TableInfo(
            "JobPosting",
            new String[]{"jobID", "position", "postingDate", "compID"},
            new String[]{"jobID"},
            new String[]{}
        ),

        new TableInfo(
            "Applications",
            new String[]{
                "appID", "applicationDate", "status",
                "workArrangement", "userID", "jobID"
            },
            new String[]{"appID"},
            new String[]{}
        ),

        new TableInfo(
            "Interviewer",
            new String[]{
                "interviewerID", "name", "position", "compID"
            },
            new String[]{"interviewerID"},
            new String[]{}
        ),

        new TableInfo(
            "Requirement",
            new String[]{
                "jobID", "requirementNo",
                "skill", "citizenship", "experience"
            },
            new String[]{"jobID", "requirementNo"},
            new String[]{"citizenship", "experience"}
        ),

        new TableInfo(
            "Offer",
            new String[]{"userID", "companyID"},
            new String[]{"userID", "companyID"},
            new String[]{}
        ),

        new TableInfo(
            "Interview",
            new String[]{"appID", "interviewerID"},
            new String[]{"appID", "interviewerID"},
            new String[]{}
        ),

        new TableInfo(
            "Review",
            new String[]{"appID", "interviewerID"},
            new String[]{"appID", "interviewerID"},
            new String[]{}
        )
    };
}
