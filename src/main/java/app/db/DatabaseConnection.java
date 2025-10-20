package app.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {
    // Connection details
    private static final String HOST = "BODA";   // Your SQL Server host
    private static final String PORT = "1433";   // Default SQL port
    private static final String DB_NAME = "Chemtech_management";

    // JDBC URL with Windows Authentication
    private static final String URL =
            "jdbc:sqlserver://BODA:1433;databaseName=Chemtech_management;integratedSecurity=true;encrypt=false;";
    // Disable SSL if not configured

    private static Connection connection;

    public static Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(URL);
        }
        return connection;
    }

    // 🔹 Test DB connection and return status message
    public static String testConnection() {
        try (Connection conn = DriverManager.getConnection(URL)) {
            if (conn != null && !conn.isClosed()) {
                return "✅ Connected to DB (Windows Auth): " + DB_NAME;
            } else {
                return "⚠️ Not connected!";
            }
        } catch (SQLException e) {
            System.out.println("❌ SQL Error: " + e.getMessage());
            return "❌ Connection failed";
        }
    }
}

