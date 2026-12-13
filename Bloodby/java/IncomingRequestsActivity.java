package com.example.bloodby;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class IncomingRequestsActivity extends AppCompatActivity {
    private static final String TAG = "IncomingRequests";
    private String donorMobile = "";
    private LinearLayout requestsContainer;
    private TextView tvRequestCount;
    private Button btnRefreshRequests;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_incoming_requests);

        String mobile = getIntent().getStringExtra("mobile");
        donorMobile = mobile == null ? "" : mobile.trim();

        requestsContainer = findViewById(R.id.requestsContainer);
        tvRequestCount = findViewById(R.id.tvRequestCount);
        btnRefreshRequests = findViewById(R.id.btnRefreshRequests);

        findViewById(R.id.btnRequestsBack).setOnClickListener(v -> finish());
        btnRefreshRequests.setOnClickListener(v -> loadRequests());

        if (donorMobile.isEmpty()) {
            tvRequestCount.setText("Donor login information is missing.");
            btnRefreshRequests.setEnabled(false);
        } else {
            loadRequests();
        }
    }

    private void loadRequests() {
        btnRefreshRequests.setEnabled(false);
        tvRequestCount.setText("Loading requests...");

        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(ApiConfig.DONOR_REQUESTS + "/"
                        + java.net.URLEncoder.encode(donorMobile, "UTF-8"));
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(30000);

                int code = connection.getResponseCode();
                InputStream stream = code >= 200 && code < 300
                        ? connection.getInputStream()
                        : connection.getErrorStream();

                StringBuilder response = new StringBuilder();
                if (stream != null) {
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(stream, "UTF-8"))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            response.append(line);
                        }
                    }
                }
                if (code < 200 || code >= 300) {
                    throw new Exception("HTTP " + code + ": " + response);
                }

                JSONObject json = new JSONObject(response.toString());
                JSONArray requests = json.optJSONArray("requests");

                runOnUiThread(() -> {
                    displayRequests(requests);
                    btnRefreshRequests.setEnabled(true);
                });
            } catch (Exception e) {
                Log.e(TAG, "Load requests failed", e);
                runOnUiThread(() -> {
                    tvRequestCount.setText("Could not load requests. Tap refresh.");
                    btnRefreshRequests.setEnabled(true);
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();
    }

    private void displayRequests(JSONArray requests) {
        requestsContainer.removeAllViews();

        if (requests == null || requests.length() == 0) {
            tvRequestCount.setText("No incoming requests");
            return;
        }

        tvRequestCount.setText(requests.length() + " incoming request(s)");

        for (int i = 0; i < requests.length(); i++) {
            JSONObject item = requests.optJSONObject(i);
            if (item == null) continue;

            int id = item.optInt("request_id");
            String name = item.optString("patient_name", "Patient");
            String mobile = item.optString("patient_mobile", "");
            String group = item.optString("patient_blood_group", "Not provided");
            String status = item.optString("status", "PENDING");

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(28, 24, 28, 24);
            card.setBackgroundColor(0xFFFFFFFF);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            params.setMargins(0, 0, 0, 20);
            card.setLayoutParams(params);

            addText(card, "Patient: " + name, true);
            addText(card, "Blood group: " + group, false);
            addText(card, "Mobile: " + mobile, false);
            addText(card, "Status: " + status, true);

            if ("PENDING".equalsIgnoreCase(status)) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);

                Button accept = new Button(this);
                accept.setText("Accept");
                Button reject = new Button(this);
                reject.setText("Reject");

                row.addView(accept, new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
                row.addView(reject, new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
                card.addView(row);

                accept.setOnClickListener(v -> updateRequest(id, "ACCEPTED"));
                reject.setOnClickListener(v -> updateRequest(id, "REJECTED"));
            }

            requestsContainer.addView(card);
        }
    }

    private void addText(LinearLayout parent, String value, boolean bold) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(16);
        text.setTextColor(0xFF222222);
        text.setPadding(0, 0, 0, 14);
        if (bold) text.setTypeface(null, android.graphics.Typeface.BOLD);
        parent.addView(text);
    }

    private void updateRequest(int id, String status) {
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(ApiConfig.DONOR_REQUESTS + "/" + id);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("PATCH");
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(30000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json");

                JSONObject body = new JSONObject();
                body.put("donor_mobile", donorMobile);
                body.put("status", status);

                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body.toString().getBytes("UTF-8"));
                }

                int code = connection.getResponseCode();
                InputStream stream = code >= 200 && code < 300
                        ? connection.getInputStream()
                        : connection.getErrorStream();

                StringBuilder response = new StringBuilder();
                if (stream != null) {
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(stream, "UTF-8"))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            response.append(line);
                        }
                    }
                }

                JSONObject result = new JSONObject(response.toString());
                boolean success = code >= 200 && code < 300
                        && result.optBoolean("success", false);
                String message = result.optString("message", "Update failed");

                runOnUiThread(() -> {
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                    if (success) loadRequests();
                });
            } catch (Exception e) {
                Log.e(TAG, "Update request failed", e);
                runOnUiThread(() -> Toast.makeText(this,
                        "Could not update request.", Toast.LENGTH_LONG).show());
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();
    }
}
