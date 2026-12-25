package com.emeraldedge.pixeltheme;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

public class EmeraldEdgeWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_emerald_edge);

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
