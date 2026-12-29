package com.mejapintar.config;

import com.mejapintar.exception.DatabaseException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseManager {
    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/mejapintar_sidoel?serverTimezone=Asia/Jakarta";
    private static final String DEFAULT_USER = "root";

    private DatabaseManager() {
        // Utility class
    }

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Driver MySQL JDBC tidak ditemukan.", e);
        }
    }

    public static Connection getConnection() throws DatabaseException {
        try {
            String url = resolveConfig("DB_URL", DEFAULT_URL);
            String user = resolveConfig("DB_USER", DEFAULT_USER);
            String password = resolveConfig("DB_PASSWORD", null);

            Properties props = new Properties();
            props.setProperty("user", user);
            if (password != null && !password.isEmpty()) {
                props.setProperty("password", password);
            }
            return DriverManager.getConnection(url, props);
        } catch (SQLException e) {
            throw new DatabaseException("Gagal terhubung ke database MySQL: " + e.getMessage(), e);
        }
    }

    public static void initSchema() throws DatabaseException {
        try (Connection conn = getConnection()) {
            if (conn == null || conn.isClosed()) {
                throw new DatabaseException("Koneksi database tidak aktif.");
            }
        } catch (SQLException e) {
            throw new DatabaseException("Validasi skema database gagal: " + e.getMessage(), e);
        }
    }

    private static String resolveConfig(String key, String fallback) {
        String env = System.getenv(key);
        if (env != null && !env.trim().isEmpty()) {
            return env.trim();
        }
        String prop = System.getProperty(key);
        if (prop != null && !prop.trim().isEmpty()) {
            return prop.trim();
        }
        return fallback;
    }
}
