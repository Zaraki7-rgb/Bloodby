
package com.example.bloodby;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class NearbyDonorsActivity extends Activity {

    private static final int LOCATION_PERMISSION_REQUEST = 1001;

    private static final int RED = Color.rgb(217, 0, 34);
    private static final int LIGHT_GREY = Color.rgb(241, 241, 241);
    private static final int DARK_TEXT = Color.rgb(68, 68, 68);
    private static final int WHITE = Color.WHITE;

    private TextView tvCurrentLocation;
    private TextView tvSearchMessage;

    private Button btnUseLocation;
    private Button btnEnterLocation;
    private Button btnFindNearbyDonors;

    private Spinner spinnerBloodGroup;
    private RadioGroup radioRadius;

    private RadioButton radius5;
    private RadioButton radius10;
    private RadioButton radius20;

    private LocationManager locationManager;
    private LocationListener locationListener;

    private Location currentLocation;

    private String manualLocation = "";
    private String userMobile = "";

    private double selectedRadiusKm = 5.0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nearby_donors);

        // Get mobile number from previous screen.
        String mobile = getIntent().getStringExtra("mobile");

        // If Intent does not contain mobile, retrieve saved login details.
        if (mobile == null || mobile.trim().isEmpty()) {

            SharedPreferences prefs = getSharedPreferences(
                    "BloodByPrefs",
                    MODE_PRIVATE
            );

            mobile = prefs.getString("mobile", "");
        }

        userMobile = mobile == null ? "" : mobile.trim();

        if (userMobile.isEmpty()) {
            Toast.makeText(
                    this,
                    "Login information missing. Please log in again.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        locationManager = (LocationManager)
                getSystemService(LOCATION_SERVICE);

        tvCurrentLocation = findViewById(R.id.tvCurrentLocation);
        tvSearchMessage = findViewById(R.id.tvSearchMessage);

        btnUseLocation = findViewById(R.id.btnUseLocation);
        btnEnterLocation = findViewById(R.id.btnEnterLocation);
        btnFindNearbyDonors = findViewById(R.id.btnFindNearbyDonors);

        spinnerBloodGroup = findViewById(R.id.spinnerBloodGroup);
        radioRadius = findViewById(R.id.radioRadius);

        radius5 = findViewById(R.id.radius5);
        radius10 = findViewById(R.id.radius10);
        radius20 = findViewById(R.id.radius20);

        setupBloodGroups();
        setupRadius();
        setupButtons();
        setupBottomNavigation();
    }

    // ================= RADIUS APPEARANCE =================

    private void styleRadiusButton(
            RadioButton button,
            boolean selected) {

        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.RECTANGLE);
        background.setCornerRadius(dp(10));

        if (selected) {
            background.setColor(RED);
            button.setTextColor(WHITE);
        } else {
            background.setColor(LIGHT_GREY);
            button.setTextColor(DARK_TEXT);
        }

        button.setBackground(background);

        button.setButtonTintList(
                ColorStateList.valueOf(selected ? WHITE : DARK_TEXT)
        );
    }

    private int dp(float value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private void updateRadiusAppearance(int checkedId) {

        styleRadiusButton(radius5, checkedId == R.id.radius5);
        styleRadiusButton(radius10, checkedId == R.id.radius10);
        styleRadiusButton(radius20, checkedId == R.id.radius20);
    }

    // ================= SEARCH RADIUS =================

    private void setupRadius() {

        radioRadius.setOnCheckedChangeListener((group, checkedId) -> {

            if (checkedId == R.id.radius5) {
                selectedRadiusKm = 5.0;

            } else if (checkedId == R.id.radius10) {
                selectedRadiusKm = 10.0;

            } else if (checkedId == R.id.radius20) {
                selectedRadiusKm = 20.0;

            } else {
                return;
            }

            updateRadiusAppearance(checkedId);
        });

        radioRadius.check(R.id.radius5);
        selectedRadiusKm = 5.0;
        updateRadiusAppearance(R.id.radius5);
    }

    // ================= BUTTONS =================

    private void setupButtons() {

        View backButton = findViewById(R.id.btnBack);

        if (backButton != null) {
            backButton.setOnClickListener(v -> finish());
        }

        btnUseLocation.setOnClickListener(v -> {
            manualLocation = "";
            currentLocation = null;
            requestCurrentLocation();
        });

        btnEnterLocation.setOnClickListener(v ->
                showManualLocationDialog());

        btnFindNearbyDonors.setOnClickListener(v ->
                validateSearch());
    }

    // ================= BOTTOM NAVIGATION =================

    private void setupBottomNavigation() {

        View navHome = findViewById(R.id.navHome);
        View navSearch = findViewById(R.id.navSearch);
        View navActivity = findViewById(R.id.navActivity);
        View navMore = findViewById(R.id.navMore);

        if (navHome != null) {
            navHome.setOnClickListener(v -> {

                Intent intent = new Intent(
                        NearbyDonorsActivity.this,
                        HomeActivity.class
                );

                intent.putExtra("mobile", userMobile);

                startActivity(intent);
                finish();
            });
        }

        if (navSearch != null) {
            navSearch.setOnClickListener(v -> {
                // Already on Nearby Donors screen.
            });
        }

        if (navActivity != null) {
            navActivity.setOnClickListener(v -> {

                Intent intent = new Intent(
                        NearbyDonorsActivity.this,
                        ActivityActivity.class
                );

                intent.putExtra("mobile", userMobile);

                startActivity(intent);
                finish();
            });
        }

        if (navMore != null) {
            navMore.setOnClickListener(v -> {

                Intent intent = new Intent(
                        NearbyDonorsActivity.this,
                        MoreActivity.class
                );

                intent.putExtra("mobile", userMobile);

                startActivity(intent);
                finish();
            });
        }
    }

    // ================= BLOOD GROUP =================

    private void setupBloodGroups() {

        String[] groups = {
                "Select Blood Group",
                "A+", "A-",
                "B+", "B-",
                "AB+", "AB-",
                "O+", "O-",
                "All"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                groups
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerBloodGroup.setAdapter(adapter);
    }

    // ================= GPS LOCATION =================

    private void requestCurrentLocation() {

        boolean fineGranted = checkSelfPermission(
                Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        boolean coarseGranted = checkSelfPermission(
                Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        if (!fineGranted && !coarseGranted) {

            requestPermissions(
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_PERMISSION_REQUEST
            );

            return;
        }

        try {

            boolean gpsEnabled = locationManager.isProviderEnabled(
                    LocationManager.GPS_PROVIDER
            );

            boolean networkEnabled = locationManager.isProviderEnabled(
                    LocationManager.NETWORK_PROVIDER
            );

            if (!gpsEnabled && !networkEnabled) {

                showMessage("Please enable device location.");

                new AlertDialog.Builder(this)
                        .setTitle("Location is turned off")
                        .setMessage(
                                "Enable location services and try again."
                        )
                        .setPositiveButton("Settings", (dialog, which) ->
                                startActivity(new Intent(
                                        Settings.ACTION_LOCATION_SOURCE_SETTINGS
                                )))
                        .setNegativeButton("Cancel", null)
                        .show();

                return;
            }

            tvCurrentLocation.setText("Getting current location...");
            btnUseLocation.setEnabled(false);

            Location cached = null;

            if (gpsEnabled && fineGranted) {
                cached = locationManager.getLastKnownLocation(
                        LocationManager.GPS_PROVIDER
                );
            }

            if (cached == null && networkEnabled) {
                cached = locationManager.getLastKnownLocation(
                        LocationManager.NETWORK_PROVIDER
                );
            }

            if (cached != null) {
                acceptLocation(cached);
            }

            stopLocationUpdates();

            locationListener = new LocationListener() {

                @Override
                public void onLocationChanged(Location location) {
                    acceptLocation(location);
                    stopLocationUpdates();
                }

                @Override
                public void onProviderDisabled(String provider) {
                    showMessage("Location provider disabled.");
                }
            };

            String provider = gpsEnabled && fineGranted
                    ? LocationManager.GPS_PROVIDER
                    : LocationManager.NETWORK_PROVIDER;

            locationManager.requestLocationUpdates(
                    provider,
                    1000L,
                    0f,
                    locationListener,
                    Looper.getMainLooper()
            );

            if (cached == null) {

                tvCurrentLocation.postDelayed(() -> {

                    if (currentLocation == null) {

                        btnUseLocation.setEnabled(true);

                        tvCurrentLocation.setText(
                                "Location unavailable. Try again or enter manually."
                        );

                        showMessage(
                                "No location received. Please try again."
                        );

                        stopLocationUpdates();
                    }

                }, 15000);
            }

        } catch (SecurityException e) {

            btnUseLocation.setEnabled(true);
            showMessage("Please grant location permission.");

        } catch (Exception e) {

            btnUseLocation.setEnabled(true);
            showMessage("Unable to request location.");
        }
    }

    private void acceptLocation(Location location) {

        currentLocation = location;
        manualLocation = "";

        double latitude = location.getLatitude();
        double longitude = location.getLongitude();

        tvCurrentLocation.setText(String.format(
                Locale.getDefault(),
                "Location: %.5f, %.5f",
                latitude,
                longitude
        ));

        btnUseLocation.setEnabled(true);

        showMessage("Location obtained successfully.");

        // This screen passes the coordinates directly to DonorMapActivity.
        // No old PHP/XAMPP location endpoint is called.

        new Thread(() -> {

            String address = getAddressFromCoordinates(
                    latitude,
                    longitude
            );

            runOnUiThread(() -> {

                if (currentLocation != null
                        && currentLocation.getLatitude() == latitude
                        && currentLocation.getLongitude() == longitude) {

                    tvCurrentLocation.setText(address);
                }
            });

        }).start();
    }

    private void stopLocationUpdates() {

        try {

            if (locationManager != null && locationListener != null) {
                locationManager.removeUpdates(locationListener);
            }

        } catch (SecurityException ignored) {
        }

        locationListener = null;
    }

    // ================= MANUAL ADDRESS =================

    private void showManualLocationDialog() {

        EditText input = new EditText(this);

        input.setSingleLine(true);
        input.setHint("Enter city, area or full address");

        if (!manualLocation.isEmpty()) {
            input.setText(manualLocation);
        }

        new AlertDialog.Builder(this)
                .setTitle("Enter Location")
                .setMessage("Example: Laitumkhrah, Shillong")
                .setView(input)
                .setPositiveButton("Search", (dialog, which) -> {

                    String entered = input.getText()
                            .toString()
                            .trim();

                    if (entered.isEmpty()) {
                        showMessage("Please enter an address.");
                        return;
                    }

                    manualLocation = entered;
                    currentLocation = null;

                    tvCurrentLocation.setText(
                            "Finding coordinates for " + entered + "..."
                    );

                    geocodeManualAddress(entered);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void geocodeManualAddress(String addressText) {

        btnEnterLocation.setEnabled(false);

        new Thread(() -> {

            try {

                Geocoder geocoder = new Geocoder(
                        NearbyDonorsActivity.this,
                        Locale.getDefault()
                );

                List<Address> addresses =
                        geocoder.getFromLocationName(addressText, 1);

                if (addresses == null || addresses.isEmpty()) {

                    runOnUiThread(() -> {

                        btnEnterLocation.setEnabled(true);

                        tvCurrentLocation.setText("Address not found.");

                        showMessage(
                                "Could not find that address. Try a more specific one."
                        );
                    });

                    return;
                }

                Address address = addresses.get(0);

                double latitude = address.getLatitude();
                double longitude = address.getLongitude();

                runOnUiThread(() -> {

                    btnEnterLocation.setEnabled(true);

                    Location location = new Location("manual");

                    location.setLatitude(latitude);
                    location.setLongitude(longitude);

                    acceptLocation(location);

                    manualLocation = addressText;

                    showMessage("Address found successfully.");
                });

            } catch (IOException | IllegalArgumentException e) {

                runOnUiThread(() -> {

                    btnEnterLocation.setEnabled(true);

                    tvCurrentLocation.setText("Address lookup failed.");

                    showMessage(
                            "Check your internet connection and try again."
                    );
                });
            }

        }).start();
    }

    // ================= ADDRESS DISPLAY =================

    private String getAddressFromCoordinates(
            double latitude,
            double longitude) {

        try {

            Geocoder geocoder = new Geocoder(
                    this,
                    Locale.getDefault()
            );

            List<Address> addresses = geocoder.getFromLocation(
                    latitude,
                    longitude,
                    1
            );

            if (addresses != null && !addresses.isEmpty()) {

                String line = addresses.get(0).getAddressLine(0);

                if (line != null && !line.trim().isEmpty()) {
                    return line;
                }
            }

        } catch (IOException | IllegalArgumentException ignored) {
        }

        return String.format(
                Locale.getDefault(),
                "Location: %.5f, %.5f",
                latitude,
                longitude
        );
    }

    // ================= SEARCH DONORS =================

    private void validateSearch() {

        String bloodGroup = spinnerBloodGroup
                .getSelectedItem()
                .toString();

        if ("Select Blood Group".equals(bloodGroup)) {

            showMessage("Please select a blood group.");
            return;
        }

        if (currentLocation != null) {

            openDonorMap(
                    currentLocation.getLatitude(),
                    currentLocation.getLongitude(),
                    bloodGroup
            );

            return;
        }

        if (manualLocation.isEmpty()) {

            showMessage(
                    "Use your location or enter an address first."
            );

            return;
        }

        geocodeForMap(manualLocation, bloodGroup);
    }

    private void geocodeForMap(
            String addressText,
            String bloodGroup) {

        btnFindNearbyDonors.setEnabled(false);

        new Thread(() -> {

            try {

                Geocoder geocoder = new Geocoder(
                        NearbyDonorsActivity.this,
                        Locale.getDefault()
                );

                List<Address> addresses =
                        geocoder.getFromLocationName(addressText, 1);

                if (addresses == null || addresses.isEmpty()) {

                    runOnUiThread(() -> {

                        btnFindNearbyDonors.setEnabled(true);

                        showMessage("Address not found.");
                    });

                    return;
                }

                Address address = addresses.get(0);

                double latitude = address.getLatitude();
                double longitude = address.getLongitude();

                runOnUiThread(() -> {

                    btnFindNearbyDonors.setEnabled(true);

                    Location location = new Location("manual");

                    location.setLatitude(latitude);
                    location.setLongitude(longitude);

                    currentLocation = location;

                    openDonorMap(
                            latitude,
                            longitude,
                            bloodGroup
                    );
                });

            } catch (IOException | IllegalArgumentException e) {

                runOnUiThread(() -> {

                    btnFindNearbyDonors.setEnabled(true);

                    showMessage("Could not locate address.");
                });
            }

        }).start();
    }

    // ================= OPEN DONOR MAP =================

    private void openDonorMap(
            double latitude,
            double longitude,
            String bloodGroup) {

        if (userMobile == null || userMobile.trim().isEmpty()) {

            showMessage("Patient mobile number is missing.");
            return;
        }

        Intent intent = new Intent(
                NearbyDonorsActivity.this,
                DonorMapActivity.class
        );

        // Patient information
        intent.putExtra("mobile", userMobile);

        // Search coordinates
        intent.putExtra("search_lat", latitude);
        intent.putExtra("search_lng", longitude);

        // Search filters
        intent.putExtra("radius_km", selectedRadiusKm);
        intent.putExtra("blood_group", bloodGroup);

        startActivity(intent);
    }

    // ================= MESSAGES =================

    private void showMessage(String message) {

        if (tvSearchMessage != null) {

            tvSearchMessage.setText(message);

        } else {

            Toast.makeText(
                    this,
                    message,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // ================= PERMISSION RESULT =================

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode != LOCATION_PERMISSION_REQUEST) {
            return;
        }

        boolean locationGranted = false;

        for (int result : grantResults) {

            if (result == PackageManager.PERMISSION_GRANTED) {
                locationGranted = true;
                break;
            }
        }

        if (locationGranted) {

            requestCurrentLocation();

        } else {

            btnUseLocation.setEnabled(true);

            showMessage(
                    "Location permission denied. Enter an address manually or enable permission in Settings."
            );
        }
    }

    @Override
    protected void onPause() {
        stopLocationUpdates();
        super.onPause();
    }
}
