package com.nexusrail.core.ui.profile;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.nexusrail.core.databinding.ActivityEditProfileBinding;
import com.nexusrail.core.repository.AuthRepository;
import com.nexusrail.core.utils.SessionManager;
import java.util.HashMap;
import java.util.Map;

public class EditProfileActivity extends AppCompatActivity {

    private ActivityEditProfileBinding b;
    private AuthRepository authRepo;
    private SessionManager session;
    private String selectedAvatarUrl;
    private String selectedGender = "other";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityEditProfileBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        authRepo = new AuthRepository(this);
        session = SessionManager.getInstance(this);

        setupUI();
    }

    private void setupUI() {
        b.etName.setText(session.getName());
        b.etPhone.setText(session.getPhone());
        b.etAge.setText(String.valueOf(session.getAge()));
        
        selectedGender = session.getGender();
        updateGenderUI();

        selectedAvatarUrl = session.getPhotoUrl();

        AvatarAdapter adapter = new AvatarAdapter(AvatarAdapter.PRESET_AVATARS, selectedAvatarUrl, url -> {
            selectedAvatarUrl = url;
        });
        b.rvAvatars.setAdapter(adapter);

        b.toolbar.setNavigationOnClickListener(v -> finish());
        b.btnSave.setOnClickListener(v -> saveChanges());

        b.btnMale.setOnClickListener(v -> { selectedGender = "male"; updateGenderUI(); });
        b.btnFemale.setOnClickListener(v -> { selectedGender = "female"; updateGenderUI(); });
        b.btnOther.setOnClickListener(v -> { selectedGender = "other"; updateGenderUI(); });
    }

    private void updateGenderUI() {
        b.btnMale.setStrokeWidth(selectedGender.equals("male") ? 4 : 0);
        b.btnFemale.setStrokeWidth(selectedGender.equals("female") ? 4 : 0);
        b.btnOther.setStrokeWidth(selectedGender.equals("other") ? 4 : 0);
    }

    private void saveChanges() {
        String name = b.etName.getText().toString().trim();
        String phone = b.etPhone.getText().toString().trim();
        String ageStr = b.etAge.getText().toString().trim();

        if (name.isEmpty()) {
            Toast.makeText(this, "Name cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, String> body = new HashMap<>();
        body.put("name", name);
        body.put("gender", selectedGender);
        body.put("age", ageStr);
        if (selectedAvatarUrl != null) body.put("photoUrl", selectedAvatarUrl);
        if (!phone.isEmpty()) body.put("phone", phone);

        b.btnSave.setEnabled(false);
        b.btnSave.setText("Saving...");

        androidx.lifecycle.MutableLiveData<com.nexusrail.core.model.User> success = new androidx.lifecycle.MutableLiveData<>();
        androidx.lifecycle.MutableLiveData<String> error = new androidx.lifecycle.MutableLiveData<>();

        authRepo.updateProfile(body, success, error);

        success.observe(this, user -> {
            // Update local session
            session.setName(user.getName());
            session.setGender(user.getGender());
            session.setAge(user.getAge());
            if (user.getPhotoUrl() != null) {
                session.setPhotoUrl(user.getPhotoUrl());
            }
            if (user.getPhone() != null) {
                session.setPhone(user.getPhone());
            }

            b.btnSave.setEnabled(true);
            b.btnSave.setText("Save Changes");
            Toast.makeText(this, "Profile updated successfully", Toast.LENGTH_SHORT).show();
            finish();
        });

        error.observe(this, err -> {
            b.btnSave.setEnabled(true);
            b.btnSave.setText("Save Changes");
            Toast.makeText(this, "Error: " + err, Toast.LENGTH_SHORT).show();
        });
    }
}
