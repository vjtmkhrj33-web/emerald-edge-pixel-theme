package com.emeraldedge.pixeltheme;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.widget.RemoteViews;

public class VerticalDockWidgetProvider extends AppWidgetProvider {

    public static final String PREFS = "emerald_edge_prefs";
    public static final String KEY_DOCK_APPS = "dock_apps";
    public static final String KEY_DOCK_ICON_DP = "dock_icon_dp";
    public static final String KEY_DOCK_PILL_BG = "dock_pill_bg";
    public static final String EXTRA_PKG = "extra_pkg";

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        updateAll(context, appWidgetManager, appWidgetIds);
    }

    public static void refreshAll(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(context, VerticalDockWidgetProvider.class));
        if (ids != null && ids.length > 0) {
            updateAll(context, mgr, ids);
            mgr.notifyAppWidgetViewDataChanged(ids, R.id.dock_list);
        }
    }

    private static void updateAll(Context context, AppWidgetManager mgr, int[] ids) {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        boolean pillBg = sp.getBoolean(KEY_DOCK_PILL_BG, false);

        for (int id : ids) {
            RemoteViews rv = new RemoteViews(context.getPackageName(), R.layout.widget_vertical_dock);
            rv.setInt(R.id.dock_container, "setBackgroundResource",
                pillBg ? R.drawable.dock_pill_vertical_bg : android.R.color.transparent);

            Intent svcIntent = new Intent(context, VerticalDockService.class);
            svcIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
            svcIntent.setData(Uri.parse(svcIntent.toUri(Intent.URI_INTENT_SCHEME)));
            rv.setRemoteAdapter(R.id.dock_list, svcIntent);

            // Use Activity PendingIntent so Android 14-16 BAL allows launching apps from widget taps
            Intent launchTemplate = new Intent(context, DockLaunchActivity.class);
            launchTemplate.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(
                context,
                id,
                launchTemplate,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE
            );
            rv.setPendingIntentTemplate(R.id.dock_list, pi);

            mgr.updateAppWidget(id, rv);
        }
    }
}
