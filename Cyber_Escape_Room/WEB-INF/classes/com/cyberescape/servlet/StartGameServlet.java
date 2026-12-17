package com.cyberescape.servlet;

import com.cyberescape.util.DBConnection;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public class StartGameServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        PrintWriter out = response.getWriter();

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user_id") == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            out.write("{\"success\":false,\"error\":\"User not authenticated. Please log in.\"}");
            return;
        }

        int playerId = (int) session.getAttribute("user_id");
        String username = (String) session.getAttribute("username");

        try (Connection conn = DBConnection.getConnection()) {
            String sql = "INSERT INTO game_sessions (player_id, score, rooms_completed, hints_used, status) " +
                         "VALUES (?, 0, 0, 0, 'IN_PROGRESS')";
            try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                stmt.setInt(1, playerId);
                stmt.executeUpdate();

                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        int sessionId = rs.getInt(1);
                        // Save active game session in HTTP session
                        session.setAttribute("game_session_id", sessionId);

                        out.write("{\"success\":true,\"sessionId\":" + sessionId + 
                                  ",\"timeLimit\":300,\"username\":\"" + escapeJson(username) + 
                                  "\",\"message\":\"New game mission started!\"}");
                        return;
                    }
                }
            }

            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.write("{\"success\":false,\"error\":\"Could not generate a new game session.\"}");

        } catch (SQLException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.write("{\"success\":false,\"error\":\"Database error: " + escapeJson(e.getMessage()) + "\"}");
        }
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
