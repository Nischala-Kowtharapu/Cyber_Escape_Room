package com.cyberescape.servlet;

import com.cyberescape.util.DBConnection;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public class EndGameServlet extends HttpServlet {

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

        int userId = (int) session.getAttribute("user_id");
        Integer activeSessionId = (Integer) session.getAttribute("game_session_id");

        if (activeSessionId == null) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"success\":false,\"error\":\"No active game session found.\"}");
            return;
        }

        try (Connection conn = DBConnection.getConnection()) {
            // Verify session belongs to user
            String checkSql = "SELECT score, rooms_completed, hints_used, status, start_time, end_time " +
                              "FROM game_sessions WHERE id = ? AND player_id = ?";
            String currentStatus = "";
            int existingScore = 0;
            int existingRooms = 0;
            int existingHints = 0;

            try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                checkStmt.setInt(1, activeSessionId);
                checkStmt.setInt(2, userId);
                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (!rs.next()) {
                        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        out.write("{\"success\":false,\"error\":\"Access denied.\"}");
                        return;
                    }
                    currentStatus = rs.getString("status");
                    existingScore = rs.getInt("score");
                    existingRooms = rs.getInt("rooms_completed");
                    existingHints = rs.getInt("hints_used");
                }
            }

            // If already finalized, return the current result
            if ("COMPLETED".equalsIgnoreCase(currentStatus) || "TIME_UP".equalsIgnoreCase(currentStatus)) {
                out.write("{\"success\":true,\"finalScore\":" + existingScore +
                          ",\"roomsCompleted\":" + existingRooms +
                          ",\"hintsUsed\":" + existingHints +
                          ",\"status\":\"" + currentStatus + "\"}");
                return;
            }

            // Calculate final values directly from room_results database records
            String calcSql = "SELECT COALESCE(SUM(score), 0) AS total_score, " +
                             "COUNT(*) AS total_rooms, " +
                             "COALESCE(SUM(CASE WHEN hint_used THEN 1 ELSE 0 END), 0) AS total_hints " +
                             "FROM room_results WHERE session_id = ?";
            int totalScore = 0;
            int totalRooms = 0;
            int totalHints = 0;

            try (PreparedStatement calcStmt = conn.prepareStatement(calcSql)) {
                calcStmt.setInt(1, activeSessionId);
                try (ResultSet rs = calcStmt.executeQuery()) {
                    if (rs.next()) {
                        totalScore = rs.getInt("total_score");
                        totalRooms = rs.getInt("total_rooms");
                        totalHints = rs.getInt("total_hints");
                    }
                }
            }

            String finalStatus = (totalRooms >= 5) ? "COMPLETED" : "TIME_UP";

            // Update game session
            String updateSql = "UPDATE game_sessions SET score = ?, rooms_completed = ?, hints_used = ?, " +
                               "end_time = NOW(), status = ? WHERE id = ?";
            try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                updateStmt.setInt(1, totalScore);
                updateStmt.setInt(2, totalRooms);
                updateStmt.setInt(3, totalHints);
                updateStmt.setString(4, finalStatus);
                updateStmt.setInt(5, activeSessionId);
                updateStmt.executeUpdate();
            }

            out.write("{\"success\":true,\"finalScore\":" + totalScore +
                      ",\"roomsCompleted\":" + totalRooms +
                      ",\"hintsUsed\":" + totalHints +
                      ",\"status\":\"" + finalStatus + "\"}");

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
