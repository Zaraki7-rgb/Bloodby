package com.example.bloodby;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.google.firebase.messaging.FirebaseMessaging;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FcmTokenManager {

    private static final String TAG = "FcmTokenManager";
    private static final String PREFS_NAME = "BloodByPrefs";
    private static final String BASE_URL = "https://bloodby-backend.onrender.com";

    private static final ExecutorService executor = Executors.newCachedThreadPool();

    public static void registerToken(Context context, String mobile) {
        if (mobile == null || mobile.trim().isEmpty()) {
            return;
        }

        Context appContext = context.getApplicationContext();
        String cleanMobile = mobile.trim();

        SharedPreferences prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString("mobile", cleanMobile).apply();

        FirebaseMessaging.getInstance().getToken()
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        Log.w(TAG, "Fetching FCM token failed", task.getException());
                        return;
                    }
                    String token = task.getResult();
                    Log.d(TAG, "FCM token: " + token);
                    sendTokenToBackend(appContext, cleanMobile, token);
                });
    }

    public static void sendTokenToBackend(Context context, String mobile, String token) {
        if (mobile == null || mobile.trim().isEmpty() || token == null || token.trim().isEmpty()) {
            return;
        }

        Context appContext = context.getApplicationContext();
        String cleanMobile = mobile.trim();
        String cleanToken = token.trim();

        SharedPreferences prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putString("mobile", cleanMobile)
                .putString("fcm_token", cleanToken)
                .apply();

        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(BASE_URL + "/api/users/fcm-token");
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(20000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json");
                connection.setRequestProperty("Accept", "application/json");

                JSONObject body = new JSONObject();
                body.put("mobile", cleanMobile);
                body.put("fcmToken", cleanToken);

                try (OutputStream os = connection.getOutputStream()) {
                    os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                    os.flush();
                }

                int code = connection.getResponseCode();
                Log.d(TAG, "POST /api/users/fcm-token status: " + code);
            } catch (Exception e) {
                Log.e(TAG, "Error syncing FCM token", e);
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }
}