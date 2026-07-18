package com.example.revolut;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    private static final long DELAY_MS = 2800L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        TextView title = findViewById(R.id.splash_title);
        TextView tagline = findViewById(R.id.splash_tagline);

        title.setAlpha(0f);
        title.setTranslationY(56f);
        title.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(1100)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        tagline.setAlpha(0f);
        tagline.setTranslationY(24f);
        tagline.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(400)
                .setDuration(900)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            startActivity(new Intent(SplashActivity.this, LoginActivity.class));
            finish();
        }, DELAY_MS);
    }
}
