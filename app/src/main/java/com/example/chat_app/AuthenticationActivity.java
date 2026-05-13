package com.example.chat_app;

import android.content.Intent;
import android.os.Bundle;
import android.view.animation.AnimationUtils;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.chat_app.databinding.ActivityAuthenticationBinding;
import com.google.firebase.auth.FirebaseAuth;

public class AuthenticationActivity extends AppCompatActivity {

    ActivityAuthenticationBinding binding;
    FirebaseAuth firebaseAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);
        super.onCreate(savedInstanceState);
        binding = ActivityAuthenticationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.authRoot.startAnimation(AnimationUtils.loadAnimation(this, R.anim.screen_fade_in));

        firebaseAuth = FirebaseAuth.getInstance();

        binding.login.setOnClickListener(v -> {
            String email = binding.email.getText().toString().trim();
            String password = binding.password.getText().toString();

            if (email.isEmpty()) {
                binding.email.setError("Email is required");
                binding.email.requestFocus();
                return;
            }
            if (password.isEmpty()) {
                binding.password.setError("Password is required");
                binding.password.requestFocus();
                return;
            }

            binding.login.setEnabled(false);
            binding.login.setText("Signing in...");

            firebaseAuth.signInWithEmailAndPassword(email, password)
                    .addOnSuccessListener(authResult -> {
                        startActivity(new Intent(AuthenticationActivity.this, MainActivity.class));
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        binding.login.setEnabled(true);
                        binding.login.setText("Login");
                        Toast.makeText(this, "Login failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
        });

        binding.signUp.setOnClickListener(v ->
                startActivity(new Intent(AuthenticationActivity.this, SignUpActivity.class))
        );
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            startActivity(new Intent(AuthenticationActivity.this, MainActivity.class));
            finish();
        }
    }
}
