package com.nexusrail.core.ui.staff;

import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.MutableLiveData;
import com.nexusrail.core.databinding.ActivityAssignedTrainBinding;
import com.nexusrail.core.model.Train;
import com.nexusrail.core.repository.BookingRepository;

public class AssignedTrainActivity extends AppCompatActivity {
    private ActivityAssignedTrainBinding b;
    private BookingRepository bookingRepo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityAssignedTrainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        bookingRepo = new BookingRepository(this);
        setupUI();
        loadAssignedTrain();
    }

    private void setupUI() {
        b.btnBack.setOnClickListener(v -> finish());
    }

    private void loadAssignedTrain() {
        MutableLiveData<Train> successLive = new MutableLiveData<>();
        MutableLiveData<String> errorLive = new MutableLiveData<>();

        successLive.observe(this, train -> {
            b.progressBar.setVisibility(View.GONE);
            b.contentLayout.setVisibility(View.VISIBLE);
            b.tvError.setVisibility(View.GONE);
            populateData(train);
        });

        errorLive.observe(this, error -> {
            b.progressBar.setVisibility(View.GONE);
            b.contentLayout.setVisibility(View.GONE);
            b.tvError.setVisibility(View.VISIBLE);
            b.tvError.setText(error);
        });

        b.progressBar.setVisibility(View.VISIBLE);
        b.contentLayout.setVisibility(View.GONE);
        b.tvError.setVisibility(View.GONE);
        bookingRepo.getAssignedTrain(successLive, errorLive);
    }

    private void populateData(Train train) {
        if (train == null) {
            b.contentLayout.setVisibility(View.GONE);
            b.tvError.setVisibility(View.VISIBLE);
            b.tvError.setText("No train details found.");
            return;
        }
        b.tvTrainName.setText(train.getName());
        b.tvTrainNumber.setText("Train Number: " + train.getTrainNumber());
        b.tvSource.setText(train.getFromStation());
        b.tvDestination.setText(train.getToStation());
        b.tvDepartureTime.setText(train.getDeparture());
        b.tvArrivalTime.setText(train.getArrival());
        b.tvRunningDays.setText(train.getDaysRun() != null ? train.getDaysRun() : "Daily");
    }
}
