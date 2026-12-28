package com.mejapintar.repository;

import com.mejapintar.config.DatabaseManager;
import com.mejapintar.exception.DatabaseException;
import com.mejapintar.model.CashPayment;
import com.mejapintar.model.Payment;
import com.mejapintar.model.QrisPayment;
import com.mejapintar.model.enums.PaymentStatus;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PaymentRepository implements Repository<Payment> {
    @Override
    public Payment save(Payment p) throws DatabaseException {
        String sql = "INSERT INTO payments (order_id, method, amount, status, reference_code, paid_at) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.getOrderId());
            ps.setString(2, p.getPaymentMethod().getMethodName());
            ps.setDouble(3, p.getAmount());
            ps.setString(4, p.getStatus().name());
            ps.setString(5, p.getReferenceCode());
            ps.setTimestamp(6, p.getPaidAt() != null ? Timestamp.valueOf(p.getPaidAt()) : null);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) p.setId(rs.getInt(1));
            }
            return p;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal menyimpan pembayaran: " + e.getMessage(), e);
        }
    }

    public void updateStatus(int id, PaymentStatus status) throws DatabaseException {
        String sql = "UPDATE payments SET status = ? WHERE id = ?";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Gagal memperbarui pembayaran: " + e.getMessage(), e);
        }
    }

    public Payment findByOrderId(int orderId) throws DatabaseException {
        String sql = "SELECT * FROM payments WHERE order_id = ? ORDER BY id DESC LIMIT 1";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
            return null;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal mencari pembayaran order: " + e.getMessage(), e);
        }
    }

    @Override
    public Payment findById(int id) throws DatabaseException {
        String sql = "SELECT * FROM payments WHERE id = ?";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
            return null;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal mencari pembayaran: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Payment> findAll() throws DatabaseException {
        List<Payment> list = new ArrayList<>();
        String sql = "SELECT * FROM payments ORDER BY id DESC";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal memuat pembayaran: " + e.getMessage(), e);
        }
    }

    private Payment map(ResultSet rs) throws SQLException {
        Payment p = new Payment();
        p.setId(rs.getInt("id"));
        p.setOrderId(rs.getInt("order_id"));
        p.setAmount(rs.getDouble("amount"));
        p.setStatus(PaymentStatus.valueOf(rs.getString("status")));
        String m = rs.getString("method");
        p.setPaymentMethod("QRIS".equalsIgnoreCase(m) ? new QrisPayment() : new CashPayment());
        p.setReferenceCode(rs.getString("reference_code"));
        Timestamp ts = rs.getTimestamp("paid_at");
        if (ts != null) p.setPaidAt(ts.toLocalDateTime());
        return p;
    }
}
