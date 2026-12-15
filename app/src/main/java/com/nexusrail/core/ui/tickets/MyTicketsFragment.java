package com.nexusrail.core.ui.tickets;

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
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.FragmentMyTicketsBinding;
import com.nexusrail.core.model.Ticket;
import com.nexusrail.core.repository.BookingRepository;
import java.util.ArrayList;
import java.util.List;

public class MyTicketsFragment extends Fragment {

    private FragmentMyTicketsBinding b;
    private BookingRepository repo;
    private TicketAdapter adapter;
    private String activeFilter = "UPCOMING";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentMyTicketsBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = new BookingRepository(requireContext());
        setupFilterTabs();
        setupRecycler();
        loadTickets();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTickets();
    }

    private void setupFilterTabs() {
        b.tabUpcoming.setOnClickListener(v  -> switchFilter("UPCOMING"));
        b.tabCompleted.setOnClickListener(v -> switchFilter("COMPLETED"));
        b.tabCancelled.setOnClickListener(v -> switchFilter("CANCELLED"));
    }

    private void switchFilter(String filter) {
        activeFilter = filter;

        b.tabUpcoming.setBackgroundResource(
                "UPCOMING".equals(filter)
                        ? R.drawable.bg_tab_active : R.drawable.bg_tab_inactive);
        b.tabCompleted.setBackgroundResource(
                "COMPLETED".equals(filter)
                        ? R.drawable.bg_tab_active : R.drawable.bg_tab_inactive);
        b.tabCancelled.setBackgroundResource(
                "CANCELLED".equals(filter)
                        ? R.drawable.bg_tab_active : R.drawable.bg_tab_inactive);

        b.tabUpcoming.setTextColor(requireContext().getColor(
                "UPCOMING".equals(filter) ? R.color.white : R.color.text_secondary));
        b.tabCompleted.setTextColor(requireContext().getColor(
                "COMPLETED".equals(filter) ? R.color.white : R.color.text_secondary));
        b.tabCancelled.setTextColor(requireContext().getColor(
                "CANCELLED".equals(filter) ? R.color.white : R.color.text_secondary));

        b.rvTickets.setAlpha(0f);
        b.rvTickets.animate().alpha(1f).setDuration(250).start();

        loadTickets();
    }

    private void setupRecycler() {
        adapter = new TicketAdapter(new ArrayList<>(), ticket -> {
            Intent intent = new Intent(requireContext(),
                    TicketDetailActivity.class);
            intent.putExtra("ticketId",  ticket.getId());
            intent.putExtra("pnrNumber", ticket.getPnrNumber());
            startActivity(intent);
            requireActivity().overridePendingTransition(
                    R.anim.slide_in_right, R.anim.slide_out_left);
        });
        b.rvTickets.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.rvTickets.setAdapter(adapter);
    }

    private void loadTickets() {
        b.shimmer.startShimmer();
        b.shimmer.setVisibility(View.VISIBLE);
        b.rvTickets.setVisibility(View.GONE);
        b.tvEmpty.setVisibility(View.GONE);

        MutableLiveData<List<Ticket>> successLive = new MutableLiveData<>();
        MutableLiveData<String>       errorLive   = new MutableLiveData<>();

        repo.getMyTickets(successLive, errorLive);

        successLive.observe(getViewLifecycleOwner(), tickets -> {
            b.shimmer.stopShimmer();
            b.shimmer.setVisibility(View.GONE);

            List<Ticket> filtered = filterTickets(tickets);

            if (filtered.isEmpty()) {
                b.tvEmpty.setVisibility(View.VISIBLE);
                b.tvEmpty.setText("No " + activeFilter.toLowerCase()
                        + " tickets");
            } else {
                b.rvTickets.setVisibility(View.VISIBLE);
                adapter.updateData(filtered);
            }
        });

        errorLive.observe(getViewLifecycleOwner(), err -> {
            b.shimmer.stopShimmer();
            b.shimmer.setVisibility(View.GONE);
            b.tvEmpty.setVisibility(View.VISIBLE);
        });
    }

    private List<Ticket> filterTickets(List<Ticket> all) {
        if (all == null) return new ArrayList<>();
        List<Ticket> result = new ArrayList<>();
        String today = new java.text.SimpleDateFormat("yyyy-MM-dd",
                java.util.Locale.getDefault()).format(new java.util.Date());

        for (Ticket t : all) {
            String status = t.getBookingStatus() != null ? t.getBookingStatus().toUpperCase() : "CONFIRMED";
            String date = t.getJourneyDate();
            
            // If status is empty or "SUCCESS" from payment, treat as CONFIRMED
            if (status.isEmpty() || status.equals("SUCCESS") || status.equals("PAID")) {
                status = "CONFIRMED";
            }

            switch (activeFilter) {
                case "UPCOMING":
                    // Show if confirmed and (date is today or later OR date is missing)
                    if ("CONFIRMED".equals(status) && (date == null || date.isEmpty() || date.compareTo(today) >= 0))
                        result.add(t);
                    break;
                case "COMPLETED":
                    if ("COMPLETED".equals(status) || 
                       ("CONFIRMED".equals(status) && date != null && !date.isEmpty() && date.compareTo(today) < 0))
                        result.add(t);
                    break;
                case "CANCELLED":
                    if ("CANCELLED".equals(status))
                        result.add(t);
                    break;
            }
        }
        return result;
    }

    // ─── Ticket Adapter ──────────────────────────────────────────────────────

    static class TicketAdapter extends RecyclerView.Adapter<TicketAdapter.VH> {
        interface OnTicketClick { void onClick(Ticket ticket); }

        private List<Ticket> tickets;
        private final OnTicketClick listener;

        TicketAdapter(List<Ticket> t, OnTicketClick l) {
            this.tickets  = t;
            this.listener = l;
        }

        void updateData(List<Ticket> data) {
            this.tickets = data;
            notifyDataSetChanged();
        }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int type) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_ticket_row, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH h, int pos) {
            Ticket t = tickets.get(pos);
            h.tvDate.setText(t.getJourneyDate());
            h.tvTrainNo.setText(t.getTrainName() + " · " + t.getTrainNumber());
            h.tvFrom.setText(t.getFromStation());
            h.tvTo.setText(t.getToStation());
            
            String seatInfo = t.getCoachNumber() + "-" + t.getSeatNumber();
            if (t.getCoachClass() != null) seatInfo += " (" + t.getCoachClass() + ")";
            h.tvSeat.setText(seatInfo);
            
            h.tvFare.setText("₹" + String.format(java.util.Locale.getDefault(), "%.0f", t.getFare()));

            // Status pill color
            String status = t.getBookingStatus() != null ? t.getBookingStatus().toUpperCase() : "CONFIRMED";
            
            // Auto-complete status in UI if date passed
            String today = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(new java.util.Date());
            if ("CONFIRMED".equals(status) && t.getJourneyDate() != null && t.getJourneyDate().compareTo(today) < 0) {
                status = "COMPLETED";
            }
            
            h.tvStatus.setText(status);
            
            int color;
            if ("CONFIRMED".equals(status) || "COMPLETED".equals(status)) {
                color = h.itemView.getContext().getColor(R.color.success_green);
            } else if ("CANCELLED".equals(status)) {
                color = h.itemView.getContext().getColor(R.color.strength_weak);
            } else {
                color = h.itemView.getContext().getColor(R.color.accent_orange);
            }
            
            h.tvStatus.setTextColor(color);
            // Ensure background exists and tint it
            if (h.tvStatus.getBackground() != null) {
                h.tvStatus.getBackground().setTint(0x20000000 | (color & 0x00FFFFFF));
            }

            h.itemView.setOnClickListener(v -> listener.onClick(t));
        }

        @Override public int getItemCount() { return tickets.size(); }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvDate, tvTrainNo, tvFrom, tvTo, tvSeat, tvFare, tvStatus;
            VH(View v) {
                super(v);
                tvDate    = v.findViewById(R.id.tvDate);
                tvTrainNo = v.findViewById(R.id.tvTrainNo);
                tvFrom    = v.findViewById(R.id.tvFrom);
                tvTo      = v.findViewById(R.id.tvTo);
                tvSeat    = v.findViewById(R.id.tvSeat);
                tvFare    = v.findViewById(R.id.tvFare);
                tvStatus  = v.findViewById(R.id.tvStatus);
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}