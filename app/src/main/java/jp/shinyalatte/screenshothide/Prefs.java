package jp.shinyalatte.screenshothide;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

public final class Prefs {
    private static final String FILE = "hide_state";

    private Prefs() {}

    public static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    // Theme: "light" (default, first launch is always light) or "dark"
    public static boolean isDark(Context c) {
        return "dark".equals(sp(c).getString("theme", "light"));
    }
    public static void setDark(Context c, boolean dark) {
        sp(c).edit().putString("theme", dark ? "dark" : "light").apply();
    }

    public static boolean triggerEnabled(Context c) {
        return sp(c).getBoolean("trigger_enabled", true);
    }
    public static void setTriggerEnabled(Context c, boolean v) {
        sp(c).edit().putBoolean("trigger_enabled", v).apply();
    }

    public static int durationSeconds(Context c) {
        return sp(c).getInt("duration_seconds", 60);
    }
    public static void setDurationSeconds(Context c, int v) {
        sp(c).edit().putInt("duration_seconds", Math.max(5, v)).apply();
    }

    public static Set<String> selectedPackages(Context c) {
        return new HashSet<>(sp(c).getStringSet("selected_packages", new HashSet<String>()));
    }
    public static void setSelectedPackages(Context c, Set<String> pkgs) {
        sp(c).edit().putStringSet("selected_packages", new HashSet<>(pkgs)).apply();
    }

    // Active hide session
    public static boolean isActive(Context c) { return sp(c).getBoolean("active", false); }
    public static long endTimeMillis(Context c) { return sp(c).getLong("end_time", 0L); }
    public static boolean shizukuApplied(Context c) { return sp(c).getBoolean("shizuku_applied", false); }
    /** pkg=mode;pkg=mode  (AppOpsManager mode ints recorded before hiding) */
    public static String originalModes(Context c) { return sp(c).getString("original_modes", ""); }

    public static void saveSession(Context c, long endTime, boolean shizukuApplied, String originalModes) {
        sp(c).edit()
                .putBoolean("active", true)
                .putLong("end_time", endTime)
                .putBoolean("shizuku_applied", shizukuApplied)
                .putString("original_modes", originalModes == null ? "" : originalModes)
                .apply();
    }

    public static void clearSession(Context c) {
        sp(c).edit()
                .putBoolean("active", false)
                .putLong("end_time", 0L)
                .putBoolean("shizuku_applied", false)
                .putString("original_modes", "")
                .apply();
    }
}
