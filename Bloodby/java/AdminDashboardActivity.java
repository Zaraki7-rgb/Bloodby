
package com.example.bloodby;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class AdminDashboardActivity extends AppCompatActivity {

    private static final String TAG = "AdminDashboard";

    private static final String API_URL =
            "https://bloodby-backend.onrender.com/api/admin/dashboard-stats";

    private TextView cardTotalUsers;
    private TextView cardDonors;
    private TextView cardRequests;
    private TextView cardOnlineUsers;

    private TextView adminWelcome;

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_admin_dashboard);

        // Find dashboard views
        adminWelcome = findViewById(R.id.adminWelcome);

        cardTotalUsers = findViewById(R.id.cardTotalUsers);
        cardDonors = findViewById(R.id.cardDonors);
        cardRequests = findViewById(R.id.cardRequests);
        cardOnlineUsers = findViewById(R.id.cardOnlineUsers);

        // Display admin name
        String adminName =
                getIntent().getStringExtra("adminName");

        if (adminName == null || adminName.trim().isEmpty()) {
            adminName = "Admin";
        }

        adminWelcome.setText("Welcome, " + adminName);

        // Open Manage Users
        Button manageUsers = findViewById(R.id.manageUsers);

        manageUsers.setOnClickListener(v -> {
            Intent intent = new Intent(
                    AdminDashboardActivity.this,
                    ManageUsersActivity.class
            );

            startActivity(intent);
        });

        // Other dashboard buttons
        setButton(R.id.manageDonors, "Manage Donors");
        setButton(R.id.manageRequests, "Blood Requests");
        setButton(R.id.adminReports, "Reports");
        setButton(R.id.adminFeedback, "Feedback");

        // Logout
        Button logout = findViewById(R.id.adminLogout);

        logout.setOnClickListener(v -> {

            Toast.makeText(
                    AdminDashboardActivity.this,
                    "Logged out successfully",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
        });

        // Load statistics
        loadDashboardStats();
    }

    // Refresh statistics when returning to dashboard
    @Override
    protected void onResume() {
        super.onResume();

        if (cardTotalUsers != null) {
            loadDashboardStats();
        }
    }

    // Load statistics from Render backend
    private void loadDashboardStats() {

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(API_URL);

                connection = (HttpURLConnection)
                        url.openConnection();

                connection.setRequestMethod("GET");
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(20000);

                int responseCode =
                        connection.getResponseCode();

                InputStream inputStream;

                if (responseCode >= 200 && responseCode < 300) {
                    inputStream = connection.getInputStream();
                } else {
                    inputStream = connection.getErrorStream();
                }

                if (inputStream == null) {
                    throw new Exception(
                            "Empty server response. HTTP " + responseCode
                    );
                }

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(inputStream)
                );

                StringBuilder response = new StringBuilder();

                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }

                reader.close();

                if (responseCode != HttpURLConnection.HTTP_OK) {
                    throw new Exception(
                            "Server returned HTTP " + responseCode
                                    + ": " + response
                    );
                }

                JSONObject json =
                        new JSONObject(response.toString());

                if (!json.optBoolean("success", false)) {
                    throw new Exception(
                            json.optString(
                                    "message",
                                    "Statistics request failed"
                            )
                    );
                }

                // Read counts
                int totalUsers =
                        json.getInt("totalUsers");

                int totalDonors =
                        json.getInt("totalDonors");

                int totalRequests =
                        json.getInt("totalRequests");

                int onlineUsers =
                        json.getInt("onlineUsers");

                // Update UI on main thread
                mainHandler.post(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    cardTotalUsers.setText(
                            String.valueOf(totalUsers)
                    );

                    cardDonors.setText(
                            String.valueOf(totalDonors)
                    );

                    cardRequests.setText(
                            String.valueOf(totalRequests)
                    );

                    cardOnlineUsers.setText(
                            String.valueOf(onlineUsers)
                    );

                });

            } catch (Exception e) {

                Log.e(TAG, "Dashboard statistics error", e);

                mainHandler.post(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    Toast.makeText(
                            AdminDashboardActivity.this,
                            "Unable to load dashboard statistics",
                            Toast.LENGTH_LONG
                    ).show();

                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    // Other dashboard buttons
    private void setButton(int id, String section) {

        Button button = findViewById(id);

        button.setOnClickListener(v -> {

            Toast.makeText(
                    AdminDashboardActivity.this,
                    section + " module will be connected next.",
                    Toast.LENGTH_SHORT
            ).show();

        });
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
