package com.nexusrail.core.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.MutableLiveData;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.tabs.TabLayout;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ActivityManageLostFoundBinding;
import com.nexusrail.core.model.LostItem;
import com.nexusrail.core.repository.LostFoundRepository;
import java.util.ArrayList;
import java.util.List;

/**
 * Re-using ActivityManageLostFoundBinding as the layouts are identical for Admin and Staff.
 */
public class AdminLostFoundActivity extends AppCompatActivity {
    private ActivityManageLostFoundBinding b;
    private LostFoundRepository repo;
    private LostItemAdapter adapter;
    private String currentFilter = "LOST";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityManageLostFoundBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        repo = new LostFoundRepository(this);
        setupRecycler();
        setupTabs();
        
        b.btnBack.setOnClickListener(v -> finish());
        loadData();
    }

    private void setupRecycler() {
        adapter = new LostItemAdapter(new ArrayList<>());
        b.rvItems.setLayoutManager(new LinearLayoutManager(this));
        b.rvItems.setAdapter(adapter);
    }

    private void setupTabs() {
        b.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentFilter = tab.getPosition() == 0 ? "LOST" : "FOUND";
                loadData();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void loadData() {
        MutableLiveData<List<LostItem>> success = new MutableLiveData<>();
        MutableLiveData<String> error = new MutableLiveData<>();
        
        repo.getAllReports(currentFilter, null, success, error);
        
        success.observe(this, items -> {
            adapter.update(items);
        });
        
        error.observe(this, err -> Toast.makeText(this, "Failed to load: " + err, Toast.LENGTH_SHORT).show());
    }

    class LostItemAdapter extends RecyclerView.Adapter<LostItemAdapter.VH> {
        private List<LostItem> items;
        LostItemAdapter(List<LostItem> items) { this.items = items; }
        void update(List<LostItem> newItems) { this.items = newItems; notifyDataSetChanged(); }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_lost_row, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            LostItem item = items.get(position);
            holder.tvName.setText(item.getItemName());
            holder.tvCategory.setText(item.getCategory() != null ? item.getCategory() : "General");
            holder.tvStatus.setText(item.getStatus());

            String reporterInfo = "Reported by: " + (item.getReporterName() != null ? item.getReporterName() : "Unknown");
            if (item.getReporterPhone() != null) reporterInfo += " (" + item.getReporterPhone() + ")";
            holder.tvReporter.setText(reporterInfo);
            holder.tvReporter.setVisibility(View.VISIBLE);

            // Status Styling
            int bgRes = R.drawable.bg_status_pending;
            int textColor = getResources().getColor(R.color.text_secondary);

            String status = item.getStatus() != null ? item.getStatus().toUpperCase() : "PENDING";
            switch (status) {
                case "MATCHED":
                    bgRes = R.drawable.bg_status_matched;
                    textColor = getResources().getColor(R.color.status_matched_text);
                    break;
                case "RESOLVED":
                case "RETURNED":
                    bgRes = R.drawable.bg_status_returned;
                    textColor = getResources().getColor(R.color.status_returned_text);
                    break;
                case "CANCELLED":
                    bgRes = R.drawable.bg_status_pending; 
                    textColor = getResources().getColor(R.color.error_red);
                    break;
            }
            holder.tvStatus.setBackgroundResource(bgRes);
            holder.tvStatus.setTextColor(textColor);
            
            String date = item.getCreatedAt() != null && item.getCreatedAt().length() >= 10 
                ? item.getCreatedAt().substring(0, 10) : item.getDateOfIncident();
            holder.tvDate.setText(date);
            
            String location = "Train: " + (item.getTrainNumber() != null ? item.getTrainNumber() : "N/A");
            if (item.getCoachNumber() != null) location += " / " + item.getCoachNumber();
            holder.tvLocation.setText(location);
            
            if (item.getPhotoUrls() != null && !item.getPhotoUrls().isEmpty()) {
                Glide.with(holder.itemView).load(item.getPhotoUrls().get(0))
                        .circleCrop()
                        .placeholder(R.drawable.ic_lost_item_placeholder)
                        .into(holder.ivPhoto);
            }

            holder.itemView.setOnClickListener(v -> showAdminOptionsDialog(item));
        }

        @Override public int getItemCount() { return items.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvCategory, tvStatus, tvDate, tvLocation, tvReporter;
            ShapeableImageView ivPhoto;
            VH(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvItemName);
                tvCategory = v.findViewById(R.id.tvCategory);
                tvStatus = v.findViewById(R.id.tvStatus);
                tvDate = v.findViewById(R.id.tvDate);
                tvLocation = v.findViewById(R.id.tvLocation);
                tvReporter = v.findViewById(R.id.tvReporter);
                ivPhoto = v.findViewById(R.id.ivItemPhoto);
            }
        }
    }

    private void showAdminOptionsDialog(LostItem item) {
        String[] options = {"Update Status", "Delete Report"};
        new AlertDialog.Builder(this)
                .setTitle(item.getItemName())
                .setItems(options, (dialog, which) -> {
                    if (which == 0) showUpdateStatusDialog(item);
                    else if (which == 1) confirmDelete(item);
                })
                .show();
    }

    private void showUpdateStatusDialog(LostItem item) {
        String[] statuses = {"PENDING", "MATCHED", "RESOLVED", "CANCELLED"};
        new AlertDialog.Builder(this)
                .setTitle("Update Status")
                .setItems(statuses, (dialog, which) -> {
                    updateStatus(item.getId(), statuses[which]);
                })
                .show();
    }

    private void updateStatus(String itemId, String newStatus) {
        MutableLiveData<LostItem> success = new MutableLiveData<>();
        MutableLiveData<String> error = new MutableLiveData<>();
        repo.updateStatus(itemId, newStatus, success, error);
        success.observe(this, updatedItem -> {
            Toast.makeText(this, "Status updated to " + newStatus, Toast.LENGTH_SHORT).show();
            loadData();
        });
        error.observe(this, err -> Toast.makeText(this, err, Toast.LENGTH_SHORT).show());
    }

    private void confirmDelete(LostItem item) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Report")
                .setMessage("Are you sure you want to delete this report?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    // Using AdminRepository for delete if repo doesn't have it
                    new com.nexusrail.core.repository.AdminRepository(this).deleteLostFoundItem(item.getId(), new MutableLiveData<>(), new MutableLiveData<>());
                    Toast.makeText(this, "Report deleted", Toast.LENGTH_SHORT).show();
                    loadData();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
