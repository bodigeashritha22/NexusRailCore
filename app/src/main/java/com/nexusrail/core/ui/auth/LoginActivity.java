package com.nexusrail.core.ui.auth;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.view.animation.BounceInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ActivityLoginBinding;
import com.nexusrail.core.model.ApiResponse;
import com.nexusrail.core.model.LoginResponse;
import com.nexusrail.core.network.ApiClient;
import com.nexusrail.core.ui.MainActivity;
import com.nexusrail.core.ui.admin.AdminDashboardActivity;
import com.nexusrail.core.ui.staff.StaffDashboardActivity;
import com.nexusrail.core.utils.SessionManager;
import java.util.HashMap;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding b;
    private FirebaseAuth mAuth;
    private GoogleSignInClient googleClient;
    private String selectedRole = "user";
    private static final int RC_GOOGLE = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        mAuth = FirebaseAuth.getInstance();
        setupGoogleSignIn();
        runEntryAnimations();
        setupRoleTabs();
        setupClickListeners();
    }

    // ─── Entry Animations ───────────────────────────────────────────────────

    private void runEntryAnimations() {
        // Logo bounces in from top
        b.layoutLogo.setAlpha(0f);
        b.layoutLogo.setTranslationY(-40f);

        ObjectAnimator logoAlpha = ObjectAnimator.ofFloat(b.layoutLogo, "alpha", 0f, 1f);
        ObjectAnimator logoY     = ObjectAnimator.ofFloat(b.layoutLogo, "translationY", -40f, 0f);
        logoAlpha.setDuration(500);
        logoY.setDuration(500);
        logoY.setInterpolator(new BounceInterpolator());

        AnimatorSet logoSet = new AnimatorSet();
        logoSet.playTogether(logoAlpha, logoY);
        logoSet.setStartDelay(200);
        logoSet.start();

        // Card slides up with overshoot
        b.cardLogin.setAlpha(0f);
        b.cardLogin.setTranslationY(80f);

        ObjectAnimator cardAlpha = ObjectAnimator.ofFloat(b.cardLogin, "alpha", 0f, 1f);
        ObjectAnimator cardY     = ObjectAnimator.ofFloat(b.cardLogin, "translationY", 80f, 0f);
        cardAlpha.setDuration(650);
        cardY.setDuration(650);
        cardY.setInterpolator(new OvershootInterpolator(1.2f));

        AnimatorSet cardSet = new AnimatorSet();
        cardSet.playTogether(cardAlpha, cardY);
        cardSet.setStartDelay(450);
        cardSet.start();
    }

    // ─── Role Tabs ──────────────────────────────────────────────────────────

    private void setupRoleTabs() {
        b.tabUser.setOnClickListener(v  -> selectRole("user",  b.tabUser));
        b.tabAdmin.setOnClickListener(v -> selectRole("admin", b.tabAdmin));
        b.tabStaff.setOnClickListener(v -> selectRole("staff", b.tabStaff));
    }

    private void selectRole(String role, TextView activeTab) {
        selectedRole = role;

        // Reset all tabs
        resetTab(b.tabUser);
        resetTab(b.tabAdmin);
        resetTab(b.tabStaff);

        // Activate selected tab with scale pulse animation
        activeTab.setBackgroundResource(R.drawable.bg_tab_active);
        activeTab.setTextColor(getColor(android.R.color.white));
        activeTab.animate().scaleX(1.05f).scaleY(1.05f).setDuration(100)
                .withEndAction(() ->
                        activeTab.animate().scaleX(1f).scaleY(1f).setDuration(100).start())
                .start();

        // Update hint text
        switch (role) {
            case "user":
                b.tvRoleHint.setText("Passenger login");
                b.btnGoogle.setVisibility(View.VISIBLE);
                break;
            case "admin":
                b.tvRoleHint.setText("Admin access — restricted");
                b.btnGoogle.setVisibility(View.GONE);
                break;
            case "staff":
                b.tvRoleHint.setText("Railway staff login");
                b.btnGoogle.setVisibility(View.GONE);
                break;
        }

        // Animate hint text
        b.tvRoleHint.setAlpha(0f);
        b.tvRoleHint.animate().alpha(1f).setDuration(300).start();
    }

    private void resetTab(TextView tab) {
        tab.setBackgroundResource(R.drawable.bg_tab_inactive);
        tab.setTextColor(getColor(R.color.text_secondary));
    }

    // ─── Click Listeners ────────────────────────────────────────────────────

    private void setupClickListeners() {
        b.layoutLogo.setOnLongClickListener(v -> {
            android.widget.EditText et = new android.widget.EditText(this);
            et.setHint("e.g. 10.179.38.175");
            new android.app.AlertDialog.Builder(this)
                .setTitle("Update Server IP")
                .setMessage("Enter the PC IP address (without http:// or :5000)")
                .setView(et)
                .setPositiveButton("Update", (d, w) -> {
                    String ip = et.getText().toString().trim();
                    if (!ip.isEmpty()) {
                        ApiClient.updateBaseUrl("http://" + ip + ":5000/api/");
                        Toast.makeText(this, "Targeting: " + ip, Toast.LENGTH_SHORT).show();
                    }
                }).show();
            return true;
        });

        b.btnLogin.setOnClickListener(v -> {
            String email    = b.etEmail.getText().toString().trim();
            String password = b.etPassword.getText().toString().trim();

            if (TextUtils.isEmpty(email)) {
                b.tilEmail.setError("Email is required");
                shakeView(b.tilEmail);
                return;
            }
            if (TextUtils.isEmpty(password)) {
                b.tilPassword.setError("Password is required");
                shakeView(b.tilPassword);
                return;
            }
            b.tilEmail.setError(null);
            b.tilPassword.setError(null);

            loginWithEmailPassword(email, password);
        });

        b.btnGoogle.setOnClickListener(v -> {
            Intent signInIntent = googleClient.getSignInIntent();
            startActivityForResult(signInIntent, RC_GOOGLE);
        });

        b.tvForgotPassword.setOnClickListener(v -> {
            String email = b.etEmail.getText().toString().trim();
            if (TextUtils.isEmpty(email)) {
                b.tilEmail.setError("Enter your email first");
                shakeView(b.tilEmail);
                return;
            }
            sendPasswordReset(email);
        });

        b.tvSignUp.setOnClickListener(v -> {
            startActivity(new Intent(this, RegisterActivity.class));
        });
    }

    // ─── Email / Password Login ─────────────────────────────────────────────

    private void loginWithEmailPassword(String email, String password) {
        setLoading(true);

        // Try Firebase Auth first
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            user.getIdToken(true).addOnSuccessListener(tokenResult ->
                                    verifyWithBackend(tokenResult.getToken(), email));
                        } else {
                            loginDirectWithBackend(email, password);
                        }
                    } else {
                        // Firebase Auth failed; fallback to traditional backend email/password login
                        loginDirectWithBackend(email, password);
                    }
                });
    }

    private void loginDirectWithBackend(String email, String password) {
        Map<String, String> body = new HashMap<>();
        body.put("email",    email);
        body.put("password", password);
        body.put("role",     selectedRole);

        ApiClient.getService().login(body).enqueue(new Callback<ApiResponse<LoginResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<LoginResponse>> call,
                                   Response<ApiResponse<LoginResponse>> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    LoginResponse data = response.body().getData();
                    SessionManager.getInstance(LoginActivity.this).saveSession(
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
                    navigateByRole(data.getUser().getRole());
                } else {
                    String errorMsg = extractErrorMessage(response);
                    showLoginError(errorMsg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<LoginResponse>> call, Throwable t) {
                setLoading(false);
                showLoginError("Login failed: " + t.getMessage());
            }
        });
    }

    // ─── Google Sign-In ─────────────────────────────────────────────────────

    private void setupGoogleSignIn() {
        String webClientId = getString(R.string.default_web_client_id);
        GoogleSignInOptions.Builder builder = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail();

        if (webClientId != null && !webClientId.isEmpty()) {
            builder.requestIdToken(webClientId);
        }

        googleClient = GoogleSignIn.getClient(this, builder.build());
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RC_GOOGLE) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                setLoading(true);
                AuthCredential credential =
                        GoogleAuthProvider.getCredential(account.getIdToken(), null);
                mAuth.signInWithCredential(credential).addOnCompleteListener(t -> {
                    if (t.isSuccessful() && t.getResult().getUser() != null) {
                        t.getResult().getUser().getIdToken(true)
                                .addOnSuccessListener(r ->
                                        verifyWithBackend(r.getToken(), account.getEmail()));
                    } else {
                        setLoading(false);
                        Toast.makeText(this, "Google sign-in credential verification failed",
                                Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (ApiException e) {
                setLoading(false);
                int statusCode = e.getStatusCode();
                String errorDetail;
                if (statusCode == 10 || statusCode == 12500) {
                    errorDetail = "Google Error 10 (Developer Error):\nPlease add SHA-1 (66:50:8E:9A:C2:78:A6:5E:31:44:66:13:84:6F:66:4D:A5:23:40:A1) in Firebase Console.";
                } else {
                    errorDetail = "Google error (" + statusCode + "): " + e.getMessage();
                }
                showLoginError(errorDetail);
            }
        }
    }

    // ─── Backend Verification ───────────────────────────────────────────────

    private void verifyWithBackend(String firebaseToken, String email) {
        Map<String, String> body = new HashMap<>();
        body.put("firebaseToken", firebaseToken);
        body.put("email",         email);
        body.put("role",          selectedRole);

        ApiClient.getService().login(body).enqueue(new Callback<ApiResponse<LoginResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<LoginResponse>> call,
                                   Response<ApiResponse<LoginResponse>> response) {
                setLoading(false);
                if (response.isSuccessful()
                        && response.body() != null
                        && response.body().isSuccess()) {

                    LoginResponse data = response.body().getData();
                    SessionManager.getInstance(LoginActivity.this).saveSession(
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
                    navigateByRole(data.getUser().getRole());
                } else {
                    String errorMsg = extractErrorMessage(response);
                    showLoginError(errorMsg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<LoginResponse>> call, Throwable t) {
                setLoading(false);
                String url = call.request().url().toString();
                showLoginError("Network Error: " + t.getMessage() + "\nAttempted: " + url);
            }
        });
    }

    private String extractErrorMessage(Response<ApiResponse<LoginResponse>> response) {
        if (response.body() != null && response.body().getMessage() != null) {
            return response.body().getMessage();
        }
        try (okhttp3.ResponseBody errorBody = response.errorBody()) {
            if (errorBody != null) {
                String raw = errorBody.string();
                if (raw.contains("message")) {
                    org.json.JSONObject obj = new org.json.JSONObject(raw);
                    if (obj.has("message")) return obj.getString("message");
                }
                return raw;
            }
        } catch (Exception ignored) {}
        return "Invalid email, password, or role mismatch.";
    }

    // ─── Navigation ─────────────────────────────────────────────────────────

    private void navigateByRole(String role) {
        android.util.Log.d("Login", "Navigating for role: " + role);
        Intent intent;
        switch (role) {
            case "admin":
                intent = new Intent(this, AdminDashboardActivity.class);
                break;
            case "staff":
                intent = new Intent(this, StaffDashboardActivity.class);
                break;
            default:
                intent = new Intent(this, MainActivity.class);
                break;
        }
        startActivity(intent);
        finish();
    }

    // ─── Helpers ────────────────────────────────────────────────────────────

    private void setLoading(boolean loading) {
        b.btnLogin.setEnabled(!loading);
        b.btnLogin.setText(loading ? "Verifying..." : "Login");
        b.loadingContainer.setVisibility(loading ? View.VISIBLE : View.GONE);
        b.btnGoogle.setEnabled(!loading);
    }

    private void shakeView(View view) {
        ObjectAnimator shake = ObjectAnimator.ofFloat(view, "translationX",
                0f, 18f, -18f, 12f, -12f, 6f, -6f, 0f);
        shake.setDuration(450);
        shake.start();
    }

    private void showLoginError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        // Shake the entire card
        ObjectAnimator shake = ObjectAnimator.ofFloat(b.cardLogin, "translationX",
                0f, 16f, -16f, 10f, -10f, 0f);
        shake.setDuration(400);
        shake.start();
    }

    private void sendPasswordReset(String email) {
        mAuth.sendPasswordResetEmail(email).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(this,
                        "Password reset link sent to " + email + "!\nPlease check your Inbox & Spam folder.", Toast.LENGTH_LONG).show();
            } else {
                String err = task.getException() != null ? task.getException().getMessage() : "Failed to send reset email";
                Toast.makeText(this, "Reset failed: " + err, Toast.LENGTH_LONG).show();
            }
        });
    }
}
