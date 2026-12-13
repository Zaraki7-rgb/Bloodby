
package com.example.bloodby;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

public class HomeActivity extends ComponentActivity {

    private String userMobile = "";
    private String username = "";
    private boolean isGuest = false;

    private SharedPreferences prefs;

    private View activityDot;

    private final Handler notificationHandler =
            new Handler(Looper.getMainLooper());

    // Android 13+ notification permission
    private final ActivityResultLauncher<String>
            notificationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    isGranted -> {

                        if (isGranted) {

                            Toast.makeText(
                                    this,
                                    "Notifications enabled",
                                    Toast.LENGTH_SHORT
                            ).show();

                        } else {

                            Toast.makeText(
                                    this,
                                    "Notification permission denied",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }
            );

    private final Runnable notificationRunnable = new Runnable() {
        @Override
        public void run() {

            checkPendingRequests();

            // Check again after 15 seconds.
            notificationHandler.postDelayed(this, 15000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.home);

        prefs = getSharedPreferences(
                "BloodByPrefs",
                MODE_PRIVATE
        );

        // =====================================
        // CHECK LOGIN / GUEST MODE
        // =====================================

        boolean isLoggedIn = prefs.getBoolean(
                "isLoggedIn",
                prefs.getBoolean("logged_in", false)
        );

        boolean savedGuestMode = prefs.getBoolean(
                "guest_mode",
                false
        );

        isGuest = getIntent().getBooleanExtra(
                "guest_mode",
                savedGuestMode
        );

        if (!isLoggedIn) {
            isGuest = true;
        }

        // Get mobile
        userMobile = getIntent().getStringExtra("mobile");

        if (userMobile == null || userMobile.trim().isEmpty()) {
            userMobile = prefs.getString("mobile", "");
        }

        userMobile = userMobile == null ? "" : userMobile.trim();

        // Get username
        username = getIntent().getStringExtra("username");

        if (username == null || username.trim().isEmpty()) {
            username = prefs.getString("username", "");
        }

        username = username == null ? "" : username.trim();

        if (isGuest) {
            username = "Guest";
            userMobile = "";
        }

        // =====================================
        // INITIALIZE HOME
        // =====================================

        setupHomeHeader();
        setupQuickActions();
        setupBottomNavigation();

        // Request notification permission
        requestNotificationPermission();
    }

    // =====================================
    // REQUEST NOTIFICATION PERMISSION
    // =====================================

    private void requestNotificationPermission() {

        if (Build.VERSION.SDK_INT >= 33) {

            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {

                notificationPermissionLauncher.launch(
                        Manifest.permission.POST_NOTIFICATIONS
                );
            }
        }
    }

    // =====================================
    // HOME HEADER
    // =====================================

    private void setupHomeHeader() {

        TextView tvUserName = findViewById(R.id.tvUserName);

        ImageView btnNotification =
                findViewById(R.id.btnNotification);

        ImageView ivProfile =
                findViewById(R.id.ivProfile);

        if (tvUserName != null) {

            if (!isGuest && !username.isEmpty()) {
                tvUserName.setText("Welcome " + username + " 👋");
            } else {
                tvUserName.setText("Welcome to BloodBy 👋");
            }
        }

        if (btnNotification != null) {

            btnNotification.setOnClickListener(v ->
                    showMessage("Notifications coming soon")
            );
        }

        if (ivProfile != null) {

            ivProfile.setOnClickListener(v -> {

                if (isGuest) {

                    Toast.makeText(
                            HomeActivity.this,
                            "Please log in first to access your profile.",
                            Toast.LENGTH_SHORT
                    ).show();

                    startActivity(new Intent(
                            HomeActivity.this,
                            LoginActivity.class
                    ));

                } else {

                    Intent intent = new Intent(
                            HomeActivity.this,
                            ProfileActivity.class
                    );

                    passUserDetails(intent);
                    startActivity(intent);
                }
            });
        }
    }

    // =====================================
    // PASS USER DETAILS
    // =====================================

    private void passUserDetails(Intent intent) {

        intent.putExtra("mobile", userMobile);
        intent.putExtra("username", username);
        intent.putExtra("guest_mode", isGuest);
    }

    // =====================================
    // HOME CARDS
    // =====================================

    private void setupQuickActions() {

        View cardFindDonors =
                findViewById(R.id.cardFindDonors);

        View cardAiAssistant =
                findViewById(R.id.cardAiAssistant);

        View tvSeeAllRequests =
                findViewById(R.id.tvSeeAllRequests);

        View requestCard1 =
                findViewById(R.id.requestCard1);

        View requestCard2 =
                findViewById(R.id.requestCard2);

        View requestCard3 =
                findViewById(R.id.requestCard3);

        if (cardFindDonors != null) {
            cardFindDonors.setOnClickListener(v ->
                    openNearbyDonors()
            );
        }

        if (cardAiAssistant != null) {

            cardAiAssistant.setOnClickListener(v -> {

                Intent intent = new Intent(
                        HomeActivity.this,
                        AIAssistantActivity.class
                );

                passUserDetails(intent);
                startActivity(intent);
            });
        }

        if (tvSeeAllRequests != null) {
            tvSeeAllRequests.setOnClickListener(v ->
                    showMessage(
                            "Blood Requests page is not connected yet"
                    )
            );
        }

        if (requestCard1 != null) {
            requestCard1.setOnClickListener(v ->
                    showMessage(
                            "Request details page is not connected yet"
                    )
            );
        }

        if (requestCard2 != null) {
            requestCard2.setOnClickListener(v ->
                    showMessage(
                            "Request details page is not connected yet"
                    )
            );
        }

        if (requestCard3 != null) {
            requestCard3.setOnClickListener(v ->
                    showMessage(
                            "Request details page is not connected yet"
                    )
            );
        }
    }

    // =====================================
    // BOTTOM NAVIGATION
    // =====================================

    private void setupBottomNavigation() {

        View navHome = findViewById(R.id.navHome);
        View navSearch = findViewById(R.id.navSearch);
        View navActivity = findViewById(R.id.navActivity);
        View navMore = findViewById(R.id.navMore);

        activityDot = findViewById(R.id.viewActivityDot);

        if (navHome != null) {
            navHome.setOnClickListener(v -> {
                // Already on Home.
            });
        }

        if (navSearch != null) {
            navSearch.setOnClickListener(v ->
                    openNearbyDonors()
            );
        }

        if (navActivity != null) {

            navActivity.setOnClickListener(v -> {

                if (isGuest) {
                    requireLogin();
                    return;
                }

                Intent intent = new Intent(
                        HomeActivity.this,
                        ActivityActivity.class
                );

                passUserDetails(intent);
                startActivity(intent);
            });
        }

        if (navMore != null) {

            navMore.setOnClickListener(v -> {

                Intent intent = new Intent(
                        HomeActivity.this,
                        MoreActivity.class
                );

                passUserDetails(intent);
                startActivity(intent);
            });
        }
    }

    // =====================================
    // LOGIN REQUIRED
    // =====================================

    private void requireLogin() {

        Toast.makeText(
                HomeActivity.this,
                "Please log in to continue.",
                Toast.LENGTH_SHORT
        ).show();

        startActivity(new Intent(
                HomeActivity.this,
                LoginActivity.class
        ));
    }

    // =====================================
    // CHECK PENDING DONOR REQUESTS
    // =====================================

    private void checkPendingRequests() {

        if (isGuest || userMobile.isEmpty()) {

            if (activityDot != null) {
                activityDot.setVisibility(View.GONE);
            }

            return;
        }

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                String encodedMobile =
                        URLEncoder.encode(userMobile, "UTF-8");

                URL url = new URL(
                        ApiConfig.BASE_URL
                                + "/api/donor-requests/"
                                + encodedMobile
                );

                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);

                connection.setRequestProperty(
                        "Accept",
                        "application/json"
                );

                int responseCode = connection.getResponseCode();

                InputStream stream;

                if (responseCode >= 200 && responseCode < 300) {
                    stream = connection.getInputStream();
                } else {
                    stream = connection.getErrorStream();
                }

                if (responseCode < 200 || responseCode >= 300) {
                    throw new Exception(
                            "Server error: " + responseCode
                    );
                }

                StringBuilder response = new StringBuilder();

                if (stream != null) {

                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(stream, "UTF-8")
                    );

                    String line;

                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }

                    reader.close();
                }

