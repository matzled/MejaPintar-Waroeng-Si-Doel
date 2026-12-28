package com.mejapintar.repository;

import com.mejapintar.config.DatabaseManager;
import com.mejapintar.exception.DatabaseException;
import com.mejapintar.model.MenuItem;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MenuRepository implements Repository<MenuItem> {
    @Override
    public MenuItem save(MenuItem m) throws DatabaseException {
        String sql = "INSERT INTO menu_items (name, category, description, price, stock, badge, image_url) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, m.getName());
            ps.setString(2, m.getCategory());
            ps.setString(3, m.getDescription());
            ps.setDouble(4, m.getPrice());
            ps.setInt(5, m.getStock());
            ps.setString(6, m.getBadge());
            ps.setString(7, m.getImageUrl());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) m.setId(rs.getInt(1));
            }
            return m;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal menyimpan menu: " + e.getMessage(), e);
        }
    }

    public void updateStock(int id, int newStock) throws DatabaseException {
        String sql = "UPDATE menu_items SET stock = ? WHERE id = ?";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, Math.max(0, newStock));
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Gagal memperbarui stok: " + e.getMessage(), e);
        }
    }

    public void adjustStock(int id, int delta) throws DatabaseException {
        String sql = "UPDATE menu_items SET stock = GREATEST(0, stock + ?) WHERE id = ?";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, delta);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Gagal mengubah stok: " + e.getMessage(), e);
        }
    }

    public void delete(int id) throws DatabaseException {
        String sql = "DELETE FROM menu_items WHERE id = ?";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Gagal menghapus menu: " + e.getMessage(), e);
        }
    }

    @Override
    public MenuItem findById(int id) throws DatabaseException {
        String sql = "SELECT * FROM menu_items WHERE id = ?";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
            return null;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal mencari menu: " + e.getMessage(), e);
        }
    }

    @Override
    public List<MenuItem> findAll() throws DatabaseException {
        List<MenuItem> list = new ArrayList<>();
        String sql = "SELECT * FROM menu_items ORDER BY category, id";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal memuat daftar menu: " + e.getMessage(), e);
        }
    }

    private MenuItem map(ResultSet rs) throws SQLException {
        MenuItem m = new MenuItem();
        m.setId(rs.getInt("id"));
        m.setName(rs.getString("name"));
        m.setCategory(rs.getString("category"));
        m.setDescription(rs.getString("description"));
        m.setPrice(rs.getDouble("price"));
        m.setStock(rs.getInt("stock"));
        m.setBadge(rs.getString("badge"));
        m.setImageUrl(rs.getString("image_url"));
        return m;
    }
}
