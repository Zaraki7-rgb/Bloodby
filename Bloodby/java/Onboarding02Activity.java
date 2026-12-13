package com.example.bloodby;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.ComponentActivity;

import com.google.android.material.button.MaterialButton;

public class Onboarding02Activity extends ComponentActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.onboarding02);

        // NEXT BUTTON
        MaterialButton btnNext = findViewById(R.id.btnNext);

        btnNext.setOnClickListener(view -> {
            Intent intent = new Intent(
                    Onboarding02Activity.this,
                    Onboarding3Activity.class
            );

            startActivity(intent);
        });

        // SKIP
        TextView tvSkip = findViewById(R.id.tvSkip);

        tvSkip.setOnClickListener(view -> {
            Intent intent = new Intent(
                    Onboarding02Activity.this,
                    LoginActivity.class
            );

            startActivity(intent);
        });
    }
}