package com.emeraldedge.pixeltheme;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.RemoteViews;

public class VerticalSearchWidgetProvider extends AppWidgetProvider {

    public static final String KEY_SEARCH_SHOW_GEMINI = "search_show_gemini";
    public static final String KEY_SEARCH_SHOW_PLAY = "search_show_play";

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        updateAll(context, appWidgetManager, appWidgetIds);
    }

    public static void refreshAll(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(context, VerticalSearchWidgetProvider.class));
        if (ids != null && ids.length > 0) {
            updateAll(context, mgr, ids);
        }
    }

    private static void updateAll(Context context, AppWidgetManager mgr, int[] ids) {
        SharedPreferences sp = context.getSharedPreferences(
            VerticalDockWidgetProvider.PREFS, Context.MODE_PRIVATE
        );
        boolean showGemini = sp.getBoolean(KEY_SEARCH_SHOW_GEMINI, true);
        boolean showPlay = sp.getBoolean(KEY_SEARCH_SHOW_PLAY, true);

        for (int id : ids) {
            RemoteViews rv = new RemoteViews(context.getPackageName(), R.layout.widget_vertical_search);
            rv.setViewVisibility(R.id.btn_search_gemini, showGemini ? View.VISIBLE : View.GONE);
            rv.setViewVisibility(R.id.btn_search_play, showPlay ? View.VISIBLE : View.GONE);

            // Google Search (Global search with Google App fallback)
            Intent gIntent = new Intent("android.search.action.GLOBAL_SEARCH");
            gIntent.setPackage("com.google.android.googlequicksearchbox");
            bindTap(context, rv, R.id.btn_search_g, 100 + id, gIntent, "com.google.android.googlequicksearchbox");

            // Voice Search
            Intent micIntent = new Intent("android.speech.action.WEB_SEARCH");
            bindTap(context, rv, R.id.btn_search_mic, 200 + id, micIntent, "com.google.android.googlequicksearchbox");

            // Gemini / Assistant
            Intent gemIntent = context.getPackageManager().getLaunchIntentForPackage("com.google.android.apps.bard");
            if (gemIntent == null) gemIntent = new Intent(Intent.ACTION_VOICE_COMMAND);
            bindTap(context, rv, R.id.btn_search_gemini, 300 + id, gemIntent, "com.google.android.apps.bard");

            // Play Store
            Intent playIntent = context.getPackageManager().getLaunchIntentForPackage("com.android.vending");
            bindTap(context, rv, R.id.btn_search_play, 400 + id, playIntent, "com.android.vending");

            // Google Lens
            Intent lensIntent = context.getPackageManager().getLaunchIntentForPackage("com.google.ar.lens");
            bindTap(context, rv, R.id.btn_search_lens, 500 + id, lensIntent, "com.google.ar.lens");

            mgr.updateAppWidget(id, rv);
        }
    }

    private static void bindTap(Context ctx, RemoteViews rv, int viewId, int reqCode, Intent intent, String fallbackPkg) {
        try {
            Intent target = intent;
            if (target == null || target.resolveActivity(ctx.getPackageManager()) == null) {
                target = ctx.getPackageManager().getLaunchIntentForPackage(fallbackPkg);
            }
            if (target != null) {
                target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                PendingIntent pi = PendingIntent.getActivity(
                    ctx,
                    reqCode,
                    target,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );
                rv.setOnClickPendingIntent(viewId, pi);
            }
        } catch (Throwable ignored) {}
    }
}
