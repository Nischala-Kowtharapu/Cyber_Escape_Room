package com.cyberescape.servlet;

import com.cyberescape.util.DBConnection;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.regex.Pattern;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public class SaveRoomResultServlet extends HttpServlet {

    private static final Pattern ROOM1_PATTERN = 
            Pattern.compile("^(?=.*[A-Z])(?=.*[a-z])(?=.*[0-9])(?=.*[@#$!%*?&]).{8,}$");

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
            out.write("{\"success\":false,\"error\":\"No active game session found. Please start a new game.\"}");
            return;
        }

        String roomNumberParam = request.getParameter("roomNumber");
        if (roomNumberParam == null || roomNumberParam.trim().isEmpty()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"success\":false,\"error\":\"Room number is required.\"}");
            return;
        }

        int roomNumber;
        try {
            roomNumber = Integer.parseInt(roomNumberParam.trim());
        } catch (NumberFormatException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"success\":false,\"error\":\"Invalid room number.\"}");
            return;
        }

        if (roomNumber < 1 || roomNumber > 5) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"success\":false,\"error\":\"Room number must be between 1 and 5.\"}");
            return;
        }

        boolean hintUsed = "true".equalsIgnoreCase(request.getParameter("hintUsed"));

        try (Connection conn = DBConnection.getConnection()) {
            // 1. Verify game session ownership, status, and 5-minute timer
            String sessionSql = "SELECT rooms_completed, score, hints_used, status, " +
                                "TIMESTAMPDIFF(SECOND, start_time, NOW()) AS elapsed_seconds " +
                                "FROM game_sessions WHERE id = ? AND player_id = ?";
            int currentRoomsCompleted = 0;
            int currentScore = 0;
            int currentHintsUsed = 0;
            String currentStatus = "";
            long elapsedSeconds = 0;

            try (PreparedStatement stmt = conn.prepareStatement(sessionSql)) {
                stmt.setInt(1, activeSessionId);
                stmt.setInt(2, userId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (!rs.next()) {
                        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        out.write("{\"success\":false,\"error\":\"Access denied: Game session does not belong to you.\"}");
                        return;
                    }
                    currentRoomsCompleted = rs.getInt("rooms_completed");
                    currentScore = rs.getInt("score");
                    currentHintsUsed = rs.getInt("hints_used");
                    currentStatus = rs.getString("status");
                    elapsedSeconds = rs.getLong("elapsed_seconds");
                }
            }

            // Check if game is already completed or timed out
            if (!"IN_PROGRESS".equalsIgnoreCase(currentStatus)) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                out.write("{\"success\":false,\"error\":\"Game session is already " + currentStatus + ".\"}");
                return;
            }

            // 2. Server-Side 5-minute (300 seconds) Timer Enforcement
            if (elapsedSeconds > 300) {
                // Time expired! Mark session as TIME_UP
                String expireSql = "UPDATE game_sessions SET status = 'TIME_UP', end_time = NOW() WHERE id = ?";
                try (PreparedStatement expStmt = conn.prepareStatement(expireSql)) {
                    expStmt.setInt(1, activeSessionId);
                    expStmt.executeUpdate();
                }
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                out.write("{\"success\":false,\"error\":\"Time's up! You exceeded the 5-minute mission limit.\",\"timeUp\":true}");
                return;
            }

            // 3. Strict Sequence Enforcement: current room must be next in sequence
            if (currentRoomsCompleted != roomNumber - 1) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                out.write("{\"success\":false,\"error\":\"Invalid room sequence. You must complete Room " + 
                          (currentRoomsCompleted + 1) + " next.\"}");
                return;
            }

            // 4. Prevent Duplicate Room Submissions in database
            String dupSql = "SELECT id FROM room_results WHERE session_id = ? AND room_number = ?";
            try (PreparedStatement dupStmt = conn.prepareStatement(dupSql)) {
                dupStmt.setInt(1, activeSessionId);
                dupStmt.setInt(2, roomNumber);
                try (ResultSet rs = dupStmt.executeQuery()) {
                    if (rs.next()) {
                        response.setStatus(HttpServletResponse.SC_CONFLICT);
                        out.write("{\"success\":false,\"error\":\"Room " + roomNumber + " has already been submitted.\"}");
                        return;
                    }
                }
            }

            // 5. Server-side validation of answer for each room
            boolean isCorrect = false;
            String validationError = "Incorrect answer.";

            switch (roomNumber) {
                case 1:
                    String password = request.getParameter("password");
                    if (password != null && ROOM1_PATTERN.matcher(password).matches()) {
                        isCorrect = true;
                    } else {
                        validationError = "Invalid password. Use 8+ characters with uppercase, lowercase, number and special character.";
                    }
                    break;

                case 2:
                    String website = request.getParameter("website");
                    if ("phishing".equalsIgnoreCase(website)) {
                        isCorrect = true;
                    } else {
                        validationError = "Incorrect. Look for the message using urgency and suspicious links.";
                    }
                    break;

                case 3:
                    String answer = request.getParameter("answer");
                    if (answer != null && "HELLO".equalsIgnoreCase(answer.trim())) {
                        isCorrect = true;
                    } else {
                        validationError = "Incorrect. Move each letter 3 positions backward.";
                    }
                    break;

                case 4:
                    String protocol = request.getParameter("protocol");
                    boolean firewall = "true".equalsIgnoreCase(request.getParameter("firewall"));
                    if ("https".equalsIgnoreCase(protocol) && firewall) {
                        isCorrect = true;
                    } else {
                        validationError = "Incorrect. Select HTTPS and enable the firewall.";
                    }
                    break;

                case 5:
                    boolean evidence1 = "true".equalsIgnoreCase(request.getParameter("evidence1"));
                    boolean evidence2 = "true".equalsIgnoreCase(request.getParameter("evidence2"));
                    boolean evidence3 = "true".equalsIgnoreCase(request.getParameter("evidence3"));
                    boolean evidence4 = "true".equalsIgnoreCase(request.getParameter("evidence4"));
                    String priority = request.getParameter("investigation");
                    if (evidence1 && evidence2 && evidence3 && !evidence4 && "high".equalsIgnoreCase(priority)) {
                        isCorrect = true;
                    } else {
                        validationError = "Incorrect. Check the suspicious evidence and investigation priority.";
                    }
                    break;
            }

            if (!isCorrect) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                out.write("{\"success\":false,\"error\":\"" + escapeJson(validationError) + "\"}");
                return;
            }

            // 6. Calculate Score on Server (100 without hint, 75 with hint)
            int roomScore = hintUsed ? 75 : 100;
            int newTotalScore = currentScore + roomScore;
            int newRoomsCompleted = currentRoomsCompleted + 1;
            int newHintsUsed = currentHintsUsed + (hintUsed ? 1 : 0);
            boolean isGameCompleted = (newRoomsCompleted == 5);
            String newStatus = isGameCompleted ? "COMPLETED" : "IN_PROGRESS";

            // 7. Atomic Database Transaction
            conn.setAutoCommit(false);
            try {
                // Insert room result
                String insertResultSql = "INSERT INTO room_results (session_id, room_number, score, hint_used) VALUES (?, ?, ?, ?)";
                try (PreparedStatement resStmt = conn.prepareStatement(insertResultSql)) {
                    resStmt.setInt(1, activeSessionId);
                    resStmt.setInt(2, roomNumber);
                    resStmt.setInt(3, roomScore);
                    resStmt.setBoolean(4, hintUsed);
                    resStmt.executeUpdate();
                }

                // Update game session
                String updateSessionSql = isGameCompleted ?
                        "UPDATE game_sessions SET score = ?, rooms_completed = ?, hints_used = ?, status = 'COMPLETED', end_time = NOW() WHERE id = ?" :
                        "UPDATE game_sessions SET score = ?, rooms_completed = ?, hints_used = ? WHERE id = ?";
                try (PreparedStatement sessStmt = conn.prepareStatement(updateSessionSql)) {
                    sessStmt.setInt(1, newTotalScore);
                    sessStmt.setInt(2, newRoomsCompleted);
                    sessStmt.setInt(3, newHintsUsed);
                    sessStmt.setInt(4, activeSessionId);
                    sessStmt.executeUpdate();
                }

                conn.commit();

                out.write("{\"success\":true,\"roomNumber\":" + roomNumber +
                          ",\"roomScore\":" + roomScore +
                          ",\"totalScore\":" + newTotalScore +
                          ",\"roomsCompleted\":" + newRoomsCompleted +
                          ",\"hintsUsed\":" + newHintsUsed +
                          ",\"status\":\"" + newStatus + "\"" +
                          ",\"message\":\"Room " + roomNumber + " completed successfully!\"}");

            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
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
