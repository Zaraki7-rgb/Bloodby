package com.example.bloodby;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.ComponentActivity;

public class ChatActivity extends ComponentActivity {

    private EditText etMessage;
    private LinearLayout messageContainer;
    private ScrollView messageScroll;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.chat);

        // Views
        View btnBack = findViewById(R.id.btnBack);
        etMessage = findViewById(R.id.etMessage);
        ImageButton btnSend = findViewById(R.id.btnSend);

        messageContainer = findViewById(R.id.messageContainer);
        messageScroll = findViewById(R.id.messageScroll);

        // Back button
        btnBack.setOnClickListener(view -> {
            finish();
        });

        // Send message
        btnSend.setOnClickListener(view -> {

            String message = etMessage.getText().toString().trim();

            if (message.isEmpty()) {
                return;
            }

            addSentMessage(message);

            etMessage.setText("");

            messageScroll.post(() -> {
                messageScroll.fullScroll(View.FOCUS_DOWN);
            });
        });
    }

    private void addSentMessage(String message) {

        TextView textView = new TextView(this);

        textView.setText(message);
        textView.setTextColor(0xFFFFFFFF);
        textView.setTextSize(14);
        textView.setPadding(12, 10, 12, 10);
        textView.setBackgroundResource(R.drawable.chat_msg_sent);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.gravity = android.view.Gravity.END;
        params.topMargin = 12;

        textView.setLayoutParams(params);

        messageContainer.addView(textView);
    }
}