package com.example.chat_app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.chat_app.databinding.ActivityProfileBinding;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

public class ProfileActivity extends AppCompatActivity {

    private ActivityProfileBinding binding;
    private FirebaseUser user;
    private DatabaseReference userRef;
    private static final int PICK_IMAGE = 100;
    private Uri imageUri;
    private StorageReference profileStorageRef;
    private ValueEventListener profileListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.profileToolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            binding.profileToolbar.setNavigationOnClickListener(v -> finish());
        }

        user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            userRef = FirebaseDatabase.getInstance().getReference("users").child(user.getUid());
            profileStorageRef = FirebaseStorage.getInstance().getReference("profile_images").child(user.getUid() + ".jpg");
            loadUserData();
        }

        binding.btnChangePhoto.setOnClickListener(v -> pickImageFromGallery());
        binding.btnSaveProfile.setOnClickListener(v -> saveProfile());
        binding.btnChangePassword.setOnClickListener(v -> showChangePasswordDialog());
    }

    private void loadUserData() {
        binding.editUserEmail.setText(user.getEmail());

        profileListener = new ValueEventListener() {
            @Override
            public void onDataChange(@androidx.annotation.NonNull DataSnapshot snapshot) {
                UserModel userModel = snapshot.getValue(UserModel.class);
                if (userModel != null) {
                    if (userModel.getUserName() != null && !userModel.getUserName().isEmpty()) {
                        binding.editUserName.setText(userModel.getUserName());
                    } else if (user.getDisplayName() != null) {
                        binding.editUserName.setText(user.getDisplayName());
                    }

                    if (userModel.getProfilePhoto() != null && !userModel.getProfilePhoto().isEmpty()) {
                        Glide.with(ProfileActivity.this)
                                .load(userModel.getProfilePhoto())
                                .placeholder(R.drawable.person_image)
                                .into(binding.profileImageLarge);
                        return;
                    }
                }

                if (user.getPhotoUrl() != null) {
                    Glide.with(ProfileActivity.this)
                            .load(user.getPhotoUrl())
                            .placeholder(R.drawable.person_image)
                            .into(binding.profileImageLarge);
                } else {
                    binding.profileImageLarge.setImageResource(R.drawable.person_image);
                }
            }

            @Override
            public void onCancelled(@androidx.annotation.NonNull DatabaseError error) {
                // no-op
            }
        };
        userRef.addValueEventListener(profileListener);
    }

    private void pickImageFromGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, PICK_IMAGE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE && resultCode == RESULT_OK && data != null) {
            imageUri = data.getData();
            binding.profileImageLarge.setImageURI(imageUri);
        }
    }

    private void saveProfile() {
        String newName = binding.editUserName.getText().toString().trim();
        if (newName.isEmpty()) {
            Toast.makeText(this, "Name cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        if (imageUri != null && profileStorageRef != null) {
            profileStorageRef.putFile(imageUri)
                    .addOnSuccessListener(taskSnapshot -> profileStorageRef.getDownloadUrl()
                            .addOnSuccessListener(downloadUri -> updateProfileData(newName, downloadUri.toString()))
                            .addOnFailureListener(e -> Toast.makeText(this, "Failed to get image URL", Toast.LENGTH_SHORT).show()))
                    .addOnFailureListener(e -> Toast.makeText(this, "Photo upload failed", Toast.LENGTH_SHORT).show());
            return;
        }
        updateProfileData(newName, null);
    }

    private void updateProfileData(String newName, @Nullable String photoUrl) {
        UserProfileChangeRequest.Builder builder = new UserProfileChangeRequest.Builder()
                .setDisplayName(newName);
        if (photoUrl != null && !photoUrl.isEmpty()) {
            builder.setPhotoUri(Uri.parse(photoUrl));
        }

        user.updateProfile(builder.build()).addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                Toast.makeText(this, "Failed to update profile", Toast.LENGTH_SHORT).show();
                return;
            }
            userRef.child("userName").setValue(newName);
            if (photoUrl != null && !photoUrl.isEmpty()) {
                userRef.child("profilePhoto").setValue(photoUrl);
            }
            Toast.makeText(this, "Profile updated", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void showChangePasswordDialog() {
        if (user == null || user.getEmail() == null) {
            return;
        }

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        layout.setPadding(padding, padding, padding, padding);

        EditText currentPassEd = new EditText(this);
        currentPassEd.setHint("Current Password");
        currentPassEd.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        EditText newPassEd = new EditText(this);
        newPassEd.setHint("New Password (min 6 chars)");
        newPassEd.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        layout.addView(currentPassEd);
        layout.addView(newPassEd);

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Change Password")
                .setView(layout)
                .setPositiveButton("Update", (dialog, which) -> {
                    String currentPassword = currentPassEd.getText().toString().trim();
                    String newPassword = newPassEd.getText().toString().trim();
                    changePassword(currentPassword, newPassword);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void changePassword(String currentPassword, String newPassword) {
        if (currentPassword.isEmpty() || newPassword.isEmpty()) {
            Toast.makeText(this, "Fill both password fields", Toast.LENGTH_SHORT).show();
            return;
        }
        if (newPassword.length() < 6) {
            Toast.makeText(this, "New password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            return;
        }

        user.reauthenticate(EmailAuthProvider.getCredential(user.getEmail(), currentPassword))
                .addOnSuccessListener(unused -> user.updatePassword(newPassword)
                        .addOnSuccessListener(v -> {
                            userRef.child("userPassword").setValue(newPassword);
                            Toast.makeText(this, "Password changed successfully", Toast.LENGTH_SHORT).show();
                        })
                        .addOnFailureListener(e -> Toast.makeText(this, "Failed to update password", Toast.LENGTH_SHORT).show()))
                .addOnFailureListener(e -> Toast.makeText(this, "Current password is incorrect", Toast.LENGTH_SHORT).show());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (userRef != null && profileListener != null) {
            userRef.removeEventListener(profileListener);
        }
    }
}
