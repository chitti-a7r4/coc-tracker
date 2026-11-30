package org.clashledger.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.view.View;
import android.widget.RemoteViews;

public final class UpcomingWidget extends AppWidgetProvider {
    private static final String REFRESH = "org.clashledger.UPCOMING_REFRESH";

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        refresh(context);
    }

    @Override public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (REFRESH.equals(intent.getAction())) refresh(context);
    }

    @Override public void onDisabled(Context context) {
        context.getSystemService(AlarmManager.class).cancel(refreshIntent(context));
    }

    private static PendingIntent refreshIntent(Context context) {
        return PendingIntent.getBroadcast(context, 0, new Intent(context, UpcomingWidget.class)
                .setAction(REFRESH), PendingIntent.FLAG_IMMUTABLE);
    }

    static void refresh(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, UpcomingWidget.class));
        if (ids.length == 0) return;
        long now = System.currentTimeMillis();
        long elapsed = SystemClock.elapsedRealtime();
        UpcomingUpgrades queue = new UpcomingUpgrades();
        for (Ledger ledger : Ledger.all(context)) {
            queue.addVillage(ledger.village, ledger.upgrades, ledger.boostUntil, now);
        }

        String pkg = context.getPackageName();
        String style = context.getSharedPreferences("display", 0).getString("timerStyle", "compact");
        RemoteViews root = new RemoteViews(pkg, R.layout.widget_upcoming);
        if (DisplaySettings.oled(context)) root.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.oled_bg);
        root.setViewVisibility(R.id.upcoming_empty, queue.entries.isEmpty() ? View.VISIBLE : View.GONE);
        root.removeAllViews(R.id.upcoming_rows);
        Boolean previousBase = null;
        boolean separate = DisplaySettings.separateBases(context);
        for (UpcomingUpgrades.Entry entry : queue.entries) {
            boolean base = entry.upgrade.isBuilderBase();
            RemoteViews row = new RemoteViews(pkg, R.layout.widget_upcoming_row);
            row.setViewVisibility(R.id.base_divider, separate && previousBase != null && previousBase != base ? View.VISIBLE : View.GONE);
            previousBase = base;
            row.setTextViewText(R.id.village, entry.village);
            row.setTextViewText(R.id.name, entry.upgrade.name);
            if ("clock".equals(style)) {
                row.setChronometerCountDown(R.id.countdown, true);
                row.setChronometer(R.id.countdown, elapsed + entry.remaining, null, true);
            } else {
                row.setTextViewText(R.id.countdown, TimerFormat.format(entry.remaining, style));
            }
            root.addView(R.id.upcoming_rows, row);
        }
        manager.updateAppWidget(ids, root);
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        PendingIntent refresh = refreshIntent(context);
        alarms.cancel(refresh);
        if (!queue.entries.isEmpty()) {
            long delay = Math.min(queue.entries.get(0).remaining, 60000);
            alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME, elapsed + Math.max(1000, delay), refresh);
        }
    }
}
