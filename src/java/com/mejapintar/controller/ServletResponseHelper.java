package com.mejapintar.controller;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public final class ServletResponseHelper {
    private ServletResponseHelper() {
        // Utility class
    }

    public static void redirectSafely(HttpServlet servlet, HttpServletResponse resp, String location) {
        try {
            resp.sendRedirect(location);
        } catch (IOException e) {
            servlet.getServletContext().log("Gagal melakukan redirect ke " + location, e);
        }
    }

    public static void forwardSafely(HttpServlet servlet, HttpServletRequest req, HttpServletResponse resp, String path) {
        try {
            req.getRequestDispatcher(path).forward(req, resp);
        } catch (ServletException | IOException e) {
            servlet.getServletContext().log("Gagal melakukan forward ke " + path, e);
        }
    }
}
