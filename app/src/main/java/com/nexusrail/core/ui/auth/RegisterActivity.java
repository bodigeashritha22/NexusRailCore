package com.nexusrail.core.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ActivityRegisterBinding;
import com.nexusrail.core.model.ApiResponse;
import com.nexusrail.core.model.User;
import com.nexusrail.core.network.ApiClient;
import com.nexusrail.core.utils.SessionManager;
import java.util.HashMap;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding b;
    private FirebaseAuth mAuth;
    private int currentStep = 1;
    private String selectedGender = "";

    // Step 1 data
    private String name, email, phone, dob;
    private int age = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        mAuth = FirebaseAuth.getInstance();
        setupClickListeners();
        setupPasswordStrengthWatcher();
        showStep(1, false);
    }

    // ─── Step Navigation ────────────────────────────────────────────────────

    private void showStep(int step, boolean animate) {
        currentStep = step;

        // Hide all steps
        b.layoutStep1.setVisibility(View.GONE);
        b.layoutStep2.setVisibility(View.GONE);
        b.layoutStep3.setVisibility(View.GONE);

        // Show target step
        android.widget.LinearLayout targetLayout;
        switch (step) {
            case 2:  targetLayout = b.layoutStep2; break;
            case 3:  targetLayout = b.layoutStep3; break;
            default: targetLayout = b.layoutStep1; break;
        }
        targetLayout.setVisibility(View.VISIBLE);

        // Update step dots
        updateStepDots(step);

        // Update title/subtitle
        switch (step) {
            case 1:
                b.tvStepTitle.setText(getString(R.string.create_account));
                b.tvStepSubtitle.setText(getString(R.string.step_1_subtitle));
                break;
            case 2:
                b.tvStepTitle.setText("Set Password");
                b.tvStepSubtitle.setText("Create a secure password for your account");
                break;
            case 3:
                b.tvStepTitle.setText(getString(R.string.step_3_title));
                b.tvStepSubtitle.setText(getString(R.string.step_3_subtitle));
                b.tvWelcomeName.setText(getString(R.string.welcome_name, name));
                break;
        }

        // Slide in animation
        if (animate) {
            targetLayout.setAlpha(0f);
            targetLayout.setTranslationX(80f);
            targetLayout.animate()
                    .alpha(1f)
                    .translationX(0f)
                    .setDuration(400)
                    .setInterpolator(new OvershootInterpolator(1.1f))
                    .start();

            // Animate step title
            b.tvStepTitle.setAlpha(0f);
            b.tvStepTitle.animate().alpha(1f).setDuration(300).setStartDelay(100).start();
        }
    }

    private void updateStepDots(int step) {
        animateDot(b.dot1, step == 1);
        animateDot(b.dot2, step == 2);
        animateDot(b.dot3, step == 3);
    }

    private void animateDot(View dot, boolean active) {
        dot.setBackgroundResource(active
                ? R.drawable.bg_step_dot_active
                : R.drawable.bg_step_dot_inactive);
        dot.animate().scaleX(active ? 1.2f : 1f).setDuration(200)
                .withEndAction(() -> dot.animate().scaleX(1f).setDuration(100).start())
                .start();
    }

    // ─── Click Listeners ────────────────────────────────────────────────────

    private void setupClickListeners() {
        b.btnBack.setOnClickListener(v -> {
            if (currentStep > 1 && currentStep < 3) {
                showStep(currentStep - 1, false);
            } else {
                finish();
            }
        });

        setupGenderButtons();

        // Date picker
        b.etDob.setOnClickListener(v -> showDatePicker());
        b.tilDob.setEndIconOnClickListener(v -> showDatePicker());

        // Step 1 Next
        b.btnStep1Next.setOnClickListener(v -> validateAndProceedStep1());

        // Step 2 Next (Direct Registration without OTP)
        b.btnStep2Next.setOnClickListener(v -> validateAndRegister());

        // Go to Login
        b.btnGoToLogin.setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });

        b.tvGoToLogin.setOnClickListener(v -> {
            finish();
        });
    }

    private void setupGenderButtons() {
        b.btnGenderMale.setOnClickListener(v   -> selectGender("male"));
        b.btnGenderFemale.setOnClickListener(v -> selectGender("female"));
        b.btnGenderOther.setOnClickListener(v  -> selectGender("other"));
    }

    private void selectGender(String gender) {
        selectedGender = gender;

        b.btnGenderMale.setBackgroundTintList(null);
        b.btnGenderFemale.setBackgroundTintList(null);
        b.btnGenderOther.setBackgroundTintList(null);
        b.btnGenderMale.setStrokeColorResource(R.color.border_color);
        b.btnGenderFemale.setStrokeColorResource(R.color.border_color);
        b.btnGenderOther.setStrokeColorResource(R.color.border_color);

        com.google.android.material.button.MaterialButton active;
        switch (gender) {
            case "female": active = b.btnGenderFemale; break;
            case "other":  active = b.btnGenderOther;  break;
            default:       active = b.btnGenderMale;   break;
        }
        active.setBackgroundTintList(
                getColorStateList(R.color.gender_selected_bg));
        active.setStrokeColorResource(R.color.primary_blue);
        active.animate().scaleX(1.08f).scaleY(1.08f).setDuration(120)
                .withEndAction(() ->
                        active.animate().scaleX(1f).scaleY(1f).setDuration(120).start())
                .start();
    }

    // ─── Date Picker ────────────────────────────────────────────────────────

    private void showDatePicker() {
        com.google.android.material.datepicker.MaterialDatePicker<Long> picker =
                com.google.android.material.datepicker.MaterialDatePicker.Builder
                        .datePicker()
                        .setTitleText("Date of birth")
                        .setSelection(
                                com.google.android.material.datepicker.MaterialDatePicker
                                        .todayInUtcMilliseconds())
                        .build();

        picker.addOnPositiveButtonClickListener(selection -> {
            java.text.SimpleDateFormat sdf =
                    new java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault());
            dob = sdf.format(new java.util.Date(selection));
            b.etDob.setText(dob);
        });

        picker.show(getSupportFragmentManager(), "DATE_PICKER");
    }

    // ─── Step 1 Validation ──────────────────────────────────────────────────

    private void validateAndProceedStep1() {
        name  = b.etName.getText().toString().trim();
        email = b.etRegEmail.getText().toString().trim();
        phone = b.etPhone.getText().toString().trim();
        dob   = b.etDob.getText().toString().trim();

        boolean valid = true;

        if (TextUtils.isEmpty(name)) {
            b.tilName.setError(getString(R.string.name_required));
            shakeView(b.tilName);
            valid = false;
        } else { b.tilName.setError(null); }

        if (TextUtils.isEmpty(email) || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.tilRegEmail.setError(getString(R.string.email_required));
            shakeView(b.tilRegEmail);
            valid = false;
        } else { b.tilRegEmail.setError(null); }

        if (TextUtils.isEmpty(phone) || phone.length() < 10) {
            b.tilPhone.setError(getString(R.string.phone_required));
            shakeView(b.tilPhone);
            valid = false;
        } else { b.tilPhone.setError(null); }

        if (TextUtils.isEmpty(selectedGender)) {
            Toast.makeText(this, getString(R.string.gender_required), Toast.LENGTH_SHORT).show();
            valid = false;
        }

        if (valid) {
            age = calculateAge(dob);
            b.btnStep1Next.setText(getString(R.string.processing));
            b.btnStep1Next.setEnabled(false);
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                b.btnStep1Next.setEnabled(true);
                b.btnStep1Next.setText(getString(R.string.next));
                showStep(2, true);
            }, 600);
        } else {
            Toast.makeText(this, getString(R.string.fill_details_correctly), Toast.LENGTH_SHORT).show();
        }
    }

    // ─── Password Strength ──────────────────────────────────────────────────

    private void setupPasswordStrengthWatcher() {
        b.etRegPassword.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b2, int c) {}
            @Override
            public void afterTextChanged(Editable s) {
                updatePasswordStrength(s.toString());
            }
        });
    }

    private void updatePasswordStrength(String password) {
        int score = 0;
        if (password.length() >= 8)  score += 25;
        if (password.length() >= 12) score += 10;
        if (password.matches(".*[A-Z].*"))  score += 20;
        if (password.matches(".*[0-9].*"))  score += 20;
        if (password.matches(".*[!@#$%^&*].*")) score += 25;

        b.passwordStrengthBar.setProgress(score);

        if (score < 30) {
            b.passwordStrengthBar.setProgressTintList(getColorStateList(R.color.strength_weak));
            b.tvPasswordStrength.setText("Weak — add numbers & symbols");
            b.tvPasswordStrength.setTextColor(getColor(R.color.strength_weak));
        } else if (score < 60) {
            b.passwordStrengthBar.setProgressTintList(getColorStateList(R.color.strength_fair));
            b.tvPasswordStrength.setText("Fair — add uppercase letters");
            b.tvPasswordStrength.setTextColor(getColor(R.color.strength_fair));
        } else if (score < 85) {
            b.passwordStrengthBar.setProgressTintList(getColorStateList(R.color.strength_good));
            b.tvPasswordStrength.setText("Good password");
            b.tvPasswordStrength.setTextColor(getColor(R.color.strength_good));
        } else {
            b.passwordStrengthBar.setProgressTintList(getColorStateList(R.color.strength_strong));
            b.tvPasswordStrength.setText("Strong password");
            b.tvPasswordStrength.setTextColor(getColor(R.color.strength_strong));
        }
    }

    // ─── Direct Registration (No OTP) ───────────────────────────────────────

    private void validateAndRegister() {
        String password = b.etRegPassword.getText().toString().trim();
        String confirm  = b.etConfirmPassword.getText().toString().trim();

        if (TextUtils.isEmpty(password) || password.length() < 8) {
            b.tilRegPassword.setError(getString(R.string.password_min_length));
            shakeView(b.tilRegPassword);
            return;
        }
        if (!password.equals(confirm)) {
            b.tilConfirmPassword.setError(getString(R.string.passwords_mismatch));
            shakeView(b.tilConfirmPassword);
            return;
        }
        b.tilRegPassword.setError(null);
        b.tilConfirmPassword.setError(null);

        registerWithFirebase();
    }

    private void registerWithFirebase() {
        String password = b.etRegPassword.getText().toString().trim();
        
        b.btnStep2Next.setEnabled(false);
        b.btnStep2Next.setText("Creating Account...");

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            com.google.firebase.auth.UserProfileChangeRequest profileUpdates =
                                    new com.google.firebase.auth.UserProfileChangeRequest.Builder()
                                            .setDisplayName(name)
                                            .build();
                            user.updateProfile(profileUpdates);
                            user.sendEmailVerification();

                            user.getIdToken(true).addOnSuccessListener(tokenResult ->
                                    saveUserToBackend(user.getUid(), tokenResult.getToken(), password));
                        }
                    } else {
                        b.btnStep2Next.setEnabled(true);
                        b.btnStep2Next.setText("Create Account");
                        
                        String errorMsg = "Registration Failed: ";
                        if (task.getException() != null) {
                            errorMsg += task.getException().getMessage();
                        } else {
                            errorMsg += "Unknown error";
                        }
                        Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saveUserToBackend(String uid, String firebaseToken, String password) {
        Map<String, String> body = new HashMap<>();
        body.put("uid",           uid);
        body.put("name",          name);
        body.put("email",         email);
        body.put("phone",         phone);
        body.put("gender",        selectedGender);
        body.put("dob",           dob);
        body.put("age",           String.valueOf(age));
        body.put("password",      password);
        body.put("firebaseToken", firebaseToken);
        body.put("role",          "user");

        ApiClient.getService().register(body).enqueue(new Callback<ApiResponse<User>>() {
            @Override
            public void onResponse(Call<ApiResponse<User>> call,
                                   Response<ApiResponse<User>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    User newUser = response.body().getData();
                    if (newUser != null) {
                        SessionManager.getInstance(RegisterActivity.this).saveSession(
                                firebaseToken,
                                newUser.getUid(),
                                newUser.getRole(),
                                newUser.getName(),
                                newUser.getEmail(),
                                newUser.getPhone(),
                                newUser.getGender(),
                                RegisterActivity.this.age,
                                newUser.getPhotoUrl(),
                                0, 0f
                        );
                    }
                    showStep(3, true);
                } else {
                    b.btnStep2Next.setEnabled(true);
                    b.btnStep2Next.setText("Create Account");
                    String error = "Backend Registration Failed";
                    try {
                        if (response.errorBody() != null) {
                            error += ": " + response.errorBody().string();
                        }
                    } catch (Exception e) {}
                    Toast.makeText(RegisterActivity.this, error, Toast.LENGTH_LONG).show();
                }
            }
            @Override
            public void onFailure(Call<ApiResponse<User>> c, Throwable t) {
                b.btnStep2Next.setEnabled(true);
                b.btnStep2Next.setText("Create Account");
                Toast.makeText(RegisterActivity.this, "Registration Error: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    // ─── Helpers ────────────────────────────────────────────────────────────

    private int calculateAge(String dobString) {
        try {
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault());
            java.util.Date birthDate = sdf.parse(dobString);
            java.util.Calendar dob = java.util.Calendar.getInstance();
            java.util.Calendar today = java.util.Calendar.getInstance();
            dob.setTime(birthDate);
            int age = today.get(java.util.Calendar.YEAR) - dob.get(java.util.Calendar.YEAR);
            if (today.get(java.util.Calendar.DAY_OF_YEAR) < dob.get(java.util.Calendar.DAY_OF_YEAR)) {
                age--;
            }
            return age;
        } catch (Exception e) {
            return 0;
        }
    }

    private void shakeView(View view) {
        android.animation.ObjectAnimator.ofFloat(view, "translationX",
                        0f, 18f, -18f, 12f, -12f, 6f, -6f, 0f)
                .setDuration(450)
                .start();
    }
}
