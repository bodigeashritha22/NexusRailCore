package com.nexusrail.core.ui.booking;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.MutableLiveData;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ActivityTrainListBinding;
import com.nexusrail.core.model.Train;
import com.nexusrail.core.repository.BookingRepository;
import java.util.ArrayList;
import java.util.List;

public class TrainListActivity extends AppCompatActivity {

    private ActivityTrainListBinding b;
    private TrainAdapter adapter;
    private BookingRepository repo;
    private String from, to, date, coachClass;
    private int seatCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityTrainListBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        from       = getIntent().getStringExtra("from");
        to         = getIntent().getStringExtra("to");
        date       = getIntent().getStringExtra("date");
        coachClass = getIntent().getStringExtra("class");
        seatCount  = getIntent().getIntExtra("seatCount", 1);
        repo       = new BookingRepository(this);

        b.tvRouteInfo.setText(from + "  →  " + to);
        b.tvDateInfo.setText(date + "  ·  " + coachClass);

        setupRecycler();
        loadTrains();

        b.btnBack.setOnClickListener(v -> {
            finish();
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
        });
    }

    private void setupRecycler() {
        adapter = new TrainAdapter(new ArrayList<>(), coachClass, train -> {
            Intent intent = new Intent(this, PaymentActivity.class);
            intent.putExtra("trainId",   train.getId());
            intent.putExtra("trainName", train.getName());
            intent.putExtra("date",      date);
            intent.putExtra("class",     coachClass);
            intent.putExtra("from",      from);
            intent.putExtra("to",        to);
            intent.putExtra("seatCount", seatCount);
            // Auto-allocation flag for backend
            intent.putExtra("isAutoAllocate", true);
            startActivity(intent);
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        });
        b.rvTrains.setLayoutManager(new LinearLayoutManager(this));
        b.rvTrains.setAdapter(adapter);
    }

    private void loadTrains() {
        b.shimmer.startShimmer();
        b.shimmer.setVisibility(View.VISIBLE);
        b.rvTrains.setVisibility(View.GONE);
        b.tvEmpty.setVisibility(View.GONE);

        MutableLiveData<List<Train>> successLive = new MutableLiveData<>();
        MutableLiveData<String>      errorLive   = new MutableLiveData<>();

        repo.searchTrains(from, to, date, coachClass, successLive, errorLive);

        successLive.observe(this, trains -> {
            b.shimmer.stopShimmer();
            b.shimmer.setVisibility(View.GONE);
            if (trains == null || trains.isEmpty()) {
                b.tvEmpty.setVisibility(View.VISIBLE);
            } else {
                // Filter trains by seat availability
                List<Train> availableTrains = new ArrayList<>();
                for (Train t : trains) {
                    if (t.getAvailableSeats() >= seatCount) {
                        availableTrains.add(t);
                    }
                }

                if (availableTrains.isEmpty()) {
                    b.tvEmpty.setVisibility(View.VISIBLE);
                    b.tvEmpty.setText("No trains with " + seatCount + " available seats");
                    b.rvTrains.setVisibility(View.GONE);
                } else {
                    b.rvTrains.setVisibility(View.VISIBLE);
                    adapter.updateData(availableTrains);
                    b.tvResultCount.setText(availableTrains.size() + " trains found");
                }
            }
        });

        errorLive.observe(this, err -> {
            b.shimmer.stopShimmer();
            b.shimmer.setVisibility(View.GONE);
            b.tvEmpty.setVisibility(View.VISIBLE);
            b.tvEmpty.setText("Error: " + err);
        });
    }

    // ─── Train Adapter ───────────────────────────────────────────────────────

    static class TrainAdapter extends RecyclerView.Adapter<TrainAdapter.VH> {
        interface OnTrainClick { void onClick(Train train); }

        private List<Train> trains;
        private final OnTrainClick listener;
        private final String coachClass;

        TrainAdapter(List<Train> trains, String coachClass, OnTrainClick l) {
            this.trains   = trains;
            this.coachClass = coachClass;
            this.listener = l;
        }

        void updateData(List<Train> newData) {
            this.trains = newData;
            notifyDataSetChanged();
        }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int type) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_train_card, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH h, int pos) {
            Train t = trains.get(pos);
            h.tvName.setText(t.getName());
            h.tvNumber.setText(t.getTrainNumber());
            h.tvFrom.setText(t.getFromStation());
            h.tvTo.setText(t.getToStation());
            h.tvDeparture.setText(t.getDeparture());
            h.tvArrival.setText(t.getArrival());
            h.tvDuration.setText(t.getDuration());
            h.tvAvailable.setText(t.getAvailableSeats() + " seats available");
            h.tvType.setText(t.getTrainType());

            // Train status labels suppressed for cleaner UI as per ERS standard
            h.tvStatus.setVisibility(View.GONE);

            // Bind Live Status if available - Removed for booked trains flow context
            h.itemView.findViewById(R.id.layoutLiveStatus).setVisibility(View.GONE);

            // Available seats color
            if (t.getAvailableSeats() < 10) {
                h.tvAvailable.setTextColor(
                        h.itemView.getContext().getColor(R.color.strength_weak));
            } else {
                h.tvAvailable.setTextColor(
                        h.itemView.getContext().getColor(R.color.success_green));
            }

            // Fare for selected class
            if (t.getClasses() != null && coachClass != null && !t.getClasses().isEmpty()) {
                for (Train.CoachClass cc : t.getClasses()) {
                    if (cc.getType() != null && cc.getType().equalsIgnoreCase(coachClass)) {
                        h.tvFare.setText("₹" + (int) cc.getFare());
                        break;
                    }
                }
            } else {
                h.tvFare.setText("₹" + (int) t.getBaseFare());
            }

            // Entry animation
            h.itemView.setAlpha(0f);
            h.itemView.setTranslationY(24f);
            h.itemView.animate().alpha(1f).translationY(0f)
                    .setDuration(350).setStartDelay(pos * 60L).start();

            h.itemView.setOnClickListener(v -> listener.onClick(t));

            // Click ripple scale
            h.itemView.setOnTouchListener((v, e) -> {
                if (e.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                    v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(80).start();
                } else if (e.getAction() == android.view.MotionEvent.ACTION_UP
                        || e.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(80).start();
                }
                return false;
            });
        }

        @Override public int getItemCount() { return trains.size(); }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvNumber, tvFrom, tvTo, tvDeparture,
                    tvArrival, tvDuration, tvAvailable, tvType, tvFare, tvStatus;
            VH(View v) {
                super(v);
                tvName      = v.findViewById(R.id.tvTrainName);
                tvNumber    = v.findViewById(R.id.tvTrainNumber);
                tvFrom      = v.findViewById(R.id.tvFromStation);
                tvTo        = v.findViewById(R.id.tvToStation);
                tvDeparture = v.findViewById(R.id.tvDeparture);
                tvArrival   = v.findViewById(R.id.tvArrival);
                tvDuration  = v.findViewById(R.id.tvDuration);
                tvAvailable = v.findViewById(R.id.tvAvailable);
                tvType      = v.findViewById(R.id.tvTrainType);
                tvFare      = v.findViewById(R.id.tvFare);
                tvStatus    = v.findViewById(R.id.tvTrainStatus);
            }
        }
    }
}