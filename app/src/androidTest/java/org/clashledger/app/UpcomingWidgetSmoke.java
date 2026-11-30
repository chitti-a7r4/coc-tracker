package org.clashledger.app;

import android.app.Instrumentation;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.view.View;

/** Run on a disposable emulator after granting widget binding to the target package. */
public final class UpcomingWidgetSmoke extends Instrumentation {
    @Override public void onCreate(Bundle args) { super.onCreate(args); start(); }

    @Override public void onStart() {
        Context c = getTargetContext();
        Bundle result = new Bundle();
        AppWidgetHost host = new AppWidgetHost(c, 89);
        int id = host.allocateAppWidgetId();
        android.content.SharedPreferences accounts = c.getSharedPreferences("village_accounts", 0);
        android.content.SharedPreferences display = c.getSharedPreferences("display", 0);
        String saved = accounts.getString("book", null);
        boolean hadDivider = display.contains("separateBases");
        boolean oldDivider = display.getBoolean("separateBases", false);
        boolean passed = false;
        try {
            accounts.edit().putString("book", new AccountBook(null, new org.json.JSONObject()).json()).commit();
            AppWidgetManager manager = AppWidgetManager.getInstance(c);
            ComponentName provider = new ComponentName(c, UpcomingWidget.class);
            if (!manager.bindAppWidgetIdIfAllowed(id, provider)) throw new AssertionError("Widget binding unavailable");
            for (int i = 0; i < 6; i++) {
                Ledger village = Ledger.create(c);
                village.village = "Village " + i;
                String group = i % 2 == 0 ? "Builders" : "Star Laboratory";
                village.upgrades.add(new Upgrade("test", "Upgrade " + i, group, 2,
                    (i + 1) * 60000L, System.currentTimeMillis()));
                village.save();
            }
            c.getSharedPreferences("display", 0).edit().putBoolean("separateBases", true).commit();
            UpcomingWidget.refresh(c);
            runOnMainSync(() -> {
                View widget = host.createView(c, id, manager.getAppWidgetInfo(id));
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
            result.putString("stream", "Five hosted widget rows, village names, order and dividers passed.");
            passed = true;
        } catch (Throwable failure) {
            result.putString("stream", android.util.Log.getStackTraceString(failure));
        } finally {
            accounts.edit().putString("book", saved).commit();
            if (hadDivider) display.edit().putBoolean("separateBases", oldDivider).commit();
            else display.edit().remove("separateBases").commit();
            host.deleteHost();
        }
        finish(passed ? -1 : 0, result);
    }
}
