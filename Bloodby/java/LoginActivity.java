
package com.example.bloodby;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";

    private static final String BASE_URL =
            "https://bloodby-backend.onrender.com";

    private EditText etMobile, etPassword;
    private Button btnLogin;

    private TextView tvSkip;
    private TextView tvForgotPassword;
    private TextView tvSignUp;

    private LinearLayout btnGoogle;
    private LinearLayout layoutAdminLogin;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.login);

        // Initialize views
        etMobile = findViewById(R.id.etMobile);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);

        tvSkip = findViewById(R.id.tvSkip);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);
        tvSignUp = findViewById(R.id.tvSignUp);

        btnGoogle = findViewById(R.id.btnGoogle);
        layoutAdminLogin = findViewById(R.id.layoutAdminLogin);

        // Normal Donor / Patient Login
        btnLogin.setOnClickListener(v -> loginUser());

        // Admin Login
        layoutAdminLogin.setOnClickListener(v -> {
            Intent intent = new Intent(
                    LoginActivity.this,
                    AdminLoginActivity.class
            );
            startActivity(intent);
        });

        // Sign Up
        tvSignUp.setOnClickListener(v -> {
            Intent intent = new Intent(
                    LoginActivity.this,
                    SigninActivity.class
            );
            startActivity(intent);
        });

        // Forgot Password
        tvForgotPassword.setOnClickListener(v -> {
            Intent intent = new Intent(
                    LoginActivity.this,
                    ForgotPasswordActivity.class
            );
            startActivity(intent);
        });

        // Skip Login - Continue as Guest
        tvSkip.setOnClickListener(v -> {

            getSharedPreferences(
                    "BloodByPrefs",
                    MODE_PRIVATE
            ).edit()
                    .remove("mobile")
                    .remove("username")
                    .putBoolean("isLoggedIn", false)
                    .putBoolean("logged_in", false)
                    .putBoolean("guest_mode", true)
                    .apply();

            Intent intent = new Intent(
                    LoginActivity.this,
                    HomeActivity.class
            );

            intent.putExtra("guest_mode", true);
            intent.putExtra("username", "Guest");
            intent.putExtra("mobile", "");

            startActivity(intent);
            finish();
        });


        // Google Login
        btnGoogle.setOnClickListener(v -> {
            Toast.makeText(
                    LoginActivity.this,
                    "Google login is not connected yet",
                    Toast.LENGTH_SHORT
            ).show();
        });
    }

    // =========================================
    // USER LOGIN
    // =========================================

    private void loginUser() {

        String mobile = etMobile.getText().toString().trim();
        String password = etPassword.getText().toString();

        // Validate mobile
        if (TextUtils.isEmpty(mobile)) {
            etMobile.setError("Enter mobile number");
            etMobile.requestFocus();
            return;
        }

        if (!mobile.matches("[0-9]{10}")) {
            etMobile.setError("Enter a valid 10-digit mobile number");
            etMobile.requestFocus();
            return;
        }

        // Validate password
        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Enter password");
            etPassword.requestFocus();
            return;
        }

        setLoading(true);

        executor.execute(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(BASE_URL + "/api/login");

                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("POST");
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(20000);
                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json"
                );

                connection.setRequestProperty(
                        "Accept",
                        "application/json"
                );

                // Send login credentials
                JSONObject requestBody = new JSONObject();
                requestBody.put("mobile", mobile);
                requestBody.put("password", password);

                try (OutputStream os = connection.getOutputStream()) {

                    os.write(
                            requestBody.toString().getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );

                    os.flush();
                }

                // Read server response
                int responseCode = connection.getResponseCode();

                InputStream inputStream =
                        responseCode >= 200 && responseCode < 300
                                ? connection.getInputStream()
                                : connection.getErrorStream();

                StringBuilder response = new StringBuilder();

                if (inputStream != null) {

                    try (BufferedReader reader =
                                 new BufferedReader(
                                         new InputStreamReader(
                                                 inputStream,
                                                 StandardCharsets.UTF_8
                                         )
                                 )) {

                        String line;

                        while ((line = reader.readLine()) != null) {
                            response.append(line);
                        }
                    }
                }

                Log.d(TAG, "Response code: " + responseCode);
                Log.d(TAG, "Server response: " + response);

                if (response.length() == 0) {
                    throw new Exception("Empty server response");
                }

                JSONObject jsonResponse =
                        new JSONObject(response.toString());

                boolean success =
                        jsonResponse.optBoolean("success", false);

                String loggedInUsername =
                        jsonResponse.optString("username", "").trim();

                String loggedInMobile =
                        jsonResponse.optString("mobile", mobile).trim();

                runOnUiThread(() -> {

                    setLoading(false);

                    if (success) {

                        // Check username
                        if (loggedInUsername.isEmpty()) {

                            Toast.makeText(
                                    LoginActivity.this,
                                    "Username missing from server response",
                                    Toast.LENGTH_LONG
                            ).show();

                            Log.e(TAG,
                                    "Login succeeded but username was missing");

                            return;
                        }

                        Toast.makeText(
                                LoginActivity.this,
                                "Login successful",
                                Toast.LENGTH_SHORT
                        ).show();

                        // Save authenticated user details
                        getSharedPreferences(
                                "BloodByPrefs",
                                MODE_PRIVATE
                        ).edit()
                                .putString("mobile", loggedInMobile)
                                .putString("username", loggedInUsername)
                                .putBoolean("isLoggedIn", true)
                                .putBoolean("logged_in", true)
                                .putBoolean("guest_mode", false)
                                .apply();

                        // Register FCM token after successful login
                        try {
                            FcmTokenManager.registerToken(
                                    LoginActivity.this,
                                    loggedInMobile
                            );
                        } catch (Exception e) {
                            Log.e(TAG, "FCM token registration error", e);
                        }

                        // Open HomeActivity
                        Intent intent = new Intent(
                                LoginActivity.this,
                                HomeActivity.class
                        );

                        intent.putExtra("mobile", loggedInMobile);
                        intent.putExtra("username", loggedInUsername);
                        intent.putExtra("guest_mode", false);

                        startActivity(intent);
                        finish();

                    } else {

                        // Invalid credentials
                        String message = jsonResponse.optString(
                                "message",
                                "Invalid mobile number or password"
                        );

                        Toast.makeText(
                                LoginActivity.this,
                                message,
                                Toast.LENGTH_LONG
                        ).show();

                        Log.e(TAG, "Login rejected: " + message);
                    }
                });

            } catch (Exception e) {

                Log.e(TAG, "Login error", e);

                runOnUiThread(() -> {

                    setLoading(false);

                    Toast.makeText(
                            LoginActivity.this,
                            "Unable to connect to server. Please try again.",
                            Toast.LENGTH_LONG
                    ).show();
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    // =========================================
    // LOADING STATE
    // =========================================

    private void setLoading(boolean loading) {

        btnLogin.setEnabled(!loading);

        btnLogin.setText(
                loading ? "Please wait..." : "Login"
        );

        etMobile.setEnabled(!loading);
        etPassword.setEnabled(!loading);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
