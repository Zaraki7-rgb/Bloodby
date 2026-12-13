package com.example.bloodby;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.ComponentActivity;

public class SearchActivity extends ComponentActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Get the logged-in user's mobile number, if available.
        String userMobile = getIntent().getStringExtra("mobile");

        // Open Nearby Donors directly.
        Intent intent = new Intent(
                SearchActivity.this,
                NearbyDonorsActivity.class
        );

        if (userMobile != null) {
            intent.putExtra("mobile", userMobile);
        }

        startActivity(intent);
        finish();
    }
}