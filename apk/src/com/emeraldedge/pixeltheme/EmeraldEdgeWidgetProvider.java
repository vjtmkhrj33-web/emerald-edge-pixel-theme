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

public class EmeraldEdgeWidgetProvider extends AppWidgetProvider {

    public static final String KEY_CLOCK_QUOTE = "clock_quote";

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        updateAll(context, appWidgetManager, appWidgetIds);
    }

    public static void refreshAll(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(context, EmeraldEdgeWidgetProvider.class));
        if (ids != null && ids.length > 0) {
            updateAll(context, mgr, ids);
        }
    }

    private static void updateAll(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        SharedPreferences sp = context.getSharedPreferences(
            VerticalDockWidgetProvider.PREFS, Context.MODE_PRIVATE
        );
        String quote = sp.getString(KEY_CLOCK_QUOTE, "");
        boolean hasQuote = quote != null && !quote.trim().isEmpty();

        for (int appWidgetId : appWidgetIds) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_emerald_edge);

            if (hasQuote) {
                views.setViewVisibility(R.id.widget_quote, View.VISIBLE);
                views.setTextViewText(R.id.widget_quote, quote.trim());
            } else {
                views.setViewVisibility(R.id.widget_quote, View.GONE);
            }

            Intent clockIntent = context.getPackageManager().getLaunchIntentForPackage("com.google.android.deskclock");
            if (clockIntent != null) {
                PendingIntent pi = PendingIntent.getActivity(
                    context,
                    0,
                    clockIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );
                views.setOnClickPendingIntent(R.id.widget_root, pi);
            }

            appWidgetManager.updateAppWidget(appWidgetId, views);
        }
    }
}
