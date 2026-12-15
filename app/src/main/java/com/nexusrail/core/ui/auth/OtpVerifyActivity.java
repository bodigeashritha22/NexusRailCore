package com.nexusrail.core.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ActivityOtpVerifyBinding;
import com.nexusrail.core.repository.AuthRepository;
import com.nexusrail.core.ui.MainActivity;
import androidx.lifecycle.MutableLiveData;

public class OtpVerifyActivity extends AppCompatActivity {

    private ActivityOtpVerifyBinding b;
    private AuthRepository authRepo;
    private CountDownTimer timer;
    private String phone;
    private boolean canResend = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityOtpVerifyBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        phone    = getIntent().getStringExtra("phone");
        authRepo = new AuthRepository(this);

        b.tvPhoneMask.setText("OTP sent to " + maskPhone(phone));
        setupOtpFields();
        startCountdown();
        setupClickListeners();
        animateEntry();
    }

    private void animateEntry() {
        b.cardOtp.setAlpha(0f);
        b.cardOtp.setTranslationY(60f);
        b.cardOtp.animate().alpha(1f).translationY(0f)
                .setDuration(600).setInterpolator(new DecelerateInterpolator(2f))
                .setStartDelay(200).start();
    }

    private void setupOtpFields() {
        EditText[] fields = {b.otp1, b.otp2, b.otp3, b.otp4, b.otp5, b.otp6};
        for (int i = 0; i < fields.length; i++) {
            final int idx = i;
            fields[i].addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s,int st,int c,int a){}
                @Override public void afterTextChanged(Editable s){}
                @Override
                public void onTextChanged(CharSequence s,int start,int before,int count){
                    if (s.length() == 1) {
                        fields[idx].setBackgroundResource(R.drawable.bg_otp_box_filled);
                        fields[idx].animate().scaleX(1.12f).scaleY(1.12f).setDuration(80)
                                .withEndAction(() -> fields[idx].animate()
                                        .scaleX(1f).scaleY(1f).setDuration(80).start())
                                .start();
                        if (idx < fields.length - 1) fields[idx + 1].requestFocus();
                        else checkAllFilled(fields);
                    } else if (s.length() == 0) {
                        fields[idx].setBackgroundResource(R.drawable.bg_otp_box);
                        if (idx > 0) fields[idx - 1].requestFocus();
                    }
                }
            });
        }
    }

    private void checkAllFilled(EditText[] fields) {
        for (EditText f : fields) {
            if (TextUtils.isEmpty(f.getText())) return;
        }
        b.btnVerify.setVisibility(View.VISIBLE);
        b.btnVerify.animate().alpha(1f).scaleX(1.05f).scaleY(1.05f).setDuration(150)
                .withEndAction(() ->
                        b.btnVerify.animate().scaleX(1f).scaleY(1f).setDuration(100).start())
                .start();
    }

    private String getOtp() {
        return b.otp1.getText().toString()
                + b.otp2.getText().toString()
                + b.otp3.getText().toString()
                + b.otp4.getText().toString()
                + b.otp5.getText().toString()
                + b.otp6.getText().toString();
    }

    private void setupClickListeners() {
        b.btnVerify.setOnClickListener(v -> verifyOtp());
        b.tvResend.setOnClickListener(v -> {
            if (canResend) resendOtp();
        });
        b.btnBack.setOnClickListener(v -> {
            finish();
        });
    }

    private void verifyOtp() {
        String otp = getOtp();
        if (otp.length() < 6) {
            Toast.makeText(this, "Enter complete OTP", Toast.LENGTH_SHORT).show();
            return;
        }
        b.btnVerify.setEnabled(false);
        b.btnVerify.setText("Verifying...");

        MutableLiveData<Boolean> successLive = new MutableLiveData<>();
        MutableLiveData<String>  errorLive   = new MutableLiveData<>();

        authRepo.verifyOtp(phone, otp, successLive, errorLive);

        successLive.observe(this, success -> {
            if (Boolean.TRUE.equals(success)) {
                // Play success animation
                b.btnVerify.setText("Verified!");
                b.btnVerify.setBackgroundTintList(
                        getColorStateList(R.color.success_green));
                new android.os.Handler(android.os.Looper.getMainLooper())
                        .postDelayed(() -> {
                            startActivity(new Intent(this, MainActivity.class));
                            finish();
                        }, 600);
            }
        });

        errorLive.observe(this, error -> {
            b.btnVerify.setEnabled(true);
            b.btnVerify.setText("Verify OTP");
            shakeOtpBoxes();
            Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
        });
    }

    private void resendOtp() {
        canResend = false;
        b.tvResend.setTextColor(getColor(R.color.text_secondary));

        java.util.Map<String, String> body = new java.util.HashMap<>();
        body.put("phone", phone);

        com.nexusrail.core.network.ApiClient.getService().sendOtp(body).enqueue(new retrofit2.Callback<com.nexusrail.core.model.ApiResponse<String>>() {
            @Override
            public void onResponse(retrofit2.Call<com.nexusrail.core.model.ApiResponse<String>> call,
                                   retrofit2.Response<com.nexusrail.core.model.ApiResponse<String>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    Toast.makeText(OtpVerifyActivity.this, "OTP resent successfully", Toast.LENGTH_SHORT).show();
                    String devOtp = response.body().getData();
                    if (!TextUtils.isEmpty(devOtp)) {
                        Toast.makeText(OtpVerifyActivity.this, "Verification OTP: " + devOtp, Toast.LENGTH_LONG).show();
                    }
                    startCountdown();
                } else {
                    canResend = true;
                    b.tvResend.setText("Resend OTP");
                    b.tvResend.setTextColor(getColor(R.color.primary_blue));
                    Toast.makeText(OtpVerifyActivity.this, "Failed to resend OTP", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(retrofit2.Call<com.nexusrail.core.model.ApiResponse<String>> call, Throwable t) {
                canResend = true;
                b.tvResend.setText("Resend OTP");
                b.tvResend.setTextColor(getColor(R.color.primary_blue));
                Toast.makeText(OtpVerifyActivity.this, "Network Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void startCountdown() {
        if (timer != null) timer.cancel();
        canResend = false;
        timer = new CountDownTimer(60000, 1000) {
            @Override public void onTick(long ms) {
                long s = ms / 1000;
                b.tvResend.setText(String.format(
                        java.util.Locale.getDefault(), "Resend OTP in 0:%02d", s));
                b.tvResend.setTextColor(getColor(R.color.text_secondary));
            }
            @Override public void onFinish() {
                canResend = true;
                b.tvResend.setText("Resend OTP");
                b.tvResend.setTextColor(getColor(R.color.primary_blue));
            }
        }.start();
    }

    private void shakeOtpBoxes() {
        android.animation.ObjectAnimator.ofFloat(b.otpRow, "translationX",
                0f, 14f, -14f, 8f, -8f, 0f).setDuration(400).start();
        EditText[] fields = {b.otp1,b.otp2,b.otp3,b.otp4,b.otp5,b.otp6};
        for (EditText f : fields)
            f.setBackgroundResource(R.drawable.bg_otp_box_error);
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            for (EditText f : fields)
                f.setBackgroundResource(TextUtils.isEmpty(f.getText())
                        ? R.drawable.bg_otp_box : R.drawable.bg_otp_box_filled);
        }, 600);
    }

    private String maskPhone(String p) {
        if (p == null || p.length() < 4) return p;
        return p.substring(0, p.length() - 4).replaceAll("\\d", "*")
                + p.substring(p.length() - 4);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) timer.cancel();
    }
}