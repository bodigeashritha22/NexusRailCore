package com.nexusrail.core.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import androidx.appcompat.app.AppCompatActivity;
import com.airbnb.lottie.LottieAnimationView;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ActivitySplashBinding;
import com.nexusrail.core.ui.auth.LoginActivity;
import com.nexusrail.core.ui.admin.AdminDashboardActivity;
import com.nexusrail.core.ui.staff.StaffDashboardActivity;
import com.nexusrail.core.utils.SessionManager;
import com.google.firebase.auth.FirebaseAuth;

public class SplashActivity extends AppCompatActivity {

    private ActivitySplashBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        startAnimations();
    }

    private void startAnimations() {
        // App logo and text fade in together
        binding.ivLogo.setAlpha(0f);
        binding.ivLogo.setTranslationY(30f);
        binding.tvAppName.setAlpha(0f);
        binding.tvAppName.setTranslationY(30f);
        binding.tvTagline.setAlpha(0f);
        binding.tvTagline.setTranslationY(30f);

        binding.ivLogo.animate().alpha(1f).translationY(0f)
                .setDuration(800).setInterpolator(new DecelerateInterpolator()).start();
        
        binding.tvAppName.animate().alpha(1f).translationY(0f)
                .setDuration(800).setStartDelay(200)
                .setInterpolator(new DecelerateInterpolator()).start();
        
        binding.tvTagline.animate().alpha(1f).translationY(0f)
                .setDuration(800).setStartDelay(400)
                .setInterpolator(new DecelerateInterpolator()).start();

        new Handler(Looper.getMainLooper()).postDelayed(this::navigate, 2500);
    }

    private void navigate() {
        // Always navigate to LoginActivity on startup as requested
        Intent intent = new Intent(this, LoginActivity.class);
        startActivity(intent);
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
        finish();
    }
}