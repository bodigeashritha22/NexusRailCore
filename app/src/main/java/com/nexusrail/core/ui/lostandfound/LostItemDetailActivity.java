package com.nexusrail.core.ui.lostandfound;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.MutableLiveData;
import com.bumptech.glide.Glide;
import com.nexusrail.core.R;
import com.nexusrail.core.databinding.ActivityLostItemDetailBinding;
import com.nexusrail.core.model.LostItem;
import com.nexusrail.core.repository.LostFoundRepository;
import java.util.List;

public class LostItemDetailActivity extends AppCompatActivity {

    private ActivityLostItemDetailBinding b;
    private LostFoundRepository repo;
    private String itemId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityLostItemDetailBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        itemId = getIntent().getStringExtra("itemId");
        repo = new LostFoundRepository(this);

        setupToolbar();
        loadDetails();
    }

    private void setupToolbar() {
        setSupportActionBar(b.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Item Details");
        }
        b.toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void loadDetails() {
        LostItem item = (LostItem) getIntent().getSerializableExtra("item");
        if (item != null) {
            displayItem(item);
            return;
        }

        if (itemId == null) {
            Toast.makeText(this, "Item ID is missing", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        b.progressBar.setVisibility(View.VISIBLE);
        b.contentLayout.setVisibility(View.GONE);

        MutableLiveData<LostItem> successLive = new MutableLiveData<>();
        MutableLiveData<String>   errorLive   = new MutableLiveData<>();

        repo.getReport(itemId, successLive, errorLive);

        successLive.observe(this, fetchedItem -> {
            b.progressBar.setVisibility(View.GONE);
            if (fetchedItem != null) {
                displayItem(fetchedItem);
            } else {
                Toast.makeText(this, "Item not found", Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        errorLive.observe(this, err -> {
            b.progressBar.setVisibility(View.GONE);
            Toast.makeText(this, "Error: " + err, Toast.LENGTH_SHORT).show();
        });
    }

    private void displayItem(LostItem item) {
        b.contentLayout.setVisibility(View.VISIBLE);
        b.tvItemName.setText(item.getItemName());
        b.tvCategory.setText(item.getCategory());
        b.tvDescription.setText(item.getDescription());
        b.tvTrainNo.setText(item.getTrainNumber());
        b.tvCoachNo.setText(item.getCoachNumber());
        b.tvSeatNo.setText(item.getSeatNumber());
        b.tvStation.setText(item.getStationName());
        b.tvDate.setText(item.getCreatedAt() != null ? item.getCreatedAt() : item.getDateOfIncident());
        b.tvStatus.setText(item.getStatus());

        // Show reporter info only to Admin or Staff
        String userRole = com.nexusrail.core.utils.SessionManager.getInstance(this).getRole();
        boolean isStaffOrAdmin = "staff".equalsIgnoreCase(userRole) || "admin".equalsIgnoreCase(userRole);

        if (isStaffOrAdmin) {
            b.tvReporterName.setText("Reported by: " + (item.getReporterName() != null ? item.getReporterName() : "N/A"));
            b.tvReporterContact.setText("Contact: " + (item.getReporterPhone() != null ? item.getReporterPhone() : item.getReporterEmail()));
            b.layoutReporterInfo.setVisibility(View.VISIBLE);
        } else {
            b.layoutReporterInfo.setVisibility(View.GONE);
        }

        // Photo visibility
        List<String> photos = item.getPhotoUrls();
        if (photos != null && !photos.isEmpty()) {
            String imageUrl = photos.get(0);
            
            // Fix URL if it's relative or from localhost
            String baseUrl = com.nexusrail.core.network.ApiClient.getBaseUrl();
            int apiIdx = baseUrl.indexOf("/api/");
            String rootUrl = apiIdx > 0 ? baseUrl.substring(0, apiIdx) : baseUrl;
            if (imageUrl.startsWith("/")) {
                imageUrl = rootUrl + imageUrl;
            } else if (imageUrl.contains("localhost") || imageUrl.contains("127.0.0.1")) {
                android.net.Uri imageUri = android.net.Uri.parse(imageUrl);
                String path = imageUri.getEncodedPath();
                if (path != null) {
                    String query = imageUri.getEncodedQuery();
                    imageUrl = rootUrl + path + (query != null ? "?" + query : "");
                }
            }

            b.ivItemPhoto.setVisibility(View.VISIBLE);
            Glide.with(this)
                    .load(imageUrl)
                    .placeholder(R.drawable.ic_lost_item_placeholder)
                    .error(R.drawable.ic_lost_item_placeholder)
                    .into(b.ivItemPhoto);
        } else {
            b.ivItemPhoto.setVisibility(View.GONE);
        }

        // Action button based on status and type
        if ("FOUND".equals(item.getType()) || isStaffOrAdmin) {
            b.btnAction.setVisibility(View.VISIBLE);
            
            String phone = item.getReporterPhone();
            String email = item.getReporterEmail();

            if (isStaffOrAdmin) {
                b.btnAction.setText("Contact Reporter (" + item.getReporterName() + ")");
            } else if (phone != null && !phone.isEmpty()) {
                b.btnAction.setText("Contact Reporter (SMS)");
            } else if (email != null && !email.isEmpty()) {
                b.btnAction.setText("Contact Reporter (Email)");
            }

            b.btnAction.setOnClickListener(v -> {
                if (phone != null && !phone.isEmpty()) {
                    android.content.Intent smsIntent = new android.content.Intent(android.content.Intent.ACTION_VIEW);
                    smsIntent.setData(android.net.Uri.parse("sms:" + phone));
                    smsIntent.putExtra("sms_body", "Hi " + item.getReporterName() + 
                        ", I am contacting you regarding the lost item '" + item.getItemName() + 
                        "' reported on NexusRail.");
                    startActivity(smsIntent);
                } else if (email != null && !email.isEmpty()) {
                    android.content.Intent emailIntent = new android.content.Intent(android.content.Intent.ACTION_SENDTO);
                    emailIntent.setData(android.net.Uri.parse("mailto:"));
                    emailIntent.putExtra(android.content.Intent.EXTRA_EMAIL, new String[]{email});
                    emailIntent.putExtra(android.content.Intent.EXTRA_SUBJECT, "Regarding your lost item: " + item.getItemName());
                    emailIntent.putExtra(android.content.Intent.EXTRA_TEXT, "Hi " + item.getReporterName() + 
                        ",\n\nI am contacting you regarding the lost item '" + item.getItemName() + 
                        "' you reported on NexusRail. I have found it.");
                    startActivity(android.content.Intent.createChooser(emailIntent, "Send Email"));
                } else {
                    Toast.makeText(this, "Reporter contact info not available", Toast.LENGTH_SHORT).show();
                }
            });
        } else if ("MATCHED".equals(item.getStatus())) {
            b.btnAction.setVisibility(View.VISIBLE);
            b.btnAction.setText("View Matches");
            b.btnAction.setOnClickListener(v -> {
                // Navigate to matches activity
            });
        } else {
            b.btnAction.setVisibility(View.GONE);
        }
    }
}