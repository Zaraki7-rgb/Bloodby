
package com.example.bloodby;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.activity.ComponentActivity;

import org.json.JSONObject;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MoreActivity extends ComponentActivity {

    private static final String TAG = "BloodByMore";

    private String userMobile = "";
    private String username = "";

    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.more);

        prefs = getSharedPreferences(
                "BloodByPrefs",
                MODE_PRIVATE
        );

        // GET SAVED USER DETAILS
        userMobile = getIntent().getStringExtra("mobile");

        if (userMobile == null || userMobile.trim().isEmpty()) {
            userMobile = prefs.getString("mobile", "");
        }

        username = getIntent().getStringExtra("username");

        if (username == null || username.trim().isEmpty()) {
            username = prefs.getString("username", "");
        }

        if (userMobile == null) {
            userMobile = "";
        }

        userMobile = userMobile.trim();

        setupBottomNavigation();
        setupMoreMenu();
        setupLogout();
    }

    // =====================================
    // BOTTOM NAVIGATION
    // =====================================

    private void setupBottomNavigation() {

        View navHome = findViewById(R.id.navHome);
        View navSearch = findViewById(R.id.navSearch);
        View navActivity = findViewById(R.id.navActivity);
        View navMore = findViewById(R.id.navMore);

        if (navHome != null) {
            navHome.setOnClickListener(v ->
                    openScreen(HomeActivity.class));
        }

        if (navSearch != null) {
            navSearch.setOnClickListener(v ->
                    openScreen(NearbyDonorsActivity.class));
        }

        if (navActivity != null) {
            navActivity.setOnClickListener(v ->
                    openScreen(ActivityActivity.class));
        }

        if (navMore != null) {
            navMore.setOnClickListener(v -> {
                // Already on More screen
            });
        }
    }

    private void openScreen(Class<?> destination) {

        Intent intent = new Intent(
                MoreActivity.this,
                destination
        );

        passUserDetails(intent);

        startActivity(intent);
        finish();
    }

    private void passUserDetails(Intent intent) {

        intent.putExtra("mobile", userMobile);
        intent.putExtra("username", username);
        intent.putExtra("guest_mode", false);
    }

    // =====================================
    // MORE MENU
    // =====================================

    private void setupMoreMenu() {

        View rowRequestBlood =
                findViewById(R.id.rowRequestBlood);

        if (rowRequestBlood != null) {
            rowRequestBlood.setOnClickListener(v -> {

                Intent intent = new Intent(
                        MoreActivity.this,
                        CreateRequestActivity.class
                );

                passUserDetails(intent);
                startActivity(intent);
            });
        }

        View rowInbox = findViewById(R.id.rowInbox);

        if (rowInbox != null) {
            rowInbox.setOnClickListener(v -> {

                Intent intent = new Intent(
                        MoreActivity.this,
                        InboxActivity.class
                );

                passUserDetails(intent);
                startActivity(intent);
            });
        }

        View rowSettings = findViewById(R.id.rowSettings);

        if (rowSettings != null) {
            rowSettings.setOnClickListener(v -> {

                Intent intent = new Intent(
                        MoreActivity.this,
                        SettingsActivity.class
                );

                passUserDetails(intent);
                startActivity(intent);
            });
        }
    }

    // =====================================
    // LOGOUT BUTTON
    // =====================================

    private void setupLogout() {

        View rowLogout = findViewById(R.id.rowLogout);

        if (rowLogout != null) {
            rowLogout.setOnClickListener(v -> {

                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("Logout")
                        .setMessage("Are you sure you want to logout?")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Logout",
                                (dialog, which) -> logoutUser())
                        .show();
            });
        }
    }

    // =====================================
    // LOGOUT API
    // =====================================

    private void logoutUser() {

        if (userMobile.isEmpty()) {

            Toast.makeText(
                    this,
                    "Login information not found. Please login again.",
                    Toast.LENGTH_LONG
            ).show();

            clearSessionAndOpenLogin();
            return;
        }

        Toast.makeText(
                this,
                "Logging out...",
                Toast.LENGTH_SHORT
        ).show();

        new Thread(() -> {

            HttpURLConnection connection = null;

            boolean success = false;
            String message = "Could not connect to server.";

            try {

                URL url = new URL(
                        ApiConfig.BASE_URL + "/api/logout"
                );

                connection = (HttpURLConnection)
                        url.openConnection();

                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                );

                JSONObject body = new JSONObject();
                body.put("mobile", userMobile);

                try (OutputStream output =
                             connection.getOutputStream()) {

                    output.write(
                            body.toString().getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );
                }

                int responseCode = connection.getResponseCode();

                InputStream stream =
                        responseCode >= 200 && responseCode < 300
                                ? connection.getInputStream()
                                : connection.getErrorStream();

                if (stream != null) {

                    byte[] responseBytes = stream.readAllBytes();

                    JSONObject response = new JSONObject(
                            new String(
                                    responseBytes,
                                    StandardCharsets.UTF_8
                            )
                    );

                    success = response.optBoolean("success", false);

                    message = response.optString(
                            "message",
                            "Logout failed"
                    );

                    stream.close();
                }

            } catch (Exception e) {

                Log.e(TAG, "Logout API error", e);

                message = "Server connection failed. Please try again.";

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

            final boolean finalSuccess = success;
            final String finalMessage = message;

            runOnUiThread(() -> {

                if (finalSuccess) {

                    Toast.makeText(
                            MoreActivity.this,
                            "You are now offline. Logged out successfully.",
                            Toast.LENGTH_SHORT
                    ).show();

                    clearSessionAndOpenLogin();

                } else {

                    Toast.makeText(
                            MoreActivity.this,
                            finalMessage,
                            Toast.LENGTH_LONG
                    ).show();
                }
            });

        }).start();
    }

    // =====================================
    // CLEAR SESSION AND OPEN LOGIN
    // =====================================

    private void clearSessionAndOpenLogin() {

        prefs.edit()
                .clear()
                .apply();

        Intent intent = new Intent(
                MoreActivity.this,
                LoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}
