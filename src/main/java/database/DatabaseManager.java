package database;

import java.io.File;
import java.net.URL;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {
    private static final String DB_FILE_NAME = "repair_shop.db";
    private static final String DB_URL = initDbUrl();

    private static String initDbUrl() {
        File dbFile = resolveDatabaseFile();
        return "jdbc:sqlite:" + dbFile.getAbsolutePath();
    }

    /**
     * Resolves the database file location.
     * Walks up from the class location to find the project root (the folder
     * containing pom.xml), then returns repair_shop.db inside that folder.
     * Falls back to the current working directory if the walk fails.
     */
    private static File resolveDatabaseFile() {
        // Walk up from compiled class location to find the project root (contains pom.xml)
        try {
            URL codeSourceUrl = DatabaseManager.class.getProtectionDomain().getCodeSource().getLocation();
            if (codeSourceUrl != null) {
                File dir = new File(codeSourceUrl.toURI());
                if (!dir.isDirectory()) dir = dir.getParentFile();
                while (dir != null && !(new File(dir, "pom.xml").exists())) {
                    dir = dir.getParentFile();
                }
                if (dir != null) {
                    return new File(dir, DB_FILE_NAME);
                }
            }
        } catch (Exception ignored) {}

        // Fallback: current working directory
        return new File(DB_FILE_NAME);
    }

    public static String getDbUrl() {
        return DB_URL;
    }

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            System.out.println("  [CRITICAL] SQLite JDBC driver not found on classpath.");
        }
        return DriverManager.getConnection(DB_URL);
    }

    public static void initializeDatabase() {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute("PRAGMA foreign_keys = ON;");

            stmt.execute("CREATE TABLE IF NOT EXISTS customers (" +
                    "customer_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "name TEXT NOT NULL, " +
                    "phone TEXT NOT NULL)");

            stmt.execute("CREATE TABLE IF NOT EXISTS inventory (" +
                    "part_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "part_name TEXT NOT NULL, " +
                    "stock_quantity INTEGER NOT NULL, " +
                    "price REAL NOT NULL)");

            stmt.execute("CREATE TABLE IF NOT EXISTS technicians (" +
                    "tech_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "name TEXT NOT NULL, " +
                    "specialty TEXT NOT NULL)");

            stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                    "user_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "username TEXT UNIQUE NOT NULL, " +
                    "password_hash TEXT NOT NULL, " +
                    "role TEXT NOT NULL, " +
                    "email TEXT UNIQUE NOT NULL, " +
                    "reset_token TEXT, " +
                    "token_expiry DATETIME)");

            stmt.execute("CREATE TABLE IF NOT EXISTS job_cards (" +
                    "job_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "customer_id INTEGER REFERENCES customers(customer_id), " +
                    "tech_id INTEGER REFERENCES technicians(tech_id), " +
                    "device_details TEXT, " +
                    "serial_no TEXT, " +
                    "complaint TEXT, " +
                    "diagnosis TEXT, " +
                    "status TEXT NOT NULL, " +
                    "labor_charge REAL DEFAULT 0.0, " +
                    "date_created TEXT NOT NULL)");

            stmt.execute("CREATE TABLE IF NOT EXISTS job_parts (" +
                    "job_id INTEGER REFERENCES job_cards(job_id), " +
                    "part_id INTEGER REFERENCES inventory(part_id), " +
                    "quantity INTEGER NOT NULL, " +
                    "PRIMARY KEY (job_id, part_id))");

            stmt.execute("CREATE TABLE IF NOT EXISTS invoices (" +
                    "invoice_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "job_id INTEGER REFERENCES job_cards(job_id), " +
                    "discount REAL DEFAULT 0.0, " +
                    "grand_total REAL NOT NULL, " +
                    "payment_status TEXT NOT NULL)");

            System.out.println("  [✓] Database linked and all tables verified.");

        } catch (SQLException e) {
            System.out.println("  [!] Database Connection Error: " + e.getMessage());
        }
    }
}
