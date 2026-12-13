
package com.example.bloodby;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ActivityActivity extends ComponentActivity {

    private static final int MAP_PICKER_REQUEST = 1001;

    private String userMobile = "";
    private boolean isDonor = false;

    private LinearLayout requestsContainer;
    private TextView tvRequestMessage;
    private TextView tvSectionTitle;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_activity);

        requestsContainer = findViewById(R.id.requestsContainer);
        tvRequestMessage = findViewById(R.id.tvRequestMessage);
        tvSectionTitle = findViewById(R.id.tvSectionTitle);

        SharedPreferences prefs =
                getSharedPreferences("BloodByPrefs", MODE_PRIVATE);

        String intentMobile = getIntent().getStringExtra("mobile");

        userMobile = (intentMobile == null || intentMobile.trim().isEmpty())
                ? prefs.getString("mobile", "")
                : intentMobile.trim();

        setupBottomNavigation();

        if (userMobile.isEmpty()) {
            showMessage("Please log in to view your activity.");
        } else {
            loadUserRoleAndRequests();
        }
    }

    // =====================================
    // LOAD USER ROLE AND REQUESTS
    // =====================================

    private void loadUserRoleAndRequests() {

        showMessage("Loading your activity...");

        executor.execute(() -> {

            HttpURLConnection connection = null;

            try {
                String encodedMobile =
                        URLEncoder.encode(userMobile, "UTF-8");

                // LOAD PROFILE
                URL profileUrl = new URL(
                        ApiConfig.PROFILE + encodedMobile
                );

                connection = (HttpURLConnection)
                        profileUrl.openConnection();

                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);

                JSONObject profile = readJsonResponse(connection);

                if (!profile.optBoolean("success", false)) {
                    throw new Exception(profile.optString(
                            "message", "Could not load profile"));
                }

                JSONObject user = profile.optJSONObject("user");

                if (user == null) {
                    throw new Exception(
                            "Profile information is missing.");
                }

                isDonor = user.optInt("is_donor", 0) == 1;

                connection.disconnect();
                connection = null;

                // LOAD DONOR OR PATIENT REQUESTS
                String endpoint = isDonor
                        ? ApiConfig.DONOR_REQUESTS
                        : ApiConfig.BASE_URL + "/api/patient-requests";

                URL requestsUrl = new URL(
                        endpoint + "/" + encodedMobile
                );

                connection = (HttpURLConnection)
                        requestsUrl.openConnection();

                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);

                JSONObject result = readJsonResponse(connection);

                if (!result.optBoolean("success", false)) {
                    throw new Exception(result.optString(
                            "message", "Could not load requests"));
                }

                JSONArray requests =
                        result.optJSONArray("requests");

                runOnUiThread(() -> {

                    tvSectionTitle.setText(
                            isDonor
                                    ? "Requests Received"
                                    : "Requests Sent"
                    );

                    displayRequests(requests);
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    tvSectionTitle.setText("My Requests");

                    showMessage(e.getMessage() == null
                            ? "Unable to load activity. Please try again."
                            : e.getMessage());
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    // =====================================
    // READ JSON RESPONSE
    // =====================================

    private JSONObject readJsonResponse(
            HttpURLConnection connection) throws Exception {

        int code = connection.getResponseCode();

        InputStream stream = (code >= 200 && code < 300)
                ? connection.getInputStream()
                : connection.getErrorStream();

        if (stream == null) {
            throw new Exception("Server returned an empty response.");
        }

        BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        stream,
                        StandardCharsets.UTF_8
                )
        );

        StringBuilder response = new StringBuilder();
        String line;

        while ((line = reader.readLine()) != null) {
            response.append(line);
        }

        reader.close();

        JSONObject json =
                new JSONObject(response.toString());

        if (code < 200 || code >= 300) {
            throw new Exception(json.optString(
                    "message", "Server error: " + code));
        }

        return json;
    }

    // Safely read nullable MySQL fields from JSON.
    // SQL NULL is treated as an empty string, not the text "null".
    private String getJsonString(JSONObject object, String key) {
        if (object == null || object.isNull(key)) {
            return "";
        }

        String value = object.optString(key, "");
        return "null".equalsIgnoreCase(value.trim()) ? "" : value.trim();
    }

    // =====================================
    // DISPLAY REQUESTS
    // =====================================

    private void displayRequests(JSONArray requests) {

        requestsContainer.removeAllViews();

        if (requests == null || requests.length() == 0) {

            showMessage(isDonor
                    ? "You have not received any donor requests yet."
                    : "You have not sent any donor requests yet.");

            return;
        }

        tvRequestMessage.setVisibility(View.GONE);

        for (int i = 0; i < requests.length(); i++) {

            JSONObject item = requests.optJSONObject(i);

            if (item == null) continue;

            int requestId = item.optInt("request_id");

            String status = item.optString(
                    "status", "PENDING"
            ).toUpperCase();

            // Read saved meeting location for BOTH roles
            String meetingAddress =
                    getJsonString(item, "meeting_address");

            // MySQL DECIMAL values may arrive as JSON strings.
            String latitudeText = getJsonString(item, "meeting_latitude");
            String longitudeText = getJsonString(item, "meeting_longitude");

            double latitude = 0;
            double longitude = 0;

            try {
                latitude = Double.parseDouble(latitudeText);
                longitude = Double.parseDouble(longitudeText);
            } catch (NumberFormatException ignored) {
                // Missing or invalid coordinates are treated as unavailable.
            }

            if (isDonor) {

                addRequestCard(
                        requestId,
                        item.optString("patient_name", "Patient"),
                        item.optString(
                                "patient_blood_group",
                                "Not specified"
                        ),
                        status,
                        true,
                        meetingAddress,
                        latitude,
                        longitude
                );

            } else {

                addRequestCard(
                        requestId,
                        item.optString("donor_name", "Donor"),
                        item.optString(
                                "donor_blood_group",
                                "Not specified"
                        ),
                        status,
                        false,
                        meetingAddress,
                        latitude,
                        longitude
                );
            }
        }
    }

    // =====================================
    // CREATE REQUEST CARD
    // =====================================

    private void addRequestCard(
            int requestId,
            String personName,
            String bloodGroup,
            String status,
            boolean receivedRequest,
            String meetingAddress,
            double latitude,
            double longitude) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(18, 16, 18, 16);

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.WHITE);
        shape.setCornerRadius(20);
        shape.setStroke(1, Color.rgb(230, 230, 230));

        card.setBackground(shape);
        card.setElevation(3);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, 0, 0, 14);
        card.setLayoutParams(cardParams);

        // PERSON NAME
        card.addView(makeText(
                (receivedRequest ? "Patient: " : "Donor: ")
                        + personName,
                17,
                Color.BLACK,
                true
        ));

        // BLOOD GROUP
        card.addView(makeText(
                "Blood Group: " + bloodGroup,
                15,
                Color.rgb(183, 28, 28),
                true
        ));

        // STATUS
        int statusColor;

        if ("ACCEPTED".equals(status)) {
            statusColor = Color.rgb(46, 125, 50);
        } else if ("REJECTED".equals(status)) {
            statusColor = Color.rgb(183, 28, 28);
        } else {
            statusColor = Color.rgb(230, 126, 34);
        }

        card.addView(makeText(
                "Status: " + status,
                14,
                statusColor,
                true
        ));

        // =====================================
        // DONOR: ACCEPT / REJECT
        // =====================================

        if (receivedRequest && "PENDING".equals(status)) {

            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);

            LinearLayout.LayoutParams actionsParams =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            actionsParams.topMargin = 10;
            actions.setLayoutParams(actionsParams);

            Button accept = new Button(this);
            accept.setText("Accept");
            accept.setTextColor(Color.WHITE);
            accept.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.rgb(46, 125, 50)
                    )
            );

            Button reject = new Button(this);
            reject.setText("Reject");
            reject.setTextColor(Color.WHITE);
            reject.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.rgb(183, 28, 28)
                    )
            );

            LinearLayout.LayoutParams buttonParams =
                    new LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1
                    );

            buttonParams.setMargins(4, 0, 4, 0);

            actions.addView(accept, buttonParams);
            actions.addView(reject, buttonParams);
            card.addView(actions);

            accept.setOnClickListener(v ->
                    updateRequestStatus(
                            requestId, "ACCEPTED", accept, reject
                    )
            );

            reject.setOnClickListener(v ->
                    updateRequestStatus(
                            requestId, "REJECTED", accept, reject
                    )
            );
        }

        // =====================================
        // MEETING LOCATION FOR ACCEPTED REQUESTS
        // =====================================

        if ("ACCEPTED".equals(status)) {

            boolean hasMeetingLocation =
                    meetingAddress != null
                            && !meetingAddress.trim().isEmpty()
                            && Double.isFinite(latitude)
                            && Double.isFinite(longitude)
                            && latitude >= -90 && latitude <= 90
                            && longitude >= -180 && longitude <= 180
                            && !(latitude == 0 && longitude == 0);

            if (hasMeetingLocation) {

                // SHOW SAVED ADDRESS FOR BOTH DONOR AND PATIENT
                card.addView(makeText(
                        "Meeting Location:",
                        15,
                        Color.BLACK,
                        true
                ));

                card.addView(makeText(
                        meetingAddress,
                        14,
                        Color.DKGRAY,
                        false
                ));

                // VIEW LOCATION BUTTON
                Button viewLocation = new Button(this);
                viewLocation.setText("View Meeting Location");
                viewLocation.setTextColor(Color.WHITE);

                viewLocation.setBackgroundTintList(
                        android.content.res.ColorStateList.valueOf(
                                Color.rgb(46, 125, 50)
                        )
                );

                LinearLayout.LayoutParams viewParams =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                        );

                viewParams.topMargin = 8;
                card.addView(viewLocation, viewParams);

                viewLocation.setOnClickListener(v ->
                        openMeetingLocationOnMap(
                                latitude,
                                longitude,
                                meetingAddress
                        )
                );

                // ONLY DONOR CAN UPDATE THE LOCATION
                if (receivedRequest) {

                    Button updateLocation = new Button(this);
                    updateLocation.setText("Update Meeting Location");
                    updateLocation.setTextColor(
                            Color.rgb(183, 28, 28)
                    );

                    updateLocation.setBackgroundTintList(
                            android.content.res.ColorStateList.valueOf(
                                    Color.rgb(255, 235, 238)
                            )
                    );

                    card.addView(updateLocation);

                    updateLocation.setOnClickListener(v ->
                            openMeetingLocationPicker(requestId)
                    );
                }

            } else {

                // LOCATION NOT SET YET
                if (receivedRequest) {

                    Button setLocation = new Button(this);
                    setLocation.setText("Set Meeting Location");
                    setLocation.setTextColor(Color.WHITE);

                    setLocation.setBackgroundTintList(
                            android.content.res.ColorStateList.valueOf(
                                    Color.rgb(183, 28, 28)
                            )
                    );

                    LinearLayout.LayoutParams locationParams =
                            new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT,
                                    LinearLayout.LayoutParams.WRAP_CONTENT
                            );

                    locationParams.topMargin = 10;
                    card.addView(setLocation, locationParams);

                    setLocation.setOnClickListener(v ->
                            openMeetingLocationPicker(requestId)
                    );

                } else {

                    card.addView(makeText(
                            "Waiting for donor to set the meeting location.",
                            14,
                            Color.GRAY,
                            false
                    ));
                }
            }
        }

        requestsContainer.addView(card);
    }

    // =====================================
    // OPEN MAP PICKER
    // =====================================

    private void openMeetingLocationPicker(int requestId) {

        Intent intent = new Intent(
                ActivityActivity.this,
                MeetingLocationPickerActivity.class
        );

        intent.putExtra("request_id", requestId);
        intent.putExtra("mobile", userMobile);

        startActivityForResult(
                intent,
                MAP_PICKER_REQUEST
        );
    }

    // =====================================
    // RECEIVE SELECTED LOCATION
    // =====================================

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == MAP_PICKER_REQUEST
                && resultCode == RESULT_OK
                && data != null) {

            int requestId =
                    data.getIntExtra("request_id", -1);

            double latitude =
                    data.getDoubleExtra("latitude", 0);

            double longitude =
                    data.getDoubleExtra("longitude", 0);

            String address =
                    data.getStringExtra("address");

            if (requestId == -1
                    || address == null
                    || address.trim().isEmpty()) {

                Toast.makeText(
                        this,
                        "Invalid meeting location.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            saveMeetingLocation(
                    requestId,
                    latitude,
                    longitude,
                    address
            );
        }
    }

    // =====================================
    // SAVE LOCATION TO RENDER / AIVEN
    // =====================================

    private void saveMeetingLocation(
            int requestId,
            double latitude,
            double longitude,
            String address) {

        Toast.makeText(
                this,
                "Saving meeting location...",
                Toast.LENGTH_SHORT
        ).show();

        executor.execute(() -> {

            HttpURLConnection connection = null;

            try {

                String url = ApiConfig.MEETING_LOCATION
                        + "/" + requestId
                        + "/meeting-location";

                connection = (HttpURLConnection)
                        new URL(url).openConnection();

                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json"
                );

                JSONObject body = new JSONObject();

                body.put("donor_mobile", userMobile);
                body.put("latitude", latitude);
                body.put("longitude", longitude);
                body.put("address", address);

                try (OutputStream output =
                             connection.getOutputStream()) {

                    output.write(
                            body.toString().getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );
                }

                JSONObject result = readJsonResponse(connection);

                if (!result.optBoolean("success", false)) {
                    throw new Exception(result.optString(
                            "message",
                            "Could not save meeting location"
                    ));
                }

                runOnUiThread(() -> {

                    Toast.makeText(
                            this,
                            "Meeting location saved successfully!",
                            Toast.LENGTH_LONG
                    ).show();

                    // Reload requests so Set button is replaced
                    // by the saved address and View button.
                    loadUserRoleAndRequests();
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    Toast.makeText(
                            this,
                            e.getMessage() == null
                                    ? "Could not save meeting location."
                                    : e.getMessage(),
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

    // =====================================
    // OPEN SAVED LOCATION IN GOOGLE MAPS
    // =====================================

    private void openMeetingLocationOnMap(
            double latitude,
            double longitude,
            String address) {

        if (latitude == 0 && longitude == 0) {

            Toast.makeText(
                    this,
                    "Meeting coordinates are unavailable.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String uri = "geo:" + latitude + "," + longitude
                + "?q=" + latitude + "," + longitude
                + "(" + Uri.encode(address) + ")";

        Intent intent = new Intent(
                Intent.ACTION_VIEW,
                Uri.parse(uri)
        );

        intent.setPackage("com.google.android.apps.maps");

        try {
            startActivity(intent);

        } catch (Exception e) {

            intent.setPackage(null);

            try {
                startActivity(intent);
            } catch (Exception ex) {

                Toast.makeText(
                        this,
                        "No map application found.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        }
    }

    // =====================================
    // CREATE TEXT VIEW
    // =====================================

    private TextView makeText(
            String value,
            int size,
            int color,
            boolean bold) {

        TextView text = new TextView(this);

        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setPadding(0, 5, 0, 5);

        if (bold) {
            text.setTypeface(null, Typeface.BOLD);
        }

        return text;
    }

    // =====================================
    // ACCEPT / REJECT REQUEST
    // =====================================

    private void updateRequestStatus(
            int requestId,
            String status,
            Button accept,
            Button reject) {

        accept.setEnabled(false);
        reject.setEnabled(false);

        executor.execute(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(
                        ApiConfig.DONOR_REQUESTS + "/"
                                + requestId + "/status"
                );

                connection = (HttpURLConnection)
                        url.openConnection();

                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json"
                );

                JSONObject body = new JSONObject();

                body.put("donor_mobile", userMobile);
                body.put("status", status);

                try (OutputStream output =
                             connection.getOutputStream()) {

                    output.write(
                            body.toString().getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );
                }

                JSONObject result = readJsonResponse(connection);

                if (!result.optBoolean("success", false)) {
                    throw new Exception(result.optString(
                            "message",
                            "Could not update request"
                    ));
                }

                runOnUiThread(() -> {

                    Toast.makeText(
                            this,
                            status.equals("ACCEPTED")
                                    ? "Request accepted"
                                    : "Request rejected",
                            Toast.LENGTH_SHORT
                    ).show();

                    loadUserRoleAndRequests();
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    Toast.makeText(
                            this,
                            e.getMessage() == null
                                    ? "Could not update request"
                                    : e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                    accept.setEnabled(true);
                    reject.setEnabled(true);
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    // =====================================
    // SHOW MESSAGE
    // =====================================

    private void showMessage(String message) {

        tvRequestMessage.setVisibility(View.VISIBLE);
        tvRequestMessage.setText(message);

        requestsContainer.removeAllViews();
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
                    openPage(HomeActivity.class));
        }

        if (navSearch != null) {
            navSearch.setOnClickListener(v ->
                    openPage(NearbyDonorsActivity.class));
        }

        if (navActivity != null) {
            navActivity.setOnClickListener(v ->
                    loadUserRoleAndRequests());
        }

        if (navMore != null) {
            navMore.setOnClickListener(v ->
                    openPage(MoreActivity.class));
        }
    }

    // =====================================
    // OPEN OTHER PAGES
    // =====================================

    private void openPage(Class<?> destination) {

        Intent intent = new Intent(this, destination);

        intent.putExtra("mobile", userMobile);

        startActivity(intent);
        finish();
    }

    // =====================================
    // CLEANUP
    // =====================================

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