                JSONObject result =
                        new JSONObject(response.toString());

                if (!result.optBoolean("success", false)) {
                    throw new Exception("Could not load requests");
                }

                JSONArray requests =
                        result.optJSONArray("requests");

                boolean hasPendingRequest = false;

                if (requests != null) {

                    for (int i = 0; i < requests.length(); i++) {

                        JSONObject request =
                                requests.getJSONObject(i);

                        String status = request.optString(
                                "status",
                                ""
                        );

                        if ("PENDING".equalsIgnoreCase(status)) {
                            hasPendingRequest = true;
                            break;
                        }
                    }
                }

                final boolean showDot = hasPendingRequest;

                runOnUiThread(() -> {

                    if (activityDot != null) {
                        activityDot.setVisibility(
                                showDot ? View.VISIBLE : View.GONE
                        );
                    }
                });

            } catch (Exception e) {

                android.util.Log.e(
                        "BloodByHome",
                        "Notification check failed",
                        e
                );

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    // =====================================
    // OPEN NEARBY DONORS
    // =====================================

    private void openNearbyDonors() {

        Intent intent = new Intent(
                HomeActivity.this,
                NearbyDonorsActivity.class
        );

        passUserDetails(intent);
        startActivity(intent);
    }

    // =====================================
    // REFRESH NOTIFICATION DOT
    // =====================================

    @Override
    protected void onResume() {
        super.onResume();

        notificationHandler.removeCallbacks(notificationRunnable);
        notificationHandler.post(notificationRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();

        notificationHandler.removeCallbacks(notificationRunnable);
    }

    // =====================================
    // SHOW MESSAGE
    // =====================================

    private void showMessage(String message) {

        Toast.makeText(
                HomeActivity.this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
}
