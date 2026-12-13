package com.example.bloodby;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.ComponentActivity;

public class Onboarding3Activity extends ComponentActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.onboarding3);

        // GET STARTED
        View btnGetStarted = findViewById(R.id.btnGetStarted);

        btnGetStarted.setOnClickListener(view -> {
            Intent intent = new Intent(
                    Onboarding3Activity.this,
                    LoginActivity.class
            );

            startActivity(intent);
        });

        // SKIP
        TextView tvSkip = findViewById(R.id.tvSkip);

        tvSkip.setOnClickListener(view -> {
            Intent intent = new Intent(
                    Onboarding3Activity.this,
                    LoginActivity.class
            );

            startActivity(intent);
        });
    }
}