
package com.example.bloodby;

import android.util.Log;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConnectionActivity {

    private static final String TAG = "DATABASE";

    // BloodBy database
    private static final String DB = "sys";

    // For Android Emulator connecting to MySQL on your computer
    private static final String IP = "10.0.2.2";

    private static final String PORT = "3306";

    private static final String USERNAME = "root";

    // Use your current MySQL password
    private static final String PASSWORD = "spidey";

    public Connection CONN() {

        try {
            Log.d(TAG, "Starting MySQL connection...");
            Log.d(TAG, "Database: " + DB);
            Log.d(TAG, "Host: " + IP + ":" + PORT);

            Class.forName("com.mysql.cj.jdbc.Driver");

            String connectionString =
                    "jdbc:mysql://" + IP + ":" + PORT + "/" + DB
                            + "?useSSL=false"
                            + "&allowPublicKeyRetrieval=true"
                            + "&connectTimeout=10000"
                            + "&socketTimeout=10000";

            Connection conn = DriverManager.getConnection(
                    connectionString,
                    USERNAME,
                    PASSWORD
            );

            Log.d(TAG, "MySQL connected successfully!");

            return conn;

        } catch (ClassNotFoundException e) {

            Log.e(TAG, "MySQL JDBC driver not found", e);

        } catch (SQLException e) {

            Log.e(TAG, "MySQL connection failed", e);
            Log.e(TAG, "SQL state: " + e.getSQLState());
            Log.e(TAG, "SQL error code: " + e.getErrorCode());

        } catch (Exception e) {

            Log.e(TAG, "Unexpected database error", e);
        }

        return null;
    }
}
