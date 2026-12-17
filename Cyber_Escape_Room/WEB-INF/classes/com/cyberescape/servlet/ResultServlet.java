package com.cyberescape.servlet;

import com.cyberescape.util.DBConnection;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public class ResultServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        PrintWriter out = response.getWriter();

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user_id") == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            out.write("{\"success\":false,\"error\":\"User not authenticated.\"}");
            return;
        }

        int userId = (int) session.getAttribute("user_id");
        Integer activeSessionId = (Integer) session.getAttribute("game_session_id");

        if (activeSessionId == null) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"success\":false,\"error\":\"No active session.\"}");
            return;
        }

        try (Connection conn = DBConnection.getConnection()) {
            String sql = "SELECT id, score, rooms_completed, hints_used, start_time, end_time, status " +
                         "FROM game_sessions WHERE id = ? AND player_id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, activeSessionId);
                stmt.setInt(2, userId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        int score = rs.getInt("score");
                        int roomsCompleted = rs.getInt("rooms_completed");
                        int hintsUsed = rs.getInt("hints_used");
                        Timestamp startTime = rs.getTimestamp("start_time");
                        Timestamp endTime = rs.getTimestamp("end_time");
                        String status = rs.getString("status");

                        out.write("{\"success\":true,\"score\":" + score +
                                  ",\"roomsCompleted\":" + roomsCompleted +
                                  ",\"hintsUsed\":" + hintsUsed +
                                  ",\"status\":\"" + escapeJson(status) + "\"" +
                                  ",\"startTime\":\"" + (startTime != null ? startTime.toString() : "") + "\"" +
                                  ",\"endTime\":\"" + (endTime != null ? endTime.toString() : "") + "\"}");
                        return;
                    }
                }
            }

            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            out.write("{\"success\":false,\"error\":\"Game session record not found.\"}");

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
