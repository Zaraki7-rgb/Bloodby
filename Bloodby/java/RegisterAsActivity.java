package com.example.bloodby;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.ComponentActivity;

public class RegisterAsActivity extends ComponentActivity {

    private String selectedRole = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.register_user_admin);

        View btnBack = findViewById(R.id.btnBack);
        View cardUser = findViewById(R.id.cardUser);
        View cardAdmin = findViewById(R.id.cardAdmin);
        View btnContinue = findViewById(R.id.btnContinue);


        // ================= BACK =================

        btnBack.setOnClickListener(view -> finish());


        // ================= DONOR / PATIENT =================

        cardUser.setOnClickListener(view -> {

            selectedRole = "User";

            cardUser.setAlpha(1.0f);
            cardAdmin.setAlpha(0.6f);
        });


        // ================= ADMIN =================

        cardAdmin.setOnClickListener(view -> {

            selectedRole = "Admin";

            cardAdmin.setAlpha(1.0f);
            cardUser.setAlpha(0.6f);
        });


        // ================= CONTINUE =================

        btnContinue.setOnClickListener(view -> {

            if (selectedRole.equals("User")) {

                Intent intent = new Intent(
                        RegisterAsActivity.this,
                        SigninActivity.class
                );

                startActivity(intent);

            } else if (selectedRole.equals("Admin")) {

                Intent intent = new Intent(
                        RegisterAsActivity.this,
                        AdminLoginActivity.class
                );

                startActivity(intent);
            }
        });
    }
}