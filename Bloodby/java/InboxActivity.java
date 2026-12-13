package com.example.bloodby;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.ComponentActivity;

public class InboxActivity extends ComponentActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.inbox);

        // Back button
        View btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(view -> {
            finish();
        });

        // Open Rahul's chat
        View conversationRahul = findViewById(R.id.conversationRahul);

        conversationRahul.setOnClickListener(view -> {
            Intent intent = new Intent(
                    InboxActivity.this,
                    ChatActivity.class
            );

            startActivity(intent);
        });
    }
}