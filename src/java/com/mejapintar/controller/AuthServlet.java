package com.mejapintar.controller;

import com.mejapintar.model.User;
import com.mejapintar.model.enums.UserRole;
import com.mejapintar.repository.UserRepository;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "AuthServlet", urlPatterns = {"/login", "/logout"})
public class AuthServlet extends HttpServlet {
    private final UserRepository userRepo = new UserRepository();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) {
        if ("/logout".equals(req.getServletPath())) {
            req.getSession().invalidate();
            ServletResponseHelper.redirectSafely(this, resp, req.getContextPath() + "/menu");
            return;
        }
        ServletResponseHelper.forwardSafely(this, req, resp, "/login.jsp");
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
                    ServletResponseHelper.redirectSafely(this, resp, req.getContextPath() + "/admin");
                } else {
                    ServletResponseHelper.redirectSafely(this, resp, req.getContextPath() + "/menu");
                }
                return;
            }
            req.setAttribute("error", "Email atau password salah.");
        } catch (Exception e) {
            req.setAttribute("error", e.getMessage());
        }
        ServletResponseHelper.forwardSafely(this, req, resp, "/login.jsp");
    }
}
