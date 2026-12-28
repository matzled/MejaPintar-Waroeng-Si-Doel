package com.mejapintar.repository;

import com.mejapintar.config.DatabaseManager;
import com.mejapintar.exception.DatabaseException;
import com.mejapintar.model.QueueTicket;
import com.mejapintar.model.enums.QueueStatus;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class QueueRepository implements Repository<QueueTicket> {
    private static final Object SAVE_LOCK = new Object();

    @Override
    public QueueTicket save(QueueTicket q) throws DatabaseException {
        synchronized (SAVE_LOCK) {
            Connection c = null;
            try {
                c = DatabaseManager.getConnection();
                c.setAutoCommit(false);

                // 1. Validasi meja harus ada dan berstatus AVAILABLE (lock baris meja)
                if (q.getTableNumber() != null) {
                    String tableSql = "SELECT status FROM dining_tables WHERE table_number = ? FOR UPDATE";
                    try (PreparedStatement ps = c.prepareStatement(tableSql)) {
                        ps.setInt(1, q.getTableNumber());
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new DatabaseException("Nomor meja " + q.getTableNumber() + " tidak ditemukan.");
                            }
                            String status = rs.getString("status");
                            if (!"AVAILABLE".equalsIgnoreCase(status)) {
                                throw new DatabaseException(
                                        "Meja " + q.getTableNumber() + " sedang dipesan (RESERVED)."
                                                + " Tiket hanya dapat diambil untuk meja yang berstatus AVAILABLE."
                                );
                            }
                        }
                    }

                    // 2. Pastikan belum ada tiket aktif (WAITING/CALLED) HARI INI untuk meja yang sama
                    String dupTableSql = "SELECT queue_number FROM queue_tickets "
                            + "WHERE table_number = ? AND queue_date = CURDATE() "
                            + "AND status IN ('WAITING', 'CALLED') LIMIT 1 FOR UPDATE";
                    try (PreparedStatement ps = c.prepareStatement(dupTableSql)) {
                        ps.setInt(1, q.getTableNumber());
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                int existingNum = rs.getInt("queue_number");
                                throw new DatabaseException(
                                        "Meja " + q.getTableNumber() + " sudah memiliki tiket antrean aktif hari ini (#"
                                                + String.format("%02d", existingNum) + "). Tidak dapat mengambil tiket ganda."
                                );
                            }
                        }
                    }
                }

                // 3. Pastikan customer yang sedang login belum punya tiket aktif ganda HARI INI
                if (q.getCustomerId() != null) {
                    String dupCustSql = "SELECT queue_number FROM queue_tickets "
                            + "WHERE customer_id = ? AND queue_date = CURDATE() "
                            + "AND status IN ('WAITING', 'CALLED') LIMIT 1 FOR UPDATE";
                    try (PreparedStatement ps = c.prepareStatement(dupCustSql)) {
                        ps.setInt(1, q.getCustomerId());
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                int existingNum = rs.getInt("queue_number");
                                throw new DatabaseException(
                                        "Akun Anda sudah memiliki tiket antrean aktif hari ini (#"
                                                + String.format("%02d", existingNum)
                                                + "). Batalkan tiket tersebut sebelum mengambil tiket baru."
                                );
                            }
                        }
                    }
                }

                // 4. Hitung nomor antrean berikutnya PER HARI (mulai dari #01 lagi saat beda hari)
                //    dan dijamin unik per tanggal via UNIQUE KEY (queue_date, queue_number)
                String numSql = "SELECT COALESCE(MAX(queue_number), 0) + 1 FROM queue_tickets "
                        + "WHERE queue_date = CURDATE() FOR UPDATE";
                String insertSql = "INSERT INTO queue_tickets (queue_date, queue_number, customer_id, guest_count, status, table_number) "
                        + "VALUES (CURDATE(), ?, ?, ?, ?, ?)";
                int maxAttempts = 5;
                for (int attempt = 1; attempt <= maxAttempts; attempt++) {
                    int nextNum = 1;
                    try (PreparedStatement ps = c.prepareStatement(numSql);
                         ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            nextNum = rs.getInt(1);
                        }
                    }
                    q.setQueueNumber(nextNum);

                    // 5. Simpan tiket baru dengan retry otomatis bila terjadi benturan UNIQUE (queue_date, queue_number)
                    try (PreparedStatement ps = c.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                        ps.setInt(1, q.getQueueNumber());
                        if (q.getCustomerId() == null) ps.setNull(2, Types.INTEGER); else ps.setInt(2, q.getCustomerId());
                        ps.setInt(3, q.getGuestCount());
                        ps.setString(4, q.getStatus().name());
                        if (q.getTableNumber() == null) ps.setNull(5, Types.INTEGER); else ps.setInt(5, q.getTableNumber());
                        ps.executeUpdate();
                        try (ResultSet rs = ps.getGeneratedKeys()) {
                            if (rs.next()) q.setId(rs.getInt(1));
                        }
                        break;
                    } catch (SQLIntegrityConstraintViolationException dup) {
                        if (attempt == maxAttempts) {
                            throw dup;
                        }
                    }
                }

                c.commit();
                return q;
            } catch (DatabaseException e) {
                rollbackQuietly(c);
                throw e;
            } catch (SQLException e) {
                rollbackQuietly(c);
                throw new DatabaseException("Gagal mengambil antrean: " + e.getMessage(), e);
            } finally {
                if (c != null) {
                    try {
                        c.setAutoCommit(true);
                        c.close();
                    } catch (SQLException ignored) {}
                }
            }
        }
    }

    private void rollbackQuietly(Connection c) {
        if (c != null) {
            try { c.rollback(); } catch (SQLException ignored) {}
        }
    }

    public QueueTicket findActiveByTable(int tableNumber) throws DatabaseException {
        String sql = "SELECT * FROM queue_tickets "
                + "WHERE table_number = ? AND queue_date = CURDATE() "
                + "AND status IN ('WAITING', 'CALLED') "
                + "ORDER BY id DESC LIMIT 1";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, tableNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
            return null;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal memeriksa tiket aktif meja: " + e.getMessage(), e);
        }
    }

    public QueueTicket findActiveByCustomer(int customerId) throws DatabaseException {
        String sql = "SELECT * FROM queue_tickets "
                + "WHERE customer_id = ? AND queue_date = CURDATE() "
                + "AND status IN ('WAITING', 'CALLED') "
                + "ORDER BY id DESC LIMIT 1";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
            return null;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal memeriksa tiket aktif pengguna: " + e.getMessage(), e);
        }
    }

    public Set<Integer> findActiveTableNumbers() throws DatabaseException {
        Set<Integer> activeTables = new HashSet<>();
        String sql = "SELECT DISTINCT table_number FROM queue_tickets "
                + "WHERE table_number IS NOT NULL AND queue_date = CURDATE() "
                + "AND status IN ('WAITING', 'CALLED')";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                activeTables.add(rs.getInt("table_number"));
            }
            return activeTables;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal memuat daftar meja dengan tiket aktif: " + e.getMessage(), e);
        }
    }

    public void updateStatus(int id, QueueStatus status) throws DatabaseException {
        String sql = "UPDATE queue_tickets SET status = ? WHERE id = ?";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Gagal memperbarui antrean: " + e.getMessage(), e);
        }
    }

    public void updateStatusAndTable(int id, QueueStatus status, Integer tableNumber) throws DatabaseException {
        String sql = "UPDATE queue_tickets SET status = ?, table_number = ? WHERE id = ?";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            if (tableNumber == null || tableNumber <= 0) {
                ps.setNull(2, Types.INTEGER);
            } else {
                ps.setInt(2, tableNumber);
            }
            ps.setInt(3, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Gagal memperbarui status & meja antrean: " + e.getMessage(), e);
        }
    }

    @Override
    public QueueTicket findById(int id) throws DatabaseException {
        String sql = "SELECT * FROM queue_tickets WHERE id = ?";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
            return null;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal mencari antrean: " + e.getMessage(), e);
        }
    }

    @Override
    public List<QueueTicket> findAll() throws DatabaseException {
        List<QueueTicket> list = new ArrayList<>();
        String sql = "SELECT * FROM queue_tickets ORDER BY id DESC LIMIT 50";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Gagal memuat antrean: " + e.getMessage(), e);
        }
    }

    private QueueTicket map(ResultSet rs) throws SQLException {
        QueueTicket q = new QueueTicket();
        q.setId(rs.getInt("id"));
        q.setQueueNumber(rs.getInt("queue_number"));
        int cid = rs.getInt("customer_id");
        q.setCustomerId(rs.wasNull() ? null : cid);
        q.setGuestCount(rs.getInt("guest_count"));
        q.setStatus(QueueStatus.valueOf(rs.getString("status")));
        int tn = rs.getInt("table_number");
        q.setTableNumber(rs.wasNull() ? null : tn);
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) q.setCreatedAt(ts.toLocalDateTime());
        return q;
    }
}
