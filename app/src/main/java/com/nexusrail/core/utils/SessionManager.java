package com.nexusrail.core.utils;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

public class SessionManager {

    private static final String PREF_NAME   = "nexusrail_session";
    private static final String KEY_TOKEN   = "auth_token";
    private static final String KEY_UID     = "user_id";
    private static final String KEY_ROLE    = "user_role";
    private static final String KEY_NAME    = "user_name";
    private static final String KEY_EMAIL   = "user_email";
    private static final String KEY_PHONE   = "user_phone";
    private static final String KEY_GENDER  = "user_gender";
    private static final String KEY_AGE     = "user_age";
    private static final String KEY_PHOTO   = "user_photo";
    private static final String KEY_TRIPS   = "user_trips";
    private static final String KEY_RATING  = "user_rating";
    private static final String KEY_LOGGED  = "is_logged_in";

    private SharedPreferences prefs;
    private static SessionManager instance;

    private SessionManager(Context ctx) {
        try {
            MasterKey masterKey = new MasterKey.Builder(ctx)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            prefs = EncryptedSharedPreferences.create(
                    ctx, PREF_NAME, masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (Exception e) {
            prefs = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        }
    }

    public static synchronized SessionManager getInstance(Context ctx) {
        if (instance == null) instance = new SessionManager(ctx.getApplicationContext());
        return instance;
    }

    public void saveSession(String token, String uid, String role,
                            String name, String email, String phone, String gender, int age,
                            String photoUrl, int trips, float rating) {
        prefs.edit()
                .putString(KEY_TOKEN,  token)
                .putString(KEY_UID,    uid)
                .putString(KEY_ROLE,   role)
                .putString(KEY_NAME,   name)
                .putString(KEY_EMAIL,  email)
                .putString(KEY_PHONE,  phone)
                .putString(KEY_GENDER, gender)
                .putInt(KEY_AGE,       age)
                .putString(KEY_PHOTO,  photoUrl)
                .putInt(KEY_TRIPS,     trips)
                .putFloat(KEY_RATING,  rating)
                .putBoolean(KEY_LOGGED, true)
                .apply();
    }

    public void updateUser(String name, String phone, String photoUrl, String gender, int age) {
        prefs.edit()
                .putString(KEY_NAME, name)
                .putString(KEY_PHONE, phone)
                .putString(KEY_PHOTO, photoUrl)
                .putString(KEY_GENDER, gender)
                .putInt(KEY_AGE, age)
                .apply();
    }

    public String getToken()  { return prefs.getString(KEY_TOKEN,  ""); }
    public String getUid()    { return prefs.getString(KEY_UID,    ""); }
    public String getRole()   { return prefs.getString(KEY_ROLE,   ""); }
    public String getName()   { return prefs.getString(KEY_NAME,   ""); }
    public String getEmail()  { return prefs.getString(KEY_EMAIL,  ""); }
    public String getPhone()  { return prefs.getString(KEY_PHONE,  ""); }
    public String getGender() { return prefs.getString(KEY_GENDER, ""); }
    public int getAge() { return prefs.getInt(KEY_AGE, 0); }
    public String getPhotoUrl() { return prefs.getString(KEY_PHOTO, ""); }
    public int getTotalTrips() { return prefs.getInt(KEY_TRIPS, 0); }
    public float getRating() { return prefs.getFloat(KEY_RATING, 0f); }
    public boolean isLoggedIn() { return prefs.getBoolean(KEY_LOGGED, false); }

    public void setPhotoUrl(String photoUrl) {
        prefs.edit().putString(KEY_PHOTO, photoUrl).apply();
    }

    public void setName(String name) {
        prefs.edit().putString(KEY_NAME, name).apply();
    }

    public void setPhone(String phone) {
        prefs.edit().putString(KEY_PHONE, phone).apply();
    }

    public void setGender(String gender) {
        prefs.edit().putString(KEY_GENDER, gender).apply();
    }

    public void setAge(int age) {
        prefs.edit().putInt(KEY_AGE, age).apply();
    }

    public void incrementTrips() {
        int current = getTotalTrips();
        prefs.edit().putInt(KEY_TRIPS, current + 1).apply();
    }

    public void clearSession() { prefs.edit().clear().apply(); }

    public void logout() {
        clearSession();
    }
}