package org.clashledger.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.SystemClock;
import android.view.View;
import android.widget.RemoteViews;

public final class UpcomingWidget extends AppWidgetProvider {
    private static final String REFRESH = "org.clashledger.UPCOMING_REFRESH";

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        UpgradeWidget.refresh(context);
    }

    @Override public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (REFRESH.equals(intent.getAction())) UpgradeWidget.refresh(context);
    }

    @Override public void onDisabled(Context context) {
        UpgradeWidget.refresh(context);
    }

    static void refresh(Context context) {
        UpgradeWidget.refresh(context);
    }

    private static PendingIntent refreshIntent(Context context) {
        return PendingIntent.getBroadcast(context, 0, new Intent(context, UpcomingWidget.class)
                .setAction(REFRESH), PendingIntent.FLAG_IMMUTABLE);
    }

    static void render(Context context, AppWidgetManager manager, int[] unifiedIds, int[] standaloneIds) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        PendingIntent refresh = refreshIntent(context);
        alarms.cancel(refresh);
        if (standaloneIds.length == 0 && unifiedIds.length == 0) return;

        long now = System.currentTimeMillis();
        long elapsed = SystemClock.elapsedRealtime();
        UpcomingUpgrades queue = new UpcomingUpgrades();
        for (Ledger ledger : Ledger.all(context)) {
            queue.addVillage(ledger.profileId, ledger.village, ledger.upgrades, ledger.boostUntil, now);
        }

        String style = context.getSharedPreferences("display", 0).getString("timerStyle", "compact");
        boolean separate = DisplaySettings.separateBases(context);
        boolean oled = DisplaySettings.oled(context);
        Ledger selected = unifiedIds.length > 0 ? new Ledger(context) : null;

        for (int id : unifiedIds) {
            RemoteViews root = buildViews(context, queue, id, true, selected, now, elapsed, style, separate, oled);
            manager.updateAppWidget(id, root);
        }
        if (standaloneIds.length > 0) {
            RemoteViews root = buildViews(context, queue, AppWidgetManager.INVALID_APPWIDGET_ID, false, null, now, elapsed, style, separate, oled);
            manager.updateAppWidget(standaloneIds, root);
        }

        if (!queue.entries.isEmpty()) {
            long delay = Math.min(queue.entries.get(0).remaining, 60000);
            alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME, elapsed + Math.max(1000, delay), refresh);
        }
    }

    private static RemoteViews buildViews(Context context, UpcomingUpgrades queue, int widgetId, boolean isUnified,
            Ledger selected, long now, long elapsed, String style, boolean separate, boolean oled) {
        String pkg = context.getPackageName();
        RemoteViews root = new RemoteViews(pkg, R.layout.widget_upcoming);
        if (oled) {
            root.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.oled_bg);
            root.setInt(R.id.mode_toggle, "setBackgroundResource", R.drawable.oled_tile);
        }
        PendingIntent open = PendingIntent.getActivity(context, 0, new Intent(context, MainActivity.class),
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        root.setOnClickPendingIntent(R.id.townhall, open);
        root.setOnClickPendingIntent(R.id.village, open);
        if (isUnified) {
            root.setTextViewText(R.id.village, "All villages");
            UpgradeWidget.bindVillageSwitch(context, root, selected, widgetId);
            root.setViewVisibility(R.id.import_village, View.VISIBLE);
            Intent importIntent = new Intent(context, MainActivity.class).setAction("org.clashledger.IMPORT")
                .putExtra("openImport", true).setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            root.setOnClickPendingIntent(R.id.import_village, PendingIntent.getActivity(context, 5, importIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            root.setOnClickPendingIntent(R.id.refresh, PendingIntent.getBroadcast(context, 1,
                new Intent(context, UpgradeWidget.class).setAction("org.clashledger.REFRESH"),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            UpgradeWidget.bindModeToggle(context, root, widgetId, true);
        } else {
            root.setTextViewText(R.id.village, context.getString(R.string.upcoming_widget_name));
            root.setViewVisibility(R.id.switch_village, View.GONE);
            root.setViewVisibility(R.id.import_village, View.GONE);
            root.setViewVisibility(R.id.mode_toggle, View.GONE);
            root.setOnClickPendingIntent(R.id.refresh, PendingIntent.getBroadcast(context, 0,
                new Intent(context, UpcomingWidget.class).setAction(REFRESH),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        }

        root.setViewVisibility(R.id.upcoming_empty, queue.entries.isEmpty() ? View.VISIBLE : View.GONE);
        root.removeAllViews(R.id.upcoming_rows);
        Boolean previousBase = null;
        for (UpcomingUpgrades.Entry entry : queue.entries) {
            boolean base = entry.upgrade.isBuilderBase();
            RemoteViews row = new RemoteViews(pkg, R.layout.widget_upcoming_row);
            row.setViewVisibility(R.id.base_divider, separate && previousBase != null && previousBase != base ? View.VISIBLE : View.GONE);
            previousBase = base;
            row.setImageViewResource(R.id.artwork, Artwork.forUpgrade(context, entry.upgrade));
            row.setTextViewText(R.id.village, entry.village);
            row.setTextViewText(R.id.name, entry.upgrade.name);
            if ("clock".equals(style)) {
                row.setChronometerCountDown(R.id.countdown, true);
                row.setChronometer(R.id.countdown, elapsed + entry.remaining, null, true);
            } else {
                row.setTextViewText(R.id.countdown, TimerFormat.format(entry.remaining, style));
            }
            if (!entry.profileId.isEmpty()) {
                Intent rowIntent = new Intent(context, MainActivity.class)
                    .setData(Uri.parse("clashledger://upgrade/" + entry.profileId + "/" + Uri.encode(entry.upgrade.id)))
                    .putExtra("profileId", entry.profileId)
                    .putExtra("upgradeId", entry.upgrade.id)
                    .setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                row.setOnClickPendingIntent(R.id.upcoming_row, PendingIntent.getActivity(context, 80, rowIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            } else {
                row.setOnClickPendingIntent(R.id.upcoming_row, open);
            }
            root.addView(R.id.upcoming_rows, row);
        }
        return root;
    }
}
