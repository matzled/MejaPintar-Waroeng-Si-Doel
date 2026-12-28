package com.mejapintar.service;

import com.mejapintar.exception.DatabaseException;
import com.mejapintar.exception.InvalidTableException;
import com.mejapintar.exception.MenuOutOfStockException;
import com.mejapintar.exception.OrderExpiredException;
import com.mejapintar.model.*;
import com.mejapintar.model.enums.OrderStatus;
import com.mejapintar.model.enums.PaymentStatus;
import com.mejapintar.model.enums.QueueStatus;
import com.mejapintar.model.enums.TableStatus;
import com.mejapintar.repository.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Orkestrasi alur bisnis sesuai Class Diagram:
 * Customer -> QueueTicket -> DiningTable -> Order (1..* OrderItem -> MenuItem)
 *          -> Payment (CashPayment / QrisPayment) -> Receipt (Printable)
 */
public class OrderService {
    private final MenuRepository menuRepo = new MenuRepository();
    private final TableRepository tableRepo = new TableRepository();
    private final OrderRepository orderRepo = new OrderRepository();
    private final PaymentRepository paymentRepo = new PaymentRepository();
    private final QueueRepository queueRepo = new QueueRepository();

    /** Otomatis menutup pesanan UNPAID > 30 menit, mengembalikan stok, melepas meja, dan membatalkan tiket aktif. */
    public void closeExpiredOrders() throws DatabaseException {
        List<Order> expired = orderRepo.findExpiredUnpaid();
        for (Order o : expired) {
            o.setStatus(OrderStatus.CLOSED);
            orderRepo.updateStatus(o.getId(), o.getStatus());
            restoreOrderStock(o);
            releaseTable(o.getTableNumber());
            cancelActiveTicketForTable(o.getTableNumber());
        }
    }

    public Order createOrder(int tableNumber, Integer customerId, Map<Integer, Integer> cart, String note)
            throws DatabaseException, InvalidTableException, MenuOutOfStockException {
        return createOrder(tableNumber, customerId, cart, note, false);
    }

    public Order createOrder(int tableNumber, Integer customerId, Map<Integer, Integer> cart, String note, boolean allowReservedByOwner)
            throws DatabaseException, InvalidTableException, MenuOutOfStockException {
        DiningTable table = tableRepo.findById(tableNumber);
        if (table == null) {
            throw new InvalidTableException("Nomor meja " + tableNumber + " tidak valid.");
        }
        boolean isAvailable = (table.getStatus() == TableStatus.AVAILABLE);
        if (!isAvailable && !allowReservedByOwner) {
            throw new InvalidTableException(
                    "Meja " + tableNumber + " sedang dipesan (RESERVED) oleh pelanggan lain"
                            + " dan tidak dapat memesan makanan. Silakan pilih meja yang AVAILABLE."
            );
        }

        Order order = new Order();
        order.setOrderCode("SD-" + (System.currentTimeMillis() % 100000));
        order.setTableNumber(tableNumber);
        order.setCustomerId(customerId);
        order.setNote(note);
        order.setCreatedAt(LocalDateTime.now());
        order.setPaymentDeadline(order.getCreatedAt().plusMinutes(30));

        for (Map.Entry<Integer, Integer> entry : cart.entrySet()) {
            int menuId = entry.getKey();
            int qty = entry.getValue();
            if (qty <= 0) continue;
            MenuItem menu = menuRepo.findById(menuId);
            if (menu == null) continue;
            menu.decreaseStock(qty);
            menuRepo.updateStock(menuId, menu.getStock());
            order.addItem(new OrderItem(menuId, menu.getName(), qty, menu.getPrice(), ""));
        }
        if (order.getItems().isEmpty()) {
            throw new MenuOutOfStockException("Keranjang kosong atau semua item tidak tersedia.");
        }

        order.calculateTotal();
        orderRepo.save(order);

        // Hanya buat tiket baru dan ubah status meja ke RESERVED saat pesanan pertama pada meja AVAILABLE.
        // Jika pemilik meja RESERVED menambah pesanan lagi, tidak membuat tiket ganda.
        if (isAvailable) {
            ensureActiveTicketForOrder(tableNumber, customerId);
            table.occupy();
            tableRepo.updateStatus(tableNumber, table.getStatus());
        }
        return order;
    }

