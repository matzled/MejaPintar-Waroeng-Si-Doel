package com.mejapintar.controller;

import com.mejapintar.model.*;
import com.mejapintar.model.enums.QueueStatus;
import com.mejapintar.model.enums.TableStatus;
import com.mejapintar.model.enums.UserRole;
import com.mejapintar.repository.*;
import com.mejapintar.service.OrderService;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@WebServlet(name = "AdminServlet", urlPatterns = {"/admin"})
@MultipartConfig(
    fileSizeThreshold = 1024 * 1024,       // 1 MB
    maxFileSize = 5 * 1024 * 1024,         // 5 MB per file
    maxRequestSize = 10 * 1024 * 1024      // 10 MB total
)
public class AdminServlet extends HttpServlet {
    private static final Set<String> ALLOWED_EXT = new HashSet<>(
            Arrays.asList(".jpg", ".jpeg", ".png", ".webp", ".gif")
    );

    private final MenuRepository menuRepo = new MenuRepository();
    private final TableRepository tableRepo = new TableRepository();
    private final QueueRepository queueRepo = new QueueRepository();
    private final OrderRepository orderRepo = new OrderRepository();
    private final OrderService orderService = new OrderService();

    private boolean isAdmin(HttpServletRequest req) {
        User u = (User) req.getSession().getAttribute("user");
        return u != null && u.getRole() == UserRole.ADMIN;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!isAdmin(req)) {
            redirectSafely(resp, req.getContextPath() + "/login");
            return;
        }
        try {
            orderService.closeExpiredOrders();
            List<Order> orders = orderRepo.findAll();
            req.setAttribute("menus", menuRepo.findAll());
            req.setAttribute("tables", tableRepo.findAll());
            req.setAttribute("queues", queueRepo.findAll());
            req.setAttribute("orders", orders);
            req.setAttribute("report", new TransactionReport(orders));
        } catch (Exception e) {
            req.setAttribute("error", e.getMessage());
        }
        forwardSafely(req, resp, "/admin.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!isAdmin(req)) {
            redirectSafely(resp, req.getContextPath() + "/login");
            return;
        }
        try {
            req.setCharacterEncoding("UTF-8");
        } catch (UnsupportedEncodingException e) {
            getServletContext().log("Encoding UTF-8 tidak didukung", e);
        }
        try {
            String action = req.getParameter("action");
            if ("addMenu".equals(action)) {
                MenuItem m = new MenuItem();
                String name = req.getParameter("name");
                if (name == null || name.trim().isEmpty()) {
                    throw new IllegalArgumentException("Nama menu wajib diisi.");
                }
                m.setName(name.trim());
                m.setCategory(req.getParameter("category"));
                m.setDescription(req.getParameter("description") != null ? req.getParameter("description").trim() : "");
                m.setPrice(Double.parseDouble(req.getParameter("price")));
                m.setStock(Integer.parseInt(req.getParameter("stock")));
                String badge = req.getParameter("badge");
                m.setBadge(badge != null && !badge.trim().isEmpty() ? badge.trim() : null);

                String uploadedPath = saveUploadedPhoto(req);
                if (uploadedPath != null) {
                    m.setImageUrl(uploadedPath);
                }

                menuRepo.save(m);
                req.getSession().setAttribute("flashMsg", "Menu \"" + m.getName() + "\" berhasil ditambahkan.");
            } else if ("stock".equals(action)) {
                menuRepo.adjustStock(Integer.parseInt(req.getParameter("id")), Integer.parseInt(req.getParameter("delta")));
            } else if ("delMenu".equals(action)) {
                menuRepo.delete(Integer.parseInt(req.getParameter("id")));
                req.getSession().setAttribute("flashMsg", "Menu berhasil dihapus.");
            } else if ("tableStatus".equals(action)) {
                tableRepo.updateStatus(Integer.parseInt(req.getParameter("tableNumber")),
                        TableStatus.valueOf(req.getParameter("status")));
            } else if ("queueStatus".equals(action)) {
                int qid = Integer.parseInt(req.getParameter("queueId"));
                QueueStatus st = QueueStatus.valueOf(req.getParameter("status"));
                String tnParam = req.getParameter("tableNumber");
                QueueTicket ticket = queueRepo.findById(qid);
                if (ticket == null) {
                    throw new IllegalArgumentException("Tiket antrean tidak ditemukan.");
                }
                if (st == QueueStatus.CALLED) {
                    ticket.call();
                } else if (st == QueueStatus.CANCELLED) {
                    ticket.cancel();
                } else {
                    ticket.setStatus(st);
                }

                Integer targetTable = null;
                if (tnParam != null && !tnParam.trim().isEmpty()) {
                    targetTable = Integer.parseInt(tnParam.trim());
                    ticket.setTableNumber(targetTable);
                    queueRepo.updateStatusAndTable(qid, ticket.getStatus(), targetTable);
                } else {
                    targetTable = ticket.getTableNumber();
                    queueRepo.updateStatus(qid, ticket.getStatus());
                }

                // Sinkronkan status DiningTable sesuai QueueTicket (menempati)
                if (targetTable != null && targetTable > 0) {
                    DiningTable table = tableRepo.findById(targetTable);
                    if (table != null) {
                        if (ticket.getStatus() == QueueStatus.SEATED) {
                            table.occupy();
                            tableRepo.updateStatus(targetTable, table.getStatus());
                        } else if (ticket.getStatus() == QueueStatus.CANCELLED) {
                            table.release();
                            tableRepo.updateStatus(targetTable, table.getStatus());
                        }
                    }
                }
                req.getSession().setAttribute("flashMsg", "Status antrean berhasil diperbarui menjadi " + ticket.getStatus().name() + ".");
            } else if ("confirmPay".equals(action)) {
                orderService.payOrder(Integer.parseInt(req.getParameter("orderId")), req.getParameter("method"));
            } else if ("refund".equals(action)) {
                orderService.refundOrder(Integer.parseInt(req.getParameter("orderId")));
            } else if ("cancelOrder".equals(action)) {
                orderService.cancelOrder(Integer.parseInt(req.getParameter("orderId")));
            }
        } catch (IllegalStateException e) {
            req.getSession().setAttribute("flashErr", "Ukuran file foto melebihi batas maksimal 5 MB.");
        } catch (NumberFormatException e) {
            req.getSession().setAttribute("flashErr", "Harga dan stok harus berupa angka yang valid.");
        } catch (Exception e) {
            req.getSession().setAttribute("flashErr", e.getMessage());
        }
        redirectSafely(resp, req.getContextPath() + "/admin");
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

