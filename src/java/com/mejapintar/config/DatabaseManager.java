package com.mejapintar.config;

import com.mejapintar.exception.DatabaseException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseManager {
    private static final String URL = "jdbc:mysql://localhost:3306/mejapintar_sidoel?useSSL=false&serverTimezone=Asia/Jakarta&allowPublicKeyRetrieval=true";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("Driver MySQL JDBC tidak ditemukan.", e);
        }
    }

    public static Connection getConnection() throws DatabaseException {
        try {
            return DriverManager.getConnection(URL, USER, PASSWORD);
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
}
