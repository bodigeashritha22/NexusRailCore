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
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ActivityReportFoundBinding;
import com.nexusrail.core.model.LostItem;
import com.nexusrail.core.repository.LostFoundRepository;
import java.util.ArrayList;
import java.util.List;

public class ReportFoundActivity extends AppCompatActivity {

    private ActivityReportFoundBinding b;
    private LostFoundRepository repo;
    private Uri selectedImageUri;

    private static final String[] CATEGORIES = {
            "WALLET", "PHONE", "LAPTOP", "BAG",
            "JEWELLERY", "DOCUMENTS", "CLOTHING", "KEYS", "OTHER"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityReportFoundBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        repo = new LostFoundRepository(this);
        setupCategorySpinner();
        animateEntry();
        setupClickListeners();
    }

    private void animateEntry() {
        View[] views = {b.cardFoundBanner, b.cardPhoto,
                b.cardDetails, b.cardLocation, b.btnSubmitFound};
        for (int i = 0; i < views.length; i++) {
            views[i].setAlpha(0f);
            views[i].setTranslationY(30f);
            views[i].animate().alpha(1f).translationY(0f)
                    .setDuration(400).setStartDelay(i * 70L)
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

        b.etFoundDate.setOnClickListener(v -> showDatePicker());
        b.etFoundDate.setFocusable(false);
        b.etFoundDate.setClickable(true);

        b.btnSubmitFound.setOnClickListener(v -> validateAndSubmit());
    }

    private void showDatePicker() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        new android.app.DatePickerDialog(this, (view, year, month, day) -> {
            String date = String.format(java.util.Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, day);
            b.etFoundDate.setText(date);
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
            Glide.with(this).load(selectedImageUri).into(b.ivFoundItemPhoto);
            b.ivFoundItemPhoto.setVisibility(View.VISIBLE);
            b.ivAddPhotoIconFound.setVisibility(View.GONE);
            b.tvAddPhotoFound.setText("Change photo");
        }
    }

    private void validateAndSubmit() {
        String itemName    = b.etFoundItemName.getText().toString().trim();
        String description = b.etFoundDescription.getText().toString().trim();
        String trainNo     = b.etFoundTrainNumber.getText().toString().trim();
        String coach       = b.etFoundCoach.getText().toString().trim();
        String station     = b.etFoundStation.getText().toString().trim();
        String date        = b.etFoundDate.getText().toString().trim();
        String category    = CATEGORIES[b.spinnerCategory.getSelectedItemPosition()];

        if (itemName.isEmpty()) {
            b.tilFoundItemName.setError("Item name is required");
            shakeView(b.tilFoundItemName); return;
        }
        if (description.isEmpty()) {
            b.tilFoundDescription.setError("Please describe the item");
            shakeView(b.tilFoundDescription); return;
        }
        b.tilFoundItemName.setError(null);
        b.tilFoundDescription.setError(null);

        setLoading(true);

        if (selectedImageUri != null) {
            StorageReference ref = FirebaseStorage.getInstance()
                    .getReference("found_items/"
                            + System.currentTimeMillis() + ".jpg");
            ref.putFile(selectedImageUri)
                    .addOnSuccessListener(snap ->
                            ref.getDownloadUrl().addOnSuccessListener(uri -> {
                                List<String> urls = new ArrayList<>();
                                urls.add(uri.toString());
                                doSubmit(itemName, category, description,
                                        trainNo, coach, station, date, urls);
                            }))
                    .addOnFailureListener(e ->
                            doSubmit(itemName, category, description,
                                    trainNo, coach, station, date, new ArrayList<>()));
        } else {
            doSubmit(itemName, category, description,
                    trainNo, coach, station, date, new ArrayList<>());
        }
    }

    private void doSubmit(String itemName, String category,
                          String description, String trainNo,
                          String coach, String station,
                          String date, List<String> photoUrls) {
        MutableLiveData<LostItem> successLive = new MutableLiveData<>();
        MutableLiveData<String>   errorLive   = new MutableLiveData<>();

        repo.reportFoundItem(itemName, category, description,
                trainNo, coach, station, date, photoUrls,
                successLive, errorLive);

        successLive.observe(this, item -> {
            setLoading(false);
            b.btnSubmitFound.setText("Reported — Thank you!");
            b.btnSubmitFound.setBackgroundTintList(
                    getColorStateList(R.color.success_green));
            b.btnSubmitFound.postDelayed(() -> {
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
        b.btnSubmitFound.setEnabled(!loading);
        b.btnSubmitFound.setText(loading ? "Submitting..." : "Submit Found Report");
        b.progressFound.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void shakeView(View v) {
        android.animation.ObjectAnimator
                .ofFloat(v, "translationX", 0f, 18f, -18f, 12f, -12f, 6f, -6f, 0f)
                .setDuration(450).start();
    }
}