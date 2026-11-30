package org.clashledger.app;

import android.app.Instrumentation;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Run on a disposable emulator after granting widget binding to the target package. */
public final class UpcomingWidgetSmoke extends Instrumentation {
    @Override public void onCreate(Bundle args) { super.onCreate(args); start(); }

    @Override public void onStart() {
        Context c = getTargetContext();
        Bundle result = new Bundle();
        AppWidgetHost host = new AppWidgetHost(c, 89);
        int upcomingId = host.allocateAppWidgetId();
        int compactId = host.allocateAppWidgetId();
        android.content.SharedPreferences accounts = c.getSharedPreferences("village_accounts", 0);
        android.content.SharedPreferences display = c.getSharedPreferences("display", 0);
        boolean hadCompact = display.contains("compactWidget");
        boolean oldCompact = display.getBoolean("compactWidget", false);
        String saved = accounts.getString("book", null);
        boolean hadDivider = display.contains("separateBases");
        boolean oldDivider = display.getBoolean("separateBases", false);
        boolean passed = false;
        try {
            accounts.edit().putString("book", new AccountBook(null, new org.json.JSONObject()).json()).commit();
            AppWidgetManager manager = AppWidgetManager.getInstance(c);
            if (!manager.bindAppWidgetIdIfAllowed(upcomingId, new ComponentName(c, UpcomingWidget.class)))
                throw new AssertionError("UpcomingWidget binding unavailable");
            if (!manager.bindAppWidgetIdIfAllowed(compactId, new ComponentName(c, UpgradeWidget.class)))
                throw new AssertionError("UpgradeWidget binding unavailable");
            for (int i = 0; i < 6; i++) {
                Ledger village = Ledger.create(c);
                village.village = "Village " + i;
                String group = i % 2 == 0 ? "Builders" : "Star Laboratory";
                village.upgrades.add(new Upgrade("test", "Upgrade " + i, group, 2,
                    (i + 1) * 60000L, System.currentTimeMillis()));
                village.save();
            }
            display.edit().putBoolean("separateBases", true).putBoolean("compactWidget", true).commit();
            UpgradeWidget.refresh(c);
            runOnMainSync(() -> {
                View widget = host.createView(c, upcomingId, manager.getAppWidgetInfo(upcomingId));
                LinearLayout rows = widget.findViewById(R.id.upcoming_rows);
                if (rows == null || rows.getChildCount() != 5) throw new AssertionError("Expected five hosted rows");
                for (int i = 0; i < 5; i++) {
                    View row = rows.getChildAt(i);
                    TextView village = row.findViewById(R.id.village);
                    TextView name = row.findViewById(R.id.name);
                    if (!("Village " + i).contentEquals(village.getText()) || !("Upgrade " + i).contentEquals(name.getText()))
                        throw new AssertionError("Wrong row " + i);
                    if (row.findViewById(R.id.base_divider).getVisibility() != (i == 0 ? View.GONE : View.VISIBLE))
                        throw new AssertionError("Wrong divider " + i);
                }
            });
            // Verify per-widget All-5 toggle works independently on UpgradeWidget.
            DisplaySettings.setWidgetAll(c, compactId, true);
            UpgradeWidget.refresh(c);
            runOnMainSync(() -> {
                View widget = host.createView(c, compactId, manager.getAppWidgetInfo(compactId));
                LinearLayout rows = widget.findViewById(R.id.upcoming_rows);
                if (rows == null || rows.getChildCount() != 5) throw new AssertionError("Expected toggled All-5 rows");
                if (widget.findViewById(R.id.mode_toggle).getVisibility() != View.VISIBLE)
                    throw new AssertionError("Expected Village toggle when in All-5 mode");
            });
            DisplaySettings.setWidgetAll(c, compactId, false);
            Ledger sample = Ledger.create(c);
            sample.village = "Chitti";
            String[] names = {"Hot Candle", "Hero Hunter", "Barbarian King", "Giant Bomb", "Healer", "Elixir Storage", "Archer Tower", "Cannon"};
            for (int i = 0; i < names.length; i++) {
                String key = i < 2 ? "import:buildings:0:type:" + (103000011 + i) + ":module:0" : "test" + i;
                sample.upgrades.add(new Upgrade(key, names[i], "Builders", 2, (i + 1) * 60000L, System.currentTimeMillis()));
            }
            sample.save();
            Bundle size = new Bundle();
            size.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 160);
            size.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 400);
            manager.updateAppWidgetOptions(compactId, size);
            UpgradeWidget.refresh(c);
            runOnMainSync(() -> {
                View widget = host.createView(c, compactId, manager.getAppWidgetInfo(compactId));
                float density = c.getResources().getDisplayMetrics().density;
                int width = Math.round(160 * density), height = Math.round(400 * density);
                widget.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
                widget.layout(0, 0, width, height);
                LinearLayout grid = widget.findViewById(R.id.compact_grid);
                if (grid == null || grid.getChildCount() != 4) throw new AssertionError("Expected four compact rows");
                if (widget.findViewById(R.id.mode_toggle).getVisibility() != View.VISIBLE)
                    throw new AssertionError("Expected All 5 toggle on compact widget");
            });
            result.putString("stream", "Standalone UpcomingWidget, per-widget All-5 toggle, and CompactWidget layout passed.");
            passed = true;
        } catch (Throwable failure) {
            result.putString("stream", android.util.Log.getStackTraceString(failure));
        } finally {
            DisplaySettings.clearWidget(c, compactId);
            accounts.edit().putString("book", saved).commit();
            if (hadCompact) display.edit().putBoolean("compactWidget", oldCompact).commit();
            else display.edit().remove("compactWidget").commit();
            if (hadDivider) display.edit().putBoolean("separateBases", oldDivider).commit();
            else display.edit().remove("separateBases").commit();
            host.deleteHost();
        }
        finish(passed ? -1 : 0, result);
    }
}
