package com.nexusrail.core.ui;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;
import com.google.firebase.messaging.FirebaseMessaging;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ActivityMainBinding;
import com.nexusrail.core.ui.booking.SearchTrainActivity;
import com.nexusrail.core.ui.lostandfound.LostFoundFragment;
import com.nexusrail.core.ui.profile.ProfileFragment;
import com.nexusrail.core.ui.tickets.MyTicketsFragment;
import com.nexusrail.core.utils.SessionManager;

public class MainActivity extends AppCompatActivity
        implements NavigationBarView.OnItemSelectedListener {

    private ActivityMainBinding b;
    private Fragment activeFragment;

    // Fragment instances — kept alive to preserve state
    private final HomeFragment     homeFragment     = new HomeFragment();
    private final MyTicketsFragment ticketsFragment = new MyTicketsFragment();
    private final LostFoundFragment lostFoundFragment= new LostFoundFragment();
    private final ProfileFragment  profileFragment  = new ProfileFragment();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        setupBottomNav();
        setupFab();
        handleIncomingIntent(getIntent());
        subscribeFcmTopics();

        // Load home on first launch
        if (savedInstanceState == null) {
            b.bottomNav.setSelectedItemId(R.id.nav_home);
        }
    }

    // ─── Bottom Nav Setup ────────────────────────────────────────────────────

    private void setupBottomNav() {
        b.bottomNav.setOnItemSelectedListener(this);

        // Pre-add all fragments (hidden) to avoid recreation on tab switch
        getSupportFragmentManager().beginTransaction()
                .add(R.id.fragmentContainer, profileFragment,   "profile").hide(profileFragment)
                .add(R.id.fragmentContainer, lostFoundFragment, "lostfound").hide(lostFoundFragment)
                .add(R.id.fragmentContainer, ticketsFragment,   "tickets").hide(ticketsFragment)
                .add(R.id.fragmentContainer, homeFragment,      "home")
                .commit();

        activeFragment = homeFragment;
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.nav_home) {
            switchFragment(homeFragment);
        } else if (id == R.id.nav_tickets) {
            switchFragment(ticketsFragment);
        } else if (id == R.id.nav_lost_found) {
            switchFragment(lostFoundFragment);
        } else if (id == R.id.nav_profile) {
            switchFragment(profileFragment);
        }

        // Animate nav item
        animateNavItem(item);
        return true;
    }

    private void switchFragment(Fragment target) {
        if (target == activeFragment) return;

        getSupportFragmentManager().beginTransaction()
                .setCustomAnimations(
                        R.anim.fade_in,     R.anim.fade_out,
                        R.anim.fade_in,     R.anim.fade_out)
                .hide(activeFragment)
                .show(target)
                .commit();

        activeFragment = target;
    }

    private void loadFragment(Fragment fragment, boolean addToBack) {
        FragmentTransaction tx = getSupportFragmentManager().beginTransaction();
        tx.setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left,
                R.anim.slide_in_left,  R.anim.slide_out_right);
        tx.replace(R.id.fragmentContainer, fragment);
        if (addToBack) tx.addToBackStack(null);
        tx.commit();
    }

    private void animateNavItem(MenuItem item) {
        // Pulse the icon
        View iconView = b.bottomNav.findViewById(item.getItemId());
        if (iconView != null) {
            iconView.animate()
                    .scaleX(1.15f).scaleY(1.15f).setDuration(120)
                    .withEndAction(() ->
                            iconView.animate().scaleX(1f).scaleY(1f)
                                    .setDuration(120).start())
                    .start();
        }
    }

    // ─── FAB (Book Train) ────────────────────────────────────────────────────

    private void setupFab() {
        b.fabBook.setOnClickListener(v -> {
            // Scale animation on press
            b.fabBook.animate().scaleX(0.85f).scaleY(0.85f).setDuration(100)
                    .withEndAction(() -> {
                        b.fabBook.animate().scaleX(1f).scaleY(1f).setDuration(100).start();
                        startActivity(new Intent(this, SearchTrainActivity.class));
                        overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
                    }).start();
        });

        // Animate FAB entry
        b.fabBook.setScaleX(0f);
        b.fabBook.setScaleY(0f);
        b.fabBook.postDelayed(() ->
                b.fabBook.animate().scaleX(1f).scaleY(1f)
                        .setDuration(400)
                        .setInterpolator(new android.view.animation.OvershootInterpolator())
                        .start(), 300);
    }

    // ─── Public navigation (called from fragments) ───────────────────────────

    public void navigateToTab(int navItemId) {
        b.bottomNav.setSelectedItemId(navItemId);
    }

    // ─── Handle Notification Deep Links ─────────────────────────────────────

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIncomingIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        handleIncomingIntent(getIntent());
    }

    private void handleIncomingIntent(Intent intent) {
        if (intent == null) return;
        String type = intent.getStringExtra("notificationType");
        if (type == null) return;

        switch (type) {
            case "booking":
                b.bottomNav.setSelectedItemId(R.id.nav_tickets);
                break;
            case "lostfound":
            case "match":
                b.bottomNav.setSelectedItemId(R.id.nav_lost_found);
                break;
        }

        // Handle explicit tab override
        String tab = intent.getStringExtra("tab");
        if ("tickets".equals(tab)) {
            b.bottomNav.setSelectedItemId(R.id.nav_tickets);
            // Clear the extra so it doesn't trigger again
            intent.removeExtra("tab");
        }
    }

    // ─── FCM Topic Subscriptions ─────────────────────────────────────────────

    private void subscribeFcmTopics() {
        String uid = SessionManager.getInstance(this).getUid();
        if (uid != null && !uid.isEmpty()) {
            FirebaseMessaging.getInstance()
                    .subscribeToTopic("user_" + uid);
            FirebaseMessaging.getInstance()
                    .subscribeToTopic("all_users");
        }
    }

    // ─── Back press handling ─────────────────────────────────────────────────

    @Override
    public void onBackPressed() {
        // If not on home tab, go back to home
        if (activeFragment != homeFragment) {
            b.bottomNav.setSelectedItemId(R.id.nav_home);
        } else {
            super.onBackPressed();
        }
    }
}