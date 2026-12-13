
package com.example.bloodby;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DonorProfileActivity extends AppCompatActivity {

    private static final String TAG = "DONOR_PROFILE";

    // Profile header
    private TextView tvBloodGroup;
    private TextView tvDonorName;
    private TextView tvDonorLocation;
    private TextView tvAvailability;

    // Personal information
    private TextView tvNameDetail;
    private TextView tvBloodDetail;
    private TextView tvGender;
    private TextView tvAddress;

    // Buttons
    private ImageView btnBack;
    private Button btnContactDonor;
    private Button btnCreateRequest;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    // Used internally to identify and contact the selected donor.
    // The mobile number is not displayed in the profile.
    private String donorMobile = "";
    private String loggedInMobile = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.donor_profile);

        initializeViews();

        Intent intent = getIntent();

        // Selected donor's mobile number, used internally for database lookup
        donorMobile = intent.getStringExtra("mobile");

        if (donorMobile == null || donorMobile.trim().isEmpty()) {
            donorMobile = intent.getStringExtra("donor_mobile");
        }

        // Logged-in user's mobile number
        loggedInMobile = intent.getStringExtra("loggedInMobile");

        // Back button
        btnBack.setOnClickListener(v -> finish());

        // Contact donor button
        btnContactDonor.setOnClickListener(v -> contactDonor());

        // Create request button
        btnCreateRequest.setOnClickListener(v -> openCreateRequest());

        // Load selected donor's profile
        if (donorMobile == null || donorMobile.trim().isEmpty()) {
            Toast.makeText(
                    this,
                    "Donor information was not provided",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        loadDonorProfile(donorMobile);
    }

    private void initializeViews() {

        btnBack = findViewById(R.id.btnBack);

        tvBloodGroup = findViewById(R.id.tvBloodGroup);
        tvDonorName = findViewById(R.id.tvDonorName);
        tvDonorLocation = findViewById(R.id.tvDonorLocation);
        tvAvailability = findViewById(R.id.tvAvailability);

        tvNameDetail = findViewById(R.id.tvNameDetail);
        tvBloodDetail = findViewById(R.id.tvBloodDetail);
        tvGender = findViewById(R.id.tvGender);
        tvAddress = findViewById(R.id.tvAddress);

        btnContactDonor = findViewById(R.id.btnContactDonor);
        btnCreateRequest = findViewById(R.id.btnCreateRequest);
    }

    // Open Create Request screen
    private void openCreateRequest() {

        Intent intent = new Intent(
                DonorProfileActivity.this,
                CreateRequestActivity.class
        );

        // Send logged-in user's mobile number to the request screen
        intent.putExtra("mobile", loggedInMobile);

        startActivity(intent);
    }

    // Load donor information from MySQL
    private void loadDonorProfile(String mobile) {

        executor.execute(() -> {

            Connection connection = null;
            PreparedStatement statement = null;
            ResultSet resultSet = null;

            try {
                ConnectionActivity connectionActivity =
                        new ConnectionActivity();

                connection = connectionActivity.CONN();

                if (connection == null || connection.isClosed()) {
                    runOnUiThread(() -> Toast.makeText(
                            DonorProfileActivity.this,
                            "Database connection failed",
                            Toast.LENGTH_LONG
                    ).show());

                    return;
                }

                // Fetch donor details, including gender.
                // Mobile is used only as the lookup key.
                String sql =
                        "SELECT username, mobile, gender, dob, blood_group, " +
                                "state, district, pincode " +
                                "FROM signup WHERE mobile = ? LIMIT 1";

                statement = connection.prepareStatement(sql);
                statement.setString(1, mobile.trim());

                resultSet = statement.executeQuery();

                if (resultSet.next()) {

                    String name = resultSet.getString("username");
                    String phone = resultSet.getString("mobile");
                    String gender = resultSet.getString("gender");
                    String dob = resultSet.getString("dob");

                    String bloodGroup =
                            resultSet.getString("blood_group");

                    String state = resultSet.getString("state");
                    String district = resultSet.getString("district");
                    String pincode = resultSet.getString("pincode");

                    String ageText = calculateAge(dob);

                    String address = buildAddress(
                            state,
                            district,
                            pincode
                    );

                    runOnUiThread(() -> {

                        // Donor name
                        tvDonorName.setText(
                                safeText(name, "Donor")
                        );

                        tvNameDetail.setText(
                                safeText(name, "Not available")
                        );

                        // Blood group
                        tvBloodGroup.setText(
                                safeText(bloodGroup, "N/A")
                        );

                        tvBloodDetail.setText(
                                safeText(bloodGroup, "Not available")
                        );

                        // Gender replaces Mobile Number in the UI
                        tvGender.setText(
                                safeText(gender, "Not available")
                        );

                        // Age
                        tvDonorLocation.setText(ageText);

                        // Address
                        tvAddress.setText(address);

                        // Availability is not stored in signup
                        tvAvailability.setText("Donor Profile");

                        // Keep the actual phone number internal for contact
                        donorMobile = phone == null ? "" : phone.trim();
                    });

                } else {

                    runOnUiThread(() -> Toast.makeText(
                            DonorProfileActivity.this,
                            "Donor profile not found",
                            Toast.LENGTH_LONG
                    ).show());
                }

            } catch (Exception e) {

                Log.e(TAG, "Error loading donor profile", e);

                runOnUiThread(() -> Toast.makeText(
                        DonorProfileActivity.this,
                        "Could not load donor profile",
                        Toast.LENGTH_LONG
                ).show());

            } finally {

                try {
                    if (resultSet != null) {
                        resultSet.close();
                    }

                    if (statement != null) {
                        statement.close();
                    }

                    if (connection != null) {
                        connection.close();
                    }

                } catch (Exception e) {
                    Log.e(TAG, "Error closing database resources", e);
                }
            }
        });
    }

    // Calculate age from date of birth
    private String calculateAge(String dob) {

        if (dob == null || dob.trim().isEmpty()) {
            return "Age not available";
        }

        String[] formats = {
                "yyyy-MM-dd",
                "yyyy-MM-dd HH:mm:ss",
                "dd-MM-yyyy",
                "dd/MM/yyyy",
                "MM/dd/yyyy"
        };

        Date birthDate = null;

        for (String format : formats) {
            try {
                SimpleDateFormat sdf =
                        new SimpleDateFormat(format, Locale.getDefault());

                sdf.setLenient(false);
                birthDate = sdf.parse(dob.trim());

                if (birthDate != null) {
                    break;
                }

            } catch (ParseException ignored) {
                // Try the next supported format
            }
        }

        if (birthDate == null) {
            Log.e(TAG, "Unsupported DOB format: " + dob);
            return "Age not available";
        }

        Calendar birth = Calendar.getInstance();
        birth.setTime(birthDate);

        Calendar today = Calendar.getInstance();

        int age = today.get(Calendar.YEAR)
                - birth.get(Calendar.YEAR);

        int currentMonth = today.get(Calendar.MONTH);
        int birthMonth = birth.get(Calendar.MONTH);

        if (currentMonth < birthMonth ||
                (currentMonth == birthMonth &&
                        today.get(Calendar.DAY_OF_MONTH)
                                < birth.get(Calendar.DAY_OF_MONTH))) {
            age--;
        }

        if (age < 0 || age > 130) {
            return "Age not available";
        }

        return age + (age == 1 ? " year old" : " years old");
    }

    // Build address from available signup fields
    private String buildAddress(
            String state,
            String district,
            String pincode
    ) {

        StringBuilder address = new StringBuilder();

        appendAddressPart(address, district);
        appendAddressPart(address, state);
        appendAddressPart(address, pincode);

        if (address.length() == 0) {
            return "Address not available";
        }

        return address.toString();
    }

    private void appendAddressPart(
            StringBuilder address,
            String value
    ) {

        if (value != null && !value.trim().isEmpty()) {

            if (address.length() > 0) {
                address.append(", ");
            }

            address.append(value.trim());
        }
    }

    // Handle empty database values
    private String safeText(String value, String fallback) {

        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }

        return value.trim();
    }

    // Open the phone dialer without displaying the number on the profile
    private void contactDonor() {

        if (donorMobile == null || donorMobile.trim().isEmpty()) {
            Toast.makeText(
                    this,
                    "Donor contact information is unavailable",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        Intent dialIntent = new Intent(
                Intent.ACTION_DIAL,
                Uri.parse("tel:" + donorMobile.trim())
        );

        startActivity(dialIntent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
