package com.mejapintar.repository;

import com.mejapintar.config.DatabaseManager;
import com.mejapintar.exception.DatabaseException;
import com.mejapintar.model.DiningTable;
import com.mejapintar.model.enums.TableStatus;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TableRepository implements Repository<DiningTable> {
    @Override
    public DiningTable save(DiningTable t) throws DatabaseException {
        String sql = "INSERT INTO dining_tables (table_number, capacity, status) VALUES (?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE capacity = VALUES(capacity), status = VALUES(status)";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, t.getTableNumber());
            ps.setInt(2, t.getCapacity());
            ps.setString(3, t.getStatus().name());
            ps.executeUpdate();
            return t;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal menyimpan meja: " + e.getMessage(), e);
        }
    }

    public void updateStatus(int tableNumber, TableStatus status) throws DatabaseException {
        String sql = "UPDATE dining_tables SET status = ? WHERE table_number = ?";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, tableNumber);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Gagal memperbarui status meja: " + e.getMessage(), e);
        }
    }

    @Override
    public DiningTable findById(int tableNumber) throws DatabaseException {
        String sql = "SELECT * FROM dining_tables WHERE table_number = ?";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, tableNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new DiningTable(rs.getInt("table_number"), rs.getInt("capacity"),
                            TableStatus.valueOf(rs.getString("status")));
                }
            }
            return null;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal mencari meja: " + e.getMessage(), e);
        }
    }

    @Override
    public List<DiningTable> findAll() throws DatabaseException {
        List<DiningTable> list = new ArrayList<>();
        String sql = "SELECT * FROM dining_tables ORDER BY table_number";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new DiningTable(rs.getInt("table_number"), rs.getInt("capacity"),
                        TableStatus.valueOf(rs.getString("status"))));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal memuat daftar meja: " + e.getMessage(), e);
        }
    }
}
