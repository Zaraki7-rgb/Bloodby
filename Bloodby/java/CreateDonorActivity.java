package com.example.bloodby;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.ComponentActivity;

public class
CreateDonorActivity extends ComponentActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.create_donor_blood);


        // ================= BACK BUTTON =================

        ImageView btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(view -> {
            finish();
        });


        // ================= CONTINUE BUTTON =================

        TextView btnContinue = findViewById(R.id.btnContinue);

        btnContinue.setOnClickListener(view -> {

            // We will add donor registration/database
            // functionality here later.

        });
    }
}