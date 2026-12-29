package com.mejapintar.controller;

import com.mejapintar.exception.DatabaseException;
import com.mejapintar.model.DiningTable;
import com.mejapintar.model.MenuItem;
import com.mejapintar.model.Order;
import com.mejapintar.model.QueueTicket;
import com.mejapintar.repository.*;
import com.mejapintar.service.OrderService;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.util.*;

@WebServlet(name = "MenuServlet", urlPatterns = {"", "/menu"})
public class MenuServlet extends HttpServlet {
    private final MenuRepository menuRepo = new MenuRepository();
    private final TableRepository tableRepo = new TableRepository();
    private final OrderRepository orderRepo = new OrderRepository();
    private final QueueRepository queueRepo = new QueueRepository();
    private final OrderService orderService = new OrderService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
        HttpSession session = req.getSession();
        String tableParam = req.getParameter("table");
        if (tableParam != null) {
            try { session.setAttribute("tableNumber", Integer.parseInt(tableParam)); }
            catch (NumberFormatException ignored) {}
        }
        if (session.getAttribute("tableNumber") == null) {
            session.setAttribute("tableNumber", 1);
        }
        try {
            orderService.closeExpiredOrders();
            List<MenuItem> menus = menuRepo.findAll();
            List<DiningTable> tables = tableRepo.findAll();
            List<Order> orders = orderRepo.findAll();
            List<QueueTicket> queues = queueRepo.findAll();
            req.setAttribute("menus", menus);
            req.setAttribute("tables", tables);
            req.setAttribute("orders", orders);
            req.setAttribute("queues", queues);

            // Muat pesanan yang sedang menunggu pembayaran untuk popup payment
            Object pendingObj = session.getAttribute("pendingPaymentOrderId");
            if (pendingObj instanceof Integer) {
                Order pendingOrder = orderRepo.findById((Integer) pendingObj);
                if (pendingOrder != null
                        && pendingOrder.getStatus() == com.mejapintar.model.enums.OrderStatus.UNPAID
                        && !pendingOrder.isExpired()) {
                    req.setAttribute("pendingPaymentOrder", pendingOrder);
                } else {
                    session.removeAttribute("pendingPaymentOrderId");
                }
            }

            // Muat receipt terbaru sekali tampil (flash) setelah memilih metode pembayaran
            Object receiptOrderObj = session.getAttribute("lastReceiptOrderId");
            if (receiptOrderObj instanceof Integer) {
                Order receiptOrder = orderRepo.findById((Integer) receiptOrderObj);
                if (receiptOrder != null) {
                    req.setAttribute("lastReceiptOrder", receiptOrder);
                    req.setAttribute("lastReceipt", session.getAttribute("lastReceipt"));
                    req.setAttribute("lastReceiptMethod", session.getAttribute("lastReceiptMethod"));
                    req.setAttribute("lastReceiptMethodName", session.getAttribute("lastReceiptMethodName"));
                    req.setAttribute("lastReceiptRef", session.getAttribute("lastReceiptRef"));
                    req.setAttribute("lastReceiptStatus", session.getAttribute("lastReceiptStatus"));
                    req.setAttribute("lastReceiptAmount", session.getAttribute("lastReceiptAmount"));
                }
                session.removeAttribute("lastReceiptOrderId");
                session.removeAttribute("lastReceipt");
                session.removeAttribute("lastReceiptMethod");
                session.removeAttribute("lastReceiptMethodName");
                session.removeAttribute("lastReceiptRef");
                session.removeAttribute("lastReceiptStatus");
                session.removeAttribute("lastReceiptAmount");
            }
        } catch (DatabaseException e) {
            req.setAttribute("error", e.getMessage());
        }
        forwardSafely(req, resp, "/index.jsp");
    }

    private void forwardSafely(HttpServletRequest req, HttpServletResponse resp, String path) {
        try {
            req.getRequestDispatcher(path).forward(req, resp);
        } catch (ServletException | IOException e) {
            getServletContext().log("Gagal melakukan forward ke " + path, e);
        }
    }
}