    public Receipt payOrder(int orderId, String method) throws DatabaseException, OrderExpiredException {
        closeExpiredOrders();
        Order order = orderRepo.findById(orderId);
        if (order == null) throw new DatabaseException("Pesanan tidak ditemukan.");
        if (order.getStatus() == OrderStatus.CLOSED || order.isExpired()) {
            throw new OrderExpiredException("Pesanan sudah melewati batas waktu 30 menit dan otomatis ditutup.");
        }

        Payment payment = new Payment();
        payment.setOrderId(orderId);
        payment.setPaymentMethod("QRIS".equalsIgnoreCase(method) ? new QrisPayment() : new CashPayment());
        Receipt receipt = payment.execute(order);
        paymentRepo.save(payment);

        order.setStatus(OrderStatus.PAID);
        orderRepo.updateStatus(orderId, order.getStatus());

        QueueTicket activeTicket = queueRepo.findActiveByTable(order.getTableNumber());
        if (activeTicket != null) {
            activeTicket.setStatus(QueueStatus.SEATED);
            queueRepo.updateStatus(activeTicket.getId(), activeTicket.getStatus());
        }
        return receipt;
    }

    public void cancelOrder(int orderId) throws DatabaseException {
        Order order = orderRepo.findById(orderId);
        if (order == null) return;
        if (order.getStatus() == OrderStatus.UNPAID) {
            order.cancel();
            orderRepo.updateStatus(orderId, order.getStatus());
            restoreOrderStock(order);
            releaseTable(order.getTableNumber());
            cancelActiveTicketForTable(order.getTableNumber());
        }
    }

    public void refundOrder(int orderId) throws DatabaseException {
        Payment p = paymentRepo.findByOrderId(orderId);
        if (p != null && p.getStatus() == PaymentStatus.COMPLETED) {
            p.refund();
            paymentRepo.updateStatus(p.getId(), p.getStatus());
            Order o = orderRepo.findById(orderId);
            if (o != null) {
                o.cancel();
                orderRepo.updateStatus(orderId, o.getStatus());
                releaseTable(o.getTableNumber());
                cancelActiveTicketForTable(o.getTableNumber());
            }
        }
    }

    private void restoreOrderStock(Order order) throws DatabaseException {
        for (OrderItem item : order.getItems()) {
            MenuItem menu = menuRepo.findById(item.getMenuItemId());
            if (menu != null) {
                menu.increaseStock(item.getQuantity());
                menuRepo.updateStock(menu.getId(), menu.getStock());
            }
        }
    }

    private void releaseTable(int tableNumber) throws DatabaseException {
        DiningTable table = tableRepo.findById(tableNumber);
        if (table != null) {
            table.release();
            tableRepo.updateStatus(tableNumber, table.getStatus());
        }
    }

    private void ensureActiveTicketForOrder(int tableNumber, Integer customerId) throws DatabaseException {
        if (queueRepo.findActiveByTable(tableNumber) != null) {
            return;
        }
        if (customerId != null && queueRepo.findActiveByCustomer(customerId) != null) {
            return;
        }
        QueueTicket ticket = new QueueTicket();
        ticket.setTableNumber(tableNumber);
        ticket.setCustomerId(customerId);
        ticket.setGuestCount(1);
        ticket.setStatus(QueueStatus.WAITING);
        queueRepo.save(ticket);
    }

    private void cancelActiveTicketForTable(int tableNumber) throws DatabaseException {
        QueueTicket activeTicket = queueRepo.findActiveByTable(tableNumber);
        if (activeTicket != null) {
            activeTicket.cancel();
            queueRepo.updateStatus(activeTicket.getId(), activeTicket.getStatus());
        }
    }
}
