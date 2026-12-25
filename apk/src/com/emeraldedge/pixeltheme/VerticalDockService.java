package com.emeraldedge.pixeltheme;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class VerticalDockService extends RemoteViewsService {

    public static List<String> getDefaultInstalledPackages(Context ctx) {
        List<String> out = new ArrayList<>();
        List<String> defaults = Arrays.asList(
            "com.google.android.dialer",
            "com.google.android.apps.messaging",
            "com.google.android.GoogleCamera",
            "com.android.chrome",
            "com.google.android.gm",
            "com.whatsapp",
            "com.google.android.apps.youtube.music",
            "com.google.android.apps.photos",
            "com.android.settings"
        );
        PackageManager pm = ctx.getPackageManager();
        for (String pkg : defaults) {
            if (pm.getLaunchIntentForPackage(pkg) != null) {
                out.add(pkg);
            }
        }
        return out;
    }

    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new DockFactory(getApplicationContext());
    }

    private static class DockFactory implements RemoteViewsFactory {
        private final Context ctx;
        private final List<String> packages = new ArrayList<>();
        private int iconPx = 96;

        DockFactory(Context ctx) {
            this.ctx = ctx;
        }

        @Override
        public void onCreate() {
            loadData();
        }

        @Override
        public void onDataSetChanged() {
            loadData();
        }

        private void loadData() {
            packages.clear();
            SharedPreferences sp = ctx.getSharedPreferences(
                VerticalDockWidgetProvider.PREFS, Context.MODE_PRIVATE
            );
            int iconDp = sp.getInt(VerticalDockWidgetProvider.KEY_DOCK_ICON_DP, 38);
            float density = ctx.getResources().getDisplayMetrics().density;
            // Cap bitmap dimension at 112px to prevent Binder TransactionTooLargeException on long docks
            iconPx = Math.max(48, Math.min(112, Math.round(iconDp * density)));

            String saved = sp.getString(VerticalDockWidgetProvider.KEY_DOCK_APPS, "");
            if (saved != null && !saved.trim().isEmpty()) {
                for (String p : saved.split(",")) {
                    String trimmed = p.trim();
                    if (!trimmed.isEmpty()) packages.add(trimmed);
                }
            } else {
                packages.addAll(getDefaultInstalledPackages(ctx));
            }
        }

        @Override
        public void onDestroy() {
            packages.clear();
        }

        @Override
        public int getCount() {
            return packages.size();
        }

        @Override
        public RemoteViews getViewAt(int position) {
            if (position < 0 || position >= packages.size()) return null;
            String pkg = packages.get(position);
            RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_vertical_dock_item);

            try {
                Bitmap bmp = renderIconBitmap(pkg, iconPx);
                if (bmp != null) {
                    rv.setImageViewBitmap(R.id.dock_item_icon, bmp);
                } else {
                    rv.setImageViewResource(R.id.dock_item_icon, R.drawable.ic_launcher);
                }
            } catch (Throwable t) {
                rv.setImageViewResource(R.id.dock_item_icon, R.drawable.ic_launcher);
            }

            Intent fill = new Intent();
            fill.putExtra(VerticalDockWidgetProvider.EXTRA_PKG, pkg);
            rv.setOnClickFillInIntent(R.id.dock_item_root, fill);
            return rv;
        }

        private Bitmap renderIconBitmap(String pkg, int sizePx) {
            try {
                int customRes = IconRegistry.getDrawableForPackage(pkg);
                Drawable d;
                boolean applyMonoTint = false;
                if (customRes != 0) {
                    d = ctx.getResources().getDrawable(customRes, null);
                } else {
                    d = ctx.getPackageManager().getApplicationIcon(pkg);
                    applyMonoTint = true;
                }
                if (d == null) return null;
                Bitmap out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(out);
                d.setBounds(0, 0, sizePx, sizePx);
                if (applyMonoTint) {
                    Bitmap raw = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
                    Canvas rc = new Canvas(raw);
                    d.draw(rc);
                    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                    ColorMatrix cm = new ColorMatrix();
                    cm.setSaturation(0f);
                    p.setColorFilter(new ColorMatrixColorFilter(cm));
                    c.drawBitmap(raw, 0, 0, p);
                    raw.recycle();
                } else {
                    d.draw(c);
                }
                return out;
            } catch (Throwable e) {
                return null;
            }
        }

        @Override
        public RemoteViews getLoadingView() { return null; }

        @Override
        public int getViewTypeCount() { return 1; }

        @Override
        public long getItemId(int position) { return position; }

        @Override
        public boolean hasStableIds() { return true; }
    }
}
