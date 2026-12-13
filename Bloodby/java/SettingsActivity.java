
package com.example.bloodby;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.appcompat.app.AlertDialog;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class SettingsActivity extends ComponentActivity {

    private static final String TAG = "BloodByLogout";

    private String userMobile = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.settings);

        SharedPreferences prefs = getSharedPreferences(
                "BloodByPrefs", MODE_PRIVATE);

        userMobile = getIntent().getStringExtra("mobile");

        if (userMobile == null || userMobile.trim().isEmpty()) {
            userMobile = prefs.getString("mobile", "");
        }

        if (userMobile == null) {
            userMobile = "";
        }

        userMobile = userMobile.trim();

        // BACK BUTTON
        TextView btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(view -> finish());
        }

        // LANGUAGE
        View rowLanguage = findViewById(R.id.rowLanguage);
        if (rowLanguage != null) {
            rowLanguage.setOnClickListener(view -> {
                String[] languages = {
                        "English", "Assamese", "Hindi", "Bengali"
                };

                new AlertDialog.Builder(this)
                        .setTitle("Select Language")
                        .setItems(languages, (dialog, which) -> {
                            TextView tvLanguage =
                                    findViewById(R.id.tvLanguage);

                            if (tvLanguage != null) {
                                tvLanguage.setText(languages[which]);
                            }
                        })
                        .show();
            });
        }

        // COUNTRY
        View rowCountry = findViewById(R.id.rowCountry);
        if (rowCountry != null) {
            rowCountry.setOnClickListener(view -> {
                String[] countries = {
                        "India", "Bangladesh", "Nepal", "Bhutan"
                };

                new AlertDialog.Builder(this)
                        .setTitle("Select Country")
                        .setItems(countries, (dialog, which) -> {
                            TextView tvCountry =
                                    findViewById(R.id.tvCountry);

                            if (tvCountry != null) {
                                tvCountry.setText(countries[which]);
                            }
                        })
                        .show();
            });
        }

        // NOTIFICATIONS
        Switch switchNotifications =
                findViewById(R.id.switchNotifications);

        if (switchNotifications != null) {
            switchNotifications.setOnCheckedChangeListener(
                    (buttonView, isChecked) -> {
                        Toast.makeText(
                                this,
                                isChecked
                                        ? "Notifications enabled"
                                        : "Notifications disabled",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
            );
        }

        // PRIVACY POLICY
        View rowPrivacy = findViewById(R.id.rowPrivacy);
        if (rowPrivacy != null) {
            rowPrivacy.setOnClickListener(view -> {
                new AlertDialog.Builder(this)
                        .setTitle("Privacy Policy")
                        .setMessage(
                                "BloodBy respects your privacy.\n\n" +
                                        "Your information is used to provide " +
                                        "blood donation and blood request services."
                        )
                        .setPositiveButton("OK", null)
                        .show();
            });
        }

        // DELETE ACCOUNT
        View rowDeleteAccount =
                findViewById(R.id.rowDeleteAccount);

        if (rowDeleteAccount != null) {
            rowDeleteAccount.setOnClickListener(view -> {
                new AlertDialog.Builder(this)
                        .setTitle("Delete Account")
                        .setMessage(
                                "Are you sure you want to delete your account?\n\n" +
                                        "This action cannot be undone."
                        )
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Delete", (dialog, which) ->
                                Toast.makeText(
                                        this,
                                        "Account deletion requested",
                                        Toast.LENGTH_LONG
                                ).show())
                        .show();
            });
        }

        // LOGOUT
        View rowLogout = findViewById(R.id.rowLogout);

        if (rowLogout != null) {
            rowLogout.setOnClickListener(view ->
                    new AlertDialog.Builder(this)
                            .setTitle("Logout")
                            .setMessage("Are you sure you want to logout?")
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton("Logout",
                                    (dialog, which) -> logoutUser())
                            .show()
            );
        }
    }

    // =====================================
    // LOGOUT USING RENDER BACKEND
    // =====================================

    private void logoutUser() {

        if (userMobile.isEmpty()) {
            Toast.makeText(
                    this,
                    "User mobile number not found. Please login again.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        Toast.makeText(
                this,
                "Logging out...",
                Toast.LENGTH_SHORT
        ).show();

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {
                URL url = new URL(
                        ApiConfig.BASE_URL + "/api/logout"
                );

                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "Content-Type", "application/json; charset=UTF-8"
                );

                JSONObject json = new JSONObject();
                json.put("mobile", userMobile);

                try (OutputStream outputStream =
                             connection.getOutputStream()) {

                    outputStream.write(
                            json.toString().getBytes(StandardCharsets.UTF_8)
                    );
                    outputStream.flush();
                }

                int responseCode = connection.getResponseCode();

                InputStream inputStream =
                        responseCode >= 200 && responseCode < 300
                                ? connection.getInputStream()
                                : connection.getErrorStream();

                StringBuilder response = new StringBuilder();

                if (inputStream != null) {
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(inputStream))) {

                        String line;
                        while ((line = reader.readLine()) != null) {
                            response.append(line);
                        }
                    }
                }

                Log.d(TAG, "Logout response: " + response);

                JSONObject result =
                        new JSONObject(response.toString());

                boolean success =
                        responseCode >= 200 &&
                                responseCode < 300 &&
                                result.optBoolean("success", false);

                String message = result.optString(
                        "message", "Logout failed"
                );

                runOnUiThread(() -> {

                    if (success) {
                        clearSessionAndGoToLogin();
                    } else {
                        Toast.makeText(
                                SettingsActivity.this,
                                "Logout failed: " + message,
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });

            } catch (Exception e) {

                Log.e(TAG, "Logout API error", e);

                runOnUiThread(() ->
                        Toast.makeText(
                                SettingsActivity.this,
                                "Logout failed. Check your internet or backend.",
                                Toast.LENGTH_LONG
                        ).show()
                );

            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    // =====================================
    // CLEAR SESSION AND OPEN LOGIN
    // =====================================

    private void clearSessionAndGoToLogin() {

        SharedPreferences prefs = getSharedPreferences(
                "BloodByPrefs", MODE_PRIVATE
        );

        prefs.edit().clear().apply();

        Toast.makeText(
                this,
                "Logged out successfully",
                Toast.LENGTH_SHORT
        ).show();

        Intent intent = new Intent(
                SettingsActivity.this,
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
