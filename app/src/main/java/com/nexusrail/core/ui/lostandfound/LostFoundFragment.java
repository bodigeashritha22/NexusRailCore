package com.nexusrail.core.ui.lostandfound;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.MutableLiveData;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.FragmentLostFoundBinding;
import com.nexusrail.core.model.LostItem;
import com.nexusrail.core.repository.LostFoundRepository;
import java.util.ArrayList;
import java.util.List;

public class LostFoundFragment extends Fragment {

    private FragmentLostFoundBinding b;
    private LostFoundRepository repo;
    private LostItemAdapter adapter;
    private String activeTab = "LOST";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentLostFoundBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = new LostFoundRepository(requireContext());
        setupTabs();
        setupRecycler();
        setupClickListeners();
        loadReports();
        animateEntry();
    }

    private void animateEntry() {
        b.fabReportLost.setScaleX(0f);
        b.fabReportLost.setScaleY(0f);
        b.fabReportLost.animate().scaleX(1f).scaleY(1f)
                .setDuration(400).setStartDelay(300)
                .setInterpolator(new android.view.animation.OvershootInterpolator())
                .start();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadReports();
    }

    private void setupTabs() {
        b.tabLost.setOnClickListener(v  -> switchTab("LOST"));
        b.tabFound.setOnClickListener(v -> switchTab("FOUND"));
    }

    private void switchTab(String tab) {
        activeTab = tab;
        boolean isLost = "LOST".equals(tab);

        b.tabLost.setBackgroundResource(
                isLost ? R.drawable.bg_tab_active : R.drawable.bg_tab_inactive);
        b.tabFound.setBackgroundResource(
                isLost ? R.drawable.bg_tab_inactive : R.drawable.bg_tab_active);
        b.tabLost.setTextColor(requireContext().getColor(
                isLost ? R.color.white : R.color.text_secondary));
        b.tabFound.setTextColor(requireContext().getColor(
                isLost ? R.color.text_secondary : R.color.white));

        // Animate tab switch
        b.rvItems.setAlpha(0f);
        b.rvItems.animate().alpha(1f).setDuration(250).start();

        loadReports();
    }

    private void setupRecycler() {
        adapter = new LostItemAdapter(new ArrayList<>(), item -> {
            Intent intent = new Intent(requireContext(), LostItemDetailActivity.class);
            intent.putExtra("item", item); // Pass the whole object
            startActivity(intent);
            requireActivity().overridePendingTransition(
                    R.anim.slide_in_right, R.anim.slide_out_left);
        });
        b.rvItems.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.rvItems.setAdapter(adapter);
    }

    private void setupClickListeners() {
        b.fabReportLost.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), ReportLostActivity.class);
            startActivity(intent);
            requireActivity().overridePendingTransition(
                    R.anim.slide_in_right, R.anim.slide_out_left);
        });

        b.btnReportFound.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), ReportFoundActivity.class);
            startActivity(intent);
            requireActivity().overridePendingTransition(
                    R.anim.slide_in_right, R.anim.slide_out_left);
        });
    }

    private void loadReports() {
        b.shimmer.startShimmer();
        b.shimmer.setVisibility(View.VISIBLE);
        b.rvItems.setVisibility(View.GONE);
        b.tvEmpty.setVisibility(View.GONE);

        MutableLiveData<List<LostItem>> successLive = new MutableLiveData<>();
        MutableLiveData<String>         errorLive   = new MutableLiveData<>();

        // Switched from getMyReports to getAllReports so users can see public listings
        repo.getAllReports(successLive, errorLive);

        successLive.observe(getViewLifecycleOwner(), items -> {
            b.shimmer.stopShimmer();
            b.shimmer.setVisibility(View.GONE);

            // Filter by active tab
            List<LostItem> filtered = new ArrayList<>();
            if (items != null) {
                for (LostItem item : items) {
                    if (activeTab.equals(item.getType())) filtered.add(item);
                }
            }

            if (filtered.isEmpty()) {
                b.tvEmpty.setVisibility(View.VISIBLE);
                b.tvEmpty.setText("No " + activeTab.toLowerCase()
                        + " item reports yet");
            } else {
                b.rvItems.setVisibility(View.VISIBLE);
                adapter.updateData(filtered);
            }
        });

        errorLive.observe(getViewLifecycleOwner(), err -> {
            b.shimmer.stopShimmer();
            b.shimmer.setVisibility(View.GONE);
            b.tvEmpty.setVisibility(View.VISIBLE);
            b.tvEmpty.setText("Error: " + err);
        });
    }

    // ─── LostItem Adapter ────────────────────────────────────────────────────

    static class LostItemAdapter
            extends RecyclerView.Adapter<LostItemAdapter.VH> {

        interface OnItemClick { void onClick(LostItem item); }

        private List<LostItem> items;
        private final OnItemClick listener;

        LostItemAdapter(List<LostItem> items, OnItemClick l) {
            this.items    = items;
            this.listener = l;
        }

        void updateData(List<LostItem> newData) {
            this.items = newData;
            notifyDataSetChanged();
        }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int type) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_lost_row, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH h, int pos) {
            LostItem item = items.get(pos);
            h.tvItemName.setText(item.getItemName());
            h.tvCategory.setText(item.getCategory() != null ? item.getCategory() : "General");
            
            String location = "";
            if (item.getTrainNumber() != null) location += "Train " + item.getTrainNumber();
            if (item.getCoachNumber() != null) location += " / " + item.getCoachNumber();
            if (item.getSeatNumber() != null) location += "-" + item.getSeatNumber();
            h.tvLocation.setText(location.isEmpty() ? "Station: " + item.getStationName() : location);

            h.tvDate.setText(item.getCreatedAt() != null && item.getCreatedAt().length() >= 10 
                    ? item.getCreatedAt().substring(0, 10) : (item.getCreatedAt() != null ? item.getCreatedAt() : ""));
            h.tvStatus.setText(item.getStatus() != null ? item.getStatus().toUpperCase() : "OPEN");

            // Status color based on status
            int statusColor;
            String status = item.getStatus() != null ? item.getStatus().toUpperCase() : "OPEN";
            if ("MATCHED".equals(status)) {
                statusColor = R.color.success_green;
            } else if ("RETURNED".equals(status)) {
                statusColor = R.color.primary_blue;
            } else {
                statusColor = R.color.accent_orange;
            }
            h.tvStatus.setTextColor(h.itemView.getContext().getColor(statusColor));
            
            // Apply background tint to status pill
            if (h.tvStatus.getBackground() != null) {
                int colorValue = h.itemView.getContext().getColor(statusColor);
                h.tvStatus.getBackground().setTint(0x20000000 | (colorValue & 0x00FFFFFF));
            }

            // Load photo if present
            List<String> photos = item.getPhotoUrls();
            String photoUrl = (photos != null && !photos.isEmpty()) ? photos.get(0) : null;
            
            if (photoUrl != null && !photoUrl.isEmpty()) {
                h.ivPhoto.setVisibility(View.VISIBLE);
                Glide.with(h.itemView.getContext())
                        .load(photoUrl)
                        .placeholder(R.drawable.ic_lost_item_placeholder)
                        .error(R.drawable.ic_lost_item_placeholder)
                        .circleCrop()
                        .into(h.ivPhoto);
            } else {
                h.ivPhoto.setVisibility(View.GONE);
            }

            h.itemView.setOnClickListener(v -> listener.onClick(item));
        }

        @Override public int getItemCount() { return items.size(); }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvItemName, tvCategory, tvDate, tvStatus, tvLocation;
            com.google.android.material.imageview.ShapeableImageView ivPhoto;
            VH(View v) {
                super(v);
                tvItemName = v.findViewById(R.id.tvItemName);
                tvCategory = v.findViewById(R.id.tvCategory);
                tvLocation = v.findViewById(R.id.tvLocation);
                tvDate     = v.findViewById(R.id.tvDate);
                tvStatus   = v.findViewById(R.id.tvStatus);
                ivPhoto    = v.findViewById(R.id.ivItemPhoto);
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}