package com.mejapintar;

import com.mejapintar.exception.DatabaseException;
import com.mejapintar.exception.InvalidTableException;
import com.mejapintar.exception.MenuOutOfStockException;
import com.mejapintar.exception.OrderExpiredException;
import com.mejapintar.model.Admin;
import com.mejapintar.model.CashPayment;
import com.mejapintar.model.Customer;
import com.mejapintar.model.DiningTable;
import com.mejapintar.model.MenuItem;
import com.mejapintar.model.Order;
import com.mejapintar.model.OrderItem;
import com.mejapintar.model.Payment;
import com.mejapintar.model.PaymentMethod;
import com.mejapintar.model.Printable;
import com.mejapintar.model.QrisPayment;
import com.mejapintar.model.QueueTicket;
import com.mejapintar.model.Receipt;
import com.mejapintar.model.TransactionReport;
import com.mejapintar.model.User;
import com.mejapintar.model.enums.OrderStatus;
import com.mejapintar.model.enums.PaymentStatus;
import com.mejapintar.model.enums.QueueStatus;
import com.mejapintar.model.enums.TableStatus;
import com.mejapintar.model.enums.UserRole;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class MejaPintarUnitTest {

    @Test
    void testUserInheritanceAndPasswordHashing() {
        String hash = User.hashPassword("admin123");
        Admin admin = new Admin(1, "Bang Doel", "admin@sidoel.id", hash);
        Customer customer = new Customer(2, "Budi", "budi@mail.com", User.hashPassword("cust123"), "08123456789");

        assertEquals(UserRole.ADMIN, admin.getRole());
        assertTrue(admin.verifyPassword("admin123"));
        assertFalse(admin.verifyPassword("salah"));
        assertFalse(admin.verifyPassword(null));
        assertTrue(admin.showMenu().contains("Dashboard Admin"));

        assertEquals(UserRole.CUSTOMER, customer.getRole());
        assertEquals("08123456789", customer.getPhone());
        customer.setPhone("08999999999");
        assertEquals("08999999999", customer.getPhone());
        assertTrue(customer.verifyPassword("cust123"));
        assertTrue(customer.showMenu().contains("Menu Pelanggan"));
    }

    @Test
    void testUserDefaultConstructorsAndSetters() {
        Admin admin = new Admin();
        admin.setId(10);
        admin.setName("Admin Test");
        admin.setEmail("test@sidoel.id");
        admin.setPasswordHash(null);

        assertEquals(10, admin.getId());
        assertEquals("Admin Test", admin.getName());
        assertEquals("test@sidoel.id", admin.getEmail());
        assertFalse(admin.verifyPassword("anything"));

        Customer customer = new Customer();
        assertEquals(UserRole.CUSTOMER, customer.getRole());
    }

    @Test
    void testDiningTableOccupyAndRelease() {
        DiningTable table = new DiningTable();
        assertEquals(TableStatus.AVAILABLE, table.getStatus());
        table.setTableNumber(3);
        table.setCapacity(4);
        assertEquals(3, table.getTableNumber());
        assertEquals(4, table.getCapacity());

        table.occupy();
        assertEquals(TableStatus.RESERVED, table.getStatus());

        table.release();
        assertEquals(TableStatus.AVAILABLE, table.getStatus());

        DiningTable table2 = new DiningTable(5, 6, TableStatus.RESERVED);
        assertEquals(5, table2.getTableNumber());
        assertEquals(6, table2.getCapacity());
        assertEquals(TableStatus.RESERVED, table2.getStatus());
    }

    @Test
    void testMenuItemStockManagementAndException() throws MenuOutOfStockException {
        MenuItem item = new MenuItem();
        item.setId(1);
        item.setName("Nasi Uduk Betawi");
        item.setCategory("Menu Utama");
        item.setDescription("Nasi uduk gurih");
        item.setPrice(28000);
        item.setStock(10);
        item.setBadge("Best Seller");
        item.setImageUrl("/assets/img/nasi-uduk.jpg");

        item.decreaseStock(4);
        assertEquals(6, item.getStock());

        item.increaseStock(2);
        assertEquals(8, item.getStock());

        item.increaseStock(0);
        assertEquals(8, item.getStock());

        assertThrows(MenuOutOfStockException.class, () -> item.decreaseStock(20));
        assertThrows(MenuOutOfStockException.class, () -> item.decreaseStock(0));
    }

    @Test
    void testOrderCalculationCancelAndExpiry() {
        Order order = new Order();
        order.setId(1);
        order.setOrderCode("SD-10001");
        order.setCustomerId(2);
        order.setTableNumber(1);
        order.setNote("Jangan pedas");

        assertEquals(OrderStatus.UNPAID, order.getStatus());
        assertFalse(order.isExpired());

        OrderItem item1 = new OrderItem(1, "Nasi Uduk", 2, 28000, "");
        OrderItem item2 = new OrderItem();
        item2.setId(2);
        item2.setMenuItemId(2);
        item2.setMenuName("Es Teh Manis");
        item2.setQuantity(2);
        item2.setUnitPrice(6000);
        item2.setNote("Kurangi gula");

        assertEquals(56000, item1.getSubtotal(), 0.001);
        assertEquals(12000, item2.getSubtotal(), 0.001);

        order.addItem(item1);
        order.addItem(item2);
        assertEquals(68000, order.getTotalAmount(), 0.001);
        assertEquals(2, order.getItems().size());

        order.setPaymentDeadline(LocalDateTime.now().minusMinutes(5));
        assertTrue(order.isExpired());

        order.cancel();
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        assertFalse(order.isExpired());
    }

    @Test
    void testPaymentPolymorphismReceiptAndRefund() {
        Order order = new Order();
        order.setOrderCode("SD-20002");
        order.setTableNumber(2);
        order.addItem(new OrderItem(1, "Soto Betawi", 1, 35000, ""));

        PaymentMethod cash = new CashPayment();
        PaymentMethod qris = new QrisPayment();
        assertEquals("CASH", cash.getMethodName());
        assertTrue(cash.process(35000).startsWith("CASH-"));
        assertEquals("QRIS", qris.getMethodName());
        assertTrue(qris.process(35000).startsWith("QRIS-"));

        Payment payment = new Payment();
        payment.setId(1);
        payment.setOrderId(10);
        payment.setPaymentMethod(qris);

        assertEquals(PaymentStatus.PENDING, payment.getStatus());
        Receipt receipt = payment.execute(order);

        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
        assertEquals(35000, payment.getAmount(), 0.001);
        assertNotNull(payment.getReferenceCode());
        assertNotNull(payment.getPaidAt());
        assertSame(order, receipt.getOrder());
        assertSame(payment, receipt.getPayment());

        Printable printable = receipt;
        String text = printable.toText();
        assertTrue(text.contains("SD-20002"));
        assertTrue(text.contains("QRIS"));
        assertTrue(text.contains("Soto Betawi"));

        payment.refund();
        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        payment.refund();
        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
    }

    @Test
    void testQueueTicketLifecycle() {
        QueueTicket ticket = new QueueTicket();
        assertEquals(QueueStatus.WAITING, ticket.getStatus());

        ticket.setId(1);
        ticket.setQueueNumber(5);
        ticket.setCustomerId(2);
        ticket.setGuestCount(4);
        ticket.setTableNumber(3);
        LocalDateTime now = LocalDateTime.now();
        ticket.setCreatedAt(now);

        assertEquals(1, ticket.getId());
        assertEquals(5, ticket.getQueueNumber());
        assertEquals(Integer.valueOf(2), ticket.getCustomerId());
        assertEquals(4, ticket.getGuestCount());
        assertEquals(Integer.valueOf(3), ticket.getTableNumber());
        assertEquals(now, ticket.getCreatedAt());

        ticket.call();
        assertEquals(QueueStatus.CALLED, ticket.getStatus());

        ticket.cancel();
        assertEquals(QueueStatus.CANCELLED, ticket.getStatus());
    }

    @Test
    void testTransactionReport() {
        Order paid = new Order();
        paid.setStatus(OrderStatus.PAID);
        paid.setTotalAmount(50000);

        Order unpaid = new Order();
        unpaid.setStatus(OrderStatus.UNPAID);
        unpaid.setTotalAmount(30000);

        TransactionReport report = new TransactionReport(Arrays.asList(paid, unpaid));
        assertEquals(2, report.getTotalOrders());
        assertEquals(50000, report.getTotalRevenue(), 0.001);
        assertTrue(report.toText().contains("Total Pesanan"));

        TransactionReport emptyReport = new TransactionReport(null);
        assertEquals(0, emptyReport.getTotalOrders());
        assertEquals(0, emptyReport.getTotalRevenue(), 0.001);

        TransactionReport zeroReport = new TransactionReport(Collections.emptyList());
        assertEquals(0, zeroReport.getTotalOrders());
    }

    @Test
    void testCustomExceptions() {
        Throwable cause = new RuntimeException("root cause");
        DatabaseException db1 = new DatabaseException("db error");
        DatabaseException db2 = new DatabaseException("db error cause", cause);
        InvalidTableException tableEx = new InvalidTableException("meja tidak valid");
        MenuOutOfStockException stockEx = new MenuOutOfStockException("stok habis");
        OrderExpiredException expEx = new OrderExpiredException("kadaluarsa");

        assertEquals("db error", db1.getMessage());
        assertEquals(cause, db2.getCause());
        assertEquals("meja tidak valid", tableEx.getMessage());
        assertEquals("stok habis", stockEx.getMessage());
        assertEquals("kadaluarsa", expEx.getMessage());
    }

    @Test
    void testDatabaseManagerValidationAndConfig() {
        String prevUrl = System.getProperty("DB_URL");
        String prevUser = System.getProperty("DB_USER");
        String prevPass = System.getProperty("DB_PASSWORD");
        try {
            System.clearProperty("DB_PASSWORD");
            System.clearProperty("DB_URL");
            System.clearProperty("DB_USER");

            DatabaseException missingPassEx = assertThrows(
                    DatabaseException.class,
                    com.mejapintar.config.DatabaseManager::getConnection
            );
            assertTrue(missingPassEx.getMessage().contains("DB_PASSWORD"));

            assertThrows(
                    DatabaseException.class,
                    com.mejapintar.config.DatabaseManager::initSchema
            );

            System.setProperty("DB_URL", "jdbc:invalid://localhost:1/test");
            System.setProperty("DB_USER", "sample_user");
            System.setProperty("DB_PASSWORD", "sample_value");

            DatabaseException connEx = assertThrows(
                    DatabaseException.class,
                    com.mejapintar.config.DatabaseManager::getConnection
            );
            assertTrue(connEx.getMessage().contains("Gagal terhubung ke database MySQL"));
        } finally {
            restoreProp("DB_URL", prevUrl);
            restoreProp("DB_USER", prevUser);
            restoreProp("DB_PASSWORD", prevPass);
        }
    }

    private void restoreProp(String key, String value) {
        if (value == null) {
            System.clearProperty(key);
        } else {
            System.setProperty(key, value);
        }
    }
}
