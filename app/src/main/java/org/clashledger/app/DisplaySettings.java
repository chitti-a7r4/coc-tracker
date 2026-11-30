package org.clashledger.app;

import android.content.Context;
import android.content.SharedPreferences;

public final class DisplaySettings {
    public static boolean oled(Context c) {
        return c.getSharedPreferences("display", 0).getBoolean("oled", false);
    }

    public static boolean compactWidget(Context c) {
        SharedPreferences prefs = c.getSharedPreferences("display", 0);
        if (prefs.contains("compactWidget")) return prefs.getBoolean("compactWidget", false);
        return "compact".equals(prefs.getString("widgetLayout", ""));
    }

    static boolean separateBases(Context c) {
        return c.getSharedPreferences("display", 0).getBoolean("separateBases", false);
    }

    static boolean widgetAll(Context c, int id) {
        if (id == android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID) return false;
        return c.getSharedPreferences("display", 0).getBoolean("widgetAll_" + id, false);
    }

    static void setWidgetAll(Context c, int id, boolean all) {
        if (id == android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID) return;
        SharedPreferences.Editor editor = c.getSharedPreferences("display", 0).edit();
        if (all) editor.putBoolean("widgetAll_" + id, true);
        else editor.remove("widgetAll_" + id);
        editor.apply();
    }

    static void clearWidget(Context c, int id) {
        c.getSharedPreferences("display", 0).edit().remove("widgetAll_" + id).apply();
    }

    private DisplaySettings() { }
}
