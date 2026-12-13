
package com.example.bloodby;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AIAssistantActivity extends AppCompatActivity {

    private static final String TAG = "BloodByAI";

    private static final String API_URL = ApiConfig.CHAT;

    private ImageView btnBack;
    private ImageView imgAssistantIcon;
    private ImageView imgSafetyIcon;
    private ImageButton btnSend;

    private EditText etMessage;
    private ScrollView chatScroll;
    private LinearLayout chatContainer;
    private LinearLayout layoutQuickTopics;

    private Button btnBloodGroups;
    private Button btnEligibility;
    private Button btnPreparation;
    private Button btnAfterDonation;
    private Button btnSafety;

    private boolean welcomeShown = false;
    private boolean requestInProgress = false;

    private TextView loadingMessage;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_assistant);

        initializeViews();
        applyIconColors();
        setupListeners();
        setupTopicButtons();

        layoutQuickTopics.setVisibility(View.GONE);
    }

    private void initializeViews() {
        btnBack = findViewById(R.id.btnBack);
        imgAssistantIcon = findViewById(R.id.imgAssistantIcon);
        imgSafetyIcon = findViewById(R.id.imgSafetyIcon);
        btnSend = findViewById(R.id.btnSend);

        etMessage = findViewById(R.id.etMessage);
        chatScroll = findViewById(R.id.chatScroll);
        chatContainer = findViewById(R.id.chatContainer);
        layoutQuickTopics = findViewById(R.id.layoutQuickTopics);

        btnBloodGroups = findViewById(R.id.btnBloodGroups);
        btnEligibility = findViewById(R.id.btnEligibility);
        btnPreparation = findViewById(R.id.btnPreparation);
        btnAfterDonation = findViewById(R.id.btnAfterDonation);
        btnSafety = findViewById(R.id.btnSafety);
    }

    private void applyIconColors() {
        btnBack.setColorFilter(
                Color.rgb(183, 28, 28),
                PorterDuff.Mode.SRC_IN
        );

        imgAssistantIcon.setColorFilter(
                Color.WHITE,
                PorterDuff.Mode.SRC_IN
        );

        imgSafetyIcon.setColorFilter(
                Color.rgb(183, 28, 28),
                PorterDuff.Mode.SRC_IN
        );

        btnSend.setColorFilter(
                Color.WHITE,
                PorterDuff.Mode.SRC_IN
        );
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnSend.setOnClickListener(v -> sendMessage());

        etMessage.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessage();
                return true;
            }
            return false;
        });
    }

    private void setupTopicButtons() {
        btnBloodGroups.setOnClickListener(v ->
                askTopic(
                        "Blood Groups",
                        "Explain the A, B, AB and O blood groups, " +
                                "including Rh-positive and Rh-negative types."
                )
        );

        btnEligibility.setOnClickListener(v ->
                askTopic(
                        "Eligibility",
                        "Explain the general eligibility requirements " +
                                "for donating blood. Medical staff must confirm " +
                                "a person's eligibility."
                )
        );

        btnPreparation.setOnClickListener(v ->
                askTopic(
                        "Preparation",
                        "How should someone prepare before donating blood?"
                )
        );

        btnAfterDonation.setOnClickListener(v ->
                askTopic(
                        "After Donation",
                        "What should a person do after donating blood?"
                )
        );

        btnSafety.setOnClickListener(v ->
                askTopic(
                        "Safety",
                        "Explain blood donation safety, common side effects " +
                                "and when someone should seek medical help."
                )
        );
    }

    private boolean isGreeting(String message) {
        String text = message.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z\\s]", "")
                .trim();

        return text.matches(
                "^(hi+|hello+|hey+)(\\s+there)?$"
        );
    }

    private void showWelcomeMessage() {
        if (welcomeShown) {
            return;
        }

        welcomeShown = true;

        addMessage(
                "Hello! 👋 I'm BloodBy, your blood donation assistant.",
                false
        );

        addMessage(
                "How can I help you today? Choose a topic below " +
                        "or type your own question.",
                false
        );

        layoutQuickTopics.setVisibility(View.VISIBLE);
        layoutQuickTopics.bringToFront();

        scrollToBottom();
    }

    private void sendMessage() {
        if (requestInProgress) {
            Toast.makeText(
                    this,
                    "Please wait for the current response.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String message = etMessage.getText()
                .toString()
                .trim();

        if (TextUtils.isEmpty(message)) {
            return;
        }

        etMessage.setText("");
        hideKeyboard();

        addMessage(message, true);

        if (isGreeting(message)) {
            showWelcomeMessage();
            return;
        }

        sendToGemini(message);
    }

    private void askTopic(String label, String question) {
        if (requestInProgress) {
            return;
        }

        if (!welcomeShown) {
            showWelcomeMessage();
        }

        addMessage(label, true);
        sendToGemini(question);
    }

    private void sendToGemini(String message) {

        requestInProgress = true;
        setControlsEnabled(false);

        loadingMessage = addMessage(
                "BloodBy is thinking...",
                false
        );

        executor.execute(() -> {

            HttpURLConnection connection = null;

            try {
                Log.d(TAG, "Connecting to: " + API_URL);

                URL url = new URL(API_URL);

                connection = (HttpURLConnection)
                        url.openConnection();

                connection.setRequestMethod("POST");

                connection.setConnectTimeout(30000);
                connection.setReadTimeout(120000);

                connection.setDoInput(true);
                connection.setDoOutput(true);

                connection.setUseCaches(false);

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                );

                connection.setRequestProperty(
                        "Accept",
                        "application/json"
                );

                JSONObject request = new JSONObject();
                request.put("message", message);

                byte[] body = request.toString()
                        .getBytes(StandardCharsets.UTF_8);

                try (OutputStream output =
                             connection.getOutputStream()) {

                    output.write(body);
                    output.flush();
                }

                int status = connection.getResponseCode();

                Log.d(TAG, "HTTP status: " + status);

                InputStream stream =
                        status >= 200 && status < 300
                                ? connection.getInputStream()
                                : connection.getErrorStream();

                StringBuilder responseBuilder =
                        new StringBuilder();

                if (stream != null) {
                    try (BufferedReader reader =
                                 new BufferedReader(
                                         new InputStreamReader(
                                                 stream,
                                                 StandardCharsets.UTF_8
                                         ))) {

                        String line;

                        while ((line = reader.readLine()) != null) {
                            responseBuilder.append(line);
                        }
                    }
                }

                String responseText =
                        responseBuilder.toString();

                Log.d(TAG, "Server response: " + responseText);

                if (status < 200 || status >= 300) {

                    String errorMessage =
                            "BloodBy AI is temporarily unavailable. " +
                                    "Please try again.";

                    try {
                        JSONObject errorJson =
                                new JSONObject(responseText);

                        if (errorJson.has("error")) {

                            Object errorValue =
                                    errorJson.opt("error");

                            if (errorValue instanceof String) {
                                errorMessage = (String) errorValue;

                            } else if (errorValue instanceof JSONObject) {

                                errorMessage =
                                        ((JSONObject) errorValue)
                                                .optString(
                                                        "message",
                                                        errorMessage
                                                );
                            }
                        }

                    } catch (Exception ignored) {
                        Log.e(TAG, "Could not parse error response", ignored);
                    }

                    throw new Exception(errorMessage);
                }

                JSONObject json =
                        new JSONObject(responseText);

                String reply = json.optString("reply", "");

                if (TextUtils.isEmpty(reply)) {
                    reply = json.optString("response", "");
                }

                if (TextUtils.isEmpty(reply)) {
                    reply = json.optString("output_text", "");
                }

                if (TextUtils.isEmpty(reply)) {
                    throw new Exception(
                            "The AI returned an empty response."
                    );
                }

                String finalReply = reply;

                runOnUiThread(() -> {
                    removeLoadingMessage();
                    addMessage(finalReply, false);
                    finishRequest();
                });

            } catch (SocketTimeoutException e) {

                Log.e(TAG, "Socket timeout", e);

                runOnUiThread(() -> {
                    removeLoadingMessage();

                    addMessage(
                            "The AI request timed out. " +
                                    "Please try again.",
                            false
                    );

                    finishRequest();
                });

            } catch (Exception e) {

                Log.e(TAG, "Chat request failed", e);

                String error = e.getMessage();

                if (TextUtils.isEmpty(error)) {
                    error = "Unable to connect to BloodBy AI. " +
                            "Check your internet connection.";
                }

                String finalError = error;

                runOnUiThread(() -> {
                    removeLoadingMessage();

                    addMessage(
                            "Sorry, I couldn't answer right now.\n\n" +
                                    finalError,
                            false
                    );

                    finishRequest();
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    private void finishRequest() {
        requestInProgress = false;
        setControlsEnabled(true);
        scrollToBottom();
    }

    private void setControlsEnabled(boolean enabled) {

        btnSend.setEnabled(enabled);
        etMessage.setEnabled(enabled);

        btnBloodGroups.setEnabled(enabled);
        btnEligibility.setEnabled(enabled);
        btnPreparation.setEnabled(enabled);
        btnAfterDonation.setEnabled(enabled);
        btnSafety.setEnabled(enabled);

        btnSend.setAlpha(enabled ? 1.0f : 0.5f);
    }

    private TextView addMessage(
            String message,
            boolean isUser
    ) {

        LinearLayout row = new LinearLayout(this);

        row.setLayoutParams(
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                )
        );

        row.setOrientation(LinearLayout.HORIZONTAL);

        row.setGravity(
                isUser ? Gravity.END : Gravity.START
        );

        TextView bubble = new TextView(this);

        bubble.setText(message);
        bubble.setTextSize(14);

        bubble.setTextColor(
                isUser
                        ? Color.WHITE
                        : Color.rgb(32, 33, 36)
        );

        bubble.setTextIsSelectable(true);
        bubble.setLineSpacing(2f, 1.05f);

        bubble.setPadding(
                dp(14),
                dp(11),
                dp(14),
                dp(11)
        );

        GradientDrawable background =
                new GradientDrawable();

        background.setCornerRadius(dp(16));

        if (isUser) {

            background.setColor(
                    Color.rgb(183, 28, 28)
            );

        } else {

            background.setColor(Color.WHITE);

            background.setStroke(
                    dp(1),
                    Color.rgb(235, 236, 240)
            );
        }

        bubble.setBackground(background);

        int screenWidth = getResources()
                .getDisplayMetrics().widthPixels;

        bubble.setMaxWidth((int) (screenWidth * 0.78f));

        LinearLayout.LayoutParams bubbleParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        bubbleParams.setMargins(
                isUser ? dp(45) : 0,
                dp(4),
                isUser ? 0 : dp(45),
                dp(4)
        );

        row.addView(bubble, bubbleParams);

        chatContainer.addView(row);

        scrollToBottom();

        return bubble;
    }

    private void removeLoadingMessage() {

        if (loadingMessage == null) {
            return;
        }

        if (loadingMessage.getParent() instanceof LinearLayout) {

            LinearLayout row =
                    (LinearLayout) loadingMessage.getParent();

            chatContainer.removeView(row);
        }

        loadingMessage = null;
    }

    private int dp(float value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics().density + 0.5f
        );
    }

    private void scrollToBottom() {

        chatScroll.post(
                () -> chatScroll.fullScroll(
                        ScrollView.FOCUS_DOWN
                )
        );
    }

    private void hideKeyboard() {

        InputMethodManager imm =
                (InputMethodManager) getSystemService(
                        Context.INPUT_METHOD_SERVICE
                );

        if (imm != null) {

            imm.hideSoftInputFromWindow(
                    etMessage.getWindowToken(),
                    0
            );
        }
    }

    @Override
    protected void onDestroy() {

        executor.shutdownNow();

        super.onDestroy();
    }
}
