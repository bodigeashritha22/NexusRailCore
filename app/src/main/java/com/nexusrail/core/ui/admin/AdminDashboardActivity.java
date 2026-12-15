package com.nexusrail.core.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.MutableLiveData;
import com.nexusrail.core.databinding.ActivityAdminDashboardBinding;
import com.nexusrail.core.model.ApiResponse;
import com.nexusrail.core.model.LostItem;
import com.nexusrail.core.model.Train;
import com.nexusrail.core.network.ApiClient;
import com.nexusrail.core.repository.AdminRepository;
import com.nexusrail.core.utils.SessionManager;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminDashboardActivity extends AppCompatActivity {

    private ActivityAdminDashboardBinding b;
    private AdminRepository adminRepo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityAdminDashboardBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        adminRepo = new AdminRepository(this);

        setupClickListeners();
        loadDashboardStats();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDashboardStats();
    }

    // ─── STATS LOADING ─────────────────────────────────────────

    private void loadDashboardStats() {
        setStatsLoading(true);
        loadAdminStats();
    }

    private void setStatsLoading(boolean loading) {
        if (loading) {
            b.tvActiveTrains.setText("...");
            b.tvLostCount.setText("...");
            b.tvFoundCount.setText("...");
            b.tvSolvedCount.setText("...");
        }
    }

    private void loadAdminStats() {

        ApiClient.getService().getAdminStats().enqueue(
                new Callback<ApiResponse<Map<String, Integer>>>() {

                    @Override
                    public void onResponse(Call<ApiResponse<Map<String, Integer>>> call,
                                           Response<ApiResponse<Map<String, Integer>>> response) {

                        if (response.isSuccessful() && response.body() != null
                                && response.body().isSuccess()) {

                            Map<String, Integer> stats = response.body().getData();

                            if (stats == null) stats = new HashMap<>();

                            final Map<String, Integer> finalStats = stats;

                            runOnUiThread(() -> {
                                b.tvActiveTrains.setText(getValue(finalStats, "active_trains"));
                                b.tvLostCount.setText(getValue(finalStats, "lost_reports"));
                                b.tvFoundCount.setText(getValue(finalStats, "found_reports"));
                                b.tvSolvedCount.setText(getValue(finalStats, "solved_cases"));

                                // Update badge if there are open cases
                                int lost = finalStats.getOrDefault("lost_reports", 0);
                                int found = finalStats.getOrDefault("found_reports", 0);
                                int total = lost + found;

                                if (total > 0) {
                                    b.tvLostFoundBadge.setVisibility(View.VISIBLE);
                                    b.tvLostFoundBadge.setText(String.valueOf(total));
                                } else {
                                    b.tvLostFoundBadge.setVisibility(View.GONE);
                                }
                            });

                        } else {
                            loadFallbackStats();
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Map<String, Integer>>> call, Throwable t) {
                        android.util.Log.e("AdminDashboard", "Stats failure: " + t.getMessage());
                        loadFallbackStats();
                    }
                }
        );
    }

    // ─── FALLBACK ─────────────────────────────────────────────

    private void loadFallbackStats() {
        loadTrainCountFallback();
        loadLostFoundFallback();
    }

    private void loadLostFoundFallback() {
        // In a real app, you'd fetch from a LostFoundRepository
        // For now, we'll just set them to 0 if API fails
        b.tvLostCount.setText("0");
        b.tvFoundCount.setText("0");
        b.tvSolvedCount.setText("0");
        b.tvLostFoundBadge.setVisibility(View.GONE);
    }

    private void loadTrainCountFallback() {

        MutableLiveData<List<Train>> success = new MutableLiveData<>();
        MutableLiveData<String> error = new MutableLiveData<>();

        adminRepo.getAllTrains(success, error);

        success.observe(this, trains -> {
            if (trains != null) {
                b.tvActiveTrains.setText(String.valueOf(trains.size()));
            } else {
                b.tvActiveTrains.setText("0");
            }
        });

        error.observe(this, err -> b.tvActiveTrains.setText("0"));
    }


    // ─── SAFE VALUE GETTER ─────────────────────────────────────

    private String getValue(Map<String, Integer> map, String key) {
        if (map == null) return "0";
        Integer value = map.get(key);
        return value != null ? String.valueOf(value) : "0";
    }

    // ─── CLICK LISTENERS ──────────────────────────────────────

    private void setupClickListeners() {

        b.btnManageTrains.setOnClickListener(v ->
                startActivity(new Intent(this, ManageTrainsActivity.class)));

        b.btnManageBookings.setOnClickListener(v ->
                startActivity(new Intent(this, AllBookingsActivity.class)));

        b.btnManageUsers.setOnClickListener(v ->
                startActivity(new Intent(this, ManageUsersActivity.class)));

        b.btnManageStaff.setOnClickListener(v ->
                startActivity(new Intent(this, ManageStaffActivity.class)));

        b.btnLostAndFound.setOnClickListener(v -> {
            // Re-using the same management activity as Staff for consistency
            Intent intent = new Intent(this, com.nexusrail.core.ui.staff.ManageLostFoundActivity.class);
            startActivity(intent);
        });

        b.btnLogout.setOnClickListener(v -> {
            SessionManager.getInstance(this).logout();

            Intent intent = new Intent(this,
                    com.nexusrail.core.ui.auth.LoginActivity.class);

            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

            startActivity(intent);
            finish();
        });
    }
}