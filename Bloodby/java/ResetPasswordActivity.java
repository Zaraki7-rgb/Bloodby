package com.example.bloodby;

import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;
import android.text.method.PasswordTransformationMethod;
import android.text.method.HideReturnsTransformationMethod;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;

public class ResetPasswordActivity extends AppCompatActivity {
    private EditText etPassword, etConfirmPassword;
    private Button btnResetPassword;
    private ImageButton btnShowPassword, btnShowConfirmPassword;
    private String gmail, resetToken;
    private boolean passwordVisible = false, confirmVisible = false;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState); setContentView(R.layout.reset_password);
        gmail = getIntent().getStringExtra("gmail"); resetToken = getIntent().getStringExtra("reset_token");
        if (gmail == null || resetToken == null || resetToken.isEmpty()) {
            Toast.makeText(this, "Password reset session is invalid. Start again.", Toast.LENGTH_LONG).show(); finish(); return;
        }
        etPassword = findViewById(R.id.etPassword); etConfirmPassword = findViewById(R.id.etConfirmPassword);
        btnResetPassword = findViewById(R.id.btnResetPassword);
        btnShowPassword = findViewById(R.id.btnShowPassword); btnShowConfirmPassword = findViewById(R.id.btnShowConfirmPassword);
        ImageButton btnBack = findViewById(R.id.btnBack); btnBack.setOnClickListener(v -> finish());
        btnShowPassword.setOnClickListener(v -> togglePassword(false));
        btnShowConfirmPassword.setOnClickListener(v -> togglePassword(true));
        btnResetPassword.setOnClickListener(v -> resetPassword());
    }

    private void togglePassword(boolean confirm) {
        EditText field = confirm ? etConfirmPassword : etPassword;
        boolean visible = confirm ? !confirmVisible : !passwordVisible;
        field.setTransformationMethod(visible ? HideReturnsTransformationMethod.getInstance() : PasswordTransformationMethod.getInstance());
        field.setSelection(field.getText().length());
        if (confirm) { confirmVisible = visible; btnShowConfirmPassword.setImageResource(visible ? R.drawable.password_visibillity_off : R.drawable.password_visibility); }
        else { passwordVisible = visible; btnShowPassword.setImageResource(visible ? R.drawable.password_visibillity_off : R.drawable.password_visibility); }
    }

    private void resetPassword() {
        String password = etPassword.getText().toString();
        String confirm = etConfirmPassword.getText().toString();
        if (password.length() < 6) { etPassword.setError("Password must contain at least 6 characters"); etPassword.requestFocus(); return; }
        if (!password.equals(confirm)) { etConfirmPassword.setError("Passwords do not match"); etConfirmPassword.requestFocus(); return; }
        btnResetPassword.setEnabled(false); btnResetPassword.setText("Updating...");
        new AsyncTask<Void, Void, JSONObject>() {
            @Override protected JSONObject doInBackground(Void... unused) {
                try { JSONObject body = new JSONObject(); body.put("gmail", gmail); body.put("reset_token", resetToken);
                    body.put("new_password", password); body.put("confirm_password", confirm);
                    return RecoveryApi.post(ApiConfig.FORGOT_PASSWORD_RESET, body);
                } catch (Exception e) { return null; }
            }
            @Override protected void onPostExecute(JSONObject result) {
                btnResetPassword.setEnabled(true); btnResetPassword.setText("Reset Password");
                if (result == null) { Toast.makeText(ResetPasswordActivity.this, "Network error. Please try again.", Toast.LENGTH_LONG).show(); return; }
                String message = result.optString("message", "Password reset failed");
                Toast.makeText(ResetPasswordActivity.this, message, Toast.LENGTH_LONG).show();
                if (result.optBoolean("success", false)) {
                    Intent intent = new Intent(ResetPasswordActivity.this, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent); finish();
                }
            }
        }.execute();
    }
}
