package com.example.sign_language.adapter;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import java.util.Locale;

public class LocaleManager {

    private static final String PREF_NAME = "MyPrefs";
    private static final String LANGUAGE_KEY = "isLanguage";

    public static Context applyLocale(Context context, String language) {

        Locale locale = new Locale(language);
        Locale.setDefault(locale);

        Configuration config = new Configuration();
        config.setLocale(locale);

        return context.createConfigurationContext(config);
    }

    public static Context setLocale(Context context, String language) {
        saveLanguagePreference(context, language);
        return applyLocale(context, language);
    }

    public static Context loadLocale(Context context) {

        SharedPreferences preferences =
                context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);

        String language = preferences.getString(LANGUAGE_KEY, "ky");

        return applyLocale(context, language);
    }

    private static void saveLanguagePreference(Context context, String language) {

        SharedPreferences prefs =
                context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);

        prefs.edit()
                .putString(LANGUAGE_KEY, language)
                .apply();
    }

    public static String getCurrentLanguage(Context context) {

        SharedPreferences preferences =
                context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);

        return preferences.getString(LANGUAGE_KEY, "ky");
    }
}