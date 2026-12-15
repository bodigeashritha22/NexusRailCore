package com.nexusrail.core.ui.booking;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.MutableLiveData;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ActivityPaymentBinding;
import com.nexusrail.core.model.RazorpayOrder;
import com.nexusrail.core.repository.BookingRepository;
import com.nexusrail.core.ui.tickets.TicketDetailActivity;
import com.nexusrail.core.utils.SessionManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.os.Environment;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

public class PaymentActivity extends AppCompatActivity {

    private ActivityPaymentBinding b;
    private String orderId, pnr;
    private double fare;

    private static final String PAYEE_UPI_ID = "8074324396-h871@ybl"; 
    private static final String PAYEE_NAME = "NexusRail Merchant";
    private static final String PHONEPE_PACKAGE_NAME = "com.phonepe.app";
    private static final int UPI_PAYMENT_REQUEST_CODE = 1001;

    private String trainId, date, coachClass, fromStation, toStation;
    private List<String> seatIds;
    private int seatCount = 1;
    private boolean isWomenCentric = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityPaymentBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        trainId  = getIntent().getStringExtra("trainId");
        seatIds = getIntent().getStringArrayListExtra("seatIds");
        date     = getIntent().getStringExtra("date");
        coachClass    = getIntent().getStringExtra("class");
        fromStation = getIntent().getStringExtra("from");
        toStation = getIntent().getStringExtra("to");
        seatCount = getIntent().getIntExtra("seatCount", 1);

