package com.yikanglife.app.util;

import android.content.Context;
import android.content.SharedPreferences;

public class AppPrefs {
    private static final String PREF = "yikang_prefs";
    private static final String KEY_GUIDE_DONE = "guide_done";

    private final SharedPreferences sp;

    public AppPrefs(Context ctx) {
        sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public boolean isGuideDone() {
        return sp.getBoolean(KEY_GUIDE_DONE, false);
    }

    public void setGuideDone(boolean done) {
        sp.edit().putBoolean(KEY_GUIDE_DONE, done).apply();
    }
}