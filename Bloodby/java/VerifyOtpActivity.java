package com.example.bloodby;

import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;

public class VerifyOtpActivity extends AppCompatActivity {
    private String gmail;
    private EditText etOtp;
    private Button btnVerifyOtp;
    private TextView tvResendOtp;
    private boolean requestRunning = false;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState); setContentView(R.layout.verify_otp);
        gmail = getIntent().getStringExtra("gmail");
        if (TextUtils.isEmpty(gmail)) { Toast.makeText(this, "Gmail address missing", Toast.LENGTH_LONG).show(); finish(); return; }
        etOtp = findViewById(R.id.etOtp); btnVerifyOtp = findViewById(R.id.btnVerifyOtp);
        tvResendOtp = findViewById(R.id.tvResendOtp);
        TextView tvEmail = findViewById(R.id.tvEmail); tvEmail.setText(maskEmail(gmail));
        ImageButton btnBack = findViewById(R.id.btnBack); btnBack.setOnClickListener(v -> finish());
        btnVerifyOtp.setOnClickListener(v -> verifyOtp());
        tvResendOtp.setOnClickListener(v -> resendOtp());
    }

    private String maskEmail(String email) {
        int at = email.indexOf('@'); if (at <= 1) return email;
        return email.substring(0, 1) + "***" + email.substring(at);
    }

    private void verifyOtp() {
        String otp = etOtp.getText().toString().trim();
        if (!otp.matches("\\d{6}")) { etOtp.setError("Enter the 6-digit OTP"); etOtp.requestFocus(); return; }
        if (requestRunning) return; requestRunning = true; btnVerifyOtp.setEnabled(false); btnVerifyOtp.setText("Verifying...");
        new AsyncTask<Void, Void, JSONObject>() {
            @Override protected JSONObject doInBackground(Void... unused) {
                try { JSONObject body = new JSONObject(); body.put("gmail", gmail); body.put("otp", otp);
                    return RecoveryApi.post(ApiConfig.FORGOT_PASSWORD_VERIFY_OTP, body);
                } catch (Exception e) { return null; }
            }
            @Override protected void onPostExecute(JSONObject result) {
                requestRunning = false; btnVerifyOtp.setEnabled(true); btnVerifyOtp.setText("Verify OTP");
                if (result == null) { Toast.makeText(VerifyOtpActivity.this, "Network error. Please try again.", Toast.LENGTH_LONG).show(); return; }
                if (result.optBoolean("success", false)) {
                    String token = result.optString("reset_token", "");
                    if (token.isEmpty()) { Toast.makeText(VerifyOtpActivity.this, "Reset token missing", Toast.LENGTH_LONG).show(); return; }
                    Intent intent = new Intent(VerifyOtpActivity.this, ResetPasswordActivity.class);
                    intent.putExtra("gmail", gmail); intent.putExtra("reset_token", token);
                    startActivity(intent); finish();
                } else Toast.makeText(VerifyOtpActivity.this, result.optString("message", "OTP verification failed"), Toast.LENGTH_LONG).show();
            }
        }.execute();
    }

    private void resendOtp() {
        if (requestRunning) return; requestRunning = true; tvResendOtp.setEnabled(false); tvResendOtp.setText("Sending...");
        new AsyncTask<Void, Void, JSONObject>() {
            @Override protected JSONObject doInBackground(Void... unused) {
                try { JSONObject body = new JSONObject(); body.put("gmail", gmail);
                    return RecoveryApi.post(ApiConfig.FORGOT_PASSWORD_REQUEST_OTP, body);
                } catch (Exception e) { return null; }
            }
            @Override protected void onPostExecute(JSONObject result) {
                requestRunning = false; tvResendOtp.setEnabled(true); tvResendOtp.setText("Resend OTP");
                String message = result == null ? "Network error" : result.optString("message", "Request failed");
                Toast.makeText(VerifyOtpActivity.this, message, Toast.LENGTH_LONG).show();
            }
        }.execute();
    }
}
