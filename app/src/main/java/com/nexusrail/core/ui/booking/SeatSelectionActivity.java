package com.nexusrail.core.ui.booking;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.MutableLiveData;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ActivitySeatSelectionBinding;
import com.nexusrail.core.model.Seat;
import com.nexusrail.core.network.ApiClient;
import com.nexusrail.core.repository.BookingRepository;
import com.nexusrail.core.utils.SessionManager;
import java.util.*;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SeatSelectionActivity extends AppCompatActivity {

    private ActivitySeatSelectionBinding b;
    private SeatAdapter adapter;
    private List<Seat> seatList = new ArrayList<>();
    private List<Seat> selectedSeats = new ArrayList<>();
    private boolean isWomenUser;
    private boolean preferWomenSection = false;
    private String trainId, journeyDate, coachClass;

    private int seatCount = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivitySeatSelectionBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        trainId     = getIntent().getStringExtra("trainId");
        journeyDate = getIntent().getStringExtra("date");
        coachClass  = getIntent().getStringExtra("class");
        seatCount   = getIntent().getIntExtra("seatCount", 1);
        isWomenUser = "female".equalsIgnoreCase(
                SessionManager.getInstance(this).getGender());

        setupWomenToggle();
        setupRecyclerView();
        loadSeats();
        setupProceedButton();
    }

    private void setupWomenToggle() {
        if (isWomenUser && seatCount == 1) {
            b.womenPreferenceCard.setVisibility(View.VISIBLE);
            b.switchWomenSection.setOnCheckedChangeListener((btn, checked) -> {
                preferWomenSection = checked;
                b.tvWomenInfo.setText(checked
                        ? "Showing seats near other women passengers"
                        : "Showing all available seats");
                loadSeats();
            });
        } else {
            b.womenPreferenceCard.setVisibility(View.GONE);
            preferWomenSection = false;
        }
    }

    private void setupRecyclerView() {
        int spanCount = 5; // Default for SL/3AC
        int aisleCol = 3;

        if ("2AC".equals(coachClass)) {
            spanCount = 4;
            aisleCol = 2;
        } else if ("1AC".equals(coachClass)) {
            spanCount = 3;
            aisleCol = 1;
        } else if ("CC".equals(coachClass)) {
            spanCount = 6;
            aisleCol = 3;
        }

        final int finalSpanCount = spanCount;
        final int finalAisleCol = aisleCol;

        GridLayoutManager layoutManager = new GridLayoutManager(this, finalSpanCount);
        b.rvSeats.setLayoutManager(layoutManager);

        adapter = new SeatAdapter(seatList, isWomenUser, finalSpanCount, finalAisleCol, seat -> {
            if (!seat.isAvailable()) {
                Toast.makeText(this, "This seat is already booked", Toast.LENGTH_SHORT).show();
                return;
            }

            if (selectedSeats.contains(seat)) {
                selectedSeats.remove(seat);
            } else {
                if (selectedSeats.size() >= seatCount) {
                    Toast.makeText(this, "You can only select " + seatCount + " seats", Toast.LENGTH_SHORT).show();
                    return;
                }
                selectedSeats.add(seat);
            }

            adapter.setSelectedSeats(selectedSeats);
            updateSelectionUI();

            if (!isWomenUser && seat.isWomenSafe()) {
                Toast.makeText(this, "Note: This is a women-preferred seat.",
                        Toast.LENGTH_SHORT).show();
            }
        });

        b.rvSeats.setAdapter(adapter);
    }

    private void loadSeats() {
        b.shimmerLayout.startShimmer();
        b.shimmerLayout.setVisibility(View.VISIBLE);
        b.rvSeats.setVisibility(View.GONE);

        MutableLiveData<List<Seat>> successLive = new MutableLiveData<>();
        MutableLiveData<String> errorLive = new MutableLiveData<>();

        new BookingRepository(this).getSeats(trainId, journeyDate, coachClass, preferWomenSection, successLive, errorLive);

        successLive.observe(this, seats -> {
            b.shimmerLayout.stopShimmer();
            b.shimmerLayout.setVisibility(View.GONE);
            b.rvSeats.setVisibility(View.VISIBLE);

            if (seats != null) {
                seatList.clear();
                seatList.addAll(seats);
                adapter.notifyDataSetChanged();
                updateLegend();
            }
        });

        errorLive.observe(this, err -> {
            b.shimmerLayout.stopShimmer();
            Toast.makeText(SeatSelectionActivity.this, "Failed to load seats: " + err, Toast.LENGTH_SHORT).show();
        });
    }

    private void updateLegend() {
        long womenCount = seatList.stream()
                .filter(s -> "WOMEN_RESERVED".equals(s.getSeatType())).count();
        long womenPref = seatList.stream()
                .filter(s -> "WOMEN_PREFERRED".equals(s.getSeatType())).count();
        long available = seatList.stream().filter(Seat::isAvailable).count();

        b.tvLegendInfo.setText(
                available + " available · " + womenCount + " women-reserved · "
                        + womenPref + " women-preferred");
    }

    private void updateSelectionUI() {
        if (selectedSeats.isEmpty()) {
            b.tvSelectedSeat.setText("Select " + seatCount + " seat(s)");
            b.btnProceed.setEnabled(false);
        } else {
            StringBuilder sb = new StringBuilder("Selected: ");
            for (int i = 0; i < selectedSeats.size(); i++) {
                sb.append(selectedSeats.get(i).getSeatNumber());
                if (i < selectedSeats.size() - 1) sb.append(", ");
            }
            b.tvSelectedSeat.setText(sb.toString());
            b.btnProceed.setEnabled(selectedSeats.size() == seatCount);
        }
    }

    private void setupProceedButton() {
        b.btnProceed.setEnabled(false);
        b.btnProceed.setOnClickListener(v -> {
            if (selectedSeats.size() != seatCount) return;

            List<String> seatIds = new ArrayList<>();
            for (Seat s : selectedSeats) seatIds.add(s.getSeatId());

            MutableLiveData<Boolean> successLive = new MutableLiveData<>();
            MutableLiveData<String> errorLive = new MutableLiveData<>();

            new BookingRepository(this).lockSeat(seatIds, trainId, journeyDate, successLive, errorLive);

            successLive.observe(this, ok -> {
                if (Boolean.TRUE.equals(ok)) {
                    Intent intent = new Intent(SeatSelectionActivity.this,
                            PaymentActivity.class);
                    intent.putExtra("trainId", trainId);
                    intent.putStringArrayListExtra("seatIds", (ArrayList<String>) seatIds);
                    intent.putExtra("date", journeyDate);
                    intent.putExtra("class", coachClass);
                    intent.putExtra("from", getIntent().getStringExtra("from"));
                    intent.putExtra("to", getIntent().getStringExtra("to"));
                    startActivity(intent);
                    overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
                }
            });

            errorLive.observe(this, err -> {
                Toast.makeText(SeatSelectionActivity.this, "Could not lock seats: " + err, Toast.LENGTH_SHORT).show();
            });
        });
    }

    // ─── Seat Adapter ───────────────────────────────────────────────────────

    static class SeatAdapter extends RecyclerView.Adapter<SeatAdapter.VH> {
        interface OnSeatClick { void onClick(Seat seat); }

        private final List<Seat> seats;
        private final boolean isWomen;
        private final OnSeatClick listener;
        private final int spanCount;
        private final int aisleCol;
        private List<Seat> selectedSeats = new ArrayList<>();

        SeatAdapter(List<Seat> seats, boolean isWomen, int spanCount, int aisleCol, OnSeatClick l) {
            this.seats = seats;
            this.isWomen = isWomen;
            this.spanCount = spanCount;
            this.aisleCol = aisleCol;
            this.listener = l;
        }

        void setSelectedSeats(List<Seat> selected) {
            this.selectedSeats = new ArrayList<>(selected);
            notifyDataSetChanged();
        }

        @Override public VH onCreateViewHolder(ViewGroup parent, int type) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_seat, parent, false);
            return new VH(v);
        }

        @Override public void onBindViewHolder(VH holder, int pos) {
            int col = pos % spanCount;
            int row = pos / spanCount;

            if (col == aisleCol) {
                holder.tv.setVisibility(View.INVISIBLE);
                holder.itemView.setClickable(false);
                return;
            }

            int seatIdx = row * (spanCount - 1) + (col > aisleCol ? col - 1 : col);
            if (seatIdx >= seats.size()) {
                holder.itemView.setVisibility(View.GONE);
                return;
            }

            holder.itemView.setVisibility(View.VISIBLE);
            Seat seat = seats.get(seatIdx);
            holder.tv.setVisibility(View.VISIBLE);
            holder.tv.setText(seat.getSeatNumber());

            if (selectedSeats.contains(seat)) {
                holder.tv.setBackgroundResource(R.drawable.bg_seat_selected);
                holder.itemView.setAlpha(1.0f);
            } else if (!seat.isAvailable()) {
                if ("female".equalsIgnoreCase(seat.getOccupantGender())) {
                    holder.tv.setBackgroundResource(R.drawable.bg_seat_occupied_women);
                } else {
                    holder.tv.setBackgroundResource(R.drawable.bg_seat_occupied);
                }
                holder.itemView.setAlpha(0.6f);
            } else if ("WOMEN_RESERVED".equals(seat.getSeatType())) {
                holder.tv.setBackgroundResource(R.drawable.bg_seat_women_reserved);
                holder.itemView.setAlpha(1.0f);
            } else if ("WOMEN_PREFERRED".equals(seat.getSeatType())) {
                holder.tv.setBackgroundResource(R.drawable.bg_seat_women_preferred);
                holder.itemView.setAlpha(1.0f);
            } else {
                holder.tv.setBackgroundResource(R.drawable.bg_seat_available);
                holder.itemView.setAlpha(1.0f);
            }

            holder.itemView.setOnClickListener(v -> {
                listener.onClick(seat);
            });

            // Scale animation
            holder.itemView.setScaleX(0.85f);
            holder.itemView.setScaleY(0.85f);
            holder.itemView.animate().scaleX(1f).scaleY(1f).setDuration(200).start();
        }

        public int getPositionForSeat(Seat seat) {
            int seatIdx = seats.indexOf(seat);
            if (seatIdx < 0) return -1;
            int row = seatIdx / (spanCount - 1);
            int colInRow = seatIdx % (spanCount - 1);
            return row * spanCount + (colInRow >= aisleCol ? colInRow + 1 : colInRow);
        }

        @Override public int getItemCount() {
            if (seats.isEmpty()) return 0;
            int seatCount = seats.size();
            int rows = (int) Math.ceil((double) seatCount / (spanCount - 1));
            return seatCount + rows;
        }

        static class VH extends RecyclerView.ViewHolder {
            TextView tv;
            VH(View v) {
                super(v);
                tv = v.findViewById(R.id.tvSeat);
            }
        }
    }
}
