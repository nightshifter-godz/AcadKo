/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package acadkoswing;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * AcadKo Swing database connection helper.
 * Compatible with calls such as: database.getConnection()
 */
public class database {

    private static final String URL = "jdbc:mysql://localhost:3306/acadko";
    private static final String USER = "root";
    private static final String PASSWORD = "AcadkoDIT123";

    private database() {
        // Utility class; do not instantiate.
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}

