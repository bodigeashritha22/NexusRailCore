package com.nexusrail.core.ui.lostandfound;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.MutableLiveData;
import com.bumptech.glide.Glide;
import com.github.dhaval2404.imagepicker.ImagePicker;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ActivityReportLostBinding;
import com.nexusrail.core.model.LostItem;
import com.nexusrail.core.repository.LostFoundRepository;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import java.util.ArrayList;
import java.util.List;

public class ReportLostActivity extends AppCompatActivity {

    private ActivityReportLostBinding b;
    private LostFoundRepository repo;
    private Uri selectedImageUri;
    private String uploadedPhotoUrl = "";

    private static final String[] CATEGORIES = {
            "WALLET", "PHONE", "LAPTOP", "BAG",
            "JEWELLERY", "DOCUMENTS", "CLOTHING", "KEYS", "OTHER"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityReportLostBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        repo = new LostFoundRepository(this);
        setupCategorySpinner();
        animateFormEntry();
        setupClickListeners();
    }

    private void animateFormEntry() {
        View[] views = {b.cardPhoto, b.cardDetails, b.cardLocation, b.btnSubmit};
        for (int i = 0; i < views.length; i++) {
            views[i].setAlpha(0f);
            views[i].setTranslationY(30f);
            views[i].animate().alpha(1f).translationY(0f)
                    .setDuration(400).setStartDelay(i * 80L)
                    .setInterpolator(new DecelerateInterpolator()).start();
        }
    }

    private void setupCategorySpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, CATEGORIES);
        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        b.spinnerCategory.setAdapter(adapter);
    }

    private void setupClickListeners() {
        b.btnBack.setOnClickListener(v -> {
            finish();
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
        });

        b.cardPhoto.setOnClickListener(v -> pickImage());
        b.btnAddPhoto.setOnClickListener(v -> pickImage());

        b.etDateOfLoss.setOnClickListener(v -> showDatePicker());
        b.etDateOfLoss.setFocusable(false);
        b.etDateOfLoss.setClickable(true);

        b.btnSubmit.setOnClickListener(v -> validateAndSubmit());
    }

    private void showDatePicker() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        new android.app.DatePickerDialog(this, (view, year, month, day) -> {
            String date = String.format(java.util.Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, day);
            b.etDateOfLoss.setText(date);
        }, cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH), cal.get(java.util.Calendar.DAY_OF_MONTH)).show();
    }

    private void pickImage() {
        ImagePicker.with(this)
                .crop().compress(512)
                .maxResultSize(1080, 1080)
                .start();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res == RESULT_OK && data != null) {
            selectedImageUri = data.getData();
            Glide.with(this).load(selectedImageUri)
                    .into(b.ivItemPhoto);
            b.ivItemPhoto.setVisibility(View.VISIBLE);
            b.ivAddPhotoIcon.setVisibility(View.GONE);
            b.tvAddPhoto.setText("Change photo");
        }
    }

    private void validateAndSubmit() {
        String itemName    = b.etItemName.getText().toString().trim();
        String description = b.etDescription.getText().toString().trim();
        String trainNo     = b.etTrainNumber.getText().toString().trim();
        String coach       = b.etCoachNumber.getText().toString().trim();
        String seat        = b.etSeatNumber.getText().toString().trim();
        String station     = b.etStation.getText().toString().trim();
        String date        = b.etDateOfLoss.getText().toString().trim();
        String category    = CATEGORIES[b.spinnerCategory.getSelectedItemPosition()];

        if (itemName.isEmpty()) {
            b.tilItemName.setError("Item name is required");
            shakeView(b.tilItemName); return;
        }
        if (description.isEmpty()) {
            b.tilDescription.setError("Please describe the item");
            shakeView(b.tilDescription); return;
        }
        b.tilItemName.setError(null);
        b.tilDescription.setError(null);

        setLoading(true);

        if (selectedImageUri != null) {
            uploadImageThenSubmit(itemName, category, description,
                    trainNo, coach, seat, station, date);
        } else {
            submitReport(itemName, category, description,
                    trainNo, coach, seat, station, date,
                    new ArrayList<>());
        }
    }

    private void uploadImageThenSubmit(String itemName, String category,
                                       String description, String trainNo,
                                       String coach, String seat,
                                       String station, String date) {
        StorageReference ref = FirebaseStorage.getInstance()
                .getReference("lost_items/"
                        + com.google.firebase.auth.FirebaseAuth.getInstance()
                        .getCurrentUser().getUid()
                        + "/" + System.currentTimeMillis() + ".jpg");

        ref.putFile(selectedImageUri)
                .addOnSuccessListener(snap ->
                        ref.getDownloadUrl().addOnSuccessListener(uri -> {
                            List<String> urls = new ArrayList<>();
                            urls.add(uri.toString());
                            submitReport(itemName, category, description,
                                    trainNo, coach, seat, station, date, urls);
                        }))
                .addOnFailureListener(e -> {
                    // Submit without photo on upload failure
                    submitReport(itemName, category, description,
                            trainNo, coach, seat, station, date, new ArrayList<>());
                });
    }

    private void submitReport(String itemName, String category,
                              String description, String trainNo,
                              String coach, String seat,
                              String station, String date,
                              List<String> photoUrls) {
        MutableLiveData<LostItem> successLive = new MutableLiveData<>();
        MutableLiveData<String>   errorLive   = new MutableLiveData<>();

        repo.reportLostItem(itemName, category, description,
                trainNo, coach, seat, station, date, photoUrls,
                successLive, errorLive);

        successLive.observe(this, item -> {
            setLoading(false);
            Toast.makeText(this, "Lost item reported successfully!",
                    Toast.LENGTH_LONG).show();
            // Show success animation then go back
            b.btnSubmit.setText("Reported!");
            b.btnSubmit.setBackgroundTintList(
                    getColorStateList(R.color.success_green));
            b.btnSubmit.postDelayed(() -> {
                finish();
                overridePendingTransition(
                        R.anim.slide_in_left, R.anim.slide_out_right);
            }, 800);
        });

        errorLive.observe(this, err -> {
            setLoading(false);
            Toast.makeText(this, "Failed: " + err, Toast.LENGTH_SHORT).show();
        });
    }

    private void setLoading(boolean loading) {
        b.btnSubmit.setEnabled(!loading);
        b.btnSubmit.setText(loading ? "Submitting..." : "Report Lost Item");
        b.progressSubmit.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void shakeView(View v) {
        android.animation.ObjectAnimator
                .ofFloat(v, "translationX", 0f, 18f, -18f, 12f, -12f, 6f, -6f, 0f)
                .setDuration(450).start();
    }
}