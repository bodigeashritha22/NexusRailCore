package com.nexusrail.core.ui.tickets;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.view.animation.BounceInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.MutableLiveData;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ActivityTicketDetailBinding;
import com.nexusrail.core.model.Ticket;
import com.nexusrail.core.repository.BookingRepository;
import java.util.EnumMap;
import java.util.Map;
import android.graphics.Color;
import com.nexusrail.core.model.Train;
import java.util.Locale;
import java.text.SimpleDateFormat;
import java.util.Date;
import androidx.core.content.ContextCompat;
import android.graphics.Canvas;
import android.graphics.pdf.PdfDocument;
import android.os.Environment;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

public class TicketDetailActivity extends AppCompatActivity {

    private ActivityTicketDetailBinding b;
    private BookingRepository repo;
    private String ticketId;
    private String pnr;
    private Ticket currentTicket;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityTicketDetailBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        ticketId = getIntent().getStringExtra("ticketId");
        pnr = getIntent().getStringExtra("pnrNumber");
        repo = new BookingRepository(this);

        if (pnr != null) generateAndShowQR(pnr);

        loadTicketDetail();
        setupClickListeners();
    }

    private void loadTicketDetail() {
        b.shimmer.startShimmer();
        b.shimmer.setVisibility(View.VISIBLE);
        b.scrollContent.setVisibility(View.GONE);

        MutableLiveData<java.util.List<Ticket>> successLive = new MutableLiveData<>();
        MutableLiveData<String> errorLive = new MutableLiveData<>();

        repo.getMyTickets(successLive, errorLive);

        successLive.observe(this, tickets -> {
            if (tickets == null) return;
            
            b.shimmer.stopShimmer();
            b.shimmer.setVisibility(View.GONE);

            for (Ticket t : tickets) {
                if (t.getId().equals(ticketId) || (pnr != null && t.getPnrNumber().equals(pnr))) {
                    currentTicket = t;
                    bindTicket(t);
                    return;
                }
            }
            Toast.makeText(this, "Ticket not found in your bookings", Toast.LENGTH_SHORT).show();
        });

        errorLive.observe(this, err -> {
            b.shimmer.stopShimmer();
            b.shimmer.setVisibility(View.GONE);
            Toast.makeText(this, "Failed to load ticket", Toast.LENGTH_SHORT).show();
        });
    }

    private void bindTicket(Ticket t) {
        b.scrollContent.setVisibility(View.VISIBLE);
        b.scrollContent.setAlpha(0f);
        b.scrollContent.animate().alpha(1f).setDuration(400).start();

        b.tvTrainName.setText(t.getTrainName());
        b.tvTrainNumber.setText(t.getTrainNumber() + " | " + t.getFromStationCode() + " - " + t.getToStationCode());
        b.tvFromStation.setText(t.getFromStation() + " (" + t.getFromStationCode() + ")");
        b.tvToStation.setText(t.getToStation() + " (" + t.getToStationCode() + ")");
        b.tvDeparture.setText(t.getDeparture());
        b.tvArrival.setText(t.getArrival());
        b.tvDuration.setText(t.getDuration());
        b.tvJourneyDate.setText(t.getJourneyDate());
        b.tvSeatNumber.setText(t.getSeatNumber());
        b.tvCoachNumber.setText(t.getCoachNumber());
        b.tvCoachClass.setText(t.getCoachClass());
        b.tvPassengerName.setText(t.getPassengerName() != null ? t.getPassengerName().toUpperCase() : "N/A");
        
        String gender = t.getPassengerGender();
        String genderDisplay = (gender != null && !gender.isEmpty()) ? gender.substring(0, 1).toUpperCase() : "N/A";
        
        // Smart Age Retrieval: Try ticket data first, fallback to Session profile if names match
        int ageValue = t.getPassengerAge();
        if (ageValue <= 0) {
            com.nexusrail.core.utils.SessionManager sm = com.nexusrail.core.utils.SessionManager.getInstance(this);
            if (t.getPassengerName() != null && t.getPassengerName().equalsIgnoreCase(sm.getName())) {
                ageValue = sm.getAge();
            }
        }
        
        String ageDisplay = ageValue > 0 ? String.valueOf(ageValue) : "N/A";
        b.tvPassengerGender.setText(String.format("%s / %s", ageDisplay, genderDisplay));
        
        String displayStatus = t.getBookingStatus();
        String today = new java.text.SimpleDateFormat("yyyy-MM-dd",
                java.util.Locale.getDefault()).format(new java.util.Date());
        boolean isPastDate = t.getJourneyDate() != null && t.getJourneyDate().compareTo(today) < 0;

        if ("CONFIRMED".equalsIgnoreCase(t.getBookingStatus())) {
            if (isPastDate) {
                displayStatus = "COMPLETED";
            } else {
                displayStatus = String.format("CNF/%s/%s", t.getCoachNumber(), t.getSeatNumber());
            }
        }
        b.tvBookingStatus.setText(displayStatus);
        b.tvFare.setText("₹" + String.format(
                java.util.Locale.getDefault(), "%.2f", t.getFare()));
        b.tvPnrNumber.setText("PNR: " + t.getPnrNumber());
        if (b.tvPnrTop != null) b.tvPnrTop.setText("PNR: " + t.getPnrNumber());
        
        // Detailed fields
        b.tvTicketId.setText("#" + t.getId().substring(Math.max(0, t.getId().length() - 8)).toUpperCase());
        b.tvBookedAt.setText(t.getBookedAt() != null ? t.getBookedAt().split("T")[0] : "N/A");
        b.tvBoardingStation.setText(t.getBoardingStation() != null ? t.getBoardingStation() : t.getFromStation());
        b.tvQuota.setText(t.getQuota() != null ? t.getQuota() : "GENERAL (GN)");

        // Generate QR with PNR
        generateAndShowQR(t.getPnrNumber());

        // Women seat badge
        if ("WOMEN_RESERVED".equals(t.getSeatType())) {
            b.tvWomenSeatBadge.setVisibility(View.VISIBLE);
            b.tvWomenSeatBadge.setText("Women Reserved Seat");
        } else if ("WOMEN_PREFERRED".equals(t.getSeatType())) {
            b.tvWomenSeatBadge.setVisibility(View.VISIBLE);
            b.tvWomenSeatBadge.setText("Women Preferred Seat");
        } else {
            b.tvWomenSeatBadge.setVisibility(View.GONE);
        }

        // Show/hide cancel button
        boolean isConfirmed = "CONFIRMED".equalsIgnoreCase(t.getBookingStatus());
        boolean isCompleted = "COMPLETED".equalsIgnoreCase(t.getBookingStatus()) || (isConfirmed && isPastDate);
        boolean isCancelled = "CANCELLED".equalsIgnoreCase(t.getBookingStatus());

        boolean isToday = t.getJourneyDate() != null && t.getJourneyDate().equals(today);
        
        // Cancel button visible ONLY if confirmed and NOT past (today is fine, though maybe risky)
        b.btnCancelTicket.setVisibility(isConfirmed && !isPastDate ? View.VISIBLE : View.GONE);
        
        // Complete button visible if confirmed and it's today or past (and not already completed in DB)
        b.btnMarkCompleted.setVisibility(isConfirmed && (isPastDate || isToday) && !"COMPLETED".equalsIgnoreCase(t.getBookingStatus()) ? View.VISIBLE : View.GONE);

        if (isCompleted) {
            b.tvBookingStatus.setTextColor(ContextCompat.getColor(this, R.color.success_green));
            if ("COMPLETED".equalsIgnoreCase(t.getBookingStatus())) {
                b.btnMarkCompleted.setVisibility(View.GONE);
            }
            b.btnCancelTicket.setVisibility(View.GONE);
        } else if (isCancelled) {
            b.tvBookingStatus.setTextColor(Color.RED);
            b.btnMarkCompleted.setVisibility(View.GONE);
            b.btnCancelTicket.setVisibility(View.GONE);
        }
    }


    private void generateAndShowQR(String content) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.MARGIN,           1);
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H);

            BitMatrix matrix = writer.encode(content, BarcodeFormat.QR_CODE,
                    600, 600, hints);

            Bitmap bmp = Bitmap.createBitmap(600, 600, Bitmap.Config.ARGB_8888);
            for (int x = 0; x < 600; x++)
                for (int y = 0; y < 600; y++)
                    bmp.setPixel(x, y, matrix.get(x, y) ? Color.BLACK : Color.WHITE);

            b.ivQrCode.setImageBitmap(bmp);

            // Animate QR appearance
            b.ivQrCode.setScaleX(0.5f);
            b.ivQrCode.setScaleY(0.5f);
            b.ivQrCode.animate().scaleX(1f).scaleY(1f)
                    .setDuration(500).setInterpolator(new BounceInterpolator()).start();

        } catch (WriterException e) {
            e.printStackTrace();
        }
    }

    private void setupClickListeners() {
        b.btnBack.setOnClickListener(v -> {
            finish();
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
        });

        b.btnGoHome.setOnClickListener(v -> {
            Intent intent = new Intent(this, com.nexusrail.core.ui.MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        b.btnMarkCompleted.setOnClickListener(v -> markJourneyCompleted());

        b.btnShareTicket.setOnClickListener(v -> {
            if (currentTicket == null) return;
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_TEXT,
                    "IRCTC ERS (NexusRail)\n"
                            + "PNR: " + currentTicket.getPnrNumber() + "\n"
                            + "Train: " + currentTicket.getTrainName() + "\n"
                            + "From: " + currentTicket.getFromStation()
                            + " → " + currentTicket.getToStation() + "\n"
                            + "Date: " + currentTicket.getJourneyDate() + "\n"
                            + "Coach/Seat: " + currentTicket.getCoachNumber() + "/" + currentTicket.getSeatNumber());
            startActivity(Intent.createChooser(shareIntent, "Share Ticket"));
        });

        b.btnCancelTicket.setOnClickListener(v -> showCancelDialog());
    }

    private void markJourneyCompleted() {
        if (currentTicket == null || currentTicket.getPnrNumber() == null) {
            Toast.makeText(this, "PNR not available", Toast.LENGTH_SHORT).show();
            return;
        }

        b.btnMarkCompleted.setEnabled(false);
        b.btnMarkCompleted.setText("Updating...");

        MutableLiveData<Boolean> successLive = new MutableLiveData<>();
        MutableLiveData<String>  errorLive   = new MutableLiveData<>();

        String identifier = currentTicket.getId() != null ? currentTicket.getId() : currentTicket.getPnrNumber();
        repo.updateTicketStatus(identifier, "COMPLETED", successLive, errorLive);

        successLive.observe(this, ok -> {
            if (Boolean.TRUE.equals(ok)) {
                Toast.makeText(this, "Journey marked as completed!", Toast.LENGTH_SHORT).show();
                loadTicketDetail();
            }
        });

        errorLive.observe(this, err -> {
            b.btnMarkCompleted.setEnabled(true);
            b.btnMarkCompleted.setText("Mark Journey as Completed");
            Toast.makeText(this, "Error: " + err, Toast.LENGTH_SHORT).show();
        });
    }

    private void showCancelDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Cancel Ticket")
                .setMessage("Are you sure you want to cancel this ticket? Your funds will be refunded to the original payment source within 5-7 business days.")
                .setPositiveButton("Yes, Cancel", (d, w) -> cancelTicket())
                .setNegativeButton("No, Keep it", null)
                .show();
    }

    private void cancelTicket() {
        if (currentTicket == null || currentTicket.getPnrNumber() == null) {
            Toast.makeText(this, "PNR not available", Toast.LENGTH_SHORT).show();
            return;
        }

        b.btnCancelTicket.setEnabled(false);
        b.btnCancelTicket.setText("Cancelling...");

        MutableLiveData<Boolean> successLive = new MutableLiveData<>();
        MutableLiveData<String>  errorLive   = new MutableLiveData<>();

        String identifier = currentTicket.getId() != null ? currentTicket.getId() : currentTicket.getPnrNumber();
        repo.cancelTicket(identifier, successLive, errorLive);

        successLive.observe(this, ok -> {
            if (Boolean.TRUE.equals(ok)) {
                Toast.makeText(this, "Ticket cancelled. Refund initiated.",
                        Toast.LENGTH_LONG).show();
                loadTicketDetail(); // Reload instead of finishing
            }
        });

        errorLive.observe(this, err -> {
            b.btnCancelTicket.setEnabled(true);
            b.btnCancelTicket.setText("Cancel Ticket");
            Toast.makeText(this, "Cancellation failed: " + err,
                    Toast.LENGTH_SHORT).show();
        });
    }
}