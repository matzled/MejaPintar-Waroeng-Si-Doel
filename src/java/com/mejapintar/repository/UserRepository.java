package com.mejapintar.repository;

import com.mejapintar.config.DatabaseManager;
import com.mejapintar.exception.DatabaseException;
import com.mejapintar.model.Admin;
import com.mejapintar.model.Customer;
import com.mejapintar.model.User;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserRepository implements Repository<User> {
    @Override
    public User save(User entity) throws DatabaseException {
        String sql = "INSERT INTO users (name, email, password_hash, role, phone) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, entity.getName());
            ps.setString(2, entity.getEmail());
            ps.setString(3, entity.getPasswordHash());
            ps.setString(4, entity.getRole().name());
            ps.setString(5, entity instanceof Customer ? ((Customer) entity).getPhone() : null);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) entity.setId(rs.getInt(1));
            }
            return entity;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal menyimpan user: " + e.getMessage(), e);
        }
    }

    @Override
    public User findById(int id) throws DatabaseException {
        String sql = "SELECT * FROM users WHERE id = ?";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
            return null;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal mencari user: " + e.getMessage(), e);
        }
    }

    public User findByEmail(String email) throws DatabaseException {
        String sql = "SELECT * FROM users WHERE email = ?";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
            return null;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal mencari user berdasarkan email: " + e.getMessage(), e);
        }
    }

    @Override
    public List<User> findAll() throws DatabaseException {
        List<User> list = new ArrayList<>();
        String sql = "SELECT * FROM users ORDER BY id";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal memuat daftar user: " + e.getMessage(), e);
        }
    }

    private User map(ResultSet rs) throws SQLException {
        String role = rs.getString("role");
        if ("ADMIN".equalsIgnoreCase(role)) {
            return new Admin(rs.getInt("id"), rs.getString("name"), rs.getString("email"), rs.getString("password_hash"));
        }
        return new Customer(rs.getInt("id"), rs.getString("name"), rs.getString("email"), rs.getString("password_hash"), rs.getString("phone"));
    }
}
