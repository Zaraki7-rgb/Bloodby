package com.example.bloodby;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

import java.sql.Connection;
import java.sql.ResultSet;

public class MainActivity extends ComponentActivity {

    public static final String CHANNEL_URGENT_REQUESTS = "urgent_blood_requests";

    ConnectionActivity connectionActivity;
    Connection con;
    ResultSet rs;
    String name, str;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    // User granted notification permission on Android 13+
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.onboarding1);

        createUrgentRequestChannel();
        requestNotificationPermissionIfNeeded();

        // NEXT
        TextView btnNext = findViewById(R.id.btnNext);
        btnNext.setOnClickListener(view -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    Onboarding02Activity.class
            );
            startActivity(intent);
        });

        // SKIP
        TextView tvSkip = findViewById(R.id.tvSkip);
        tvSkip.setOnClickListener(view -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    LoginActivity.class
            );
            startActivity(intent);
        });
    }

    private void createUrgentRequestChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_URGENT_REQUESTS,
                    "Urgent Blood Requests",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Immediate alerts when a matching blood group is needed nearby");
            channel.enableVibration(true);

            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }
}