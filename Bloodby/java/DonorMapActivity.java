
package com.example.bloodby;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.CircleOptions;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DonorMapActivity extends AppCompatActivity
        implements OnMapReadyCallback {

    private static final String TAG = "BloodByDonorMap";

    private GoogleMap googleMap;

    private TextView tvMapDonorCount;
    private LinearLayout donorProfilePopup;

    private TextView tvMapDonorName;
    private TextView tvMapDonorAge;
    private TextView tvMapDonorBloodGroup;
    private TextView tvMapDonorStatus;
    private TextView tvMapDonorBio;
    private TextView btnCloseDonorPopup;

    private ImageView imgMapDonorProfile;

    private Button btnSendDonorRequest;
    private Button btnPassDonor;

    private double searchLat;
    private double searchLng;
    private double radiusKm = 5.0;

    private String bloodGroup = "";
    private String patientMobile = "";

    private Donor selectedDonor;

    private boolean requestInProgress = false;

    private final List<Donor> donors = new ArrayList<>();

    private static class Donor {
        String username;
        String mobile;
        String bloodGroup;
        double latitude;
        double longitude;
        double distanceKm;
        boolean isOnline;

        Donor(String username, String mobile, String bloodGroup,
              double latitude, double longitude,
              double distanceKm, boolean isOnline) {

            this.username = username;
            this.mobile = mobile;
            this.bloodGroup = bloodGroup;
            this.latitude = latitude;
            this.longitude = longitude;
            this.distanceKm = distanceKm;
            this.isOnline = isOnline;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_donor_map);

        initializeViews();

        searchLat = getIntent().getDoubleExtra("search_lat", 0.0);
        searchLng = getIntent().getDoubleExtra("search_lng", 0.0);
        radiusKm = getIntent().getDoubleExtra("radius_km", 5.0);

        if (radiusKm <= 0 || radiusKm > 100) {
            radiusKm = 5.0;
        }

        String selectedGroup =
                getIntent().getStringExtra("blood_group");

        if (selectedGroup != null) {
            bloodGroup = selectedGroup.trim();
        }

        patientMobile = getIntent().getStringExtra("mobile");

        if (patientMobile == null) {
            patientMobile = "";
        }

        if (!isValidCoordinates(searchLat, searchLng)) {
            Toast.makeText(
                    this,
                    "Invalid search location. Please select your location again.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        View btnBack = findViewById(R.id.btnMapBack);

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        btnCloseDonorPopup.setOnClickListener(
                v -> closeDonorCard()
        );

        btnPassDonor.setOnClickListener(
                v -> closeDonorCard()
        );

        btnSendDonorRequest.setOnClickListener(
                v -> sendDonorRequest()
        );

        SupportMapFragment mapFragment =
                (SupportMapFragment) getSupportFragmentManager()
                        .findFragmentById(R.id.map);

        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        } else {
            Toast.makeText(
                    this,
                    "Map fragment not found. Check activity_donor_map.xml.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void initializeViews() {

        tvMapDonorCount =
                findViewById(R.id.tvMapDonorCount);

        donorProfilePopup =
                findViewById(R.id.donorProfilePopup);

        tvMapDonorName =
                findViewById(R.id.tvMapDonorName);

        tvMapDonorAge =
                findViewById(R.id.tvMapDonorAge);

        tvMapDonorBloodGroup =
                findViewById(R.id.tvMapDonorBloodGroup);

        tvMapDonorStatus =
                findViewById(R.id.tvMapDonorStatus);

        tvMapDonorBio =
                findViewById(R.id.tvMapDonorBio);

        btnCloseDonorPopup =
                findViewById(R.id.btnCloseDonorPopup);

        imgMapDonorProfile =
                findViewById(R.id.imgMapDonorProfile);

        btnSendDonorRequest =
                findViewById(R.id.btnSendDonorRequest);

        btnPassDonor =
                findViewById(R.id.btnPassDonor);

        donorProfilePopup.setVisibility(View.GONE);
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {

        googleMap = map;

        googleMap.getUiSettings().setZoomControlsEnabled(true);
        googleMap.getUiSettings().setCompassEnabled(true);

        googleMap.setOnMarkerClickListener(marker -> {

            Object tag = marker.getTag();

            if (tag instanceof Donor) {
                showDonorProfile((Donor) tag);
                return true;
            }

            closeDonorCard();
            return false;
        });

        LatLng searchLocation =
                new LatLng(searchLat, searchLng);

        googleMap.moveCamera(
                CameraUpdateFactory.newLatLngZoom(
                        searchLocation, 12f
                )
        );

        loadDonors();
    }

    private boolean isValidCoordinates(double latitude,
                                       double longitude) {

        return Double.isFinite(latitude)
                && Double.isFinite(longitude)
                && latitude >= -90
                && latitude <= 90
                && longitude >= -180
                && longitude <= 180;
    }

    // =====================================
    // LOAD DONORS FROM RENDER
    // =====================================

    private void loadDonors() {

        tvMapDonorCount.setText("Loading donors...");

        new Thread(() -> {

            List<Donor> matchingDonors = new ArrayList<>();
            String error = null;

            HttpURLConnection connection = null;

            try {

                String urlString = ApiConfig.DONORS;

                String separator =
                        urlString.contains("?") ? "&" : "?";

                urlString += separator
                        + "lat=" + URLEncoder.encode(
                        String.valueOf(searchLat), "UTF-8")
                        + "&lng=" + URLEncoder.encode(
                        String.valueOf(searchLng), "UTF-8")
                        + "&radiusKm=" + URLEncoder.encode(
                        String.valueOf(radiusKm), "UTF-8");

                if (!bloodGroup.isEmpty()
                        && !bloodGroup.equalsIgnoreCase("All")) {

                    urlString += "&blood_group="
                            + URLEncoder.encode(
                            bloodGroup, "UTF-8");
                }

                URL url = new URL(urlString);

                connection =
                        (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("GET");
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(30000);

                connection.setRequestProperty(
                        "Accept", "application/json");

                int responseCode = connection.getResponseCode();

                InputStream stream =
                        responseCode >= 200 && responseCode < 300
                                ? connection.getInputStream()
                                : connection.getErrorStream();

                String response = readStream(stream);

                if (responseCode < 200 || responseCode >= 300) {
                    throw new Exception(
                            "HTTP " + responseCode + ": " + response
                    );
                }

                JSONObject result = new JSONObject(response);

                if (!result.optBoolean("success", false)) {
                    throw new Exception(
                            result.optString(
                                    "message",
                                    "Could not load donors"
                            )
                    );
                }

                JSONArray donorArray =
                        result.optJSONArray("donors");

                if (donorArray == null) {
                    throw new Exception(
                            "Invalid donor response"
                    );
                }

                for (int i = 0;
                     i < donorArray.length();
                     i++) {

                    JSONObject object =
                            donorArray.getJSONObject(i);

                    String mobile =
                            object.optString("mobile", "").trim();

                    String username =
                            object.optString(
                                    "username", "Blood Donor"
                            );

                    String group =
                            object.optString(
                                    "blood_group", "Unknown"
                            );

                    if (mobile.isEmpty()
                            || object.isNull("latitude")
                            || object.isNull("longitude")) {
                        continue;
                    }

                    double latitude =
                            object.getDouble("latitude");

                    double longitude =
                            object.getDouble("longitude");

                    if (!isValidCoordinates(
                            latitude, longitude)) {
                        continue;
                    }

                    boolean online =
                            object.optInt("is_online", 0) == 1;

                    double distance =
                            distanceKm(
                                    searchLat,
                                    searchLng,
                                    latitude,
                                    longitude
                            );

                    if (distance <= radiusKm) {

                        matchingDonors.add(
                                new Donor(
                                        username,
                                        mobile,
                                        group,
                                        latitude,
                                        longitude,
                                        distance,
                                        online
                                )
                        );
                    }
                }

            } catch (Exception e) {

                Log.e(TAG,
                        "Failed to load donors",
                        e);

                error = e.getMessage();

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

            final String finalError = error;

            runOnUiThread(() -> {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (finalError != null) {

                    tvMapDonorCount.setText(
                            "Could not load donors"
                    );

                    Toast.makeText(
                            DonorMapActivity.this,
                            "Donor loading failed: " + finalError,
                            Toast.LENGTH_LONG
                    ).show();

                    return;
                }

                donors.clear();
                donors.addAll(matchingDonors);

                showDonorsOnMap();
            });

        }).start();
    }

    // =====================================
    // DISPLAY DONORS ON MAP
    // =====================================

    private void showDonorsOnMap() {

        if (googleMap == null) {
            return;
        }

        googleMap.clear();
        closeDonorCard();

        LatLng searchLocation =
                new LatLng(searchLat, searchLng);

        googleMap.addMarker(
                new MarkerOptions()
                        .position(searchLocation)
                        .title("Your search location")
                        .icon(
                                BitmapDescriptorFactory.defaultMarker(
                                        BitmapDescriptorFactory.HUE_RED
                                )
                        )
        );

        googleMap.addCircle(
                new CircleOptions()
                        .center(searchLocation)
                        .radius(radiusKm * 1000)
                        .strokeColor(Color.rgb(25, 105, 230))
                        .strokeWidth(4f)
                        .fillColor(0x443B82F6)
                        .zIndex(1f)
        );

        int onlineCount = 0;
        int offlineCount = 0;

        LatLngBounds.Builder boundsBuilder =
                new LatLngBounds.Builder();

        boundsBuilder.include(searchLocation);

        double latitudeOffset = radiusKm / 111.0;

        double cosine = Math.max(
                0.01,
                Math.abs(Math.cos(
                        Math.toRadians(searchLat)
                ))
        );

        double longitudeOffset =
                radiusKm / (111.0 * cosine);

        boundsBuilder.include(
                new LatLng(
                        searchLat + latitudeOffset,
                        searchLng + longitudeOffset
                )
        );

        boundsBuilder.include(
                new LatLng(
                        searchLat - latitudeOffset,
                        searchLng - longitudeOffset
                )
        );

        for (Donor donor : donors) {

            LatLng donorLocation =
                    new LatLng(
                            donor.latitude,
                            donor.longitude
                    );

            float markerColor;

            if (donor.isOnline) {
                markerColor =
                        BitmapDescriptorFactory.HUE_GREEN;
                onlineCount++;
            } else {
                markerColor =
                        BitmapDescriptorFactory.HUE_AZURE;
                offlineCount++;
            }

            String name =
                    donor.username == null
                            || donor.username.trim().isEmpty()
                            ? "Blood Donor"
                            : donor.username;

            String group =
                    donor.bloodGroup == null
                            ? "Unknown"
                            : donor.bloodGroup;

            String status =
                    donor.isOnline
                            ? "Available"
                            : "Unavailable";

            String details =
                    "Status: " + status
                            + "\nBlood group: " + group
                            + "\nDistance: "
                            + String.format(
                            Locale.getDefault(),
                            "%.1f km",
                            donor.distanceKm
                    );

            Marker marker = googleMap.addMarker(
                    new MarkerOptions()
                            .position(donorLocation)
                            .title(name)
                            .snippet(details)
                            .icon(
                                    BitmapDescriptorFactory.defaultMarker(
                                            markerColor
                                    )
                            )
            );

            if (marker != null) {
                marker.setTag(donor);
            }
        }

        tvMapDonorCount.setText(
                donors.size() + " donor(s) within "
                        + radiusKm + " km"
                        + "\nAvailable: " + onlineCount
                        + " | Unavailable: " + offlineCount
        );

        try {

            googleMap.animateCamera(
                    CameraUpdateFactory.newLatLngBounds(
                            boundsBuilder.build(),
                            100
                    )
            );

        } catch (Exception e) {

            googleMap.moveCamera(
                    CameraUpdateFactory.newLatLngZoom(
                            searchLocation, 12f
                    )
            );
        }

        if (donors.isEmpty()) {

            Toast.makeText(
                    this,
                    "No donors found within "
                            + radiusKm + " km.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // =====================================
    // SHOW DONOR PROFILE
    // =====================================

    private void showDonorProfile(Donor donor) {

        selectedDonor = donor;

        String name =
                donor.username == null
                        || donor.username.trim().isEmpty()
                        ? "Blood Donor"
                        : donor.username;

        tvMapDonorName.setText(name);

        tvMapDonorAge.setText("Age not provided");

        String group =
                donor.bloodGroup == null
                        ? "Unknown"
                        : donor.bloodGroup;

        tvMapDonorBloodGroup.setText(
                "Blood group: " + group
        );

        tvMapDonorBio.setText(
                "BloodBy community donor • "
                        + String.format(
                        Locale.getDefault(),
                        "%.1f km away",
                        donor.distanceKm
                )
        );

        imgMapDonorProfile.setImageResource(
                android.R.drawable.ic_menu_myplaces
        );

        if (donor.isOnline) {

            tvMapDonorStatus.setText("● Available");

            tvMapDonorStatus.setTextColor(
                    Color.rgb(22, 132, 71)
            );

            btnSendDonorRequest.setEnabled(true);
            btnSendDonorRequest.setText("Send Request");
            btnSendDonorRequest.setAlpha(1f);

        } else {

            tvMapDonorStatus.setText("● Unavailable");

            tvMapDonorStatus.setTextColor(Color.GRAY);

            btnSendDonorRequest.setEnabled(false);
            btnSendDonorRequest.setText(
                    "Currently Unavailable"
            );

            btnSendDonorRequest.setAlpha(0.5f);
        }

        requestInProgress = false;

        donorProfilePopup.setVisibility(View.VISIBLE);
        donorProfilePopup.bringToFront();
        donorProfilePopup.requestLayout();

        Log.d(TAG, "Donor profile shown: " + name);
    }

    private void closeDonorCard() {

        if (donorProfilePopup != null) {
            donorProfilePopup.setVisibility(View.GONE);
        }

        selectedDonor = null;
        requestInProgress = false;
    }

    // =====================================
    // SEND DONOR REQUEST
    // =====================================

    private void sendDonorRequest() {

        if (requestInProgress) {
            return;
        }

        if (selectedDonor == null) {

            Toast.makeText(
                    this,
                    "Please select a donor first.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (!selectedDonor.isOnline) {

            Toast.makeText(
                    this,
                    "This donor is currently unavailable.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (patientMobile.trim().isEmpty()) {

            Toast.makeText(
                    this,
                    "Please log in before sending a request.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        if (selectedDonor.mobile == null
                || selectedDonor.mobile.trim().isEmpty()) {

            Toast.makeText(
                    this,
                    "Donor mobile number is missing.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        if (patientMobile.equals(selectedDonor.mobile)) {

            Toast.makeText(
                    this,
                    "You cannot send a request to yourself.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        requestInProgress = true;

        btnSendDonorRequest.setEnabled(false);
        btnSendDonorRequest.setText("Sending...");

        final String donorMobile =
                selectedDonor.mobile;

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                URL url =
                        new URL(ApiConfig.DONOR_REQUESTS);

                connection =
                        (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("POST");
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(30000);
                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                );

                connection.setRequestProperty(
                        "Accept",
                        "application/json"
                );

                JSONObject body = new JSONObject();

                body.put("patient_mobile", patientMobile);
                body.put("donor_mobile", donorMobile);

                try (OutputStream output =
                             connection.getOutputStream()) {

                    output.write(
                            body.toString().getBytes("UTF-8")
                    );

                    output.flush();
                }

                int responseCode =
                        connection.getResponseCode();

                InputStream stream =
                        responseCode >= 200
                                && responseCode < 300
                                ? connection.getInputStream()
                                : connection.getErrorStream();

                String response = readStream(stream);

                JSONObject result =
                        new JSONObject(response);

                boolean success =
                        responseCode >= 200
                                && responseCode < 300
                                && result.optBoolean(
                                "success", false
                        );

                String message =
                        result.optString(
                                "message",
                                "Request could not be sent."
                        );

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (success) {

                        Toast.makeText(
                                DonorMapActivity.this,
                                "Request sent successfully!",
                                Toast.LENGTH_SHORT
                        ).show();

                        Intent intent = new Intent(
                                DonorMapActivity.this,
                                RequestSuccessActivity.class
                        );

                        intent.putExtra(
                                "mobile", patientMobile
                        );

                        startActivity(intent);
                        finish();

                    } else {

                        requestInProgress = false;

                        btnSendDonorRequest.setEnabled(true);
                        btnSendDonorRequest.setText(
                                "Send Request"
                        );

                        Toast.makeText(
                                DonorMapActivity.this,
                                message,
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });

            } catch (Exception e) {

                Log.e(TAG,
                        "Send donor request failed",
                        e);

                runOnUiThread(() -> {

                    requestInProgress = false;

                    btnSendDonorRequest.setEnabled(true);
                    btnSendDonorRequest.setText(
                            "Send Request"
                    );

                    Toast.makeText(
                            DonorMapActivity.this,
                            "Could not send request: "
                                    + e.getMessage(),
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

    // =====================================
    // READ HTTP RESPONSE
    // =====================================

    private String readStream(InputStream stream)
            throws Exception {

        if (stream == null) {
            return "";
        }

        StringBuilder response = new StringBuilder();

        try (BufferedReader reader =
                     new BufferedReader(
                             new InputStreamReader(
                                     stream, "UTF-8"
                             )
                     )) {

            String line;

            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
        }

        return response.toString();
    }

    // =====================================
    // DISTANCE CALCULATION
    // =====================================

    private double distanceKm(
            double lat1,
            double lon1,
            double lat2,
            double lon2) {

        final double earthRadiusKm = 6371.0;

        double dLat =
                Math.toRadians(lat2 - lat1);

        double dLon =
                Math.toRadians(lon2 - lon1);

        double a =
                Math.sin(dLat / 2)
                        * Math.sin(dLat / 2)
                        + Math.cos(Math.toRadians(lat1))
                        * Math.cos(Math.toRadians(lat2))
                        * Math.sin(dLon / 2)
                        * Math.sin(dLon / 2);

        double c =
                2 * Math.atan2(
                        Math.sqrt(a),
                        Math.sqrt(1 - a)
                );

        return earthRadiusKm * c;
    }
}
