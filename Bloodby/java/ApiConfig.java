package com.example.bloodby;

public class ApiConfig {
    public static final String BASE_URL = "https://bloodby-backend.onrender.com";
    public static final String LOGIN = BASE_URL + "/api/login";
    public static final String REGISTER = BASE_URL + "/api/register";
    public static final String DONORS = BASE_URL + "/api/donors";
    public static final String REQUESTS = BASE_URL + "/api/requests";
    public static final String CHAT = BASE_URL + "/chat";
    public static final String DONOR_REQUESTS = BASE_URL + "/api/donor-requests";
    public static final String DONOR_STATUS = BASE_URL + "/api/profile/donor-status";
    public static final String PROFILE = BASE_URL + "/api/profile/";
    public static final String UPDATE_PROFILE = BASE_URL + "/api/profile/";
    public static final String MEETING_LOCATION = BASE_URL + "/api/donor-requests";

    public static final String FORGOT_PASSWORD_REQUEST_OTP = BASE_URL + "/api/forgot-password/request-otp";
    public static final String FORGOT_PASSWORD_VERIFY_OTP = BASE_URL + "/api/forgot-password/verify-otp";
    public static final String FORGOT_PASSWORD_RESET = BASE_URL + "/api/forgot-password/reset";
}
