
package com.example.bloodby;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Locale;

public class ManageUsersActivity extends AppCompatActivity {

    private ListView usersList;
    private TextView userCount, emptyUsers;
    private ProgressBar usersProgress;
    private EditText searchUsers;

    private final ArrayList<User> allUsers = new ArrayList<>();
    private final ArrayList<User> filteredUsers = new ArrayList<>();

    private static final String BASE_URL =
            "https://bloodby-backend.onrender.com/api/admin/users";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_users);

        usersList = findViewById(R.id.usersList);
        userCount = findViewById(R.id.userCount);
        emptyUsers = findViewById(R.id.emptyUsers);
        usersProgress = findViewById(R.id.usersProgress);
        searchUsers = findViewById(R.id.searchUsers);

        searchUsers.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                filterUsers(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        loadUsers();
    }

    private void loadUsers() {
        usersProgress.setVisibility(View.VISIBLE);
        emptyUsers.setVisibility(View.GONE);

        new Thread(() -> {
            HttpURLConnection connection = null;

            try {
                connection = (HttpURLConnection)
                        new URL(BASE_URL).openConnection();

                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);

                int code = connection.getResponseCode();

                InputStream stream = code >= 200 && code < 300
                        ? connection.getInputStream()
                        : connection.getErrorStream();

                String response = readResponse(stream);
                JSONObject json = new JSONObject(response);

                if (code != 200 || !json.optBoolean("success")) {
                    throw new Exception(json.optString(
                            "message", "Unable to load users"));
                }

                JSONArray users = json.getJSONArray("users");
                ArrayList<User> result = new ArrayList<>();

                for (int i = 0; i < users.length(); i++) {
                    JSONObject obj = users.getJSONObject(i);

                    User user = new User();
                    user.name = obj.optString("username", "N/A");
                    user.mobile = obj.optString("mobile", "");
                    user.email = obj.optString("gmail", "N/A");
                    user.blood = obj.optString("blood_group", "N/A");
                    user.state = obj.optString("state", "N/A");
                    user.district = obj.optString("district", "N/A");
                    user.pincode = obj.optString("pincode", "N/A");
                    user.online = obj.optInt("is_online", 0) == 1;

                    result.add(user);
                }

                runOnUiThread(() -> {
                    allUsers.clear();
                    allUsers.addAll(result);
                    filterUsers(searchUsers.getText().toString());
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(this,
                                "Loading failed: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());

            } finally {
                if (connection != null) connection.disconnect();

                runOnUiThread(() ->
                        usersProgress.setVisibility(View.GONE));
            }
        }).start();
    }

    private void filterUsers(String query) {
        filteredUsers.clear();

        String search = query.toLowerCase(Locale.ROOT).trim();

        for (User user : allUsers) {
            String searchable = (
                    user.name + " " +
                            user.mobile + " " +
                            user.email
            ).toLowerCase(Locale.ROOT);

            if (searchable.contains(search)) {
                filteredUsers.add(user);
            }
        }

        userCount.setText("Showing " + filteredUsers.size()
                + " of " + allUsers.size() + " users");

        showUsers();
    }

    private void showUsers() {
        if (filteredUsers.isEmpty()) {
            usersList.setAdapter(null);
            emptyUsers.setText(allUsers.isEmpty()
                    ? "No registered users found."
                    : "No matching users found.");
            emptyUsers.setVisibility(View.VISIBLE);
            return;
        }

        emptyUsers.setVisibility(View.GONE);

        UserAdapter adapter = new UserAdapter();
        usersList.setAdapter(adapter);
    }

    private class UserAdapter extends ArrayAdapter<User> {

        UserAdapter() {
            super(ManageUsersActivity.this, 0, filteredUsers);
        }

        @Override
        public View getView(int position, View convertView,
                            android.view.ViewGroup parent) {

            View row = convertView;

            if (row == null) {
                row = LayoutInflater.from(ManageUsersActivity.this)
                        .inflate(R.layout.item_admin_user, parent, false);
            }

            User user = getItem(position);

            TextView details = row.findViewById(R.id.txtUserDetails);
            Button deleteButton = row.findViewById(R.id.btnDeleteUser);

            String text =
                    "Name: " + user.name +
                            "\nMobile: " + user.mobile +
                            "\nEmail: " + user.email +
                            "\nBlood Group: " + user.blood +
                            "\nLocation: " + user.district + ", " + user.state +
                            "\nPincode: " + user.pincode +
                            "\nStatus: " + (user.online ? "Online" : "Offline");

            details.setText(text);

            deleteButton.setOnClickListener(v ->
                    confirmDelete(user));

            return row;
        }
    }

    private void confirmDelete(User user) {
        new AlertDialog.Builder(this)
                .setTitle("Delete User?")
                .setMessage("Are you sure you want to delete "
                        + user.name + " (" + user.mobile + ")?"
                        + "\n\nThis action cannot be undone.")
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .setPositiveButton("Continue", (dialog, which) ->
                        askAdminCredentials(user))
                .show();
    }

    private void askAdminCredentials(User user) {
        LinearLayoutHolder holder = new LinearLayoutHolder(this);

        EditText emailInput = new EditText(this);
        emailInput.setHint("Admin email");
        emailInput.setSingleLine(true);
        emailInput.setInputType(
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);

        EditText passwordInput = new EditText(this);
        passwordInput.setHint("Admin password");
        passwordInput.setSingleLine(true);
        passwordInput.setInputType(
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_VARIATION_PASSWORD);

        holder.add(emailInput);
        holder.add(passwordInput);

        new AlertDialog.Builder(this)
                .setTitle("Verify Admin")
                .setMessage("Enter your admin login credentials to continue.")
                .setView(holder.view)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    String email = emailInput.getText().toString().trim();
                    String password = passwordInput.getText().toString();

                    if (email.isEmpty() || password.isEmpty()) {
                        Toast.makeText(this,
                                "Enter admin email and password",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    deleteUser(user, email, password);
                })
                .show();
    }

    private void deleteUser(User user, String email, String password) {
        usersProgress.setVisibility(View.VISIBLE);

        new Thread(() -> {
            HttpURLConnection connection = null;

            try {
                connection = (HttpURLConnection)
                        new URL(BASE_URL + "/delete").openConnection();

                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setRequestProperty(
                        "Content-Type", "application/json; charset=UTF-8");

                JSONObject body = new JSONObject();
                body.put("mobile", user.mobile);
                body.put("email", email);
                body.put("password", password);

                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body.toString().getBytes(
                            StandardCharsets.UTF_8));
                }

                int code = connection.getResponseCode();

                InputStream stream = code >= 200 && code < 300
                        ? connection.getInputStream()
                        : connection.getErrorStream();

                JSONObject response =
                        new JSONObject(readResponse(stream));

                runOnUiThread(() -> {
                    if (code == 200 &&
                            response.optBoolean("success")) {

                        Toast.makeText(this,
                                "User deleted successfully",
                                Toast.LENGTH_SHORT).show();

                        loadUsers();

                    } else {
                        Toast.makeText(this,
                                response.optString(
                                        "message", "Delete failed"),
                                Toast.LENGTH_LONG).show();
                    }
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(this,
                                "Delete error: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());

            } finally {
                if (connection != null) connection.disconnect();

                runOnUiThread(() ->
                        usersProgress.setVisibility(View.GONE));
            }
        }).start();
    }

    private String readResponse(InputStream stream) throws Exception {
        if (stream == null) return "{}";

        StringBuilder result = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                result.append(line);
            }
        }

        return result.toString();
    }

    private static class User {
        String name, mobile, email, blood;
        String state, district, pincode;
        boolean online;
    }

    private static class LinearLayoutHolder {
        android.widget.LinearLayout view;

        LinearLayoutHolder(android.content.Context context) {
            view = new android.widget.LinearLayout(context);
            view.setOrientation(android.widget.LinearLayout.VERTICAL);
            view.setPadding(40, 10, 40, 10);
        }

        void add(EditText input) {
            view.addView(input);
        }
    }
}
