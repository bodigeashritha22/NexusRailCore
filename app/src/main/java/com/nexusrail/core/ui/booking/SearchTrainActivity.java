package com.nexusrail.core.ui.booking;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ActivitySearchTrainBinding;
import java.util.Calendar;

public class SearchTrainActivity extends AppCompatActivity {

    private ActivitySearchTrainBinding b;
    private String selectedDate = "";
    private String selectedClass = "SL";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivitySearchTrainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        setTodayDate();
        animateEntry();
        setupClassSelector();
        setupClickListeners();
    }

    private void animateEntry() {
        View[] views = {b.cardSearch, b.cardClass, b.btnSearch};
        for (int i = 0; i < views.length; i++) {
            views[i].setAlpha(0f);
            views[i].setTranslationY(40f);
            views[i].animate().alpha(1f).translationY(0f)
                    .setDuration(500).setStartDelay(i * 100L)
                    .setInterpolator(new DecelerateInterpolator()).start();
        }
    }

    private void setTodayDate() {
        Calendar cal = Calendar.getInstance();
        selectedDate = String.format(java.util.Locale.getDefault(),
                "%04d-%02d-%02d",
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH));
        b.etDate.setText(selectedDate);
    }

    private void setupClassSelector() {
        View[] classBtns = {b.btnClassSL, b.btnClass3AC,
                b.btnClass2AC, b.btnClass1AC, b.btnClassCC};
        String[] classNames = {"SL", "3AC", "2AC", "1AC", "CC"};

        for (int i = 0; i < classBtns.length; i++) {
            final String cls = classNames[i];
            classBtns[i].setOnClickListener(v -> {
                selectedClass = cls;
                // Reset all
                for (View btn : classBtns)
                    btn.setBackgroundResource(R.drawable.bg_class_inactive);
                // Highlight active
                v.setBackgroundResource(R.drawable.bg_class_active);
                v.animate().scaleX(1.08f).scaleY(1.08f).setDuration(100)
                        .withEndAction(() ->
                                v.animate().scaleX(1f).scaleY(1f).setDuration(100).start())
                        .start();
            });
        }
        // Default SL selected
        b.btnClassSL.setBackgroundResource(R.drawable.bg_class_active);
    }

    private void setupClickListeners() {
        // Swap stations
        b.btnSwap.setOnClickListener(v -> {
            String from = b.etFrom.getText().toString();
            String to   = b.etTo.getText().toString();
            b.etFrom.setText(to);
            b.etTo.setText(from);
            b.btnSwap.animate().rotation(b.btnSwap.getRotation() + 180f)
                    .setDuration(300).start();
        });

        // Date picker
        b.etDate.setOnClickListener(v -> openDatePicker());
        b.tilDate.setEndIconOnClickListener(v -> openDatePicker());

        // Search
        b.btnSearch.setOnClickListener(v -> {
            String from = b.etFrom.getText().toString().trim().toUpperCase();
            String to   = b.etTo.getText().toString().trim().toUpperCase();

            if (from.isEmpty()) {
                b.tilFrom.setError("Enter departure station");
                shakeView(b.tilFrom); return;
            }
            if (to.isEmpty()) {
                b.tilTo.setError("Enter destination station");
                shakeView(b.tilTo); return;
            }
            if (from.equals(to)) {
                Toast.makeText(this, "From and To stations cannot be same",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            if (selectedDate == null || selectedDate.isEmpty()) {
                Toast.makeText(this, "Please select travel date", Toast.LENGTH_SHORT).show();
                openDatePicker();
                return;
            }
            b.tilFrom.setError(null);
            b.tilTo.setError(null);

            // Animate button
            b.btnSearch.setEnabled(false);
            b.btnSearch.setText("Searching...");

            String seatCountStr = b.etSeatCount.getText().toString();
            int seatCount = 1;
            try {
                seatCount = Integer.parseInt(seatCountStr);
            } catch (Exception e) {}

            final int finalSeats = seatCount;
            b.btnSearch.postDelayed(() -> {
                b.btnSearch.setEnabled(true);
                b.btnSearch.setText("Search Trains");
                Intent intent = new Intent(this, TrainListActivity.class);
                intent.putExtra("from",  from);
                intent.putExtra("to",    to);
                intent.putExtra("date",  selectedDate);
                intent.putExtra("class", selectedClass);
                intent.putExtra("seatCount", finalSeats);
                startActivity(intent);
                overridePendingTransition(
                        R.anim.slide_in_right, R.anim.slide_out_left);
            }, 400);
        });

        b.btnBack.setOnClickListener(v -> {
            finish();
            overridePendingTransition(
                    R.anim.slide_in_left, R.anim.slide_out_right);
        });
    }

    private void openDatePicker() {
        Calendar cal = Calendar.getInstance();
        DatePickerDialog picker = new DatePickerDialog(this,
                R.style.NexusDatePickerStyle,
                (view, year, month, day) -> {
                    selectedDate = String.format(java.util.Locale.getDefault(),
                            "%04d-%02d-%02d", year, month + 1, day);
                    String display = String.format(java.util.Locale.getDefault(),
                            "%02d/%02d/%04d", day, month + 1, year);
                    b.etDate.setText(display);
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH));

        // Restrict to future dates
        picker.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        picker.show();
    }

    private void shakeView(View v) {
        android.animation.ObjectAnimator
                .ofFloat(v, "translationX", 0f, 18f, -18f, 12f, -12f, 6f, -6f, 0f)
                .setDuration(450).start();
    }
}
