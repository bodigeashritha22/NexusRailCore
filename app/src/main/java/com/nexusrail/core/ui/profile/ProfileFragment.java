package com.nexusrail.core.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.FragmentProfileBinding;
import com.nexusrail.core.repository.AuthRepository;
import com.nexusrail.core.ui.auth.LoginActivity;
import com.nexusrail.core.utils.SessionManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding b;
    private SessionManager session;
    private AuthRepository authRepo;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentProfileBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        session  = SessionManager.getInstance(requireContext());
        authRepo = new AuthRepository(requireContext());

        loadProfileData();
        setupClickListeners();
        animateEntry();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadProfileData();
    }

    private void loadProfileData() {
        // Basic Info
        b.tvUserName.setText(session.getName());
        b.tvUserEmail.setText(session.getEmail());

        String role = session.getRole();
        b.tvUserRole.setText(role != null && !role.isEmpty() ? 
                role.substring(0, 1).toUpperCase() + role.substring(1) + " Account" : "User Account");

        // Gender/Safety badge
        String gender = session.getGender();
        b.tvGenderBadge.setVisibility("female".equalsIgnoreCase(gender) ? View.VISIBLE : View.GONE);

        // Stats
        b.tvTripsCount.setText(String.valueOf(session.getTotalTrips()));
        b.tvRatingValue.setText(String.format(java.util.Locale.getDefault(), "%.1f", session.getRating()));
        b.tvAwardsCount.setText("2");

        // Profile Photo Logic
        String photoUrl = session.getPhotoUrl();
        FirebaseUser fbUser = FirebaseAuth.getInstance().getCurrentUser();
        
        boolean hasValidUrl = photoUrl != null && !photoUrl.isEmpty() && !photoUrl.equalsIgnoreCase("null");
        
        if (hasValidUrl) {
            // Priority 1: User selected avatar
            showAvatarImage(photoUrl);
        } else if (fbUser != null && fbUser.getPhotoUrl() != null) {
            // Priority 2: Firebase profile pic
            showAvatarImage(fbUser.getPhotoUrl().toString());
        } else {
            // Priority 3: Initials
            showAvatarInitials();
        }

        // Verification status
        if (fbUser != null) {
            b.tvEmailVerified.setText(fbUser.isEmailVerified() ? "Verified Account" : "Unverified Account");
            b.tvEmailVerified.setTextColor(requireContext().getColor(
                    fbUser.isEmailVerified() ? R.color.success_green : R.color.strength_weak));
        }
    }

    private void showAvatarImage(String url) {
        b.tvAvatarInitials.setVisibility(View.GONE);
        
        // Check if the URL is one of our preset drawable names
        int resId = requireContext().getResources().getIdentifier(
                url, "drawable", requireContext().getPackageName());

        if (resId != 0) {
            b.ivAvatar.setImageResource(resId);
        } else {
            Glide.with(this)
                    .load(url)
                    .placeholder(R.drawable.ic_default_avatar)
                    .error(R.drawable.ic_default_avatar)
                    .into(b.ivAvatar);
        }
    }

    private void showAvatarInitials() {
        String name = session.getName();
        if (name != null && !name.isEmpty()) {
            b.tvAvatarInitials.setVisibility(View.VISIBLE);
            b.tvAvatarInitials.setText(getInitials(name));
            b.ivAvatar.setImageResource(R.drawable.bg_initials_avatar);
        } else {
            b.tvAvatarInitials.setVisibility(View.GONE);
            b.ivAvatar.setImageResource(R.drawable.ic_default_avatar);
        }
    }

    private void animateEntry() {
        View[] views = {b.ivAvatar, b.tvUserName, b.cardAvatar, b.layoutMenu};
        for (int i = 0; i < views.length; i++) {
            if (views[i] == null) continue;
            views[i].setAlpha(0f);
            views[i].setTranslationY(20f);
            views[i].animate().alpha(1f).translationY(0f)
                    .setDuration(400).setStartDelay(i * 100L)
                    .setInterpolator(new DecelerateInterpolator()).start();
        }
    }

    private void setupClickListeners() {
        b.fabEditAvatar.setOnClickListener(v -> showAvatarPickerDialog());

        b.menuEditProfile.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), EditProfileActivity.class);
            startActivity(intent);
            requireActivity().overridePendingTransition(
                    R.anim.slide_in_right, R.anim.slide_out_left);
        });

        b.menuChangePassword.setOnClickListener(v -> showChangePasswordDialog());

        b.menuNotifications.setOnClickListener(v ->
                Toast.makeText(requireContext(),
                        "Notification settings", Toast.LENGTH_SHORT).show());

        b.menuMyBookings.setOnClickListener(v -> {
            // Navigate to tickets tab in MainActivity
            if (getActivity() instanceof com.nexusrail.core.ui.MainActivity) {
                ((com.nexusrail.core.ui.MainActivity) getActivity())
                        .navigateToTab(R.id.nav_tickets);
            }
        });

        b.menuLostFound.setOnClickListener(v -> {
            if (getActivity() instanceof com.nexusrail.core.ui.MainActivity) {
                ((com.nexusrail.core.ui.MainActivity) getActivity())
                        .navigateToTab(R.id.nav_lost_found);
            }
        });

        b.menuAbout.setOnClickListener(v ->
                new AlertDialog.Builder(requireContext())
                        .setTitle("NexusRail Core")
                        .setMessage("Version 1.0.0\n\nYour complete railway companion.\nBooking · Lost & Found · Women-safe seating")
                        .setPositiveButton("OK", null)
                        .show());

        b.btnLogout.setOnClickListener(v -> showLogoutDialog());
    }

    private void showChangePasswordDialog() {
        android.app.AlertDialog.Builder builder =
                new android.app.AlertDialog.Builder(requireContext());
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_change_password, null);
        builder.setView(dialogView)
                .setTitle("Change Password")
                .setPositiveButton("Send Reset Email", (d, w) -> {
                    String email = session.getEmail();
                    androidx.lifecycle.MutableLiveData<Boolean> s =
                            new androidx.lifecycle.MutableLiveData<>();
                    androidx.lifecycle.MutableLiveData<String> e  =
                            new androidx.lifecycle.MutableLiveData<>();
                    authRepo.sendPasswordReset(email, s, e);
                    s.observe(getViewLifecycleOwner(), ok -> {
                        if (Boolean.TRUE.equals(ok))
                            Toast.makeText(requireContext(),
                                    "Reset email sent to " + email,
                                    Toast.LENGTH_LONG).show();
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout", (d, w) -> {
                    authRepo.logout();
                    Intent intent = new Intent(requireContext(), LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    requireActivity().overridePendingTransition(
                            R.anim.fade_in, R.anim.fade_out);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAvatarPickerDialog() {
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_avatar_picker, null);
        androidx.recyclerview.widget.RecyclerView rv = view.findViewById(R.id.rvAvatars);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(view)
                .create();

        AvatarAdapter adapter = new AvatarAdapter(AvatarAdapter.PRESET_AVATARS, session.getPhotoUrl(), url -> {
            updateUserAvatar(url);
            dialog.dismiss();
        });
        rv.setAdapter(adapter);
        dialog.show();
    }

    private void updateUserAvatar(String url) {
        b.ivAvatar.setAlpha(0.5f);
        java.util.Map<String, String> body = new java.util.HashMap<>();
        body.put("photoUrl", url);

        androidx.lifecycle.MutableLiveData<com.nexusrail.core.model.User> s = new androidx.lifecycle.MutableLiveData<>();
        androidx.lifecycle.MutableLiveData<String> e = new androidx.lifecycle.MutableLiveData<>();

        authRepo.updateProfile(body, s, e);

        s.observe(getViewLifecycleOwner(), user -> {
            b.ivAvatar.setAlpha(1.0f);
            session.setPhotoUrl(url); 
            showAvatarImage(url);
            Toast.makeText(requireContext(), "Avatar updated!", Toast.LENGTH_SHORT).show();
        });

        e.observe(getViewLifecycleOwner(), err -> {
            b.ivAvatar.setAlpha(1.0f);
            Toast.makeText(requireContext(), "Error: " + err, Toast.LENGTH_SHORT).show();
        });
    }

    private String getInitials(String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 0) return "?";
        if (parts.length == 1) return parts[0].substring(0, 1).toUpperCase();
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1))
                .toUpperCase();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}