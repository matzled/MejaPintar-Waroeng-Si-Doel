package com.mejapintar.controller;

import com.mejapintar.model.User;
import com.mejapintar.model.enums.UserRole;
import com.mejapintar.repository.UserRepository;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;

@WebServlet(name = "AuthServlet", urlPatterns = {"/login", "/logout"})
public class AuthServlet extends HttpServlet {
    private final UserRepository userRepo = new UserRepository();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
        if ("/logout".equals(req.getServletPath())) {
            req.getSession().invalidate();
            redirectSafely(resp, req.getContextPath() + "/menu");
            return;
        }
        forwardSafely(req, resp, "/login.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) {
        String email = req.getParameter("email");
        String password = req.getParameter("password");
        try {
            User user = userRepo.findByEmail(email);
            if (user != null && user.verifyPassword(password)) {
                req.getSession().setAttribute("user", user);
                if (user.getRole() == UserRole.ADMIN) {
                    redirectSafely(resp, req.getContextPath() + "/admin");
                } else {
                    redirectSafely(resp, req.getContextPath() + "/menu");
                }
                return;
            }
            req.setAttribute("error", "Email atau password salah.");
        } catch (Exception e) {
            req.setAttribute("error", e.getMessage());
        }
        forwardSafely(req, resp, "/login.jsp");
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
}