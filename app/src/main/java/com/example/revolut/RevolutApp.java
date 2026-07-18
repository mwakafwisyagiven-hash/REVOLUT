package com.example.revolut;

import android.app.Application;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

public class RevolutApp extends Application {

    static final String PREFS = "revolut_prefs";
    static final String KEY_LANG = "app_language";

    @Override
    public void onCreate() {
        super.onCreate();
        SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        String lang = p.getString(KEY_LANG, "en");
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(lang));
    }
}