        setupWomenCentricToggle();
        loadFareAndCreateOrder(trainId, seatIds, date, coachClass);
    }

    private void setupWomenCentricToggle() {
        b.layoutWomenCentric.setVisibility(View.VISIBLE);
        b.switchWomenCentric.setOnCheckedChangeListener((btn, isChecked) -> {
            isWomenCentric = isChecked;
            // Re-calculate or re-fetch order if needed for specific logic
            loadFareAndCreateOrder(trainId, seatIds, date, coachClass);
        });
    }

    private void loadFareAndCreateOrder(String trainId, List<String> seatIds,
                                        String date, String coachClass) {
        b.progressPayment.setVisibility(View.VISIBLE);
        b.btnPayUpi.setEnabled(false);

        MutableLiveData<RazorpayOrder> successLive = new MutableLiveData<>();
        MutableLiveData<String> errorLive = new MutableLiveData<>();

        // If seatIds is null, backend handles FCFS allocation
        new BookingRepository(this).createPaymentOrder(trainId, seatIds, date, coachClass, fromStation, toStation, isWomenCentric, successLive, errorLive);

        successLive.observe(this, order -> {
            b.progressPayment.setVisibility(View.GONE);
            if (order != null) {
                orderId = order.getInternalOrderId();
                fare = order.getAmount() / 100.0;

                b.tvFare.setText("₹" + String.format("%.2f", fare));
                b.tvTrainInfo.setText(order.getTrainName());
                b.tvSeatInfo.setText(order.getSeatDetails());
                b.btnPayUpi.setOnClickListener(v -> startUpiPayment());
                b.btnPayUpi.setEnabled(true);
            }
        });

        errorLive.observe(this, err -> {
            b.progressPayment.setVisibility(View.GONE);
            Toast.makeText(PaymentActivity.this, "Order failed: " + err, Toast.LENGTH_SHORT).show();
        });
    }

    private void startUpiPayment() {
        double paymentAmount = fare;

        Uri uri = new Uri.Builder()
                .scheme("upi")
                .authority("pay")
                .appendQueryParameter("pa", PAYEE_UPI_ID)
                .appendQueryParameter("pn", PAYEE_NAME)
                .appendQueryParameter("mc", "0000") // Merchant code - required for some apps
                .appendQueryParameter("tid", "TID" + System.currentTimeMillis())
                .appendQueryParameter("tr", orderId) // Transaction Reference
                .appendQueryParameter("tn", "NexusRail Ticket " + orderId)
                .appendQueryParameter("am", String.valueOf(paymentAmount))
                .appendQueryParameter("cu", "INR")
                .build();

        Intent upiPayIntent = new Intent(Intent.ACTION_VIEW);
        upiPayIntent.setData(uri);

        // Try to specifically target PhonePe
        upiPayIntent.setPackage(PHONEPE_PACKAGE_NAME);

        try {
            startActivityForResult(upiPayIntent, UPI_PAYMENT_REQUEST_CODE);
        } catch (Exception e) {
            // Fallback to chooser if PhonePe is not installed but other UPI apps are
            upiPayIntent.setPackage(null);
            if (upiPayIntent.resolveActivity(getPackageManager()) != null) {
                Intent chooser = Intent.createChooser(upiPayIntent, "Pay with...");
                startActivityForResult(chooser, UPI_PAYMENT_REQUEST_CODE);
            } else {
                Toast.makeText(this, "PhonePe or other UPI apps not found on this device.", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (requestCode == UPI_PAYMENT_REQUEST_CODE) {
            // Personal UPI IDs don't always return success status to 3rd party apps,
            // we proceed to notify the backend to verify the transaction.
            notifyBackendOfPayment();
        }
    }

    private void notifyBackendOfPayment() {
        b.progressPayment.setVisibility(View.VISIBLE);
        b.btnPayUpi.setEnabled(false);

        MutableLiveData<String> successLive = new MutableLiveData<>();
        MutableLiveData<String> errorLive = new MutableLiveData<>();

        SessionManager sm = SessionManager.getInstance(this);
        String pName = sm.getName();
        String pGender = sm.getGender();
        String pAge = String.valueOf(sm.getAge());

        new BookingRepository(this).verifyPayment(
                "UPI_INTENT_SUCCESS", "PHONEPE", orderId,
                trainId, (seatIds != null && !seatIds.isEmpty() ? seatIds.get(0) : "S1"),
                date, fare, pName, pGender, coachClass, pAge,
                fromStation, toStation, isWomenCentric,
                successLive, errorLive);

        successLive.observe(this, pnrResult -> {
            if (pnrResult != null) {
                this.pnr = pnrResult;
                b.progressPayment.setVisibility(View.GONE);
                sm.incrementTrips();
                showSuccessDialog();
            } else {
                // Poll for verification if not immediate
                b.btnPayUpi.postDelayed(this::notifyBackendOfPayment, 3000);
            }
        });

        errorLive.observe(this, err -> {
            b.progressPayment.setVisibility(View.GONE);
            b.btnPayUpi.setEnabled(true);
            Toast.makeText(PaymentActivity.this, "Payment Verification Error: " + err, Toast.LENGTH_LONG).show();
        });
    }

    private void showSuccessDialog() {
        View view = getLayoutInflater().inflate(R.layout.dialog_booking_success, null);
        androidx.appcompat.app.AlertDialog dialog = new androidx.appcompat.app.AlertDialog.Builder(this)
                .setView(view)
                .setCancelable(false)
                .create();

        view.findViewById(R.id.btnViewTicket).setOnClickListener(v -> {
            dialog.dismiss();
            // Directly go to Official Ticket Detail instead of Live Journey
            Intent intent = new Intent(PaymentActivity.this, TicketDetailActivity.class);
            intent.putExtra("ticketId", orderId); 
            intent.putExtra("pnrNumber", pnr);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        dialog.show();
    }

    private void generateTicketPdf() {
        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(300, 600, 1).create();
        PdfDocument.Page page = document.startPage(pageInfo);

        Canvas canvas = page.getCanvas();
        Paint paint = new Paint();
        
        paint.setTextSize(16);
        paint.setColor(Color.BLUE);
        canvas.drawText("NexusRail E-Ticket", 80, 50, paint);
        
        paint.setTextSize(12);
        paint.setColor(Color.BLACK);
        canvas.drawText("PNR: " + (pnr != null ? pnr : "N/A"), 20, 80, paint);
        canvas.drawText("Train ID: " + trainId, 20, 105, paint);
        canvas.drawText("Route: " + fromStation + " -> " + toStation, 20, 125, paint);
        canvas.drawText("Date: " + date, 20, 145, paint);
        
        paint.setTextSize(14);
        paint.setFakeBoldText(true);
        canvas.drawText("PASSENGER DETAILS", 20, 180, paint);
        paint.setFakeBoldText(false);
        paint.setTextSize(12);
        
        SessionManager sm = SessionManager.getInstance(this);
        canvas.drawText("Name: " + sm.getName(), 20, 205, paint);
        canvas.drawText("Age/Gender: " + sm.getAge() + " / " + sm.getGender(), 20, 225, paint);
        
        paint.setTextSize(14);
        paint.setFakeBoldText(true);
        canvas.drawText("BOOKING DETAILS", 20, 260, paint);
        paint.setFakeBoldText(false);
        paint.setTextSize(12);
        
        canvas.drawText("Class: " + coachClass, 20, 285, paint);
        canvas.drawText("Seats: " + (seatIds != null ? seatIds.toString() : "Auto-assigned"), 20, 305, paint);
        canvas.drawText("Total Fare: " + b.tvFare.getText(), 20, 325, paint);
        
        paint.setColor(Color.DKGRAY);
        paint.setTextSize(10);
        canvas.drawText("* Valid with original ID proof.", 20, 530, paint);
        paint.setColor(Color.GRAY);
        canvas.drawText("NexusRail - Digital Railway Companion", 50, 560, paint);

        document.finishPage(page);

        String fileName = "NexusRail_Ticket_" + System.currentTimeMillis() + ".pdf";
        File file = new File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName);

        try {
            document.writeTo(new FileOutputStream(file));
            Toast.makeText(this, "Ticket downloaded: " + file.getAbsolutePath(), Toast.LENGTH_LONG).show();
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "Download failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }

        document.close();
    }
}
