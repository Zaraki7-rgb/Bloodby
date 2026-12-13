
package com.example.bloodby;

import android.content.Intent;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MeetingLocationPickerActivity extends AppCompatActivity
        implements OnMapReadyCallback {

    private GoogleMap googleMap;

    private EditText etSearchLocation;
    private Button btnSearchLocation;
    private Button btnConfirmLocation;
    private TextView tvSelectedAddress;

    private LatLng selectedLocation;
    private Marker selectedMarker;

    private String selectedAddress = "";

    private int requestId;

    private boolean addressReady = false;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_meeting_location_picker);

        etSearchLocation = findViewById(R.id.etSearchLocation);
        btnSearchLocation = findViewById(R.id.btnSearchLocation);
        btnConfirmLocation = findViewById(R.id.btnConfirmLocation);
        tvSelectedAddress = findViewById(R.id.tvSelectedAddress);

        requestId = getIntent().getIntExtra("request_id", -1);

        if (requestId == -1) {
            Toast.makeText(
                    this,
                    "Invalid request.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        btnConfirmLocation.setEnabled(false);

        SupportMapFragment mapFragment =
                (SupportMapFragment) getSupportFragmentManager()
                        .findFragmentById(R.id.meetingMap);

        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        btnSearchLocation.setOnClickListener(v ->
                searchLocation()
        );

        btnConfirmLocation.setOnClickListener(v ->
                confirmLocation()
        );
    }

    // =====================================
    // GOOGLE MAP READY
    // =====================================

    @Override
    public void onMapReady(@NonNull GoogleMap map) {

        googleMap = map;

        // Initial map position: Shillong
        LatLng shillong = new LatLng(25.5788, 91.8933);

        googleMap.moveCamera(
                CameraUpdateFactory.newLatLngZoom(
                        shillong, 12f
                )
        );

        // Select exact meeting point by tapping the map
        googleMap.setOnMapClickListener(latLng -> {

            selectedLocation = latLng;

            addressReady = false;
            btnConfirmLocation.setEnabled(false);

            if (selectedMarker != null) {
                selectedMarker.remove();
            }

            selectedMarker = googleMap.addMarker(
                    new MarkerOptions()
                            .position(latLng)
                            .title("Meeting Location")
            );

            if (selectedMarker != null) {
                selectedMarker.showInfoWindow();
            }

            tvSelectedAddress.setText(
                    "Getting selected location address..."
            );

            getAddressFromLocation(latLng);
        });
    }

    // =====================================
    // SEARCH LOCATION
    // =====================================

    private void searchLocation() {

        String searchText =
                etSearchLocation.getText().toString().trim();

        if (searchText.isEmpty()) {

            etSearchLocation.setError(
                    "Enter a place or address"
            );

            return;
        }

        if (googleMap == null) {
            Toast.makeText(
                    this,
                    "Map is still loading. Please wait.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        btnSearchLocation.setEnabled(false);
        btnSearchLocation.setText("Searching...");

        executor.execute(() -> {

            try {

                Geocoder geocoder = new Geocoder(
                        MeetingLocationPickerActivity.this,
                        Locale.getDefault()
                );

                List<Address> results =
                        geocoder.getFromLocationName(
                                searchText,
                                5
                        );

                runOnUiThread(() -> {

                    btnSearchLocation.setEnabled(true);
                    btnSearchLocation.setText("Search");

                    if (results == null || results.isEmpty()) {

                        Toast.makeText(
                                this,
                                "Location not found. Try another name.",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    Address result = results.get(0);

                    LatLng searchedLocation = new LatLng(
                            result.getLatitude(),
                            result.getLongitude()
                    );

                    // Move map to searched place
                    googleMap.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(
                                    searchedLocation,
                                    16f
                            )
                    );

                    // Mark searched place
                    selectLocation(
                            searchedLocation,
                            getAddressLine(result, searchedLocation)
                    );
                });

            } catch (IOException | IllegalArgumentException e) {

                runOnUiThread(() -> {

                    btnSearchLocation.setEnabled(true);
                    btnSearchLocation.setText("Search");

                    Toast.makeText(
                            this,
                            "Search failed. Check your internet connection.",
                            Toast.LENGTH_LONG
                    ).show();
                });
            }
        });
    }

    // =====================================
    // SELECT LOCATION AND ADD MARKER
    // =====================================

    private void selectLocation(
            LatLng location,
            String address) {

        selectedLocation = location;

        selectedAddress = address;
        addressReady = true;

        if (selectedMarker != null) {
            selectedMarker.remove();
        }

        selectedMarker = googleMap.addMarker(
                new MarkerOptions()
                        .position(location)
                        .title("Meeting Location")
        );

        if (selectedMarker != null) {
            selectedMarker.showInfoWindow();
        }

        tvSelectedAddress.setText(
                "Selected Location:\n" + address
        );

        btnConfirmLocation.setEnabled(true);
    }

    // =====================================
    // GET ADDRESS FROM MAP COORDINATES
    // =====================================

    private void getAddressFromLocation(LatLng location) {

        executor.execute(() -> {

            String addressText;

            try {

                Geocoder geocoder = new Geocoder(
                        MeetingLocationPickerActivity.this,
                        Locale.getDefault()
                );

                List<Address> addresses =
                        geocoder.getFromLocation(
                                location.latitude,
                                location.longitude,
                                1
                        );

                if (addresses != null && !addresses.isEmpty()) {

                    addressText = getAddressLine(
                            addresses.get(0),
                            location
                    );

                } else {

                    addressText = coordinatesToString(location);
                }

            } catch (IOException | IllegalArgumentException e) {

                addressText = coordinatesToString(location);
            }

            final String finalAddress = addressText;

            runOnUiThread(() -> {

                // Ignore an old address lookup if another point
                // has already been selected.
                if (selectedLocation == null
                        || selectedLocation.latitude != location.latitude
                        || selectedLocation.longitude != location.longitude) {
                    return;
                }

                selectedAddress = finalAddress;
                addressReady = true;

                tvSelectedAddress.setText(
                        "Selected Location:\n" + selectedAddress
                );

                btnConfirmLocation.setEnabled(true);
            });
        });
    }

    // =====================================
    // FORMAT ADDRESS
    // =====================================

    private String getAddressLine(
            Address address,
            LatLng location) {

        String line = address.getAddressLine(0);

        if (line == null || line.trim().isEmpty()) {
            return coordinatesToString(location);
        }

        return line;
    }

    private String coordinatesToString(LatLng location) {

        return String.format(
                Locale.US,
                "%.6f, %.6f",
                location.latitude,
                location.longitude
        );
    }

    // =====================================
    // CONFIRM LOCATION
    // =====================================

    private void confirmLocation() {

        if (selectedLocation == null || !addressReady) {

            Toast.makeText(
                    this,
                    "Please select a location first.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        Intent result = new Intent();

        result.putExtra("request_id", requestId);

        result.putExtra(
                "latitude",
                selectedLocation.latitude
        );

        result.putExtra(
                "longitude",
                selectedLocation.longitude
        );

        result.putExtra(
                "address",
                selectedAddress
        );

        setResult(RESULT_OK, result);

        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
