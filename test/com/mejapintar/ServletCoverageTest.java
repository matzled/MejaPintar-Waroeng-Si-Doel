package com.mejapintar;

import com.mejapintar.controller.AdminServlet;
import com.mejapintar.controller.AuthServlet;
import com.mejapintar.controller.MenuServlet;
import com.mejapintar.controller.OrderServlet;
import com.mejapintar.controller.QueueServlet;
import com.mejapintar.model.Admin;
import com.mejapintar.model.User;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.RequestDispatcher;
import javax.servlet.ServletConfig;
import javax.servlet.ServletContext;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ServletCoverageTest {

    private static final class MockContext {
        final Map<String, Object> sessionAttrs = new HashMap<>();
        final Map<String, Object> requestAttrs = new HashMap<>();
        final Map<String, String> params = new HashMap<>();
        final List<String> logs = new ArrayList<>();
        String servletPath = "";
        String contextPath = "/MejaPintar";
        String redirectedTo;
        String forwardedTo;
        boolean throwOnRedirect;
        boolean throwOnForward;
        boolean sessionInvalidated;
    }

    private static ServletConfig createServletConfig(MockContext ctx) {
        ServletContext servletContext = (ServletContext) Proxy.newProxyInstance(
                ServletContext.class.getClassLoader(),
                new Class<?>[]{ServletContext.class},
                (proxy, method, args) -> {
                    if ("log".equals(method.getName()) && args != null && args.length > 0) {
                        ctx.logs.add(String.valueOf(args[0]));
                        return null;
                    }
                    return defaultValue(method.getReturnType());
                });

        return (ServletConfig) Proxy.newProxyInstance(
                ServletConfig.class.getClassLoader(),
                new Class<?>[]{ServletConfig.class},
                (proxy, method, args) -> {
                    if ("getServletContext".equals(method.getName())) {
                        return servletContext;
                    }
                    if ("getServletName".equals(method.getName())) {
                        return "TestServlet";
                    }
                    return defaultValue(method.getReturnType());
                });
    }

    private static HttpServletRequest createRequest(MockContext ctx) {
        HttpSession session = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("getAttribute".equals(name)) {
                        return ctx.sessionAttrs.get(args[0]);
                    }
                    if ("setAttribute".equals(name)) {
                        ctx.sessionAttrs.put((String) args[0], args[1]);
                        return null;
                    }
                    if ("removeAttribute".equals(name)) {
                        ctx.sessionAttrs.remove(args[0]);
                        return null;
                    }
                    if ("invalidate".equals(name)) {
                        ctx.sessionInvalidated = true;
                        ctx.sessionAttrs.clear();
                        return null;
                    }
                    return defaultValue(method.getReturnType());
                });

        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("getSession".equals(name)) {
                        return session;
                    }
                    if ("getParameter".equals(name)) {
                        return ctx.params.get(args[0]);
                    }
                    if ("getAttribute".equals(name)) {
                        return ctx.requestAttrs.get(args[0]);
                    }
                    if ("setAttribute".equals(name)) {
                        ctx.requestAttrs.put((String) args[0], args[1]);
                        return null;
                    }
                    if ("getServletPath".equals(name)) {
                        return ctx.servletPath;
                    }
                    if ("getContextPath".equals(name)) {
                        return ctx.contextPath;
                    }
                    if ("setCharacterEncoding".equals(name)) {
                        return null;
                    }
                    if ("getRequestDispatcher".equals(name)) {
                        String path = (String) args[0];
                        return (RequestDispatcher) Proxy.newProxyInstance(
                                RequestDispatcher.class.getClassLoader(),
                                new Class<?>[]{RequestDispatcher.class},
                                (dProxy, dMethod, dArgs) -> {
                                    if ("forward".equals(dMethod.getName())) {
                                        if (ctx.throwOnForward) {
                                            throw new ServletException("Simulated forward failure");
                                        }
                                        ctx.forwardedTo = path;
                                    }
                                    return null;
                                });
                    }
                    return defaultValue(method.getReturnType());
                });
    }

    private static HttpServletResponse createResponse(MockContext ctx) {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> {
                    if ("sendRedirect".equals(method.getName())) {
                        if (ctx.throwOnRedirect) {
                            throw new IOException("Simulated redirect failure");
                        }
                        ctx.redirectedTo = (String) args[0];
                        return null;
                    }
                    return defaultValue(method.getReturnType());
                });
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0.0;
        return null;
    }

    private static void initServlet(HttpServlet servlet, MockContext ctx) throws Exception {
        servlet.init(createServletConfig(ctx));
    }

    private static void invoke(HttpServlet servlet, String methodName, MockContext ctx) throws Exception {
        Method m = servlet.getClass().getDeclaredMethod(methodName, HttpServletRequest.class, HttpServletResponse.class);
        m.setAccessible(true);
        m.invoke(servlet, createRequest(ctx), createResponse(ctx));
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    @Test
    void testAuthServletGetAndPostAndErrorHandlers() throws Exception {
        MockContext ctx = new MockContext();
        AuthServlet servlet = new AuthServlet();
        initServlet(servlet, ctx);

        ctx.servletPath = "/login";
        invoke(servlet, "doGet", ctx);
        assertEquals("/login.jsp", ctx.forwardedTo);

        ctx.throwOnForward = true;
        invoke(servlet, "doGet", ctx);
        assertFalse(ctx.logs.isEmpty());

        ctx.throwOnForward = false;
        ctx.servletPath = "/logout";
        ctx.sessionAttrs.put("user", new Admin());
        invoke(servlet, "doGet", ctx);
        assertTrue(ctx.sessionInvalidated);
        assertEquals("/MejaPintar/menu", ctx.redirectedTo);

        ctx.throwOnRedirect = true;
        invoke(servlet, "doGet", ctx);
        assertTrue(ctx.logs.size() >= 2);

        ctx.throwOnRedirect = false;
        ctx.params.put("email", "admin@sidoel.id");
        ctx.params.put("password", "admin123");
        invoke(servlet, "doPost", ctx);
        assertEquals("/login.jsp", ctx.forwardedTo);
        assertNotNull(ctx.requestAttrs.get("error"));
    }

    @Test
    void testAdminServletUnauthorizedAuthorizedAndErrorHandlers() throws Exception {
        MockContext ctx = new MockContext();
        AdminServlet servlet = new AdminServlet();
        initServlet(servlet, ctx);

        invoke(servlet, "doGet", ctx);
        assertEquals("/MejaPintar/login", ctx.redirectedTo);

        ctx.throwOnRedirect = true;
        invoke(servlet, "doGet", ctx);
        assertFalse(ctx.logs.isEmpty());

        ctx.throwOnRedirect = false;
        invoke(servlet, "doPost", ctx);
        assertEquals("/MejaPintar/login", ctx.redirectedTo);

        User admin = new Admin(1, "Bang Doel", "admin@sidoel.id", User.hashPassword("admin123"));
        ctx.sessionAttrs.put("user", admin);
        invoke(servlet, "doGet", ctx);
        assertEquals("/admin.jsp", ctx.forwardedTo);

        ctx.throwOnForward = true;
        invoke(servlet, "doGet", ctx);
        assertTrue(ctx.logs.size() >= 2);

        ctx.throwOnForward = false;
        ctx.params.put("action", "addMenu");
        ctx.params.put("name", "");
        invoke(servlet, "doPost", ctx);
        assertEquals("/MejaPintar/admin", ctx.redirectedTo);
        assertNotNull(ctx.sessionAttrs.get("flashErr"));
    }

    @Test
    void testMenuServletGetAndForwardError() throws Exception {
        MockContext ctx = new MockContext();
        MenuServlet servlet = new MenuServlet();
        initServlet(servlet, ctx);

        ctx.params.put("table", "3");
        invoke(servlet, "doGet", ctx);
        assertEquals(3, ctx.sessionAttrs.get("tableNumber"));
        assertEquals("/index.jsp", ctx.forwardedTo);

        ctx.throwOnForward = true;
        invoke(servlet, "doGet", ctx);
        assertFalse(ctx.logs.isEmpty());
    }

    @Test
    void testQueueServletGetPostLockAndErrorHandlers() throws Exception {
        MockContext ctx = new MockContext();
        QueueServlet servlet = new QueueServlet();
        initServlet(servlet, ctx);

        // Non-admin redirect
        invoke(servlet, "doGet", ctx);
        assertEquals("/MejaPintar/menu", ctx.redirectedTo);

        ctx.throwOnRedirect = true;
        invoke(servlet, "doGet", ctx);
        assertFalse(ctx.logs.isEmpty());

        // Admin doGet
        ctx.throwOnRedirect = false;
        ctx.sessionAttrs.put("user", new Admin(1, "Bang Doel", "admin@sidoel.id", "hash"));
        invoke(servlet, "doGet", ctx);
        assertEquals("/queue.jsp", ctx.forwardedTo);
        assertNotNull(ctx.sessionAttrs.get("queueToken"));

        ctx.throwOnForward = true;
        invoke(servlet, "doGet", ctx);
        assertTrue(ctx.logs.size() >= 2);

        // doPost action=take with expired/mismatched token hits ReentrantLock + finally
        ctx.throwOnForward = false;
        ctx.params.put("action", "take");
        ctx.params.put("queueToken", "wrong-token");
        invoke(servlet, "doPost", ctx);
        assertEquals("/MejaPintar/queue", ctx.redirectedTo);
        assertNotNull(ctx.sessionAttrs.get("flashErr"));

        // doPost action=take without token hits catch(Exception) inside lock
        ctx.params.remove("queueToken");
        invoke(servlet, "doPost", ctx);
        assertEquals("/MejaPintar/queue", ctx.redirectedTo);

        // Ensure ReentrantLock is unlocked after both paths
        Field lockField = QueueServlet.class.getDeclaredField("takeQueueLock");
        lockField.setAccessible(true);
        java.util.concurrent.locks.ReentrantLock lock = (java.util.concurrent.locks.ReentrantLock) lockField.get(servlet);
        assertFalse(lock.isLocked());
    }

    @Test
    void testOrderServletGetPostAndErrorHandlers() throws Exception {
        MockContext ctx = new MockContext();
        OrderServlet servlet = new OrderServlet();
        initServlet(servlet, ctx);

        invoke(servlet, "doGet", ctx);
        assertEquals("/history.jsp", ctx.forwardedTo);

        ctx.throwOnForward = true;
        invoke(servlet, "doGet", ctx);
        assertFalse(ctx.logs.isEmpty());

        ctx.throwOnForward = false;
        ctx.params.put("action", "add");
        ctx.params.put("menuId", "1");
        invoke(servlet, "doPost", ctx);
        assertEquals("/MejaPintar/menu", ctx.redirectedTo);

        ctx.throwOnRedirect = true;
        invoke(servlet, "doPost", ctx);
        assertTrue(ctx.logs.size() >= 2);
    }

    @Test
    void testAuthServletLoginAdminAndCustomerRedirects() throws Exception {
        String hash = User.hashPassword("secret123");
        com.mejapintar.repository.UserRepository stubRepo = new com.mejapintar.repository.UserRepository() {
            @Override
            public User findByEmail(String email) {
                if ("admin@sidoel.id".equals(email)) {
                    return new Admin(1, "Bang Doel", email, hash);
                }
                if ("budi@mail.com".equals(email)) {
                    return new com.mejapintar.model.Customer(2, "Budi", email, hash, "0812");
                }
                return null;
            }
        };

        AuthServlet servlet = new AuthServlet();
        MockContext ctx = new MockContext();
        initServlet(servlet, ctx);
        setField(servlet, "userRepo", stubRepo);

        ctx.params.put("email", "admin@sidoel.id");
        ctx.params.put("password", "secret123");
        invoke(servlet, "doPost", ctx);
        assertEquals("/MejaPintar/admin", ctx.redirectedTo);

        ctx.params.put("email", "budi@mail.com");
        ctx.params.put("password", "secret123");
        invoke(servlet, "doPost", ctx);
        assertEquals("/MejaPintar/menu", ctx.redirectedTo);

        ctx.params.put("email", "unknown@mail.com");
        ctx.params.put("password", "secret123");
        invoke(servlet, "doPost", ctx);
        assertEquals("/login.jsp", ctx.forwardedTo);
    }

    @Test
    void testQueueServletAllTakeAndCancelBranches() throws Exception {
        com.mejapintar.repository.TableRepository stubTableRepo = new com.mejapintar.repository.TableRepository() {
            @Override
            public com.mejapintar.model.DiningTable findById(int tableNumber) {
                if (tableNumber == 1) {
                    return new com.mejapintar.model.DiningTable(1, 2, com.mejapintar.model.enums.TableStatus.AVAILABLE);
                }
                if (tableNumber == 2) {
                    return new com.mejapintar.model.DiningTable(2, 4, com.mejapintar.model.enums.TableStatus.RESERVED);
                }
                return null;
            }
        };

        com.mejapintar.model.QueueTicket activeTicket = new com.mejapintar.model.QueueTicket();
        activeTicket.setId(77);
        activeTicket.setQueueNumber(3);
        activeTicket.setTableNumber(1);
        activeTicket.setStatus(com.mejapintar.model.enums.QueueStatus.WAITING);

        final boolean[] hasActive = {true};
        com.mejapintar.repository.QueueRepository stubQueueRepo = new com.mejapintar.repository.QueueRepository() {
            @Override
            public com.mejapintar.model.QueueTicket findById(int id) {
                return hasActive[0] && id == 77 ? activeTicket : null;
            }

            @Override
            public com.mejapintar.model.QueueTicket findActiveByCustomer(int customerId) {
                return null;
            }

            @Override
            public com.mejapintar.model.QueueTicket save(com.mejapintar.model.QueueTicket q) {
                q.setId(88);
                q.setQueueNumber(4);
                return q;
            }

            @Override
            public void updateStatus(int id, com.mejapintar.model.enums.QueueStatus status) {
                activeTicket.setStatus(status);
            }
        };

        QueueServlet servlet = new QueueServlet();
        MockContext ctx = new MockContext();
        initServlet(servlet, ctx);
        setField(servlet, "tableRepo", stubTableRepo);
        setField(servlet, "queueRepo", stubQueueRepo);

        // Existing active ticket branch
        ctx.sessionAttrs.put("myQueueId", 77);
        ctx.params.put("action", "take");
        invoke(servlet, "doPost", ctx);
        assertEquals("/MejaPintar/queue", ctx.redirectedTo);
        assertTrue(String.valueOf(ctx.sessionAttrs.get("flashErr")).contains("#03"));

        // No table selected branch
        hasActive[0] = false;
        ctx.sessionAttrs.remove("myQueueId");
        ctx.params.put("tableNumber", "");
        invoke(servlet, "doPost", ctx);
        assertTrue(String.valueOf(ctx.sessionAttrs.get("flashErr")).contains("AVAILABLE"));

        // Table not found branch
        ctx.params.put("tableNumber", "99");
        invoke(servlet, "doPost", ctx);
        assertTrue(String.valueOf(ctx.sessionAttrs.get("flashErr")).contains("tidak ditemukan"));

        // Table reserved branch
        ctx.params.put("tableNumber", "2");
        invoke(servlet, "doPost", ctx);
        assertTrue(String.valueOf(ctx.sessionAttrs.get("flashErr")).contains("RESERVED"));

        // Happy path: take ticket for AVAILABLE table 1
        ctx.params.put("tableNumber", "1");
        invoke(servlet, "doPost", ctx);
        assertEquals("/MejaPintar/queue", ctx.redirectedTo);
        assertEquals(88, ctx.sessionAttrs.get("myQueueId"));

        // Cancel branch
        hasActive[0] = true;
        ctx.params.put("action", "cancel");
        ctx.params.put("queueId", "77");
        invoke(servlet, "doPost", ctx);
        assertEquals(com.mejapintar.model.enums.QueueStatus.CANCELLED, activeTicket.getStatus());
    }

    @Test
    void testOrderServletAllPostBranches() throws Exception {
        com.mejapintar.repository.TableRepository stubTableRepo = new com.mejapintar.repository.TableRepository() {
            @Override
            public com.mejapintar.model.DiningTable findById(int tableNumber) {
                if (tableNumber == 2) {
                    return new com.mejapintar.model.DiningTable(2, 4, com.mejapintar.model.enums.TableStatus.RESERVED);
                }
                return new com.mejapintar.model.DiningTable(tableNumber, 4, com.mejapintar.model.enums.TableStatus.AVAILABLE);
            }
        };

        com.mejapintar.model.Order sampleOrder = new com.mejapintar.model.Order();
        sampleOrder.setId(55);
        sampleOrder.setOrderCode("SD-55");
        sampleOrder.setTableNumber(1);
        sampleOrder.addItem(new com.mejapintar.model.OrderItem(1, "Nasi Uduk", 1, 28000, ""));

        com.mejapintar.model.Payment samplePayment = new com.mejapintar.model.Payment();
        samplePayment.setPaymentMethod(new com.mejapintar.model.QrisPayment());
        com.mejapintar.model.Receipt sampleReceipt = samplePayment.execute(sampleOrder);

        com.mejapintar.repository.OrderRepository stubOrderRepo = new com.mejapintar.repository.OrderRepository() {
            @Override
            public com.mejapintar.model.Order findById(int id) {
                return id == 55 ? sampleOrder : null;
            }
        };

        com.mejapintar.repository.QueueRepository stubQueueRepo = new com.mejapintar.repository.QueueRepository() {
            @Override
            public com.mejapintar.model.QueueTicket findActiveByTable(int tableNumber) {
                return null;
            }
        };

        com.mejapintar.service.OrderService stubService = new com.mejapintar.service.OrderService() {
            @Override
            public com.mejapintar.model.Order createOrder(int tableNumber, Integer customerId, Map<Integer, Integer> cart, String note, boolean allowReservedByOwner) {
                return sampleOrder;
            }

            @Override
            public com.mejapintar.model.Receipt payOrder(int orderId, String method) {
                return sampleReceipt;
            }

            @Override
            public void cancelOrder(int orderId) {
                sampleOrder.cancel();
            }
        };

        OrderServlet servlet = new OrderServlet();
        MockContext ctx = new MockContext();
        initServlet(servlet, ctx);
        setField(servlet, "tableRepo", stubTableRepo);
        setField(servlet, "orderRepo", stubOrderRepo);
        setField(servlet, "queueRepo", stubQueueRepo);
        setField(servlet, "orderService", stubService);

        // add on RESERVED table (not owner)
        ctx.sessionAttrs.put("tableNumber", 2);
        ctx.params.put("action", "add");
        ctx.params.put("menuId", "1");
        invoke(servlet, "doPost", ctx);
        assertEquals("/MejaPintar/menu", ctx.redirectedTo);
        assertNotNull(ctx.sessionAttrs.get("flashErr"));

        // add on AVAILABLE table + dec
        ctx.sessionAttrs.put("tableNumber", 1);
        invoke(servlet, "doPost", ctx);
        ctx.params.put("action", "dec");
        invoke(servlet, "doPost", ctx);

        // checkout
        ctx.params.put("action", "checkout");
        ctx.params.put("tableNumber", "1");
        ctx.params.put("note", "Pedas");
        invoke(servlet, "doPost", ctx);
        assertEquals("/MejaPintar/menu", ctx.redirectedTo);
        assertEquals(55, ctx.sessionAttrs.get("pendingPaymentOrderId"));

        // pay
        ctx.params.put("action", "pay");
        ctx.params.put("orderId", "55");
        ctx.params.put("method", "QRIS");
        ctx.params.put("redirect", "/menu");
        invoke(servlet, "doPost", ctx);
        assertEquals("/MejaPintar/menu", ctx.redirectedTo);
        assertEquals("QRIS", ctx.sessionAttrs.get("lastReceiptMethod"));

        // cancel
        ctx.sessionAttrs.put("pendingPaymentOrderId", 55);
        ctx.params.put("action", "cancel");
        ctx.params.put("orderId", "55");
        ctx.params.put("redirect", "/other");
        invoke(servlet, "doPost", ctx);
        assertEquals("/MejaPintar/order?view=history", ctx.redirectedTo);
        assertEquals(com.mejapintar.model.enums.OrderStatus.CANCELLED, sampleOrder.getStatus());
    }
}
