
package com.example.bloodby;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class ProfileActivity extends ComponentActivity {

    private static final String TAG = "ProfileActivity";

    private TextView tvProfileName;
    private TextView tvFullName;
    private TextView tvMobile;
    private TextView tvEmail;
    private TextView tvBloodGroup;
    private TextView tvLocation;

    private View btnEditProfile;
    private View tvLogout;
    private View donorCard;

    private String loggedInMobile;
    private boolean isDonor = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.profile);

        tvProfileName = findViewById(R.id.tvProfileName);
        tvFullName = findViewById(R.id.tvFullName);
        tvMobile = findViewById(R.id.tvMobile);
        tvEmail = findViewById(R.id.tvEmail);
        tvBloodGroup = findViewById(R.id.tvBloodGroup);
        tvLocation = findViewById(R.id.tvLocation);

        btnEditProfile = findViewById(R.id.btnEditProfile);
        tvLogout = findViewById(R.id.tvLogout);
        donorCard = findViewById(R.id.donorCard);

        loggedInMobile = getIntent().getStringExtra("mobile");

        if (loggedInMobile == null || loggedInMobile.trim().isEmpty()) {
            Toast.makeText(this,
                    "User information not found",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        loggedInMobile = loggedInMobile.trim();

        donorCard.setOnClickListener(v -> showDonorDialog());

        btnEditProfile.setOnClickListener(v -> {
            Intent intent = new Intent(
                    ProfileActivity.this,
                    EditProfileActivity.class
            );
            intent.putExtra("mobile", loggedInMobile);
            startActivity(intent);
        });

        tvLogout.setOnClickListener(v -> {
            Intent intent = new Intent(
                    ProfileActivity.this,
                    LoginActivity.class
            );

            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
            finish();
        });

        loadUserProfile();
    }

    // Load profile using Render API
    private void loadUserProfile() {

        new Thread(() -> {
            HttpURLConnection connection = null;

            try {
                String mobile = URLEncoder.encode(
                        loggedInMobile, "UTF-8"
                );

                URL url = new URL(
                        ApiConfig.PROFILE + mobile
                );

                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);

                int responseCode = connection.getResponseCode();

                InputStream stream = responseCode >= 200 &&
                        responseCode < 300
                        ? connection.getInputStream()
                        : connection.getErrorStream();

                String response = readResponse(stream);

                Log.e(TAG, "Profile API URL: " + url);
                Log.e(TAG, "Profile API Status: " + responseCode);
                Log.e(TAG, "Profile API Response: " + response);

                JSONObject json = new JSONObject(response);

                if (!json.optBoolean("success", false)) {
                    throw new Exception(
                            json.optString("message",
                                    "Unable to load profile")
                    );
                }

                JSONObject user = json.getJSONObject("user");

                String username = user.optString("username", "");
                String mobileNumber = user.optString("mobile", "");
                String email = user.optString("gmail", "");
                String bloodGroup = user.optString("blood_group", "");
                String state = user.optString("state", "");
                String district = user.optString("district", "");
                String pincode = user.optString("pincode", "");

                boolean donor = user.optInt("is_donor", 0) == 1;

                String location = formatLocation(
                        state, district, pincode
                );

                runOnUiThread(() -> {
                    tvProfileName.setText(
                            valueOrDefault(username, "Welcome to BloodBy")
                    );

                    tvFullName.setText(
                            valueOrDefault(username, "Not added")
                    );

                    tvMobile.setText(
                            valueOrDefault(mobileNumber, "Not added")
                    );

                    tvEmail.setText(
                            valueOrDefault(email, "Not added")
                    );

                    tvBloodGroup.setText(
                            valueOrDefault(bloodGroup, "Not added")
                    );

                    tvLocation.setText(location);

                    isDonor = donor;
                });

            } catch (Exception e) {
                Log.e(TAG, "Unable to load profile", e);

                runOnUiThread(() ->
                        Toast.makeText(
                                ProfileActivity.this,
                                "Profile loading failed: " + e.getMessage(),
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

    private String readResponse(InputStream stream) throws Exception {

        if (stream == null) {
            return "";
        }

        StringBuilder result = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {

            String line;

            while ((line = reader.readLine()) != null) {
                result.append(line);
            }
        }

        return result.toString();
    }

    private String valueOrDefault(String value, String fallback) {
        return value == null || value.trim().isEmpty()
                ? fallback
                : value;
    }

    private String formatLocation(
            String state,
            String district,
            String pincode
    ) {
        StringBuilder result = new StringBuilder();

        if (state != null && !state.trim().isEmpty()) {
            result.append(state.trim());
        }

        if (district != null && !district.trim().isEmpty()) {
            if (result.length() > 0) result.append(", ");
            result.append(district.trim());
        }

        if (pincode != null && !pincode.trim().isEmpty()) {
            if (result.length() > 0) result.append(" - ");
            result.append(pincode.trim());
        }

        return result.length() == 0
                ? "Not added"
                : result.toString();
    }

    // Donor registration dialog
    private void showDonorDialog() {

        Switch donorSwitch = new Switch(this);
        donorSwitch.setText("Donor Availability");
        donorSwitch.setTextSize(16);
        donorSwitch.setChecked(isDonor);

        TextView description = new TextView(this);
        description.setText(
                "Enable donor availability to receive requests " +
                        "matching your registered blood group. You can " +
                        "still request blood when donor availability is off."
        );
        description.setTextSize(14);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 8);
        layout.addView(description);
        layout.addView(donorSwitch);

        new AlertDialog.Builder(this)
                .setTitle("Become a Donor")
                .setView(layout)
                .setPositiveButton("Save", (dialog, which) -> {

                    boolean selected = donorSwitch.isChecked();

                    if (selected == isDonor) {
                        Toast.makeText(
                                this,
                                "Donor status is unchanged",
                                Toast.LENGTH_SHORT
                        ).show();
                    } else {
                        saveDonorStatus(selected);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // Save donor status using Render API
    private void saveDonorStatus(boolean enabled) {

        new Thread(() -> {
            HttpURLConnection connection = null;

            try {
                URL url = new URL(
                        ApiConfig.DONOR_STATUS
                );

                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("PATCH");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setDoOutput(true);
                connection.setRequestProperty(
                        "Content-Type", "application/json"
                );

                JSONObject request = new JSONObject();
                request.put("mobile", loggedInMobile);
                request.put("is_donor", enabled ? 1 : 0);

                try (OutputStream output = connection.getOutputStream()) {
                    output.write(
                            request.toString().getBytes(StandardCharsets.UTF_8)
                    );
                }

                int responseCode = connection.getResponseCode();

                InputStream stream = responseCode >= 200 &&
                        responseCode < 300
                        ? connection.getInputStream()
                        : connection.getErrorStream();

                String response = readResponse(stream);
                JSONObject json = new JSONObject(response);

                if (responseCode < 200 || responseCode >= 300 ||
                        !json.optBoolean("success", false)) {
                    throw new Exception(
                            json.optString("message",
                                    "Could not update donor status")
                    );
                }

                runOnUiThread(() -> {
                    isDonor = enabled;

                    Toast.makeText(
                            ProfileActivity.this,
                            enabled
                                    ? "Donor availability enabled"
                                    : "Donor availability disabled",
                            Toast.LENGTH_LONG
                    ).show();
                });

            } catch (Exception e) {
                Log.e(TAG, "Unable to save donor status", e);

                runOnUiThread(() ->
                        Toast.makeText(
                                ProfileActivity.this,
                                "Could not save donor status: " +
                                        e.getMessage(),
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
}
