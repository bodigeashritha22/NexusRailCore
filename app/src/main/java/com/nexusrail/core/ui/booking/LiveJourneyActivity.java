package com.nexusrail.core.ui.booking;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ActivityLiveJourneyBinding;
import com.nexusrail.core.ui.MainActivity;
import com.nexusrail.core.ui.tickets.TicketDetailActivity;

public class LiveJourneyActivity extends AppCompatActivity {

    private ActivityLiveJourneyBinding b;
    private Handler handler = new Handler();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityLiveJourneyBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        setupToolbar();
        loadInitialData();
        setupClickListeners();
        populateStationDiagram();
    }

    private void populateStationDiagram() {
        // Fetch real data from Intent or API
        String from = getIntent().getStringExtra("fromStation");
        String to = getIntent().getStringExtra("toStation");
        String depTime = getIntent().getStringExtra("departureTime");
        String arrTime = getIntent().getStringExtra("arrivalTime");

        if (from == null) from = "Origin";
        if (to == null) to = "Destination";
        if (depTime == null) depTime = "N/A";
        if (arrTime == null) arrTime = "N/A";

        // Create 2-point journey based on Admin entries
        String[][] stations = {
                {from, "Start", depTime, "Origin"},
                {to, arrTime, "End", "Terminus"}
        };

        b.layoutStations.removeAllViews();
        for (int i = 0; i < stations.length; i++) {
            View itemView = LayoutInflater.from(this).inflate(R.layout.item_station_status, b.layoutStations, false);
            TextView tvName = itemView.findViewById(R.id.tvStationName);
            TextView tvArr = itemView.findViewById(R.id.tvArrival);
            TextView tvDep = itemView.findViewById(R.id.tvDeparture);
            TextView tvStay = itemView.findViewById(R.id.tvStayDuration);
            View lineTop = itemView.findViewById(R.id.lineTop);
            View lineBottom = itemView.findViewById(R.id.lineBottom);
            android.widget.ImageView ivDot = itemView.findViewById(R.id.ivStatusDot);

            tvName.setText(stations[i][0]);
            tvArr.setText("Arr: " + stations[i][1]);
            tvDep.setText("Dep: " + stations[i][2]);
            tvStay.setText("Type: " + stations[i][3]);

            if (i == 0) {
                lineTop.setVisibility(View.INVISIBLE);
                tvArr.setVisibility(View.GONE);
                ivDot.setImageResource(R.drawable.ic_check_circle);
                ivDot.setColorFilter(getResources().getColor(R.color.success_green));
                tvName.setTextColor(getResources().getColor(R.color.success_green));
            }
            if (i == stations.length - 1) {
                lineBottom.setVisibility(View.INVISIBLE);
                tvDep.setVisibility(View.GONE);
                tvStay.setVisibility(View.GONE);
            }

            b.layoutStations.addView(itemView);
        }
    }

    private void setupToolbar() {
        setSupportActionBar(b.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        b.toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void loadInitialData() {
        // In a real app, these would come from the Intent or API
        String trainName = getIntent().getStringExtra("trainName");
        String trainNo = getIntent().getStringExtra("trainNo");
        
        if (trainName != null) b.tvTrainName.setText(trainName);
        if (trainNo != null) b.tvTrainNumber.setText("#" + trainNo);
    }

    private void setupClickListeners() {
        b.btnClimbed.setOnClickListener(v -> showHappyJourneyDialog());
    }

    private void showHappyJourneyDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_booking_success, null);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(false)
                .create();

        TextView tvTitle = dialogView.findViewById(R.id.tvDialogTitle);
        TextView tvMsg = dialogView.findViewById(R.id.tvDialogMessage);
        com.google.android.material.button.MaterialButton btn = dialogView.findViewById(R.id.btnViewTicket);

        if (tvTitle != null) tvTitle.setText("Boarding Confirmed!");
        if (tvMsg != null) tvMsg.setText("Happy Journey and Safe Journey! ❤️\nNexusRail wishes you a pleasant trip.");
        if (btn != null) btn.setText("Go to Home");

        btn.setOnClickListener(v -> {
            dialog.dismiss();
            Intent intent = new Intent(this, TicketDetailActivity.class);
            intent.putExtra("ticketId", getIntent().getStringExtra("ticketId"));
            intent.putExtra("pnrNumber", getIntent().getStringExtra("pnrNumber"));
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        dialog.show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }
}