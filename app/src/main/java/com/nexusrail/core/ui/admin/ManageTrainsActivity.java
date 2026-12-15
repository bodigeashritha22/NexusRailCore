package com.nexusrail.core.ui.admin;

import android.app.AlertDialog;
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
import com.nexusrail.core.databinding.ActivityManageTrainsBinding;
import com.nexusrail.core.databinding.DialogAddTrainBinding;
import com.nexusrail.core.model.Train;
import com.nexusrail.core.repository.AdminRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ManageTrainsActivity extends AppCompatActivity {
    private ActivityManageTrainsBinding b;
    private AdminRepository repository;
    private TrainAdapter adapter;
    private List<Train> trainList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityManageTrainsBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        repository = new AdminRepository(this);
        setupRecyclerView();
        loadTrains();

        b.btnBack.setOnClickListener(v -> finish());
        b.fabAddTrain.setOnClickListener(v -> showAddTrainDialog());
    }

    private void setupRecyclerView() {
        adapter = new TrainAdapter();
        b.rvTrains.setLayoutManager(new LinearLayoutManager(this));
        b.rvTrains.setAdapter(adapter);
    }

    private void loadTrains() {
        MutableLiveData<List<Train>> success = new MutableLiveData<>();
        MutableLiveData<String> error = new MutableLiveData<>();
        repository.getAllTrains(success, error);
        success.observe(this, trains -> {
            if (trains != null) {
                trainList.clear();
                trainList.addAll(trains);
                adapter.notifyDataSetChanged();
            }
        });
        error.observe(this, err -> Toast.makeText(this, "Failed to load trains: " + err, Toast.LENGTH_SHORT).show());
    }

    private void showAddTrainDialog() {
        DialogAddTrainBinding db = DialogAddTrainBinding.inflate(getLayoutInflater());
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(db.getRoot())
                .create();

        // Setup Frequency Dropdown
        String[] frequencies = {"Daily", "Specific Date"};
        android.widget.ArrayAdapter<String> freqAdapter = new android.widget.ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, frequencies);
        db.spinnerFrequency.setAdapter(freqAdapter);
        db.spinnerFrequency.setOnItemClickListener((parent, view, position, id) -> {
            if ("Specific Date".equals(frequencies[position])) {
                db.layoutDate.setVisibility(View.VISIBLE);
            } else {
                db.layoutDate.setVisibility(View.GONE);
            }
        });

        db.btnSaveTrain.setOnClickListener(v -> {
            String name = db.etTrainName.getText().toString().trim();
            String number = db.etTrainNumber.getText().toString().trim();
            String from = db.etFromStation.getText().toString().trim();
            String to = db.etToStation.getText().toString().trim();
            String dep = db.etDeparture.getText().toString().trim();
            String arr = db.etArrival.getText().toString().trim();
            String fareStr = db.etFare.getText().toString().trim();
            String freq = db.spinnerFrequency.getText().toString();
            String date = db.etOperationDate.getText().toString().trim();

            if (name.isEmpty() || number.isEmpty() || from.isEmpty() || to.isEmpty() || dep.isEmpty() || arr.isEmpty() || fareStr.isEmpty()) {
                Toast.makeText(this, "All fields are required", Toast.LENGTH_SHORT).show();
                return;
            }

            Map<String, Object> body = new HashMap<>();
            body.put("name", name);
            body.put("number", number);
            body.put("from", from);
            body.put("to", to);
            body.put("departure", dep);
            body.put("arrival", arr);
            body.put("baseFare", Double.parseDouble(fareStr));
            body.put("frequency", freq.toUpperCase());
            if ("Specific Date".equalsIgnoreCase(freq)) {
                body.put("operationDate", date);
            } else {
                body.put("operationDate", "DAILY");
            }

            MutableLiveData<Train> success = new MutableLiveData<>();
            MutableLiveData<String> error = new MutableLiveData<>();
            repository.addTrain(body, success, error);
            success.observe(this, train -> {
                dialog.dismiss();
                loadTrains();
                Toast.makeText(this, "Train Added Successfully", Toast.LENGTH_SHORT).show();
            });
            error.observe(this, err -> Toast.makeText(this, "Error adding train: " + err, Toast.LENGTH_SHORT).show());
        });

        dialog.show();
    }

    private class TrainAdapter extends RecyclerView.Adapter<TrainAdapter.VH> {
        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            View v = LayoutInflater.from(p.getContext()).inflate(android.R.layout.simple_list_item_2, p, false);
            return new VH(v);
        }
        @Override public void onBindViewHolder(@NonNull VH h, int pos) {
            Train t = trainList.get(pos);
            h.t1.setText(t.getName() + " (" + t.getTrainNumber() + ")");
            h.t1.setTextColor(getResources().getColor(android.R.color.white));
            
            h.t2.setText(t.getFromStation() + " -> " + t.getToStation() + "\nDep: " + t.getDeparture() + " | Arr: " + t.getArrival() + " | Fare: ₹" + t.getBaseFare());
            h.t2.setTextColor(getResources().getColor(R.color.text_secondary));
            
            h.itemView.setOnLongClickListener(v -> {
                new AlertDialog.Builder(ManageTrainsActivity.this)
                        .setTitle("Delete Train")
                        .setMessage("Remove " + t.getName() + "?")
                        .setPositiveButton("Delete", (d, w) -> {
                            MutableLiveData<Boolean> s = new MutableLiveData<>();
                            MutableLiveData<String> e = new MutableLiveData<>();
                            repository.removeTrain(t.getId(), s, e);
                            s.observe(ManageTrainsActivity.this, ok -> {
                                loadTrains();
                                Toast.makeText(ManageTrainsActivity.this, "Train Deleted", Toast.LENGTH_SHORT).show();
                            });
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
                return true;
            });
        }
        @Override public int getItemCount() { return trainList.size(); }
        class VH extends RecyclerView.ViewHolder {
            TextView t1, t2;
            VH(View v) { 
                super(v); 
                t1 = v.findViewById(android.R.id.text1); 
                t2 = v.findViewById(android.R.id.text2); 
            }
        }
    }
}
