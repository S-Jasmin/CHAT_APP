package com.example.chat_app;

import android.content.Context;
import android.content.SharedPreferences;

public class ThemeHelper {
    private static final String PREF_NAME = "theme_pref";
    private static final String KEY_THEME = "current_theme";

    public static final String THEME_TEAL = "teal";
    public static final String THEME_GREEN = "green";
    public static final String THEME_TEDDY = "teddy";
    public static final String THEME_WHITE = "white";
    public static final String THEME_BLACK = "black";
    public static final String THEME_NAVY = "navy";

    public static void saveTheme(Context context, String theme) {
        SharedPreferences pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        pref.edit().putString(KEY_THEME, theme).apply();
    }

    public static String getTheme(Context context) {
        SharedPreferences pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return pref.getString(KEY_THEME, THEME_NAVY); // Default to Navy theme
    }

    public static void applyTheme(Context context) {
        String theme = getTheme(context);
        switch (theme) {
            case THEME_TEDDY:
                context.setTheme(R.style.Theme_CHAT_APP_TeddyBear);
                break;
            case THEME_WHITE:
                context.setTheme(R.style.Theme_CHAT_APP_White);
                break;
            case THEME_BLACK:
                context.setTheme(R.style.Theme_CHAT_APP_Black);
                break;
            case THEME_TEAL:
                context.setTheme(R.style.Theme_CHAT_APP_Teal);
                break;
            case THEME_GREEN:
                context.setTheme(R.style.Theme_CHAT_APP_Green);
                break;
            case THEME_NAVY:
            default:
                context.setTheme(R.style.Theme_CHAT_APP_Navy);
                break;
        }
    }
}
