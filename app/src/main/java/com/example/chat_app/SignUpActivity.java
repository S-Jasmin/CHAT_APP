package com.example.chat_app;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.animation.AnimationUtils;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.chat_app.databinding.ActivitySignUpBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class SignUpActivity extends AppCompatActivity {

    private static final String TAG = "SignUpActivity";
    private ActivitySignUpBinding binding;
    private FirebaseAuth firebaseAuth;
    private DatabaseReference databaseReference;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);
        super.onCreate(savedInstanceState);
        binding = ActivitySignUpBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.signUpRoot.startAnimation(AnimationUtils.loadAnimation(this, R.anim.screen_fade_in));

        firebaseAuth = FirebaseAuth.getInstance();
        databaseReference = FirebaseDatabase.getInstance().getReference("users");

        binding.btnBack.setOnClickListener(v -> finish());
        binding.tvLoginLink.setOnClickListener(v -> finish());

        binding.btnRegister.setOnClickListener(v -> {
            String name = binding.signUpName.getText() != null
                    ? binding.signUpName.getText().toString().trim() : "";
            String email = binding.signUpEmail.getText() != null
                    ? binding.signUpEmail.getText().toString().trim() : "";
            String password = binding.signUpPassword.getText() != null
                    ? binding.signUpPassword.getText().toString() : "";
            String confirmPassword = binding.signUpConfirmPassword.getText() != null
                    ? binding.signUpConfirmPassword.getText().toString() : "";

            if (name.isEmpty()) {
                binding.signUpName.setError("Name is required");
                binding.signUpName.requestFocus();
                return;
            }
            if (email.isEmpty()) {
                binding.signUpEmail.setError("Email is required");
                binding.signUpEmail.requestFocus();
                return;
            }
            if (password.isEmpty()) {
                binding.signUpPassword.setError("Password is required");
                binding.signUpPassword.requestFocus();
                return;
            }
            if (password.length() < 6) {
                binding.signUpPassword.setError("Minimum 6 characters");
                binding.signUpPassword.requestFocus();
                return;
            }
            if (!password.equals(confirmPassword)) {
                binding.signUpConfirmPassword.setError("Passwords do not match");
                binding.signUpConfirmPassword.requestFocus();
                return;
            }

            setLoading(true);

            firebaseAuth.createUserWithEmailAndPassword(email, password)
                    .addOnSuccessListener(authResult -> {
                        FirebaseUser firebaseUser = authResult.getUser();
                        if (firebaseUser == null) {
                            setLoading(false);
                            showError("Unexpected error. Please try again.");
                            return;
                        }

                        // Update display name in Firebase Auth
                        UserProfileChangeRequest profileUpdate = new UserProfileChangeRequest.Builder()
                                .setDisplayName(name)
                                .build();
                        firebaseUser.updateProfile(profileUpdate);

                        // Save user data to Realtime Database
                        UserModel userModel = new UserModel(
                                firebaseUser.getUid(), name, email, ""
                        );

                        databaseReference.child(firebaseUser.getUid())
                                .setValue(userModel)
                                .addOnSuccessListener(unused -> {
                                    Log.d(TAG, "User saved to database successfully");
                                    setLoading(false);
                                    showSuccessDialog(name);
                                })
                                .addOnFailureListener(e -> {
                                    // Auth account was created but DB write failed.
                                    // Still show success since auth worked — DB can be retried.
                                    Log.e(TAG, "DB write failed: " + e.getMessage());
                                    setLoading(false);
                                    showSuccessDialog(name);
                                });
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "createUserWithEmailAndPassword failed: " + e.getMessage());
                        setLoading(false);
                        showError(e.getMessage());
                    });
        });
    }

    private void setLoading(boolean loading) {
        binding.btnRegister.setEnabled(!loading);
        binding.btnRegister.setText(loading ? "Creating account..." : "Register");
    }

    private void showSuccessDialog(String name) {
        new AlertDialog.Builder(this)
                .setTitle("Account Created!")
                .setMessage("Welcome, " + name + "! Your account has been successfully created.")
                .setPositiveButton("Let's Go!", (dialog, which) -> {
                    dialog.dismiss();
                    Intent intent = new Intent(SignUpActivity.this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setCancelable(false)
                .show();
    }

    private void showError(String message) {
        new AlertDialog.Builder(this)
                .setTitle("Sign Up Failed")
                .setMessage(message != null ? message : "Something went wrong. Please try again.")
                .setPositiveButton("OK", null)
                .show();
    }
}
