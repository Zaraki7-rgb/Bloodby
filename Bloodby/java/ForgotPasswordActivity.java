package com.example.bloodby;

import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;

public class ForgotPasswordActivity extends AppCompatActivity {
    private EditText etGmail;
    private Button btnSendOtp;
    private String gmail;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.forgot_password);
        etGmail = findViewById(R.id.etGmail);
        btnSendOtp = findViewById(R.id.btnSendOtp);
        ImageButton btnBack = findViewById(R.id.btnBack);
        TextView tvLogin = findViewById(R.id.tvLogin);
        btnBack.setOnClickListener(v -> finish());
        tvLogin.setOnClickListener(v -> {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent); finish();
        });
        btnSendOtp.setOnClickListener(v -> requestOtp());
    }

    private void requestOtp() {
        gmail = etGmail.getText().toString().trim().toLowerCase();
        if (gmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(gmail).matches()) {
            etGmail.setError("Enter a valid Gmail address"); etGmail.requestFocus(); return;
        }
        if (!gmail.endsWith("@gmail.com")) {
            etGmail.setError("Please enter your Gmail address"); etGmail.requestFocus(); return;
        }
        btnSendOtp.setEnabled(false); btnSendOtp.setText("Sending...");
        new AsyncTask<Void, Void, JSONObject>() {
            @Override protected JSONObject doInBackground(Void... unused) {
                try { JSONObject body = new JSONObject(); body.put("gmail", gmail);
                    return RecoveryApi.post(ApiConfig.FORGOT_PASSWORD_REQUEST_OTP, body);
                } catch (Exception e) { return null; }
            }
            @Override protected void onPostExecute(JSONObject result) {
                btnSendOtp.setEnabled(true); btnSendOtp.setText("Send OTP");
                if (result == null) { Toast.makeText(ForgotPasswordActivity.this, "Network error. Please try again.", Toast.LENGTH_LONG).show(); return; }
                boolean success = result.optBoolean("success", false);
                String message = result.optString("message", "Request failed");
                Toast.makeText(ForgotPasswordActivity.this, message, Toast.LENGTH_LONG).show();
                if (success) {
                    Intent intent = new Intent(ForgotPasswordActivity.this, VerifyOtpActivity.class);
                    intent.putExtra("gmail", gmail); startActivity(intent);
                }
            }
        }.execute();
    }
}
