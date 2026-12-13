package com.example.bloodby;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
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
import java.nio.charset.StandardCharsets;
import java.util.Calendar;
import java.util.Locale;

public class SigninActivity extends ComponentActivity {

    private static final String TAG = "SigninActivity";

    private EditText etName, etMobile, etGmail, etDob;
    private EditText etState, etDistrict, etPincode;
    private EditText etPassword, etConfirmPassword;

    private Spinner spinnerBloodGroup, spinnerGender;

    private ImageButton btnShowPassword, btnShowConfirmPassword;

    private boolean passwordVisible = false;
    private boolean confirmPasswordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Resize the available screen when the keyboard opens.
        getWindow().setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        );

        setContentView(R.layout.signin);

        // Find views
        etName = findViewById(R.id.etName);
        etMobile = findViewById(R.id.etMobile);
        etGmail = findViewById(R.id.etGmail);
        etDob = findViewById(R.id.etDob);

        spinnerBloodGroup = findViewById(R.id.spinnerBloodGroup);
        spinnerGender = findViewById(R.id.spinnerGender);

        etState = findViewById(R.id.etState);
        etDistrict = findViewById(R.id.etDistrict);
        etPincode = findViewById(R.id.etPincode);

        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);

        btnShowPassword = findViewById(R.id.btnShowPassword);
        btnShowConfirmPassword =
                findViewById(R.id.btnShowConfirmPassword);

        // Back button
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Blood group spinner
        String[] bloodGroups = {
                "Select Blood Group",
                "A+", "A-", "B+", "B-",
                "AB+", "AB-", "O+", "O-"
        };

        ArrayAdapter<String> bloodAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                bloodGroups
        );

        bloodAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerBloodGroup.setAdapter(bloodAdapter);

        // Gender spinner
        String[] genders = {
                "Select Gender",
                "Male",
                "Female",
                "Other",
                "Prefer not to say"
        };

        ArrayAdapter<String> genderAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                genders
        );

        genderAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerGender.setAdapter(genderAdapter);

        // Date of birth picker
        etDob.setOnClickListener(v -> showDatePicker());

        // Show / hide password
        btnShowPassword.setOnClickListener(v -> {

            passwordVisible = !passwordVisible;

            if (passwordVisible) {
                etPassword.setInputType(
                        InputType.TYPE_CLASS_TEXT
                                | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                );

                btnShowPassword.setImageResource(
                        R.drawable.password_visibillity_off
                );

            } else {
                etPassword.setInputType(
                        InputType.TYPE_CLASS_TEXT
                                | InputType.TYPE_TEXT_VARIATION_PASSWORD
                );

                btnShowPassword.setImageResource(
                        R.drawable.password_visibility
                );
            }

            etPassword.setSelection(etPassword.getText().length());
        });

        // Show / hide confirm password
        btnShowConfirmPassword.setOnClickListener(v -> {

            confirmPasswordVisible = !confirmPasswordVisible;

            if (confirmPasswordVisible) {
                etConfirmPassword.setInputType(
                        InputType.TYPE_CLASS_TEXT
                                | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                );

                btnShowConfirmPassword.setImageResource(
                        R.drawable.password_visibillity_off
                );

            } else {
                etConfirmPassword.setInputType(
                        InputType.TYPE_CLASS_TEXT
                                | InputType.TYPE_TEXT_VARIATION_PASSWORD
                );

                btnShowConfirmPassword.setImageResource(
                        R.drawable.password_visibility
                );
            }

            etConfirmPassword.setSelection(
                    etConfirmPassword.getText().length()
            );
        });

        // Sign up button
        findViewById(R.id.btnSignUp).setOnClickListener(v -> {

            if (validateForm()) {
                registerUser();
            }
        });

        // Login link
        findViewById(R.id.tvLogin).setOnClickListener(v -> {

            Intent intent = new Intent(
                    SigninActivity.this,
                    LoginActivity.class
            );

            startActivity(intent);
            finish();
        });
    }

    // ==========================================
    // DATE PICKER
    // ==========================================

    private void showDatePicker() {

        Calendar calendar = Calendar.getInstance();

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,

                (datePicker, year, month, day) -> {

                    String date = String.format(
                            Locale.getDefault(),
                            "%04d-%02d-%02d",
                            year,
                            month + 1,
                            day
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
    // FORM VALIDATION
    // ==========================================

    private boolean validateForm() {

        String name = etName.getText().toString().trim();
        String mobile = etMobile.getText().toString().trim();
        String gmail = etGmail.getText().toString().trim();
        String dob = etDob.getText().toString().trim();

        String state = etState.getText().toString().trim();
        String district = etDistrict.getText().toString().trim();
        String pincode = etPincode.getText().toString().trim();

        String password = etPassword.getText().toString();
        String confirmPassword =
                etConfirmPassword.getText().toString();

        if (name.isEmpty()) {
            etName.setError("Enter your name");
            etName.requestFocus();
            return false;
        }

        if (!mobile.matches("\\d{10}")) {
            etMobile.setError("Enter valid 10-digit mobile number");
            etMobile.requestFocus();
            return false;
        }

        if (gmail.isEmpty()) {
            etGmail.setError("Enter your Gmail");
            etGmail.requestFocus();
            return false;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS
                .matcher(gmail).matches()) {
            etGmail.setError("Enter a valid email address");
            etGmail.requestFocus();
            return false;
        }

        if (dob.isEmpty()
                || !dob.matches("\\d{4}-\\d{2}-\\d{2}")) {
            etDob.setError("Select date of birth");
            etDob.requestFocus();
            return false;
        }

        if (spinnerGender.getSelectedItemPosition() == 0) {
            Toast.makeText(
                    this,
                    "Please select gender",
                    Toast.LENGTH_SHORT
            ).show();
            return false;
        }

        if (spinnerBloodGroup.getSelectedItemPosition() == 0) {
            Toast.makeText(
                    this,
                    "Please select blood group",
                    Toast.LENGTH_SHORT
            ).show();
            return false;
        }

        if (state.isEmpty()) {
            etState.setError("Enter your state");
            etState.requestFocus();
            return false;
        }

        if (district.isEmpty()) {
            etDistrict.setError("Enter your district");
            etDistrict.requestFocus();
            return false;
        }

        if (!pincode.matches("\\d{6}")) {
            etPincode.setError("Enter valid 6-digit pincode");
            etPincode.requestFocus();
            return false;
        }

        if (password.length() < 6) {
            etPassword.setError(
                    "Password must be at least 6 characters"
            );
            etPassword.requestFocus();
            return false;
        }

        if (confirmPassword.isEmpty()) {
            etConfirmPassword.setError("Confirm password");
            etConfirmPassword.requestFocus();
            return false;
        }

        if (!password.equals(confirmPassword)) {
            etConfirmPassword.setError("Passwords do not match");
            etConfirmPassword.requestFocus();
            return false;
        }

        return true;
    }

    // ==========================================
    // REGISTER USING RENDER API
    // ==========================================

    private void registerUser() {

        String name = etName.getText().toString().trim();
        String mobile = etMobile.getText().toString().trim();
        String gmail = etGmail.getText().toString().trim();
        String dob = etDob.getText().toString().trim();

        String gender = spinnerGender.getSelectedItem().toString();
        String bloodGroup =
                spinnerBloodGroup.getSelectedItem().toString();

        String state = etState.getText().toString().trim();
        String district = etDistrict.getText().toString().trim();
        String pincode = etPincode.getText().toString().trim();

        String password = etPassword.getText().toString();
        String confirmPassword =
                etConfirmPassword.getText().toString();

        // Prevent repeated registration taps
        findViewById(R.id.btnSignUp).setEnabled(false);

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(ApiConfig.REGISTER);

                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("POST");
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

                // Prepare registration data
                JSONObject request = new JSONObject();

                request.put("username", name);
                request.put("mobile", mobile);
                request.put("gmail", gmail);
                request.put("dob", dob);
                request.put("gender", gender);
                request.put("blood_group", bloodGroup);
                request.put("state", state);
                request.put("district", district);
                request.put("pincode", pincode);
                request.put("password", password);
                request.put("confirm_password", confirmPassword);

                // Send data to Render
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

                Log.d(TAG, "Registration status: " + responseCode);
                Log.d(TAG, "Registration response: " + response);

                JSONObject json = new JSONObject(response);

                if (responseCode < 200 || responseCode >= 300
                        || !json.optBoolean("success", false)) {

                    throw new Exception(
                            json.optString(
                                    "message",
                                    "Registration failed"
                            )
                    );
                }

                runOnUiThread(() -> {

                    Toast.makeText(
                            SigninActivity.this,
                            "Registration successful!",
                            Toast.LENGTH_LONG
                    ).show();

                    Intent intent = new Intent(
                            SigninActivity.this,
                            LoginActivity.class
                    );

                    intent.putExtra("mobile", mobile);

                    startActivity(intent);
                    finish();
                });

            } catch (Exception e) {

                Log.e(TAG, "Registration failed", e);

                runOnUiThread(() -> {

                    findViewById(R.id.btnSignUp).setEnabled(true);

                    Toast.makeText(
                            SigninActivity.this,
                            "Registration failed: " + e.getMessage(),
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
