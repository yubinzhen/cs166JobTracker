# Job Tracker

Job Tracker is a Java terminal app for tracking job applications and running reports.

## Requirements

- JDK 17 or newer
- PostgreSQL with `psql` on your `PATH` (look in the PostgreSQL `bin` folder)

The JDBC driver is already in `lib/`. Use the commands below for your computer. Run the database setup once. If the database already exists, skip the command that creates it. If the tables are already set up, skip the schema script too, since it deletes and recreates the app tables.

A line marked **Optional sample data** loads example records for trying out the app.

## Windows

Start PostgreSQL and open PowerShell in the project folder. Use your `postgres` password if prompted.

```powershell
psql -h localhost -U postgres -d postgres -c "CREATE DATABASE jobtracking;"
psql -h localhost -U postgres -d jobtracking -v ON_ERROR_STOP=1 -f sql/jobtracking.sql

# Optional sample data
# psql -h localhost -U postgres -d jobtracking -v ON_ERROR_STOP=1 -f sql/testdata.sql
```

Replace `your_postgres_password` with your password, then compile and run.

```powershell
$env:DB_PASSWORD = "your_postgres_password"
New-Item -ItemType Directory -Force out | Out-Null
javac -encoding UTF-8 -cp "lib/postgresql-42.7.4.jar" -d out src/*.java
java -cp "out;lib/postgresql-42.7.4.jar" Main
```

## macOS

If you need Java and PostgreSQL, install Homebrew first and run these commands in Terminal. If you already have both, start PostgreSQL and make sure `createdb` and `psql` are on your `PATH`.

```bash
brew install --cask temurin@17
brew install postgresql@16
brew services start postgresql@16
export PATH="$(brew --prefix postgresql@16)/bin:$PATH"
```

Open the project folder in Terminal and set up the database. Change `DB_USER` if your PostgreSQL username differs from your Mac username.

```bash
export DB_USER="$(whoami)"
unset DB_PASSWORD
createdb -h localhost -U "$DB_USER" jobtracking
psql -h localhost -U "$DB_USER" -d jobtracking -v ON_ERROR_STOP=1 -f sql/jobtracking.sql

# Optional sample data
# psql -h localhost -U "$DB_USER" -d jobtracking -v ON_ERROR_STOP=1 -f sql/testdata.sql
```

Compile and run in the same Terminal window. If PostgreSQL asks for a password, set it with `export DB_PASSWORD="your_postgres_password"` before running the app.

```bash
mkdir -p out
javac -encoding UTF-8 -cp "lib/postgresql-42.7.4.jar" -d out src/*.java
java -cp "out:lib/postgresql-42.7.4.jar" Main
```

The app uses `jdbc:postgresql://localhost:5432/jobtracking` by default. Set `DB_URL` if your database is at a different address. In the menu, enter `10` for reports or `0` to exit.

## CS166 Server
#### If you're running the application on the CS166 server.

From the cs166JobTracker project directory:
```
mkdir -p out
javac -d out src/*.java
```

Start your CS166 PostgreSQL server if it isn't already running:
```
cs166_db_start
```
Create the project database:
(If the database already exists, skip this step.)
```
cs166_psql -p {PORT_#} postgres -c "CREATE DATABASE jobtracking_db;"
```

Run the main SQL schema file:
```
cs166_psql -p {PORT_#} jobtracking_test < sql/jobtracking.sql
```

This creates the nine tables needed by the application.

Populate the database with sample records:
```
cs166_psql -p {PORT_#} jobtracking_test < sql/testdata.sql
```

Set the environment variables required by the Java application:
```
export DB_URL="jdbc:postgresql://localhost:{PORT_#}/jobtracking_test"
export DB_USER="$(whoami)"
unset DB_PASSWORD
```
Launch the Job Application Tracker:
```
java -cp "out:lib/*" Main
```
Exit the Java application by selecting:
`0`

To stop the PostgreSQL server when finished:
```
cs166_db_stop
```
