package com.nexusrail.core.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.MutableLiveData;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ActivityManageStaffBinding; // Reusing layout
import com.nexusrail.core.model.Ticket;
import com.nexusrail.core.repository.AdminRepository;
import java.util.ArrayList;
import java.util.List;

public class AllBookingsActivity extends AppCompatActivity {
    private ActivityManageStaffBinding b;
    private AdminRepository repository;
    private BookingAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityManageStaffBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        b.tvTitle.setText("Global Passenger Bookings");
        b.btnBack.setOnClickListener(v -> finish());
        repository = new AdminRepository(this);
        
        b.rvStaff.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BookingAdapter(new ArrayList<>());
        b.rvStaff.setAdapter(adapter);

        b.fabAddStaff.setVisibility(View.GONE);

        loadBookings();
    }

    private void loadBookings() {
        MutableLiveData<List<Ticket>> success = new MutableLiveData<>();
        MutableLiveData<String> error = new MutableLiveData<>();
        
        repository.getAllBookings(success, error);
        
        success.observe(this, tickets -> {
            if (tickets != null) {
                adapter.updateList(tickets);
            }
        });

        error.observe(this, msg -> Toast.makeText(this, msg, Toast.LENGTH_SHORT).show());
    }

    class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.ViewHolder> {
        private List<Ticket> list;

        BookingAdapter(List<Ticket> list) { this.list = list; }

        void updateList(List<Ticket> newList) {
            this.list = newList;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_2, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Ticket t = list.get(position);
            holder.text1.setText("PNR: " + (t.getPnrNumber() != null ? t.getPnrNumber() : "N/A") + " | " + (t.getTrainName() != null ? t.getTrainName() : "Unknown"));
            holder.text1.setTextColor(getResources().getColor(android.R.color.white));
            holder.text2.setText("Passenger: " + (t.getPassengerName() != null ? t.getPassengerName() : "N/A") + " | Status: " + (t.getBookingStatus() != null ? t.getBookingStatus() : "N/A"));
            holder.text2.setTextColor(getResources().getColor(android.R.color.darker_gray));
        }

        @Override
        public int getItemCount() { return list.size(); }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView text1, text2;
            ViewHolder(View v) {
                super(v);
                text1 = v.findViewById(android.R.id.text1);
                text2 = v.findViewById(android.R.id.text2);
            }
        }
    }
}
