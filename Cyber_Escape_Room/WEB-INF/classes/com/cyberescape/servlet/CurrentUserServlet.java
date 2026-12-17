package com.cyberescape.servlet;

import java.io.IOException;
import java.io.PrintWriter;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public class CurrentUserServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        PrintWriter out = response.getWriter();

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user_id") == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            out.write("{\"loggedIn\":false}");
            return;
        }

        String username = (String) session.getAttribute("username");
        int userId = (int) session.getAttribute("user_id");

        out.write("{\"loggedIn\":true,\"userId\":" + userId + ",\"username\":\"" + 
                  (username != null ? username.replace("\"", "\\\"") : "") + "\"}");
    }
}
