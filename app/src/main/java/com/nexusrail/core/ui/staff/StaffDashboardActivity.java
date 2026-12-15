package com.nexusrail.core.ui.staff;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.MutableLiveData;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ActivityStaffDashboardBinding;
import com.nexusrail.core.model.Ticket;
import com.nexusrail.core.repository.BookingRepository;
import com.nexusrail.core.ui.tickets.TicketDetailActivity;

import com.nexusrail.core.repository.LostFoundRepository;
import com.nexusrail.core.model.LostItem;
import java.util.List;

public class StaffDashboardActivity extends AppCompatActivity {
    private ActivityStaffDashboardBinding b;
    private BookingRepository bookingRepo;
    private LostFoundRepository lostFoundRepo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityStaffDashboardBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        bookingRepo = new BookingRepository(this);
        lostFoundRepo = new LostFoundRepository(this);
        setupClickListeners();
        loadLostFoundStats();
    }

    private void loadLostFoundStats() {
        MutableLiveData<List<LostItem>> success = new MutableLiveData<>();
        MutableLiveData<String> error = new MutableLiveData<>();
        
        lostFoundRepo.getAllReports(success, error);
        
        success.observe(this, items -> {
            long lostCount = 0;
            long foundCount = 0;
            
            for (LostItem item : items) {
                if ("LOST".equalsIgnoreCase(item.getType())) {
                    lostCount++;
                } else if ("FOUND".equalsIgnoreCase(item.getType())) {
                    foundCount++;
                }
            }
            
            b.tvLostCount.setText(String.valueOf(lostCount));
            b.tvFoundCount.setText(String.valueOf(foundCount));
        });
    }

    private void setupClickListeners() {
        b.btnVerifyTicket.setOnClickListener(v -> {
            startQRScanner();
        });
        b.btnManageLostFound.setOnClickListener(v -> {
            startActivity(new android.content.Intent(this, ManageLostFoundActivity.class));
        });
        b.btnAssignedTrain.setOnClickListener(v -> {
            startActivity(new android.content.Intent(this, AssignedTrainActivity.class));
        });
        b.btnLogout.setOnClickListener(v -> {
            logout();
        });
    }

    private void logout() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    // Clear user session/prefs
                    getSharedPreferences("user_prefs", MODE_PRIVATE).edit().clear().apply();
                    Intent intent = new Intent(this, com.nexusrail.core.ui.auth.LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("No", null)
                .show();
    }

    private void startQRScanner() {
        IntentIntegrator integrator = new IntentIntegrator(this);
        integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE);
        integrator.setPrompt("Scan Ticket QR Code");
        integrator.setCameraId(0);
        integrator.setBeepEnabled(true);
        integrator.setBarcodeImageEnabled(true);
        integrator.setOrientationLocked(false);
        integrator.initiateScan();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null) {
            if (result.getContents() == null) {
                Toast.makeText(this, "Cancelled", Toast.LENGTH_LONG).show();
            } else {
                verifyTicket(result.getContents());
            }
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    private void verifyTicket(String pnr) {
        MutableLiveData<Ticket> successLive = new MutableLiveData<>();
        MutableLiveData<String> errorLive = new MutableLiveData<>();

        successLive.observe(this, ticket -> {
            showTicketDialog(ticket);
        });

        errorLive.observe(this, error -> {
            Toast.makeText(this, "Verification failed: " + error, Toast.LENGTH_LONG).show();
        });

        bookingRepo.verifyTicketByPnr(pnr, successLive, errorLive);
    }

    private void showTicketDialog(Ticket ticket) {
        new AlertDialog.Builder(this)
                .setTitle("Ticket Verified")
                .setMessage("PNR: " + ticket.getPnrNumber() + "\n"
                        + "Passenger: " + ticket.getPassengerName() + "\n"
                        + "Train: " + (ticket.getTrainNumber() != null ? ticket.getTrainNumber() : "") + " " + ticket.getTrainName() + "\n"
                        + "Route: " + ticket.getFromStation() + " -> " + ticket.getToStation() + "\n"
                        + "Seat: " + ticket.getCoachNumber() + " / " + ticket.getSeatNumber() + "\n"
                        + "Status: " + ticket.getBookingStatus())
                .setPositiveButton("View Official Ticket", (dialog, which) -> {
                    Intent intent = new Intent(this, TicketDetailActivity.class);
                    intent.putExtra("ticketId", ticket.getId());
                    intent.putExtra("pnrNumber", ticket.getPnrNumber());
                    startActivity(intent);
                })
                .setNegativeButton("Close", null)
                .show();
    }
}