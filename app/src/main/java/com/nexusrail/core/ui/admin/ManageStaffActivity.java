package com.nexusrail.core.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.MutableLiveData;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ActivityManageStaffBinding;
import com.nexusrail.core.databinding.DialogAddStaffBinding;
import com.nexusrail.core.model.User;
import com.nexusrail.core.repository.AdminRepository;
import java.util.ArrayList;
import java.util.List;

public class ManageStaffActivity extends AppCompatActivity implements StaffAdapter.OnStaffClickListener {
    private ActivityManageStaffBinding b;
    private AdminRepository adminRepo;
    private StaffAdapter adapter;
    private final List<User> staffList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityManageStaffBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        adminRepo = new AdminRepository(this);
        setupRecyclerView();
        
        b.btnBack.setOnClickListener(v -> finish());
        
        b.fabAddStaff.setOnClickListener(v -> showAddStaffDialog());

        loadStaffData();
    }

    private void setupRecyclerView() {
        adapter = new StaffAdapter(staffList, this);
        b.rvStaff.setLayoutManager(new LinearLayoutManager(this));
        b.rvStaff.setAdapter(adapter);
    }

    private void loadStaffData() {
        MutableLiveData<List<User>> successLive = new MutableLiveData<>();
        MutableLiveData<String> errorLive = new MutableLiveData<>();

        successLive.observe(this, users -> {
            staffList.clear();
            staffList.addAll(users);
            adapter.notifyDataSetChanged();
        });

        errorLive.observe(this, error -> {
            Toast.makeText(this, "Error: " + error, Toast.LENGTH_SHORT).show();
        });

        adminRepo.getAllStaff(successLive, errorLive);
    }

    private void showAddStaffDialog() {
        DialogAddStaffBinding dialogB = DialogAddStaffBinding.inflate(LayoutInflater.from(this));
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogB.getRoot())
                .create();

        dialogB.btnAdd.setOnClickListener(v -> {
            String name = dialogB.etName.getText().toString();
            String email = dialogB.etEmail.getText().toString();
            String phone = dialogB.etPhone.getText().toString();
            String password = dialogB.etPassword.getText().toString();

            if (name.isEmpty() || email.isEmpty() || phone.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            MutableLiveData<User> successLive = new MutableLiveData<>();
            MutableLiveData<String> errorLive = new MutableLiveData<>();

            successLive.observe(this, staff -> {
                dialog.dismiss();
                loadStaffData();
                Toast.makeText(this, "Staff added successfully", Toast.LENGTH_SHORT).show();
            });

            errorLive.observe(this, error -> {
                Toast.makeText(this, "Error: " + error, Toast.LENGTH_SHORT).show();
            });

            adminRepo.addStaff(name, email, phone, password, successLive, errorLive);
        });

        dialog.show();
    }

    @Override
    public void onRemoveStaff(User staff) {
        new AlertDialog.Builder(this)
                .setTitle("Remove Staff")
                .setMessage("Are you sure you want to remove " + staff.getName() + "?")
                .setPositiveButton("Remove", (d, w) -> {
                    MutableLiveData<Boolean> successLive = new MutableLiveData<>();
                    MutableLiveData<String> errorLive = new MutableLiveData<>();

                    successLive.observe(this, success -> {
                        loadStaffData();
                        Toast.makeText(this, "Staff removed", Toast.LENGTH_SHORT).show();
                    });

                    errorLive.observe(this, error -> {
                        Toast.makeText(this, "Error: " + error, Toast.LENGTH_SHORT).show();
                    });

                    adminRepo.removeStaff(staff.getId(), successLive, errorLive);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onAssignTrain(User staff) {
        EditText etTrainNumber = new EditText(this);
        etTrainNumber.setHint("Enter Train Number");
        etTrainNumber.setTextColor(getColor(android.R.color.black));
        etTrainNumber.setHintTextColor(getColor(R.color.text_secondary));
        etTrainNumber.setPadding(50, 40, 50, 40);

        new AlertDialog.Builder(this)
                .setTitle("Assign Train to " + staff.getName())
                .setView(etTrainNumber)
                .setPositiveButton("Assign", (dialog, which) -> {
                    String trainNo = etTrainNumber.getText().toString();
                    if (trainNo.isEmpty()) return;

                    MutableLiveData<Boolean> successLive = new MutableLiveData<>();
                    MutableLiveData<String> errorLive = new MutableLiveData<>();

                    successLive.observe(this, success -> {
                        loadStaffData();
                        Toast.makeText(this, "Train assigned successfully", Toast.LENGTH_SHORT).show();
                    });

                    errorLive.observe(this, error -> {
                        Toast.makeText(this, "Error: " + error, Toast.LENGTH_SHORT).show();
                    });

                    adminRepo.assignStaffToTrain(staff.getUid(), trainNo, successLive, errorLive);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
