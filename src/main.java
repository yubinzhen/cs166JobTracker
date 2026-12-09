public class Main {
    // read the connection settings and start the console app
    public static void main(String[] args) {
        String url = System.getenv().getOrDefault(
            "DB_URL",
            "jdbc:postgresql://localhost:5432/jobtracking"
        );

        String user = System.getenv().getOrDefault(
            "DB_USER", "postgres"
        );

        String password = System.getenv().getOrDefault(
            "DB_PASSWORD", ""
        );

        try (Database db = new Database(url, user, password)) {
            new ConsoleUI(db).start();
        } catch (Exception e) {
            System.out.println(
                "Could not start: " + e.getMessage()
            );
            System.out.println(
                "Check your PostgreSQL connection settings."
            );
        }
    }
}
