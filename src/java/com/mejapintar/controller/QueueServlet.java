package com.mejapintar.controller;

import com.mejapintar.model.DiningTable;
import com.mejapintar.model.QueueTicket;
import com.mejapintar.model.User;
import com.mejapintar.model.enums.QueueStatus;
import com.mejapintar.model.enums.TableStatus;
import com.mejapintar.repository.QueueRepository;
import com.mejapintar.repository.TableRepository;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;

@WebServlet(name = "QueueServlet", urlPatterns = {"/queue"})
public class QueueServlet extends HttpServlet {
    private final QueueRepository queueRepo = new QueueRepository();
    private final TableRepository tableRepo = new TableRepository();
    private final ReentrantLock takeQueueLock = new ReentrantLock();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
        HttpSession session = req.getSession();
        User u = (User) session.getAttribute("user");
        if (u == null || u.getRole() != com.mejapintar.model.enums.UserRole.ADMIN) {
            redirectSafely(resp, req.getContextPath() + "/menu");
            return;
        }
        String queueToken = UUID.randomUUID().toString();
        session.setAttribute("queueToken", queueToken);
        req.setAttribute("queueToken", queueToken);

        try {
            req.setAttribute("queues", queueRepo.findAll());
            req.setAttribute("tables", tableRepo.findAll());
            req.setAttribute("activeTableNumbers", queueRepo.findActiveTableNumbers());

            QueueTicket activeTicket = findActiveTicketForSession(session);
            if (activeTicket != null) {
                session.setAttribute("myQueueId", activeTicket.getId());
                req.setAttribute("myActiveTicket", activeTicket);
            }
        } catch (Exception e) {
            req.setAttribute("error", e.getMessage());
        }
        forwardSafely(req, resp, "/queue.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) {
        HttpSession session = req.getSession();
        String action = req.getParameter("action");
        String back = req.getParameter("redirect");
        String target = (back != null && back.startsWith("/") && !back.startsWith("//"))
                ? (req.getContextPath() + back)
                : (req.getContextPath() + "/queue");

        try {
            if ("take".equals(action)) {
                takeQueueLock.lock();
                try {
                    // 1. Cegah double-submit / klik berulang dengan one-time token
                    String submittedToken = req.getParameter("queueToken");
                    if (submittedToken != null && !submittedToken.trim().isEmpty()) {
                        String sessionToken = (String) session.getAttribute("queueToken");
                        if (sessionToken == null || !sessionToken.equals(submittedToken)) {
                            session.setAttribute("flashErr", "Permintaan tiket sudah diproses atau kedaluwarsa. Silakan muat ulang halaman.");
                            redirectSafely(resp, target);
                            return;
                        }
                        session.removeAttribute("queueToken");
                    }

                    // 2. Cegah tiket ganda pada sesi/akun yang masih memiliki tiket aktif
                    QueueTicket existing = findActiveTicketForSession(session);
                    if (existing != null) {
                        session.setAttribute("myQueueId", existing.getId());
                        String tableInfo = existing.getTableNumber() != null
                                ? (" untuk Meja " + existing.getTableNumber())
                                : "";
                        session.setAttribute("flashErr",
                                "Anda sudah memiliki tiket antrean aktif (#"
                                        + String.format("%02d", existing.getQueueNumber())
                                        + tableInfo
                                        + "). Batalkan tiket terlebih dahulu sebelum mengambil tiket baru.");
                        redirectSafely(resp, target);
                        return;
                    }

                    // 3. Validasi nomor meja wajib dipilih dan selaras dengan status meja
                    Integer tableNumber = parseTableNumber(req.getParameter("tableNumber"), session);
                    if (tableNumber == null || tableNumber <= 0) {
                        session.setAttribute("flashErr", "Silakan pilih meja yang berstatus AVAILABLE terlebih dahulu.");
                        redirectSafely(resp, target);
                        return;
                    }

                    DiningTable table = tableRepo.findById(tableNumber);
                    if (table == null) {
                        session.setAttribute("flashErr", "Meja " + tableNumber + " tidak ditemukan.");
                        redirectSafely(resp, target);
                        return;
                    }
                    if (table.getStatus() != TableStatus.AVAILABLE) {
                        session.setAttribute("flashErr",
                                "Meja " + tableNumber + " sedang dipesan (RESERVED)."
                                        + " Tiket tidak dapat diambil; silakan pilih meja dengan status AVAILABLE.");
                        redirectSafely(resp, target);
                        return;
                    }

                    // 4. Nomor tiket selalu auto-generate di DB; jumlah tamu default otomatis
                    int guests = 1;

                    // 5. Simpan tiket secara atomik (UNIQUE per hari: queue_date + queue_number)
                    QueueTicket q = new QueueTicket();
                    q.setGuestCount(guests);
                    q.setTableNumber(tableNumber);
                    User u = (User) session.getAttribute("user");
                    if (u != null) q.setCustomerId(u.getId());
                    queueRepo.save(q);

                    session.setAttribute("myQueueId", q.getId());
                    session.setAttribute("tableNumber", tableNumber);
                    @SuppressWarnings("unchecked")
                    java.util.Set<Integer> myTables = (java.util.Set<Integer>) session.getAttribute("myTables");
                    if (myTables == null) {
                        myTables = new java.util.HashSet<>();
                        session.setAttribute("myTables", myTables);
                    }
                    myTables.add(tableNumber);
                    session.setAttribute("flashMsg",
                            "Tiket antrean #" + String.format("%02d", q.getQueueNumber())
                                    + " untuk Meja " + tableNumber
                                    + " (" + guests + " tamu) berhasil diambil.");
                } finally {
                    takeQueueLock.unlock();
                }
            } else if ("cancel".equals(action)) {
                int id = Integer.parseInt(req.getParameter("queueId"));
                QueueTicket ticket = queueRepo.findById(id);
                if (ticket != null) {
                    ticket.cancel();
                    queueRepo.updateStatus(id, ticket.getStatus());
                }
                Object myId = session.getAttribute("myQueueId");
                if (myId instanceof Integer && ((Integer) myId) == id) {
                    session.removeAttribute("myQueueId");
                }
                session.setAttribute("flashMsg", "Tiket antrean berhasil dibatalkan.");
            }
        } catch (Exception e) {
            session.setAttribute("flashErr", e.getMessage());
        }
        redirectSafely(resp, target);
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

    private Integer parseTableNumber(String param, HttpSession session) {
        if (param != null && !param.trim().isEmpty()) {
            try {
                return Integer.parseInt(param.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        Object sessionTable = session.getAttribute("tableNumber");
        return (sessionTable instanceof Integer) ? (Integer) sessionTable : null;
    }

    private QueueTicket findActiveTicketForSession(HttpSession session) throws Exception {
        LocalDate today = LocalDate.now();
        Object myId = session.getAttribute("myQueueId");
        if (myId instanceof Integer) {
            QueueTicket t = queueRepo.findById((Integer) myId);
            boolean isActiveStatus = (t != null && (t.getStatus() == QueueStatus.WAITING || t.getStatus() == QueueStatus.CALLED));
            boolean isToday = (t != null && (t.getCreatedAt() == null || t.getCreatedAt().toLocalDate().equals(today)));
            if (isActiveStatus && isToday) {
                return t;
            } else {
                session.removeAttribute("myQueueId");
            }
        }
        User u = (User) session.getAttribute("user");
        if (u != null) {
            return queueRepo.findActiveByCustomer(u.getId());
        }
        return null;
    }
}
