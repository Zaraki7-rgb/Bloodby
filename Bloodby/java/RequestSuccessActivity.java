
package com.example.bloodby;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

public class RequestSuccessActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.request_success);

        AppCompatButton btnGoActivity =
                findViewById(R.id.btnGoActivity);

        btnGoActivity.setOnClickListener(v -> {
            Intent intent = new Intent(
                    RequestSuccessActivity.this,
                    ActivityActivity.class
            );

            intent.putExtra(
                    "mobile",
                    getIntent().getStringExtra("mobile")
            );

            startActivity(intent);
            finish();
        });
    }
}
