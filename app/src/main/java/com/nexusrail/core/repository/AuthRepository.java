package com.nexusrail.core.repository;

import android.content.Context;
import androidx.lifecycle.MutableLiveData;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.nexusrail.core.model.ApiResponse;
import com.nexusrail.core.model.LoginResponse;
import com.nexusrail.core.model.User;
import com.nexusrail.core.network.ApiClient;
import com.nexusrail.core.utils.SessionManager;
import java.util.HashMap;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AuthRepository {

    private final FirebaseAuth mAuth;
    private final Context context;

    public AuthRepository(Context context) {
        this.context = context.getApplicationContext();
        this.mAuth   = FirebaseAuth.getInstance();
    }

    // ─── Email / Password Login ──────────────────────────────────────────────

    public void loginWithEmail(String email, String password, String role,
                               MutableLiveData<LoginResponse> successLive,
                               MutableLiveData<String> errorLive) {
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult().getUser() != null) {
                        task.getResult().getUser().getIdToken(true)
                                .addOnSuccessListener(tokenResult ->
                                        verifyWithBackend(tokenResult.getToken(), email, role,
                                                successLive, errorLive));
                    } else {
                        loginDirectWithBackend(email, password, role, successLive, errorLive);
                    }
                });
    }

    private void loginDirectWithBackend(String email, String password, String role,
                                        MutableLiveData<LoginResponse> successLive,
                                        MutableLiveData<String> errorLive) {
        Map<String, String> body = new HashMap<>();
        body.put("email",    email);
        body.put("password", password);
        body.put("role",     role);

        ApiClient.getService().login(body).enqueue(new Callback<ApiResponse<LoginResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<LoginResponse>> call,
                                   Response<ApiResponse<LoginResponse>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    LoginResponse data = response.body().getData();
                    if (data != null && data.getUser() != null) {
                        SessionManager.getInstance(context).saveSession(
                                data.getToken(),
                                data.getUser().getUid(),
                                data.getUser().getRole(),
                                data.getUser().getName(),
                                data.getUser().getEmail(),
                                data.getUser().getPhone(),
                                data.getUser().getGender(),
                                data.getUser().getAge(),
                                data.getUser().getPhotoUrl(),
                                data.getUser().getTotalTrips(),
                                (float) data.getUser().getRating()
                        );
                    }
                    successLive.postValue(data);
                } else {
                    String msg = "Invalid email, password, or role mismatch";
                    if (response.body() != null && response.body().getMessage() != null) {
                        msg = response.body().getMessage();
                    }
                    errorLive.postValue(msg);
                }
            }
            @Override
            public void onFailure(Call<ApiResponse<LoginResponse>> call, Throwable t) {
                errorLive.postValue("Network error: " + t.getMessage());
            }
        });
    }

    // ─── Google Login ────────────────────────────────────────────────────────

    public void loginWithGoogle(String idToken, String role,
                                MutableLiveData<LoginResponse> successLive,
                                MutableLiveData<String> errorLive) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential).addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult().getUser() != null) {
                FirebaseUser user = task.getResult().getUser();
                user.getIdToken(true).addOnSuccessListener(r ->
                        verifyWithBackend(r.getToken(),
                                user.getEmail(), role, successLive, errorLive));
            } else {
                errorLive.postValue("Google sign-in failed");
            }
        });
    }

    // ─── Register ────────────────────────────────────────────────────────────

    public void register(String email, String password, String name,
                         String phone, String gender, String dob,
                         MutableLiveData<User> successLive,
                         MutableLiveData<String> errorLive) {

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult().getUser() != null) {
                        FirebaseUser fbUser = task.getResult().getUser();
                        fbUser.sendEmailVerification();

                        com.google.firebase.auth.UserProfileChangeRequest req =
                                new com.google.firebase.auth.UserProfileChangeRequest.Builder()
                                        .setDisplayName(name).build();
                        fbUser.updateProfile(req);

                        fbUser.getIdToken(true).addOnSuccessListener(r -> {
                            Map<String, String> body = new HashMap<>();
                            body.put("uid",           fbUser.getUid());
                            body.put("name",          name);
                            body.put("email",         email);
                            body.put("phone",         phone);
                            body.put("gender",        gender);
                            body.put("dob",           dob);
                            body.put("password",      password);
                            body.put("firebaseToken", r.getToken());
                            body.put("role",          "user");

                            ApiClient.getService().register(body)
                                    .enqueue(new Callback<ApiResponse<User>>() {
                                        @Override
                                        public void onResponse(Call<ApiResponse<User>> call,
                                                               Response<ApiResponse<User>> resp) {
                                            if (resp.isSuccessful() && resp.body() != null
                                                    && resp.body().isSuccess()) {
                                                successLive.postValue(resp.body().getData());
                                            } else {
                                                errorLive.postValue("Registration failed on server");
                                            }
                                        }
                                        @Override
                                        public void onFailure(Call<ApiResponse<User>> c, Throwable t) {
                                            errorLive.postValue(t.getMessage());
                                        }
                                    });
                        });
                    } else {
                        String msg = task.getException() != null
                                ? task.getException().getMessage() : "Registration failed";
                        errorLive.postValue(msg);
                    }
                });
    }

    // ─── Send OTP ────────────────────────────────────────────────────────────

    public void sendOtp(String phone,
                        MutableLiveData<Boolean> successLive,
                        MutableLiveData<String> errorLive) {
        Map<String, String> body = new HashMap<>();
        body.put("phone", phone);
        ApiClient.getService().sendOtp(body).enqueue(new Callback<ApiResponse<String>>() {
            @Override
            public void onResponse(Call<ApiResponse<String>> call,
                                   Response<ApiResponse<String>> response) {
                if (response.isSuccessful() && response.body() != null
                        && response.body().isSuccess()) {
                    successLive.postValue(true);
                } else {
                    errorLive.postValue("OTP send failed");
                }
            }
            @Override
            public void onFailure(Call<ApiResponse<String>> c, Throwable t) {
                errorLive.postValue(t.getMessage());
            }
        });
    }

    // ─── Verify OTP ──────────────────────────────────────────────────────────

    public void verifyOtp(String phone, String otp,
                          MutableLiveData<Boolean> successLive,
                          MutableLiveData<String> errorLive) {
        Map<String, String> body = new HashMap<>();
        body.put("phone", phone);
        body.put("otp",   otp);
        ApiClient.getService().verifyOtp(body)
                .enqueue(new Callback<ApiResponse<LoginResponse>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<LoginResponse>> call,
                                           Response<ApiResponse<LoginResponse>> resp) {
                        if (resp.isSuccessful() && resp.body() != null
                                && resp.body().isSuccess()) {
                            
                            LoginResponse data = resp.body().getData();
                            if (data != null && data.getUser() != null) {
                                SessionManager.getInstance(context).saveSession(
                                        data.getToken(),
                                        data.getUser().getUid(),
                                        data.getUser().getRole(),
                                        data.getUser().getName(),
                                        data.getUser().getEmail(),
                                        data.getUser().getPhone(),
                                        data.getUser().getGender(),
                                        data.getUser().getAge(),
                                        data.getUser().getPhotoUrl(),
                                        data.getUser().getTotalTrips(),
                                        (float) data.getUser().getRating()
                                );
                            }
                            successLive.postValue(true);
                        } else {
                            errorLive.postValue("Invalid OTP or server error");
                        }
                    }
                    @Override
                    public void onFailure(Call<ApiResponse<LoginResponse>> c, Throwable t) {
                        errorLive.postValue(t.getMessage());
                    }
                });
    }

    // ─── Password Reset ──────────────────────────────────────────────────────

    public void sendPasswordReset(String email,
                                  MutableLiveData<Boolean> successLive,
                                  MutableLiveData<String> errorLive) {
        mAuth.sendPasswordResetEmail(email).addOnCompleteListener(task -> {
            if (task.isSuccessful()) successLive.postValue(true);
            else errorLive.postValue("Failed to send reset email");
        });
    }

    // ─── Logout ──────────────────────────────────────────────────────────────

    public void logout() {
        mAuth.signOut();
        SessionManager.getInstance(context).clearSession();
    }

    public void updateProfile(Map<String, String> body,
                              MutableLiveData<User> successLive,
                              MutableLiveData<String> errorLive) {
        ApiClient.getService().updateProfile(body)
                .enqueue(new Callback<ApiResponse<User>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<User>> call,
                                           Response<ApiResponse<User>> resp) {
                        if (resp.isSuccessful() && resp.body() != null
                                && resp.body().isSuccess()) {
                            User user = resp.body().getData();
                            SessionManager s = SessionManager.getInstance(context);
                            s.updateUser(user.getName(), user.getPhone(), user.getPhotoUrl(), user.getGender(), user.getAge());
                            successLive.postValue(user);
                        } else {
                            errorLive.postValue("Update failed");
                        }
                    }
                    @Override
                    public void onFailure(Call<ApiResponse<User>> c, Throwable t) {
                        errorLive.postValue(t.getMessage());
                    }
                });
    }

    // ─── Private: Verify with Node.js backend ───────────────────────────────

    private void verifyWithBackend(String firebaseToken, String email, String role,
                                   MutableLiveData<LoginResponse> successLive,
                                   MutableLiveData<String> errorLive) {
        Map<String, String> body = new HashMap<>();
        body.put("firebaseToken", firebaseToken);
        body.put("email",         email);
        body.put("role",          role);

        ApiClient.getService().login(body)
                .enqueue(new Callback<ApiResponse<LoginResponse>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<LoginResponse>> call,
                                           Response<ApiResponse<LoginResponse>> resp) {
                        if (resp.isSuccessful() && resp.body() != null
                                && resp.body().isSuccess()) {
                            LoginResponse data = resp.body().getData();
                            SessionManager.getInstance(context).saveSession(
                                    data.getToken(),
                                    data.getUser().getUid(),
                                    data.getUser().getRole(),
                                    data.getUser().getName(),
                                    data.getUser().getEmail(),
                                    data.getUser().getPhone(),
                                    data.getUser().getGender(),
                                    data.getUser().getAge(),
                                    data.getUser().getPhotoUrl(),
                                    data.getUser().getTotalTrips(),
                                    (float) data.getUser().getRating()
                            );
                            successLive.postValue(data);
                        } else {
                            errorLive.postValue("Wrong credentials or role mismatch");
                        }
                    }
                    @Override
                    public void onFailure(Call<ApiResponse<LoginResponse>> c, Throwable t) {
                        errorLive.postValue("Network error: " + t.getMessage());
                    }
                });
    }
}