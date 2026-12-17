/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package com.acadko.database;

import com.acadko.models.Report;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class ReportDAO {

    // CREATE: Submit a report
    public boolean addReport(String type, String details,
                             String status, String currentUserEmail)
                             throws SQLException {

        String sql = "INSERT INTO reports (user_id, subject, description, status) "
                   + "SELECT user_Id, ?, ?, ? FROM users WHERE email = ?";

        try (Connection conn = database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, type);
            stmt.setString(2, details);
            stmt.setString(3, status);
            stmt.setString(4, currentUserEmail);

            return stmt.executeUpdate() > 0;
        }
    }

    // READ: Load all reports
    public List<Report> loadReports() throws SQLException {

        List<Report> reports = new ArrayList<>();

        String sql =
            "SELECT r.report_id, r.user_id, r.subject, "
          + "r.description, r.admin_note, r.status, r.created_at, "
          + "u.name, u.email, u.role, b.block_name, s.block_id "
          + "FROM reports r "
          + "JOIN users u ON r.user_id = u.user_Id "
          + "LEFT JOIN students s ON u.user_Id = s.user_id "
          + "LEFT JOIN blocks b ON s.block_id = b.block_id "
          + "ORDER BY r.created_at DESC";

        try (Connection conn = database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Report r = new Report();

                r.id = rs.getInt("report_id");
                r.userId = rs.getInt("user_id");
                r.type = rs.getString("subject");
                r.details = rs.getString("description");
                r.adminNote = rs.getString("admin_note");
                r.status = rs.getString("status");
                r.by = rs.getString("name");
                r.email = rs.getString("email");
                r.role = rs.getString("role");
                r.block = rs.getString("block_name");
                r.blockId = rs.getInt("block_id");

                if (rs.wasNull()) {
                    r.blockId = 0;
                }

                Timestamp created = rs.getTimestamp("created_at");

                if (created != null) {
                    r.date = created.toLocalDateTime()
                            .toLocalDate()
                            .format(java.time.format.DateTimeFormatter
                            .ofPattern("MMM d, yyyy"));
                }

                r.target = r.role.equalsIgnoreCase("professor")
                        || r.status.equals("Forwarded")
                        ? "ADMIN" : "REP";

                reports.add(r);
            }
        }

        return reports;
    }

    // UPDATE: Edit report
    public boolean editReport(int reportId, int userId, int blockId,
                              String role, String subject, String details)
                              throws SQLException {

        String sql;

        if ("ADMIN".equalsIgnoreCase(role)) {
            sql = "UPDATE reports SET subject = ?, description = ? "
                + "WHERE report_id = ?";

        } else if ("STUDENT REPRESENTATIVE".equalsIgnoreCase(role)
                || "REP".equalsIgnoreCase(role)) {
            sql = "UPDATE reports r JOIN users u ON u.user_Id = r.user_id "
                + "LEFT JOIN students s ON r.user_id = s.user_id "
                + "SET r.subject = ?, r.description = ? "
                + "WHERE r.report_id = ? AND (r.user_id = ? "
                + "OR (u.role = 'STUDENT' AND s.block_id = ?))";

        } else {
            sql = "UPDATE reports SET subject = ?, description = ? "
                + "WHERE report_id = ? AND user_id = ?";
        }

        try (Connection conn = database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, subject);
            stmt.setString(2, details);
            stmt.setInt(3, reportId);

            if ("STUDENT REPRESENTATIVE".equalsIgnoreCase(role)
                    || "REP".equalsIgnoreCase(role)) {
                stmt.setInt(4, userId);
                stmt.setInt(5, blockId);
            } else if (!"ADMIN".equalsIgnoreCase(role)) {
                stmt.setInt(4, userId);
            }

            return stmt.executeUpdate() > 0;
        }
    }

    // DELETE: Delete report
    public boolean deleteReport(int reportId, int userId, int blockId,
                                String role) throws SQLException {

        String sql;

        if ("ADMIN".equalsIgnoreCase(role)) {
            sql = "DELETE FROM reports WHERE report_id = ?";

        } else if ("STUDENT REPRESENTATIVE".equalsIgnoreCase(role)
                || "REP".equalsIgnoreCase(role)) {
            sql = "DELETE r FROM reports r JOIN users u ON u.user_Id = r.user_id "
                + "LEFT JOIN students s ON r.user_id = s.user_id "
                + "WHERE r.report_id = ? AND (r.user_id = ? "
                + "OR (u.role = 'STUDENT' AND s.block_id = ?))";

        } else {
            sql = "DELETE FROM reports WHERE report_id = ? AND user_id = ?";
        }

        try (Connection conn = database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, reportId);

            if ("STUDENT REPRESENTATIVE".equalsIgnoreCase(role)
                    || "REP".equalsIgnoreCase(role)) {
                stmt.setInt(2, userId);
                stmt.setInt(3, blockId);
            } else if (!"ADMIN".equalsIgnoreCase(role)) {
                stmt.setInt(2, userId);
            }

            return stmt.executeUpdate() > 0;
        }
    }

    // UPDATE: Change report status
    public boolean updateReportStatus(int reportId, String newStatus)
                                       throws SQLException {

        String sql = "UPDATE reports SET status = ? WHERE report_id = ?";

        try (Connection conn = database.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, newStatus);
            stmt.setInt(2, reportId);

            return stmt.executeUpdate() > 0;
        }
    }
}
