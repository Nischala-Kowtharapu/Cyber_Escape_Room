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

public class GameHistoryServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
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

        int userId = (int) session.getAttribute("user_id");
        String username = (String) session.getAttribute("username");

        try (Connection conn = DBConnection.getConnection()) {
            String sql = "SELECT id, score, rooms_completed, hints_used, start_time, end_time, status " +
                         "FROM game_sessions WHERE player_id = ? ORDER BY start_time DESC";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, userId);
                try (ResultSet rs = stmt.executeQuery()) {
                    StringBuilder json = new StringBuilder();
                    json.append("{\"success\":true,\"username\":\"").append(escapeJson(username)).append("\",\"sessions\":[");

                    boolean first = true;
                    while (rs.next()) {
                        if (!first) {
                            json.append(",");
                        }
                        first = false;

                        int id = rs.getInt("id");
                        int score = rs.getInt("score");
                        int roomsCompleted = rs.getInt("rooms_completed");
                        int hintsUsed = rs.getInt("hints_used");
                        Timestamp startTime = rs.getTimestamp("start_time");
                        Timestamp endTime = rs.getTimestamp("end_time");
                        String status = rs.getString("status");

                        json.append("{")
                            .append("\"id\":").append(id).append(",")
                            .append("\"score\":").append(score).append(",")
                            .append("\"roomsCompleted\":").append(roomsCompleted).append(",")
                            .append("\"hintsUsed\":").append(hintsUsed).append(",")
                            .append("\"startTime\":\"").append(startTime != null ? startTime.toString() : "").append("\",")
                            .append("\"endTime\":\"").append(endTime != null ? endTime.toString() : "").append("\",")
                            .append("\"status\":\"").append(escapeJson(status)).append("\"")
                            .append("}");
                    }
                    json.append("]}");
                    out.write(json.toString());
                }
            }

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
