package com.example.bloodby;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CreateRequestActivity extends AppCompatActivity {

    private static final String TAG = "CREATE_REQUEST";

    private EditText etPostTitle;
    private EditText etAmount;
    private EditText etHospital;
    private EditText etHospitalAddress;
    private EditText etMobile;

    private TextView tvBloodGroup;
    private TextView tvDate;
    private TextView btnGetStarted;

    private TextView btnUrgencyCritical;
    private TextView btnUrgencyUrgent;
    private TextView btnUrgency24Hours;

    private TextView btnForWhomMyself;
    private TextView btnForWhomFamily;
    private TextView btnForWhomFriend;
    private TextView btnForWhomOthers;

    private LinearLayout bloodGroupField;
    private LinearLayout dateField;
    private LinearLayout layoutCurrentLocation;

    private FusedLocationProviderClient fusedLocationClient;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private String selectedBloodGroup = "";
    private String selectedDate = "";
    private String selectedUrgency = "";
    private String selectedForWhom = "";

    private String loggedInMobile = "";

    private final int normalColor =
            Color.parseColor("#172B4D");

    private final int selectedColor =
            Color.parseColor("#EF233C");

    private final int selectedBackground =
            Color.parseColor("#FDE7EA");

    private ActivityResultLauncher<String[]> locationPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.create_request);

        fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(this);

        String receivedMobile =
                getIntent().getStringExtra("mobile");

        loggedInMobile =
                receivedMobile == null ? "" : receivedMobile.trim();

        locationPermissionLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.RequestMultiplePermissions(),
                        permissions -> {

                            boolean fine = Boolean.TRUE.equals(
                                    permissions.get(
                                            Manifest.permission.ACCESS_FINE_LOCATION));

                            boolean coarse = Boolean.TRUE.equals(
                                    permissions.get(
                                            Manifest.permission.ACCESS_COARSE_LOCATION));

                            if (fine || coarse) {
                                getCurrentLocation();
                            } else {
                                Toast.makeText(
                                        this,
                                        "Location permission denied. Enter the address manually.",
                                        Toast.LENGTH_LONG
                                ).show();
                            }
                        });

        initializeViews();
        setupListeners();

        if (!loggedInMobile.isEmpty()) {
            etMobile.setText(loggedInMobile);
        }
    }

    private void initializeViews() {

        etPostTitle = findViewById(R.id.etPostTitle);
        etAmount = findViewById(R.id.etAmount);
        etHospital = findViewById(R.id.etHospital);
        etHospitalAddress = findViewById(R.id.etHospitalAddress);
        etMobile = findViewById(R.id.etMobile);

        tvBloodGroup = findViewById(R.id.tvBloodGroup);
        tvDate = findViewById(R.id.tvDate);
        btnGetStarted = findViewById(R.id.btnGetStarted);

        bloodGroupField = findViewById(R.id.bloodGroupField);
        dateField = findViewById(R.id.dateField);

        layoutCurrentLocation =
                findViewById(R.id.layoutCurrentLocation);

        btnUrgencyCritical =
                findViewById(R.id.btnUrgencyCritical);

        btnUrgencyUrgent =
                findViewById(R.id.btnUrgencyUrgent);

        btnUrgency24Hours =
                findViewById(R.id.btnUrgency24Hours);

        btnForWhomMyself =
                findViewById(R.id.btnForWhomMyself);

        btnForWhomFamily =
                findViewById(R.id.btnForWhomFamily);

        btnForWhomFriend =
                findViewById(R.id.btnForWhomFriend);

        btnForWhomOthers =
                findViewById(R.id.btnForWhomOthers);
    }

    private void setupListeners() {

        findViewById(R.id.btnBack)
                .setOnClickListener(v -> finish());

        bloodGroupField.setOnClickListener(
                v -> showBloodGroups());

        dateField.setOnClickListener(
                v -> showDatePicker());

        layoutCurrentLocation.setOnClickListener(
                v -> checkLocationPermission());

        btnUrgencyCritical.setOnClickListener(
                v -> selectUrgency("Critical"));

        btnUrgencyUrgent.setOnClickListener(
                v -> selectUrgency("Urgent"));

        btnUrgency24Hours.setOnClickListener(
                v -> selectUrgency("Within 24 Hours"));

        btnForWhomMyself.setOnClickListener(
                v -> selectForWhom("Myself"));

        btnForWhomFamily.setOnClickListener(
                v -> selectForWhom("Family"));

        btnForWhomFriend.setOnClickListener(
                v -> selectForWhom("Friend"));

        btnForWhomOthers.setOnClickListener(
                v -> selectForWhom("Others"));

        btnGetStarted.setOnClickListener(
                v -> submitRequest());
    }

    // ---------------- BLOOD GROUP ----------------

    private void showBloodGroups() {

        String[] groups = {
                "A+", "A-", "B+", "B-",
                "AB+", "AB-", "O+", "O-"
        };

        new android.app.AlertDialog.Builder(this)
                .setTitle("Select Blood Group")
                .setItems(groups, (dialog, which) -> {

                    selectedBloodGroup = groups[which];

                    tvBloodGroup.setText(selectedBloodGroup);
                    tvBloodGroup.setTextColor(normalColor);
                })
                .show();
    }

    // ---------------- DATE PICKER ----------------

    private void showDatePicker() {

        Calendar calendar = Calendar.getInstance();

        DatePickerDialog picker = new DatePickerDialog(
                this,
                (view, year, month, day) -> {

                    selectedDate = String.format(
                            Locale.US,
                            "%04d-%02d-%02d",
                            year,
                            month + 1,
                            day
                    );

                    tvDate.setText(selectedDate);
                    tvDate.setTextColor(normalColor);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        picker.getDatePicker().setMinDate(
                System.currentTimeMillis() - 1000
        );

        picker.show();
    }

    // ---------------- URGENCY ----------------

    private void selectUrgency(String urgency) {

        selectedUrgency = urgency;

        TextView[] options = {
                btnUrgencyCritical,
                btnUrgencyUrgent,
                btnUrgency24Hours
        };

        resetOptions(options);

        TextView selected;

        switch (urgency) {

            case "Critical":
                selected = btnUrgencyCritical;
                break;

            case "Urgent":
                selected = btnUrgencyUrgent;
                break;

            default:
                selected = btnUrgency24Hours;
                break;
        }

        highlightOption(selected);
    }

    // ---------------- RECIPIENT ----------------

    private void selectForWhom(String value) {

        selectedForWhom = value;

        TextView[] options = {
                btnForWhomMyself,
                btnForWhomFamily,
                btnForWhomFriend,
                btnForWhomOthers
        };

        resetOptions(options);

        TextView selected;

        switch (value) {

            case "Myself":
                selected = btnForWhomMyself;
                break;

            case "Family":
                selected = btnForWhomFamily;
                break;

            case "Friend":
                selected = btnForWhomFriend;
                break;

            default:
                selected = btnForWhomOthers;
                break;
        }

        highlightOption(selected);
    }

    private void resetOptions(TextView[] options) {

        for (TextView option : options) {

            option.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.WHITE));

            option.setTextColor(normalColor);
            option.setSelected(false);
        }
    }

    private void highlightOption(TextView option) {

        option.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        selectedBackground));

        option.setTextColor(selectedColor);
        option.setSelected(true);
    }

    // ---------------- LOCATION ----------------

    private void checkLocationPermission() {

        boolean fineGranted =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        boolean coarseGranted =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        if (fineGranted || coarseGranted) {
            getCurrentLocation();
        } else {
            locationPermissionLauncher.launch(
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    });
        }
    }

    private void getCurrentLocation() {

        boolean fineGranted =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        boolean coarseGranted =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        if (!fineGranted && !coarseGranted) {
            Toast.makeText(
                    this,
                    "Location permission is required",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        try {

            fusedLocationClient.getCurrentLocation(
                    com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY,
                    null
            ).addOnSuccessListener(this, location -> {

                if (location != null) {
                    convertLocationToAddress(location);
                } else {
                    getLastKnownLocation();
                }

            }).addOnFailureListener(this, error -> {

                Log.e(TAG, "Current location failed", error);
                getLastKnownLocation();
            });

        } catch (SecurityException e) {

            Log.e(TAG, "Location permission error", e);

            Toast.makeText(
                    this,
                    "Unable to access location",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void getLastKnownLocation() {

        try {

            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(this, location -> {

                        if (location != null) {
                            convertLocationToAddress(location);
                        } else {
                            Toast.makeText(
                                    this,
                                    "Turn on GPS or enter the address manually",
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    })
                    .addOnFailureListener(this, error -> {

                        Log.e(TAG, "Last location failed", error);

                        Toast.makeText(
                                this,
                                "Unable to retrieve location",
                                Toast.LENGTH_LONG
                        ).show();
                    });

        } catch (SecurityException e) {
            Log.e(TAG, "Location permission error", e);
        }
    }

    private void convertLocationToAddress(Location location) {

        executor.execute(() -> {

            String fullAddress = null;

            try {

                Geocoder geocoder = new Geocoder(
                        CreateRequestActivity.this,
                        Locale.getDefault()
                );

                List<Address> addresses =
                        geocoder.getFromLocation(
                                location.getLatitude(),
                                location.getLongitude(),
                                1
                        );

                if (addresses != null && !addresses.isEmpty()) {
                    fullAddress = addresses.get(0).getAddressLine(0);
                }

            } catch (IOException | IllegalArgumentException e) {

                Log.e(TAG, "Address lookup failed", e);
            }

            final String addressResult = fullAddress;

            runOnUiThread(() -> {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (addressResult != null
                        && !addressResult.trim().isEmpty()) {

                    etHospitalAddress.setText(addressResult);
                    etHospitalAddress.setError(null);

                    Toast.makeText(
                            CreateRequestActivity.this,
                            "Address filled successfully",
                            Toast.LENGTH_SHORT
                    ).show();

                } else {

                    Toast.makeText(
                            CreateRequestActivity.this,
                            "Address not found. Please enter it manually.",
                            Toast.LENGTH_LONG
                    ).show();
                }
            });
        });
    }

    // ---------------- VALIDATE AND SAVE ----------------

    private void submitRequest() {

        String patientName =
                etPostTitle.getText().toString().trim();

        String amountText =
                etAmount.getText().toString().trim();

        String hospital =
                etHospital.getText().toString().trim();

        String hospitalAddress =
                etHospitalAddress.getText().toString().trim();

        String attendantContact =
                etMobile.getText().toString().trim();

        if (patientName.isEmpty()) {

            etPostTitle.setError("Enter patient name");
            etPostTitle.requestFocus();
            return;
        }

        if (selectedBloodGroup.isEmpty()) {

            Toast.makeText(
                    this,
                    "Select a blood group",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (amountText.isEmpty()) {

            etAmount.setError("Enter number of units");
            etAmount.requestFocus();
            return;
        }

        final int units;

        try {

            units = Integer.parseInt(amountText);

            if (units <= 0) {

                etAmount.setError("Enter at least 1 unit");
                etAmount.requestFocus();
                return;
            }

        } catch (NumberFormatException e) {

            etAmount.setError("Enter a valid number");
            etAmount.requestFocus();
            return;
        }

        if (selectedDate.isEmpty()) {

            Toast.makeText(
                    this,
                    "Select a date",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (hospital.isEmpty()) {

            etHospital.setError("Enter hospital name");
            etHospital.requestFocus();
            return;
        }

        if (hospitalAddress.isEmpty()) {

            etHospitalAddress.setError("Enter hospital address");
            etHospitalAddress.requestFocus();
            return;
        }

        if (!attendantContact.matches("[0-9]{10}")) {

            etMobile.setError(
                    "Enter a valid 10-digit mobile number");

            etMobile.requestFocus();
            return;
        }

        if (loggedInMobile.isEmpty()) {

            Toast.makeText(
                    this,
                    "Logged-in mobile number is missing. Please log in again.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        btnGetStarted.setEnabled(false);
        btnGetStarted.setText("Submitting...");

        final String finalPatientName = patientName;
        final String finalBloodGroup = selectedBloodGroup;
        final String finalDate = selectedDate;
        final String finalUrgency = selectedUrgency;
        final String finalForWhom = selectedForWhom;
        final String finalHospital = hospital;
        final String finalAddress = hospitalAddress;
        final String finalContact = attendantContact;
        final String finalRequesterMobile = loggedInMobile;

        executor.execute(() -> {

            String sql =
                    "INSERT INTO blood_request " +
                            "(patient_name, blood_group, units, hospital_name, " +
                            "location, urgency, `date`, for_whom, attendant_contact, " +
                            "requester_mobile, status) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE')";

            try (Connection connection =
                         new ConnectionActivity().CONN()) {

                if (connection == null || connection.isClosed()) {

                    throw new SQLException(
                            "Database connection returned null or is closed");
                }

                try (PreparedStatement ps =
                             connection.prepareStatement(sql)) {

                    ps.setString(1, finalPatientName);
                    ps.setString(2, finalBloodGroup);
                    ps.setInt(3, units);
                    ps.setString(4, finalHospital);
                    ps.setString(5, finalAddress);

                    if (finalUrgency.isEmpty()) {
                        ps.setNull(6, Types.VARCHAR);
                    } else {
                        ps.setString(6, finalUrgency);
                    }

                    ps.setDate(
                            7,
                            java.sql.Date.valueOf(finalDate)
                    );

                    if (finalForWhom.isEmpty()) {
                        ps.setNull(8, Types.VARCHAR);
                    } else {
                        ps.setString(8, finalForWhom);
                    }

                    // Patient/attendant contact number
                    ps.setString(9, finalContact);

                    // Logged-in user who created the request
                    ps.setString(10, finalRequesterMobile);

                    int rows = ps.executeUpdate();

                    runOnUiThread(() -> {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        if (rows > 0) {

                            Intent intent = new Intent(
                                    CreateRequestActivity.this,
                                    RequestSuccessActivity.class
                            );

                            intent.putExtra(
                                    "mobile",
                                    finalRequesterMobile
                            );

                            startActivity(intent);
                            finish();

                        } else {

                            btnGetStarted.setEnabled(true);
                            btnGetStarted.setText("Request");

                            Toast.makeText(
                                    CreateRequestActivity.this,
                                    "Request was not saved",
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    });
                }

            } catch (Exception e) {

                Log.e(TAG, "Database insertion failed", e);

                String errorMessage = e.getMessage();

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnGetStarted.setEnabled(true);
                    btnGetStarted.setText("Request");

                    Toast.makeText(
                            CreateRequestActivity.this,
                            "Database error: " +
                                    (errorMessage == null
                                            ? e.getClass().getSimpleName()
                                            : errorMessage),
                            Toast.LENGTH_LONG
                    ).show();
                });
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}