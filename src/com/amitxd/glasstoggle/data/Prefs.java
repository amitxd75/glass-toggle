package com.amitxd.glasstoggle.data;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {
    private static final String NAME = "glass_prefs";
    private static final String KEY_ENABLED = "glass_enabled";
    private static final String KEY_PAIRED = "adb_paired";
    private static final String KEY_AUTO_DEV = "auto_toggle_dev";
    private static final String KEY_AUTO_BOOT = "auto_boot";

    private Prefs() {}

    private static SharedPreferences sp(Context ctx) {
        return ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static boolean isBootTargetEnabled(Context ctx) {
        return sp(ctx).getBoolean(KEY_ENABLED, false);
    }

    public static void setBootTargetEnabled(Context ctx, boolean val) {
        sp(ctx).edit().putBoolean(KEY_ENABLED, val).commit();
    }

    public static boolean isPaired(Context ctx) {
        return sp(ctx).getBoolean(KEY_PAIRED, false);
    }

    public static void setPaired(Context ctx, boolean val) {
        sp(ctx).edit().putBoolean(KEY_PAIRED, val).commit();
    }

    public static boolean isAutoBootEnabled(Context ctx) {
        return sp(ctx).getBoolean(KEY_AUTO_BOOT, true);
    }

    public static void setAutoBootEnabled(Context ctx, boolean val) {
        sp(ctx).edit().putBoolean(KEY_AUTO_BOOT, val).commit();
    }

    public static boolean isAutoDevEnabled(Context ctx) {
        return sp(ctx).getBoolean(KEY_AUTO_DEV, false);
    }

    public static void setAutoDevEnabled(Context ctx, boolean val) {
        sp(ctx).edit().putBoolean(KEY_AUTO_DEV, val).commit();
    }

    public static boolean getOpt(Context ctx, String key, boolean def) {
        return sp(ctx).getBoolean(key, def);
    }

    public static void setOpt(Context ctx, String key, boolean val) {
        sp(ctx).edit().putBoolean(key, val).commit();
    }
}
