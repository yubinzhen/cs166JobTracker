# Job Tracker

Job Tracker is a Java app you run in the terminal. It uses PostgreSQL to store job applications and run reports on them.

## Requirements

- JDK 17 or newer with `java` and `javac` on your `PATH`
- PostgreSQL running locally, with `psql` on your `PATH`. On Windows, look for `psql` in your PostgreSQL `bin` folder.

The PostgreSQL JDBC driver comes with the project in `lib/`.

Create the `jobtracking` database only once. If it already exists, skip the database creation command. If you've already set up the tables, go straight to **Compile and run**. Running the schema script again replaces the app's tables and deletes their data.

## Windows

### 1. Set up the database

Open PowerShell in the project folder and run these two commands. If PostgreSQL asks for a password, use the one for your `postgres` account.

```powershell
psql -h localhost -U postgres -d postgres -c "CREATE DATABASE jobtracking;"
psql -h localhost -U postgres -d jobtracking -v ON_ERROR_STOP=1 -f sql/jobtracking.sql
```

Want some data to try out the app? Run this after setting up the database.

```powershell
psql -h localhost -U postgres -d jobtracking -v ON_ERROR_STOP=1 -f sql/testdata.sql
```

### 2. Compile and run

In the same PowerShell window, replace `your_postgres_password` with your password and run the commands below.

```powershell
$env:DB_PASSWORD = "your_postgres_password"
New-Item -ItemType Directory -Force out | Out-Null
javac -encoding UTF-8 -cp "lib/postgresql-42.7.4.jar" -d out src/*.java
java -cp "out;lib/postgresql-42.7.4.jar" Main
```

## macOS

### 1. Set up the database

If you're starting from scratch, install Homebrew and run these commands in Terminal. If you already have Java and PostgreSQL, make sure PostgreSQL is running and `createdb` and `psql` are on your `PATH`.

```bash
brew install --cask temurin@17
brew install postgresql@16
brew services start postgresql@16
export PATH="$(brew --prefix postgresql@16)/bin:$PATH"
```

Open the project folder in Terminal and create the database. This uses your Mac username for PostgreSQL. If you use a different database username, put it in `DB_USER`.

```bash
export DB_USER="$(whoami)"
unset DB_PASSWORD
createdb -h localhost -U "$DB_USER" jobtracking
psql -h localhost -U "$DB_USER" -d jobtracking -v ON_ERROR_STOP=1 -f sql/jobtracking.sql

# Optional sample data
# psql -h localhost -U "$DB_USER" -d jobtracking -v ON_ERROR_STOP=1 -f sql/testdata.sql
```

### 2. Compile and run

Keep using the same Terminal window. If your database has a password, set it first with `export DB_PASSWORD="your_postgres_password"`.

```bash
mkdir -p out
javac -encoding UTF-8 -cp "lib/postgresql-42.7.4.jar" -d out src/*.java
java -cp "out:lib/postgresql-42.7.4.jar" Main
```

## Using the app

By default, the app uses `jdbc:postgresql://localhost:5432/jobtracking` and signs in as `postgres`. If your database uses a different address or username, set `DB_URL` or `DB_USER` before starting the app.

When the menu appears, choose `1` to manage users, `10` to run SQL reports, or `0` to exit.
