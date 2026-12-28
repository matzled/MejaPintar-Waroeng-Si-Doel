package com.mejapintar.repository;

import com.mejapintar.config.DatabaseManager;
import com.mejapintar.exception.DatabaseException;
import com.mejapintar.model.Order;
import com.mejapintar.model.OrderItem;
import com.mejapintar.model.enums.OrderStatus;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class OrderRepository implements Repository<Order> {
    @Override
    public Order save(Order order) throws DatabaseException {
        String sqlOrder = "INSERT INTO orders (order_code, customer_id, table_number, status, total_amount, note, created_at, payment_deadline) " +
                          "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        String sqlItem = "INSERT INTO order_items (order_id, menu_item_id, quantity, unit_price, note) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = DatabaseManager.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(sqlOrder, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, order.getOrderCode());
                if (order.getCustomerId() == null) ps.setNull(2, Types.INTEGER); else ps.setInt(2, order.getCustomerId());
                ps.setInt(3, order.getTableNumber());
                ps.setString(4, order.getStatus().name());
                ps.setDouble(5, order.getTotalAmount());
                ps.setString(6, order.getNote());
                ps.setTimestamp(7, Timestamp.valueOf(order.getCreatedAt()));
                ps.setTimestamp(8, Timestamp.valueOf(order.getPaymentDeadline()));
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) order.setId(rs.getInt(1));
                }
            }
            try (PreparedStatement psi = c.prepareStatement(sqlItem)) {
                for (OrderItem item : order.getItems()) {
                    psi.setInt(1, order.getId());
                    psi.setInt(2, item.getMenuItemId());
                    psi.setInt(3, item.getQuantity());
                    psi.setDouble(4, item.getUnitPrice());
                    psi.setString(5, item.getNote());
                    psi.addBatch();
                }
                psi.executeBatch();
            }
            c.commit();
            return order;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal menyimpan pesanan: " + e.getMessage(), e);
        }
    }

    public void updateStatus(int orderId, OrderStatus status) throws DatabaseException {
        String sql = "UPDATE orders SET status = ? WHERE id = ?";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, orderId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Gagal memperbarui status pesanan: " + e.getMessage(), e);
        }
    }

    public List<Order> findExpiredUnpaid() throws DatabaseException {
        List<Order> list = new ArrayList<>();
        String sql = "SELECT * FROM orders WHERE status = 'UNPAID' AND payment_deadline < NOW()";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Order o = mapOrder(rs);
                o.setItems(findItems(c, o.getId()));
                list.add(o);
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal mengecek pesanan kadaluarsa: " + e.getMessage(), e);
        }
    }

    @Override
    public Order findById(int id) throws DatabaseException {
        String sql = "SELECT * FROM orders WHERE id = ?";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Order o = mapOrder(rs);
                    o.setItems(findItems(c, o.getId()));
                    return o;
                }
            }
            return null;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal mencari pesanan: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Order> findAll() throws DatabaseException {
        List<Order> list = new ArrayList<>();
        String sql = "SELECT * FROM orders ORDER BY id DESC";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Order o = mapOrder(rs);
                o.setItems(findItems(c, o.getId()));
                list.add(o);
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal memuat daftar pesanan: " + e.getMessage(), e);
        }
    }

    private List<OrderItem> findItems(Connection c, int orderId) throws SQLException {
        List<OrderItem> items = new ArrayList<>();
        String sql = "SELECT oi.*, m.name AS menu_name FROM order_items oi JOIN menu_items m ON oi.menu_item_id = m.id WHERE oi.order_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrderItem oi = new OrderItem();
                    oi.setId(rs.getInt("id"));
                    oi.setMenuItemId(rs.getInt("menu_item_id"));
                    oi.setMenuName(rs.getString("menu_name"));
                    oi.setQuantity(rs.getInt("quantity"));
                    oi.setUnitPrice(rs.getDouble("unit_price"));
                    oi.setNote(rs.getString("note"));
                    items.add(oi);
                }
            }
        }
        return items;
    }

    private Order mapOrder(ResultSet rs) throws SQLException {
        Order o = new Order();
        o.setId(rs.getInt("id"));
        o.setOrderCode(rs.getString("order_code"));
        int cid = rs.getInt("customer_id");
        o.setCustomerId(rs.wasNull() ? null : cid);
        o.setTableNumber(rs.getInt("table_number"));
        o.setStatus(OrderStatus.valueOf(rs.getString("status")));
        o.setTotalAmount(rs.getDouble("total_amount"));
        o.setNote(rs.getString("note"));
        Timestamp ct = rs.getTimestamp("created_at");
        Timestamp pd = rs.getTimestamp("payment_deadline");
        if (ct != null) o.setCreatedAt(ct.toLocalDateTime());
        if (pd != null) o.setPaymentDeadline(pd.toLocalDateTime());
        return o;
    }
}
