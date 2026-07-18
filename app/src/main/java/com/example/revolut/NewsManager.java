package com.example.revolut;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import androidx.annotation.NonNull;

public class NewsManager {
    private static NewsManager instance;
    private final List<NewsAd> ads = new ArrayList<>();
    private final List<NewsListener> listeners = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private DatabaseReference newsRef;

    public interface NewsListener {
        void onNewsUpdated(List<NewsAd> updatedAds);
    }

    public static class NewsAd {
        public String title;
        public String description;
        public int iconResId;

        public NewsAd() {} // Required for Firebase

        public NewsAd(String title, String description, int iconResId) {
            this.title = title;
            this.description = description;
            this.iconResId = iconResId;
        }
    }

    private NewsManager() {
        // Initial Mock Data
        ads.add(new NewsAd("Market Insight", "Pata ofa maalum za uhamisho wa fedha na huduma za kimataifa kila dakika.", R.drawable.ic_money));
        ads.add(new NewsAd("Crypto Special", "Uwekezaji wa Crypto sasa ni rahisi zaidi. Anza na kiasi kidogo leo.", R.drawable.ic_crypto));
        ads.add(new NewsAd("Global Transfer", "Tuma fedha kwenda nchi zaidi ya 150 kwa gharama nafuu kabisa.", R.drawable.ic_currencies));
        
        setupFirebase();
        startSimulation();
    }

    private void setupFirebase() {
        try {
            newsRef = FirebaseDatabase.getInstance().getReference("news_ads");
            newsRef.addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    if (snapshot.exists()) {
                        ads.clear();
                        for (DataSnapshot adSnapshot : snapshot.getChildren()) {
                            NewsAd ad = adSnapshot.getValue(NewsAd.class);
                            if (ad != null) {
                                // Maps icon name to resource ID if stored as String in Firebase
                                // For simplicity here, we keep existing iconResIds or default
                                if (ad.iconResId == 0) ad.iconResId = R.drawable.ic_money;
                                ads.add(ad);
                            }
                        }
                        notifyListeners();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
        } catch (Exception e) {
            // Firebase not initialized or configured
        }
    }

    public static synchronized NewsManager getInstance() {
        if (instance == null) {
            instance = new NewsManager();
        }
        return instance;
    }

    public void addListener(NewsListener listener) {
        listeners.add(listener);
        listener.onNewsUpdated(new ArrayList<>(ads));
    }

    public void removeListener(NewsListener listener) {
        listeners.remove(listener);
    }

    private void startSimulation() {
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                simulateUpdate();
                handler.postDelayed(this, 30000); // Update every 30 seconds
            }
        }, 30000);
    }

    public void triggerSimulation() {
        simulateUpdate();
    }

    private void simulateUpdate() {
        if (ads.isEmpty()) return;
        
        // Randomly update one of the ads to simulate real-time changes
        int indexToUpdate = random.nextInt(ads.size());
        NewsAd ad = ads.get(indexToUpdate);
        
        if (ad.title.contains("Market")) {
            ad.description = "Soko la hisa limepanda kwa 2.4% asubuhi ya leo. Angalia fursa mpya.";
        } else if (ad.title.contains("Crypto")) {
            ad.description = "Bitcoin imevuka kizingiti cha $90k. Je, uko tayari kuwekeza?";
        } else {
            ad.description = "Viwango vya kubadilisha fedha vimeimarika kwa TZS dhidi ya USD.";
        }
        
        notifyListeners();
    }

    private void notifyListeners() {
        for (NewsListener listener : listeners) {
            listener.onNewsUpdated(new ArrayList<>(ads));
        }
    }

    public List<NewsAd> getAds() {
        return new ArrayList<>(ads);
    }
}
