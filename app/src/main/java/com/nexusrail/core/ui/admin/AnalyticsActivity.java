package com.nexusrail.core.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.nexusrail.core.databinding.ActivityAnalyticsBinding;
import java.util.ArrayList;
import java.util.List;

public class AnalyticsActivity extends AppCompatActivity {
    private ActivityAnalyticsBinding b;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityAnalyticsBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        b.btnBack.setOnClickListener(v -> finish());
        
        b.cardLostFoundManagement.setOnClickListener(v -> {
            Intent intent = new Intent(this, com.nexusrail.core.ui.staff.ManageLostFoundActivity.class);
            startActivity(intent);
        });

        setupRevenueChart();
    }

    private void setupRevenueChart() {
        List<Entry> entries = new ArrayList<>();
        entries.add(new Entry(1, 1500));
        entries.add(new Entry(2, 2200));
        entries.add(new Entry(3, 1800));
        entries.add(new Entry(4, 2800));
        entries.add(new Entry(5, 3500));
        entries.add(new Entry(6, 3100));
        entries.add(new Entry(7, 4200));

        LineDataSet dataSet = new LineDataSet(entries, "Weekly Revenue (₹)");
        dataSet.setColor(android.graphics.Color.BLUE);
        dataSet.setValueTextColor(android.graphics.Color.BLACK);

        LineData lineData = new LineData(dataSet);
        b.revenueChart.setData(lineData);
        b.revenueChart.invalidate(); // refresh
    }
}