package com.nexusrail.core.ui.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ItemStaffBinding;
import com.nexusrail.core.model.User;
import java.util.List;

public class StaffAdapter extends RecyclerView.Adapter<StaffAdapter.StaffViewHolder> {

    private final List<User> staffList;
    private final OnStaffClickListener listener;

    public interface OnStaffClickListener {
        void onRemoveStaff(User staff);
        void onAssignTrain(User staff);
    }

    public StaffAdapter(List<User> staffList, OnStaffClickListener listener) {
        this.staffList = staffList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public StaffViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemStaffBinding binding = ItemStaffBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new StaffViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull StaffViewHolder holder, int position) {
        User staff = staffList.get(position);
        holder.b.tvStaffName.setText(staff.getName());
        holder.b.tvStaffEmail.setText(staff.getEmail());
        String assignment = staff.getStaffStation();
        if (assignment != null && !assignment.isEmpty()) {
            holder.b.tvAssignment.setText("Assigned Train: " + assignment);
            holder.b.tvAssignment.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.success_green));
        } else {
            holder.b.tvAssignment.setText("No Train Assigned");
            holder.b.tvAssignment.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.error_red));
        }

        holder.b.btnRemoveStaff.setOnClickListener(v -> listener.onRemoveStaff(staff));
        holder.itemView.setOnClickListener(v -> listener.onAssignTrain(staff));
    }

    @Override
    public int getItemCount() {
        return staffList.size();
    }

    static class StaffViewHolder extends RecyclerView.ViewHolder {
        ItemStaffBinding b;
        public StaffViewHolder(ItemStaffBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
