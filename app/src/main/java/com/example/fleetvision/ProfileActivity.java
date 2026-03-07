package com.example.fleetvision;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fleetvision.data.AppDatabase;
import com.example.fleetvision.data.User;
import com.example.fleetvision.databinding.ActivityProfileBinding;

public class ProfileActivity extends AppCompatActivity {

    private ActivityProfileBinding binding;
    private AppDatabase db;
    private Uri selectedImageUri;
    private User currentUser;

    private final ActivityResultLauncher<String> getContent = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    selectedImageUri = uri;
                    binding.ivProfilePhoto.setImageURI(uri);
                    try {
                        getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (SecurityException e) {
                        e.printStackTrace();
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = AppDatabase.getDatabase(this);

        db.userDao().getUser().observe(this, user -> {
            if (user != null) {
                currentUser = user;
                binding.etName.setText(user.name);
                binding.etAge.setText(String.valueOf(user.age));
                binding.etPhone.setText(user.phoneNumber);
                binding.etEmergencyPhone.setText(user.emergencyNumber);
                if (user.profileImageUri != null) {
                    selectedImageUri = Uri.parse(user.profileImageUri);
                    binding.ivProfilePhoto.setImageURI(selectedImageUri);
                }
            }
        });

        binding.ivProfilePhoto.setOnClickListener(v -> getContent.launch("image/*"));

        binding.btnSave.setOnClickListener(v -> {
            String name = binding.etName.getText().toString();
            String ageStr = binding.etAge.getText().toString();
            String phone = binding.etPhone.getText().toString();
            String emergencyPhone = binding.etEmergencyPhone.getText().toString();
            String imageUriStr = selectedImageUri != null ? selectedImageUri.toString() : null;

            if (name.isEmpty() || ageStr.isEmpty() || phone.isEmpty() || emergencyPhone.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            int age = Integer.parseInt(ageStr);
            User user = (currentUser != null) ? currentUser : new User();
            user.id = 1;
            user.name = name;
            user.age = age;
            user.phoneNumber = phone;
            user.emergencyNumber = emergencyPhone;
            user.profileImageUri = imageUriStr;
            
            new Thread(() -> {
                db.userDao().insert(user);
                runOnUiThread(() -> {
                    Toast.makeText(this, "Profile Saved", Toast.LENGTH_SHORT).show();
                    finish();
                });
            }).start();
        });
    }
}