package com.example.revolut;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.card.MaterialCardView;

import android.os.Handler;
import android.os.Looper;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.widget.ImageView;
import android.widget.TextView;
import com.google.android.material.card.MaterialCardView;
import java.util.ArrayList;
import java.util.List;

public class NewsFragment extends Fragment {

    private Handler updateHandler = new Handler(Looper.getMainLooper());
    private Runnable updateRunnable;
    private int currentAdIndex = 0;

    private List<NewsManager.NewsAd> ads = new ArrayList<>();
    private NewsManager newsManager;
    private View liveIndicator;

    private NewsManager.NewsListener newsListener = updatedAds -> {
        this.ads = updatedAds;
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_news, container, false);

        newsManager = NewsManager.getInstance();
        newsManager.addListener(newsListener);
        this.ads = newsManager.getAds();

        // Get card views with IDs
        MaterialCardView adCard = view.findViewById(R.id.card_news_ad);
        liveIndicator = view.findViewById(R.id.live_indicator);
        MaterialCardView newsCard1 = view.findViewById(R.id.card_news_1);
        MaterialCardView newsCard2 = view.findViewById(R.id.card_news_2);
        MaterialCardView newsCard3 = view.findViewById(R.id.card_news_3);
        MaterialCardView newsCard4 = view.findViewById(R.id.card_news_4);
        MaterialCardView newsCard5 = view.findViewById(R.id.card_news_5);

        // Featured Ad views
        ImageView adIcon = view.findViewById(R.id.ad_icon);
        TextView adTitle = view.findViewById(R.id.ad_title);
        TextView adDesc = view.findViewById(R.id.ad_description);

        // Apply entry animations
        animateViewWithDelay(adCard, R.anim.scale_fade_in, 0);
        animateViewWithDelay(newsCard1, R.anim.slide_in_left, 200);
        animateViewWithDelay(newsCard2, R.anim.slide_in_right, 400);
        animateViewWithDelay(newsCard3, R.anim.slide_in_left, 600);
        animateViewWithDelay(newsCard4, R.anim.slide_in_right, 800);
        animateViewWithDelay(newsCard5, R.anim.slide_in_left, 1000);

        // Start Auto-updating ads
        startAdRotation(adIcon, adTitle, adDesc);
        startPulseAnimation();

        // Click listeners
        adCard.setOnClickListener(v -> {
            if (currentAdIndex < ads.size()) {
                Toast.makeText(getContext(), ads.get(currentAdIndex).title + " - Soma Zaidi", Toast.LENGTH_SHORT).show();
            }
        });
        newsCard1.setOnClickListener(v -> Toast.makeText(getContext(), "Digital Banking Trends - Read more", Toast.LENGTH_SHORT).show());
        newsCard2.setOnClickListener(v -> Toast.makeText(getContext(), "Tanzania Shilling Update - Check rates", Toast.LENGTH_SHORT).show());
        newsCard3.setOnClickListener(v -> Toast.makeText(getContext(), "BoT Digital Currency - Updates on CBDC", Toast.LENGTH_SHORT).show());
        newsCard4.setOnClickListener(v -> Toast.makeText(getContext(), "East Africa Trade - Regional growth news", Toast.LENGTH_SHORT).show());
        newsCard5.setOnClickListener(v -> Toast.makeText(getContext(), "Global Investment Trends 2025", Toast.LENGTH_SHORT).show());

        return view;
    }

    private void startAdRotation(ImageView icon, TextView title, TextView desc) {
        updateRunnable = new Runnable() {
            @Override
            public void run() {
                if (!isAdded()) return;

                // Fade out content
                AlphaAnimation fadeOut = new AlphaAnimation(1.0f, 0.0f);
                fadeOut.setDuration(500);
                fadeOut.setAnimationListener(new Animation.AnimationListener() {
                    @Override
                    public void onAnimationStart(Animation animation) {}
                    @Override
                    public void onAnimationEnd(Animation animation) {
                        // Change content
                        if (ads.isEmpty()) return;
                        currentAdIndex = (currentAdIndex + 1) % ads.size();
                        NewsManager.NewsAd ad = ads.get(currentAdIndex);
                        icon.setImageResource(ad.iconResId);
                        title.setText(ad.title);
                        desc.setText(ad.description);

                        // Fade in content
                        AlphaAnimation fadeIn = new AlphaAnimation(0.0f, 1.0f);
                        fadeIn.setDuration(500);
                        icon.startAnimation(fadeIn);
                        title.startAnimation(fadeIn);
                        desc.startAnimation(fadeIn);
                    }
                    @Override
                    public void onAnimationRepeat(Animation animation) {}
                });

                icon.startAnimation(fadeOut);
                title.startAnimation(fadeOut);
                desc.startAnimation(fadeOut);

                updateHandler.postDelayed(this, 5000); // Kila sekunde 5
            }
        };
        updateHandler.postDelayed(updateRunnable, 5000);
    }

    private void startPulseAnimation() {
        if (liveIndicator == null) return;
        AlphaAnimation pulse = new AlphaAnimation(1.0f, 0.3f);
        pulse.setDuration(800);
        pulse.setRepeatMode(Animation.REVERSE);
        pulse.setRepeatCount(Animation.INFINITE);
        liveIndicator.startAnimation(pulse);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getActivity() instanceof TransactionActivity) {
            TransactionActivity activity = (TransactionActivity) getActivity();
            if (activity.getSupportActionBar() != null) {
                activity.getSupportActionBar().show();
                activity.getSupportActionBar().setTitle(R.string.nav_news);
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (newsManager != null) {
            newsManager.removeListener(newsListener);
        }
        if (updateHandler != null && updateRunnable != null) {
            updateHandler.removeCallbacks(updateRunnable);
        }
    }

    private void animateViewWithDelay(View view, int animId, int delayMs) {
        view.postDelayed(() -> {
            if (getContext() != null) {
                view.startAnimation(AnimationUtils.loadAnimation(getContext(), animId));
            }
        }, delayMs);
    }
}