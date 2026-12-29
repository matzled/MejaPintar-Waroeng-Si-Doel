package com.mejapintar.controller;

import com.mejapintar.model.DiningTable;
import com.mejapintar.model.QueueTicket;
import com.mejapintar.model.Receipt;
import com.mejapintar.model.User;
import com.mejapintar.model.enums.QueueStatus;
import com.mejapintar.model.enums.TableStatus;
import com.mejapintar.repository.OrderRepository;
import com.mejapintar.repository.QueueRepository;
import com.mejapintar.repository.TableRepository;
import com.mejapintar.service.OrderService;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.time.LocalDate;
import java.util.*;

@WebServlet(name = "OrderServlet", urlPatterns = {"/order"})
public class OrderServlet extends HttpServlet {
    private final OrderService orderService = new OrderService();
    private final OrderRepository orderRepo = new OrderRepository();
    private final TableRepository tableRepo = new TableRepository();
    private final QueueRepository queueRepo = new QueueRepository();

    @Override
    @SuppressWarnings("unchecked")
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) {
        HttpSession session = req.getSession();
        String action = req.getParameter("action");
        Map<Integer, Integer> cart = (Map<Integer, Integer>) session.getAttribute("cart");
        if (cart == null) { cart = new HashMap<>(); session.setAttribute("cart", cart); }

        try {
            if ("add".equals(action)) {
                Integer currentTableNum = (Integer) session.getAttribute("tableNumber");
                if (currentTableNum == null) currentTableNum = 1;
                DiningTable currentTable = tableRepo.findById(currentTableNum);
                boolean isOwner = isTableOwner(session, currentTableNum);
                if (currentTable != null && currentTable.getStatus() != TableStatus.AVAILABLE && !isOwner) {
                    session.setAttribute("flashErr",
                            "Meja " + currentTableNum + " berstatus " + currentTable.getStatus()
                            + " oleh pelanggan lain dan tidak dapat memesan makanan. Silakan pilih meja dengan status AVAILABLE.");
                    redirectSafely(resp, req.getContextPath() + "/menu");
                    return;
                }
                int menuId = Integer.parseInt(req.getParameter("menuId"));
                cart.put(menuId, cart.getOrDefault(menuId, 0) + 1);
            } else if ("dec".equals(action)) {
                int menuId = Integer.parseInt(req.getParameter("menuId"));
                int q = cart.getOrDefault(menuId, 0) - 1;
                if (q <= 0) cart.remove(menuId); else cart.put(menuId, q);
            } else if ("checkout".equals(action)) {
                int tableNum = Integer.parseInt(req.getParameter("tableNumber"));
                String note = req.getParameter("note");
                User u = (User) session.getAttribute("user");
                Integer cid = u != null ? u.getId() : null;
                boolean isOwner = isTableOwner(session, tableNum);
                com.mejapintar.model.Order order = orderService.createOrder(tableNum, cid, cart, note, isOwner);

                // Tandai meja ini sebagai milik session saat ini agar tamu bisa tambah pesanan lagi
                Set<Integer> myTables = getOrCreateMyTables(session);
                myTables.add(tableNum);

                QueueTicket activeTicket = queueRepo.findActiveByTable(tableNum);
                if (activeTicket != null) {
                    session.setAttribute("myQueueId", activeTicket.getId());
                }
                cart.clear();
                session.setAttribute("pendingPaymentOrderId", order.getId());
                session.setAttribute("flashMsg", "Pesanan " + order.getOrderCode() + " berhasil dibuat! Silakan pilih metode pembayaran.");
                redirectSafely(resp, req.getContextPath() + "/menu");
                return;
            } else if ("pay".equals(action)) {
                int orderId = Integer.parseInt(req.getParameter("orderId"));
                String method = req.getParameter("method");
                String redirect = resolveRedirect(req.getParameter("redirect"));
                Receipt receipt = orderService.payOrder(orderId, method);
                session.removeAttribute("pendingPaymentOrderId");
                session.setAttribute("lastReceipt", receipt.toText());
                session.setAttribute("lastReceiptOrderId", orderId);
                session.setAttribute("lastReceiptMethod", "QRIS".equalsIgnoreCase(method) ? "QRIS" : "CASH");
                session.setAttribute("lastReceiptMethodName",
                        receipt.getPayment().getPaymentMethod() != null
                                ? receipt.getPayment().getPaymentMethod().getMethodName()
                                : method);
                session.setAttribute("lastReceiptRef", receipt.getPayment().getReferenceCode());
                session.setAttribute("lastReceiptStatus",
                        receipt.getPayment().getStatus() != null ? receipt.getPayment().getStatus().name() : "COMPLETED");
                session.setAttribute("lastReceiptAmount", receipt.getPayment().getAmount());
                session.setAttribute("flashMsg",
                        "QRIS".equalsIgnoreCase(method)
                                ? "Pembayaran QRIS berhasil! Berikut receipt pesanan Anda."
                                : "Metode bayar Cash di Kasir dipilih! Tunjukkan receipt ini ke kasir.");
                redirectSafely(resp, req.getContextPath() + redirect);
                return;
            } else if ("cancel".equals(action)) {
                int orderId = Integer.parseInt(req.getParameter("orderId"));
                String redirect = resolveRedirect(req.getParameter("redirect"));
                com.mejapintar.model.Order existing = orderRepo.findById(orderId);
                orderService.cancelOrder(orderId);
                if (existing != null) {
                    Set<Integer> myTables = (Set<Integer>) session.getAttribute("myTables");
                    if (myTables != null) myTables.remove(existing.getTableNumber());
                }
                Object pendingId = session.getAttribute("pendingPaymentOrderId");
                if (pendingId instanceof Integer && ((Integer) pendingId) == orderId) {
                    session.removeAttribute("pendingPaymentOrderId");
                }
                session.setAttribute("flashMsg", "Pesanan dibatalkan, stok dikembalikan & meja dilepas.");
                redirectSafely(resp, req.getContextPath() + redirect);
                return;
            }
        } catch (Exception e) {
            session.setAttribute("flashErr", e.getMessage());
        }
        redirectSafely(resp, req.getContextPath() + "/menu");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
        try {
            orderService.closeExpiredOrders();
            req.setAttribute("orders", orderRepo.findAll());
        } catch (Exception e) {
            req.setAttribute("error", e.getMessage());
        }
        forwardSafely(req, resp, "/history.jsp");
    }

    private void redirectSafely(HttpServletResponse resp, String location) {
        try {
            resp.sendRedirect(location);
        } catch (IOException e) {
            getServletContext().log("Gagal melakukan redirect ke " + location, e);
        }
    }

    private void forwardSafely(HttpServletRequest req, HttpServletResponse resp, String path) {
        try {
            req.getRequestDispatcher(path).forward(req, resp);
        } catch (ServletException | IOException e) {
            getServletContext().log("Gagal melakukan forward ke " + path, e);
        }
    }

    @SuppressWarnings("unchecked")
    private Set<Integer> getOrCreateMyTables(HttpSession session) {
        Set<Integer> myTables = (Set<Integer>) session.getAttribute("myTables");
        if (myTables == null) {
            myTables = new HashSet<>();
            session.setAttribute("myTables", myTables);
        }
        return myTables;
    }

    @SuppressWarnings("unchecked")
    private boolean isTableOwner(HttpSession session, int tableNumber) throws Exception {
        Set<Integer> myTables = (Set<Integer>) session.getAttribute("myTables");
        if (myTables != null && myTables.contains(tableNumber)) {
            return true;
        }
        Object myQueueId = session.getAttribute("myQueueId");
        if (myQueueId instanceof Integer) {
            QueueTicket t = queueRepo.findById((Integer) myQueueId);
            if (t != null && t.getTableNumber() != null && t.getTableNumber() == tableNumber) {
                boolean isToday = (t.getCreatedAt() == null || t.getCreatedAt().toLocalDate().equals(LocalDate.now()));
                boolean isUsable = (t.getStatus() == QueueStatus.WAITING
                        || t.getStatus() == QueueStatus.CALLED
                        || t.getStatus() == QueueStatus.SEATED);
                if (isToday && isUsable) {
                    return true;
                }
            }
        }
        return false;
    }

    private String resolveRedirect(String redirect) {
        if ("/menu".equals(redirect)) {
            return "/menu";
        }
        return "/order?view=history";
    }
}
