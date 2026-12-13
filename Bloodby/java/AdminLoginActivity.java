package com.example.bloodby;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AdminLoginActivity extends AppCompatActivity {

    private EditText emailInput, passwordInput;
    private Button loginButton;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private static final String BASE_URL =
            "https://bloodby-backend.onrender.com";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_login);

        emailInput = findViewById(R.id.adminEmail);
        passwordInput = findViewById(R.id.adminPassword);
        loginButton = findViewById(R.id.adminLoginButton);

        loginButton.setOnClickListener(v -> loginAdmin());
    }

    private void loginAdmin() {

        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this,
                    "Please enter email and password",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        loginButton.setEnabled(false);

        executor.execute(() -> {
            HttpURLConnection connection = null;

            try {
                URL url = new URL(BASE_URL + "/api/admin/login");

                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setRequestProperty(
                        "Content-Type", "application/json");
                connection.setDoOutput(true);
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);

                JSONObject request = new JSONObject();
                request.put("email", email);
                request.put("password", password);

                try (OutputStream os = connection.getOutputStream()) {
                    os.write(request.toString().getBytes("UTF-8"));
                }

                int responseCode = connection.getResponseCode();

                Scanner scanner = new Scanner(
                        responseCode < 400
                                ? connection.getInputStream()
                                : connection.getErrorStream()
                );

                StringBuilder response = new StringBuilder();

                while (scanner.hasNextLine()) {
                    response.append(scanner.nextLine());
                }
                scanner.close();

                JSONObject result =
                        new JSONObject(response.toString());

                runOnUiThread(() -> {

                    loginButton.setEnabled(true);

                    if (result.optBoolean("success")) {

                        JSONObject admin =
                                result.optJSONObject("admin");

                        Intent intent = new Intent(
                                AdminLoginActivity.this,
                                AdminDashboardActivity.class
                        );

                        if (admin != null) {
                            intent.putExtra(
                                    "adminName",
                                    admin.optString("username")
                            );
                        }

                        startActivity(intent);
                        finish();

                    } else {
                        Toast.makeText(this,
                                result.optString(
                                        "message",
                                        "Login failed"
                                ),
                                Toast.LENGTH_LONG).show();
                    }
                });

            } catch (Exception e) {

                runOnUiThread(() -> {
                    loginButton.setEnabled(true);

                    Toast.makeText(this,
                            "Connection error: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });

            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
