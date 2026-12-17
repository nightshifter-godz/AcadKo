/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package com.acadko.database;

import com.acadko.models.Task;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class StudyTaskDAO {

    // Load tasks belonging to a specific user
    public List<Task> loadTasks(int userId) throws SQLException {

        List<Task> loadedTasks = new ArrayList<>();

        if (userId <= 0) {
            return loadedTasks;
        }

        String sql = "SELECT task_id, task, subject, due_date, priority, status "
                   + "FROM study_tasks "
                   + "WHERE user_id = ? "
                   + "ORDER BY due_date";

        try (
            Connection conn = database.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql)
        ) {
            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {

                    java.sql.Date sqlDate = rs.getDate("due_date");
                    LocalDate dueDate = sqlDate == null
                            ? null : sqlDate.toLocalDate();

                    loadedTasks.add(new Task(
                        rs.getInt("task_id"),
                        rs.getString("task"),
                        rs.getString("subject"),
                        dueDate,
                        rs.getString("priority"),
                        rs.getString("status").equalsIgnoreCase("Completed")
                    ));
                }
            }
        }

        return loadedTasks;
    }

    // Add a new task
    public boolean addTask(int userId, String task, String subject,
                           LocalDate due, String priority) throws SQLException {

        if (userId <= 0) {
            return false;
        }

        String sql = "INSERT INTO study_tasks "
                   + "(user_id, task, subject, due_date, priority, status) "
                   + "VALUES (?, ?, ?, ?, ?, 'Pending')";

        try (
            Connection conn = database.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql)
        ) {
            stmt.setInt(1, userId);
            stmt.setString(2, task);
            stmt.setString(3, subject);
            stmt.setDate(4, due == null ? null : java.sql.Date.valueOf(due));
            stmt.setString(5, priority);

            return stmt.executeUpdate() > 0;
        }
    }

    // Edit an existing task
    public boolean editTask(int userId, int taskId, String task,
                            String subject, LocalDate due,
                            String priority) throws SQLException {

        if (userId <= 0 || taskId <= 0) {
            return false;
        }

        String sql = "UPDATE study_tasks SET task = ?, subject = ?, "
                   + "due_date = ?, priority = ? "
                   + "WHERE task_id = ? AND user_id = ?";

        try (
            Connection conn = database.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql)
        ) {
            stmt.setString(1, task);
            stmt.setString(2, subject);
            stmt.setDate(3, due == null ? null : java.sql.Date.valueOf(due));
            stmt.setString(4, priority);
            stmt.setInt(5, taskId);
            stmt.setInt(6, userId);

            return stmt.executeUpdate() > 0;
        }
    }

    // Update task status
    public boolean updateTaskStatus(int userId, int taskId,
                                    boolean done) throws SQLException {

        if (userId <= 0 || taskId <= 0) {
            return false;
        }

        String sql = "UPDATE study_tasks SET status = ? "
                   + "WHERE task_id = ? AND user_id = ?";

        try (
            Connection conn = database.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql)
        ) {
            stmt.setString(1, done ? "Completed" : "Pending");
            stmt.setInt(2, taskId);
            stmt.setInt(3, userId);

            return stmt.executeUpdate() > 0;
        }
    }

    // Delete a task
    public boolean deleteTask(int userId, int taskId) throws SQLException {

        if (userId <= 0 || taskId <= 0) {
            return false;
        }

        String sql = "DELETE FROM study_tasks "
                   + "WHERE task_id = ? AND user_id = ?";

        try (
            Connection conn = database.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql)
        ) {
            stmt.setInt(1, taskId);
            stmt.setInt(2, userId);

            return stmt.executeUpdate() > 0;
        }
    }
}
