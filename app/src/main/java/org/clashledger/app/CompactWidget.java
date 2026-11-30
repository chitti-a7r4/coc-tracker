package org.clashledger.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.LruCache;
import android.widget.RemoteViews;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class CompactWidget {
    static void render(Context c, AppWidgetManager manager, int id, Ledger ledger) {
        long now = System.currentTimeMillis();
        Bundle options = manager.getAppWidgetOptions(id);
        boolean portrait = c.getResources().getConfiguration().orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        int width = options.getInt(portrait ? AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH : AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 280);
        int height = options.getInt(portrait ? AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT : AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 220);
        CompactLayout layout = new CompactLayout(width, height);
        String style = c.getSharedPreferences("display", 0).getString("timerStyle", "compact");
        LootSettings lootSettings = new LootSettings(c);
        RemoteViews root = new RemoteViews(c.getPackageName(), R.layout.widget_compact);
        UpgradeWidget.bindVillageSwitch(c, root, ledger);
        UpgradeWidget.bindModeToggle(c, root, id, false);
        if (DisplaySettings.oled(c)) {
            root.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.oled_bg);
            root.setInt(R.id.mode_toggle, "setBackgroundResource", R.drawable.oled_tile);
        }
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        root.setTextViewText(R.id.village, ledger.village);
        root.setImageViewResource(R.id.townhall, Artwork.townHall(c, ledger.townHall));
        root.setOnClickPendingIntent(R.id.village, open);
        root.setOnClickPendingIntent(R.id.townhall, open);
        root.setOnClickPendingIntent(R.id.footer, open);
        Intent importIntent = new Intent(c, MainActivity.class).setAction("org.clashledger.IMPORT").putExtra("openImport", true).setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        root.setOnClickPendingIntent(R.id.import_village, PendingIntent.getActivity(c, 5, importIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        root.setOnClickPendingIntent(R.id.refresh, PendingIntent.getBroadcast(c, 1, new Intent(c, UpgradeWidget.class).setAction("org.clashledger.REFRESH"), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        long research = UpgradeSummary.next(ledger.upgrades, "Laboratory", now, ledger.boostUntil);
        root.setTextViewText(R.id.widget_meta, ledger.busy(now) + "/" + ledger.builders + " builders · Lab " + (research == 0 ? "available" : Upgrade.duration(research)));
        List<Upgrade> ordered = new ArrayList<>(ledger.upgrades);
        ordered.sort(Comparator.comparingLong(u -> {
            long left = u.wallRemaining(now, ledger.boostUntil);
            return left == 0 ? Long.MAX_VALUE : left;
        }));
        boolean separate = DisplaySettings.separateBases(c);
        if (separate) ordered.sort(Comparator.comparing(Upgrade::isBuilderBase));
        int visible = 0;
        root.removeAllViews(R.id.compact_grid);
        for (int line = 0; line < layout.rows && visible < ordered.size(); line++) {
            int start = visible;
            boolean base = ordered.get(start).isBuilderBase();
            RemoteViews row = new RemoteViews(c.getPackageName(), R.layout.widget_compact_row);
            if (separate && start > 0 && base != ordered.get(start - 1).isBuilderBase()) {
                int gap = Math.round(6 * c.getResources().getDisplayMetrics().density);
                row.setViewPadding(R.id.compact_line, 0, gap, 0, 0);
            }
            for (int i = start; i < Math.min(start + layout.columns, ordered.size()); i++) {
                if (separate && ordered.get(i).isBuilderBase() != base) break;
                visible++;
                Upgrade u = ordered.get(i);
                long left = u.wallRemaining(now, ledger.boostUntil);
                RemoteViews tile = new RemoteViews(c.getPackageName(), R.layout.widget_compact_tile);
                tile.setImageViewBitmap(R.id.compact_art, portrait(c, u, u.progress(now, ledger.boostUntil)));
                tile.setChronometerCountDown(R.id.compact_timer, true);
                tile.setChronometer(R.id.compact_timer, SystemClock.elapsedRealtime() + left, null, left > 0 && style.equals("clock"));
                if (left == 0 || !style.equals("clock")) tile.setTextViewText(R.id.compact_timer, TimerFormat.format(left, style));
                String loot = LootCatalogue.nextLootLabel(c, u, lootSettings);
                tile.setContentDescription(R.id.compact_tile, u.name + ", level " + u.level + ", " + u.group + ", " + TimerFormat.format(left, style) + (loot.isEmpty() ? "" : ", " + loot));
                Intent intent = new Intent(c, MainActivity.class).setData(android.net.Uri.parse("clashledger://upgrade/" + ledger.profileId + "/" + android.net.Uri.encode(u.id)))
                    .putExtra("profileId", ledger.profileId).putExtra("upgradeId", u.id).setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                tile.setOnClickPendingIntent(R.id.compact_tile, PendingIntent.getActivity(c, 80, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
                row.addView(R.id.compact_line, tile);
            }
            for (int column = visible - start; column < layout.columns; column++) {
                RemoteViews spacer = new RemoteViews(c.getPackageName(), R.layout.widget_compact_spacer);
                row.addView(R.id.compact_line, spacer);
            }
            root.addView(R.id.compact_grid, row);
        }
        int more = ordered.size() - visible;
        root.setTextViewText(R.id.footer, more > 0 ? "+" + more + " more · tap to view all" : visible == 0 ? "No upgrades · tap to add" : "Tap an icon to manage · " + visible + " upgrades");
        manager.updateAppWidget(id, root);
    }

    private static Bitmap portrait(Context c, Upgrade u, int progress) {
        // Fixed 84px thumbnails keep even a 24-tile RemoteViews payload below Binder limits.
        Bitmap bitmap = Bitmap.createBitmap(84, 84, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(4);
        paint.setColor(DisplaySettings.oled(c) ? 0xFF303030 : 0xFF3B4A5F);
        RectF bounds = new RectF(3, 3, 81, 81);
        canvas.drawOval(bounds, paint);
        paint.setColor(u.group.equals("Laboratory") || u.group.equals("Star Laboratory") ? 0xFFBBA3EF : u.group.equals("Pets") ? 0xFF83CEDD : 0xFF94DDAA);
        paint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawArc(bounds, -90, 360f * progress / 1000, false, paint);
        Bitmap icon = centeredIcon(c, Artwork.forUpgrade(c, u));
        canvas.drawBitmap(icon, null, new Rect(0, 0, 84, 84), null);
        return bitmap;
    }

    // Cache only the artwork. The ring changes as the timer advances.
    private static final LruCache<Integer, Bitmap> icons = new LruCache<>(32);

    static Bitmap centeredIcon(Context context, int resource) {
        Bitmap cached = icons.get(resource);
        if (cached != null) return cached;
        Drawable drawable = context.getDrawable(resource);
        Bitmap result = Bitmap.createBitmap(84, 84, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(result);
        if (drawable instanceof BitmapDrawable) {
            Bitmap source = ((BitmapDrawable) drawable).getBitmap();
            if (source.getConfig() == Bitmap.Config.HARDWARE) source = source.copy(Bitmap.Config.ARGB_8888, false);
            // Step down oversized artwork before scanning/drawing to keep edges smooth.
            while (source.getWidth() > 256 || source.getHeight() > 256) {
                source = Bitmap.createScaledBitmap(source, Math.max(1, source.getWidth() / 2), Math.max(1, source.getHeight() / 2), true);
            }
            int width = source.getWidth(), height = source.getHeight();
            int[] pixels = new int[width];
            Rect visible = new Rect(width, height, 0, 0);
            for (int y = 0; y < height; y++) {
                source.getPixels(pixels, 0, width, 0, y, width, 1);
                for (int x = 0; x < width; x++) {
                    if ((pixels[x] >>> 24) < 16) continue;
                    visible.left = Math.min(visible.left, x);
                    visible.right = Math.max(visible.right, x + 1);
                    visible.top = Math.min(visible.top, y);
                    visible.bottom = Math.max(visible.bottom, y + 1);
                }
            }
            if (!visible.isEmpty()) {
                float scale = 64f / Math.max(visible.width(), visible.height());
                float halfWidth = visible.width() * scale / 2;
                float halfHeight = visible.height() * scale / 2;
                // Keep square portrait corners cleanly inside the progress ring.
                Path inset = new Path();
                inset.addCircle(42, 42, 34, Path.Direction.CW);
                canvas.clipPath(inset);
                RectF target = new RectF(42 - halfWidth, 42 - halfHeight, 42 + halfWidth, 42 + halfHeight);
                canvas.drawBitmap(source, visible, target, new Paint(Paint.FILTER_BITMAP_FLAG));
            }
        } else if (drawable != null) {
            drawable.setBounds(10, 10, 74, 74);
            drawable.draw(canvas);
        }
        icons.put(resource, result);
        return result;
    }

    private CompactWidget() { }
}
