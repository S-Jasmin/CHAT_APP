package com.example.chat_app;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DURATION = 3000; // 3 seconds

    private TextView splashText;
    private ImageView logoImage;
    private final String fullText = "CHAT APP";
    private int index = 0;
    private final Handler handler = new Handler();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        splashText = findViewById(R.id.splashText);
        logoImage = findViewById(R.id.logoImage);
        logoImage.startAnimation(AnimationUtils.loadAnimation(this, R.anim.logo_pulse));
        splashText.startAnimation(AnimationUtils.loadAnimation(this, R.anim.screen_fade_in));
        startTypingAnimation();

        // After the splash delay, open AuthenticationActivity
        new Handler().postDelayed(() -> {
            Intent intent = new Intent(SplashActivity.this,
                    AuthenticationActivity.class);
            startActivity(intent);
            finish(); // close SplashActivity so back button won't return here
        }, SPLASH_DURATION);
    }

    private void startTypingAnimation() {
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (index <= fullText.length()) {
                    splashText.setText(fullText.substring(0, index));
                    index++;
                    handler.postDelayed(this, 150);
                }
            }
        }, 150);
    }
}