    private String saveUploadedPhoto(HttpServletRequest req) throws IOException, ServletException {
        Part filePart = req.getPart("imageFile");
        if (filePart == null || filePart.getSize() <= 0) {
            return null;
        }

        String submittedName = extractSubmittedFileName(filePart);
        String ext = getFileExtension(submittedName);
        String contentType = filePart.getContentType();
        if (!ALLOWED_EXT.contains(ext) || contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new IllegalArgumentException("Format foto tidak didukung. Gunakan file JPG, JPEG, PNG, WEBP, atau GIF.");
        }

        String uploadRoot = getServletContext().getRealPath("/assets/img/uploads");
        if (uploadRoot == null) {
            throw new IOException("Direktori upload server tidak tersedia.");
        }
        File uploadDir = new File(uploadRoot);
        if (!uploadDir.exists() && !uploadDir.mkdirs()) {
            throw new IOException("Gagal membuat folder penyimpanan foto menu.");
        }

        String safeFileName = UUID.randomUUID().toString().replace("-", "") + ext;
        Path targetFile = new File(uploadDir, safeFileName).toPath();
        try (InputStream in = filePart.getInputStream()) {
            Files.copy(in, targetFile, StandardCopyOption.REPLACE_EXISTING);
        }

        return "/assets/img/uploads/" + safeFileName;
    }

    private String extractSubmittedFileName(Part part) {
        String header = part.getHeader("content-disposition");
        if (header == null) return "";
        for (String token : header.split(";")) {
            token = token.trim();
            if (token.startsWith("filename=")) {
                String name = token.substring("filename=".length()).trim();
                if (name.startsWith("\"") && name.endsWith("\"") && name.length() >= 2) {
                    name = name.substring(1, name.length() - 1);
                }
                int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
                return (slash >= 0) ? name.substring(slash + 1) : name;
            }
        }
        return "";
    }

    private String getFileExtension(String fileName) {
        if (fileName == null) return "";
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) return "";
        return fileName.substring(dot).toLowerCase(Locale.ROOT);
    }
}
