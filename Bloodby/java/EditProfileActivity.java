
package com.example.bloodby;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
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
import java.time.Instant;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Locale;

public class EditProfileActivity extends ComponentActivity {

    private static final String TAG = "EditProfileActivity";
    private static final int PICK_IMAGE_REQUEST = 100;

    private EditText etName;
    private EditText etMobile;
    private EditText etDob;
    private Spinner spinnerBloodGroup;
    private EditText etState;
    private EditText etDistrict;
    private EditText etPincode;

    private ImageView ivEditProfilePhoto;
    private ImageView btnChangePhoto;
    private ImageView btnBack;

    private Button btnSaveChanges;

    private String originalMobile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.edit_profile);

        // Find views
        btnBack = findViewById(R.id.btnBack);
        ivEditProfilePhoto = findViewById(R.id.ivEditProfilePhoto);
        btnChangePhoto = findViewById(R.id.btnChangePhoto);

        etName = findViewById(R.id.etName);
        etMobile = findViewById(R.id.etMobile);
        etDob = findViewById(R.id.etDob);

        spinnerBloodGroup = findViewById(R.id.spinnerBloodGroup);

        etState = findViewById(R.id.etState);
        etDistrict = findViewById(R.id.etDistrict);
        etPincode = findViewById(R.id.etPincode);

        btnSaveChanges = findViewById(R.id.btnSaveChanges);

        // Back button
        btnBack.setOnClickListener(v -> finish());

        // Blood group spinner
        String[] bloodGroups = {
                "Select Blood Group",
                "A+",
                "A-",
                "B+",
                "B-",
                "AB+",
                "AB-",
                "O+",
                "O-"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                bloodGroups
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerBloodGroup.setAdapter(adapter);

        // Get logged-in user's mobile number
        originalMobile = getIntent().getStringExtra("mobile");

        if (originalMobile == null || originalMobile.trim().isEmpty()) {
            Toast.makeText(
                    this,
                    "User information not found",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        originalMobile = originalMobile.trim();

        // Load existing profile from Render
        loadProfile();

        // Date picker
        etDob.setOnClickListener(v -> showDatePicker());

        // Change profile photo
        ivEditProfilePhoto.setOnClickListener(v -> openGallery());

        btnChangePhoto.setOnClickListener(v -> openGallery());

        // Save changes
        btnSaveChanges.setOnClickListener(v -> updateProfile());
    }

    // ==========================================
    // OPEN GALLERY
    // ==========================================

    private void openGallery() {

        Intent intent = new Intent(
                Intent.ACTION_PICK,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        );

        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    // ==========================================
    // GET SELECTED PHOTO
    // ==========================================

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGE_REQUEST
                && resultCode == RESULT_OK
                && data != null) {

            Uri imageUri = data.getData();

            if (imageUri != null) {
                ivEditProfilePhoto.setImageURI(imageUri);
            }
        }
    }

    // ==========================================
    // DATE PICKER
    // ==========================================

    private void showDatePicker() {

        Calendar calendar = Calendar.getInstance();

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,

                (view, year, month, dayOfMonth) -> {

                    String date = String.format(
                            Locale.getDefault(),
                            "%04d-%02d-%02d",
                            year,
                            month + 1,
                            dayOfMonth
                    );

                    etDob.setText(date);
                },

                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        datePickerDialog.getDatePicker().setMaxDate(
                System.currentTimeMillis()
        );

        datePickerDialog.show();
    }

    // ==========================================
    // LOAD PROFILE USING RENDER API
    // ==========================================

    private void loadProfile() {

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                String encodedMobile = URLEncoder.encode(
                        originalMobile,
                        "UTF-8"
                );

                URL url = new URL(
                        ApiConfig.PROFILE + encodedMobile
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

                InputStream stream = responseCode >= 200
                        && responseCode < 300
                        ? connection.getInputStream()
                        : connection.getErrorStream();

                String response = readResponse(stream);

                Log.d(TAG, "Load profile status: " + responseCode);
                Log.d(TAG, "Load profile response: " + response);

                JSONObject json = new JSONObject(response);

                if (responseCode < 200 || responseCode >= 300
                        || !json.optBoolean("success", false)) {

                    throw new Exception(
                            json.optString(
                                    "message",
                                    "Unable to load profile"
                            )
                    );
                }

                JSONObject user = json.getJSONObject("user");

                String username = user.optString("username", "");
                String mobile = user.optString("mobile", "");
                String dob = formatDob(user.optString("dob", ""));
                String bloodGroup = user.optString("blood_group", "");
                String state = user.optString("state", "");
                String district = user.optString("district", "");
                String pincode = user.optString("pincode", "");

                runOnUiThread(() -> {

                    etName.setText(username);
                    etMobile.setText(mobile);
                    etDob.setText(dob);

                    etState.setText(state);
                    etDistrict.setText(district);
                    etPincode.setText(pincode);

                    // Select saved blood group
                    for (int i = 0;
                         i < spinnerBloodGroup.getCount();
                         i++) {

                        String item = spinnerBloodGroup
                                .getItemAtPosition(i)
                                .toString();

                        if (item.equalsIgnoreCase(bloodGroup)) {
                            spinnerBloodGroup.setSelection(i);
                            break;
                        }
                    }
                });

            } catch (Exception e) {

                Log.e(TAG, "Profile loading failed", e);

                runOnUiThread(() -> Toast.makeText(
                        EditProfileActivity.this,
                        "Error loading profile: " + e.getMessage(),
                        Toast.LENGTH_LONG
                ).show());

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    // ==========================================
    // FORMAT DATE FROM API
    // ==========================================

    private String formatDob(String dob) {

        if (dob == null || dob.trim().isEmpty()
                || dob.equals("null")) {
            return "";
        }

        try {
            // Already in yyyy-MM-dd format
            if (dob.length() == 10) {
                return dob;
            }

            // Convert ISO date/time to the device's local date
            return Instant.parse(dob)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                    .toString();

        } catch (Exception e) {
            Log.e(TAG, "Unable to format DOB: " + dob, e);

            // Fallback for an ISO string
            if (dob.length() >= 10) {
                return dob.substring(0, 10);
            }

            return dob;
        }
    }

    // ==========================================
    // UPDATE PROFILE USING RENDER API
    // ==========================================

    private void updateProfile() {

        String name = etName.getText().toString().trim();
        String mobile = etMobile.getText().toString().trim();
        String dob = etDob.getText().toString().trim();

        String bloodGroup = spinnerBloodGroup
                .getSelectedItem()
                .toString();

        String state = etState.getText().toString().trim();
        String district = etDistrict.getText().toString().trim();
        String pincode = etPincode.getText().toString().trim();

        // Validation
        if (name.isEmpty()) {
            etName.setError("Enter your name");
            etName.requestFocus();
            return;
        }

        if (!mobile.matches("\\d{10}")) {
            etMobile.setError("Enter a valid 10-digit mobile number");
            etMobile.requestFocus();
            return;
        }

        if (dob.isEmpty()) {
            etDob.setError("Select date of birth");
            etDob.requestFocus();
            return;
        }

        if (!dob.matches("\\d{4}-\\d{2}-\\d{2}")) {
            etDob.setError("Date must be in YYYY-MM-DD format");
            etDob.requestFocus();
            return;
        }

        if (bloodGroup.equals("Select Blood Group")) {
            Toast.makeText(
                    this,
                    "Select blood group",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (state.isEmpty()) {
            etState.setError("Enter state");
            etState.requestFocus();
            return;
        }

        if (district.isEmpty()) {
            etDistrict.setError("Enter district");
            etDistrict.requestFocus();
            return;
        }

        if (!pincode.matches("\\d{6}")) {
            etPincode.setError("Enter a valid 6-digit pincode");
            etPincode.requestFocus();
            return;
        }

        // Prevent repeated save taps
        btnSaveChanges.setEnabled(false);

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                String encodedMobile = URLEncoder.encode(
                        originalMobile,
                        "UTF-8"
                );

                URL url = new URL(
                        ApiConfig.UPDATE_PROFILE + encodedMobile
                );

                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("PUT");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                );

                connection.setRequestProperty(
                        "Accept",
                        "application/json"
                );

                // Prepare JSON request
                JSONObject request = new JSONObject();

                request.put("username", name);
                request.put("mobile", mobile);
                request.put("dob", dob);
                request.put("blood_group", bloodGroup);
                request.put("state", state);
                request.put("district", district);
                request.put("pincode", pincode);

                // Send data to Render backend
                try (OutputStream output = connection.getOutputStream()) {

                    output.write(
                            request.toString().getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );

                    output.flush();
                }

                int responseCode = connection.getResponseCode();

                InputStream stream = responseCode >= 200
                        && responseCode < 300
                        ? connection.getInputStream()
                        : connection.getErrorStream();

                String response = readResponse(stream);

                Log.d(TAG, "Update profile status: " + responseCode);
                Log.d(TAG, "Update profile response: " + response);

                JSONObject json = new JSONObject(response);

                if (responseCode < 200 || responseCode >= 300
                        || !json.optBoolean("success", false)) {

                    throw new Exception(
                            json.optString(
                                    "message",
                                    "Profile update failed"
                            )
                    );
                }

                runOnUiThread(() -> {

                    Toast.makeText(
                            EditProfileActivity.this,
                            "Profile updated successfully",
                            Toast.LENGTH_SHORT
                    ).show();

                    // Open ProfileActivity with updated mobile
                    Intent intent = new Intent(
                            EditProfileActivity.this,
                            ProfileActivity.class
                    );

                    intent.putExtra("mobile", mobile);

                    intent.setFlags(
                            Intent.FLAG_ACTIVITY_CLEAR_TOP
                                    | Intent.FLAG_ACTIVITY_SINGLE_TOP
                    );

                    startActivity(intent);
                    finish();
                });

            } catch (Exception e) {

                Log.e(TAG, "Profile update failed", e);

                runOnUiThread(() -> {

                    btnSaveChanges.setEnabled(true);

                    Toast.makeText(
                            EditProfileActivity.this,
                            "Error updating profile: " + e.getMessage(),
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

    // ==========================================
    // READ API RESPONSE
    // ==========================================

    private String readResponse(InputStream stream) throws Exception {

        if (stream == null) {
            return "";
        }

        StringBuilder result = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        stream,
                        StandardCharsets.UTF_8
                )
        )) {

            String line;

            while ((line = reader.readLine()) != null) {
                result.append(line);
            }
        }

        return result.toString();
    }
}
