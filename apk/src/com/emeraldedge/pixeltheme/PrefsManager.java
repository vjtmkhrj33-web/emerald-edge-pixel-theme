package com.emeraldedge.pixeltheme;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.json.JSONObject;

public final class PrefsManager {

    public static final String PREFS = "emerald_os_prefs";

    // Look & FX
    public static final String KEY_LIVE_EFFECT = "live_effect"; // 0..6 (6=Off)
    public static final String KEY_LIVE_BOKEH = "live_bokeh";
    public static final String KEY_WALL_MODE = "wall_mode"; // 0=Fern, 1=OLED, 2=Custom
    public static final String KEY_ACCENT_INDEX = "accent_idx"; // 0=Mint, 1=White, 2=IceBlue, 3=Amber, 4=Coral

    // Layout & Dock
    public static final String KEY_DOCK_MODE = "dock_mode"; // 0=SlideShade, 1=BottomDock, 2=RightRail, 3=Hidden
    public static final String KEY_SHADE_STYLE = "shade_style"; // 0=Frosted, 1=Obsidian, 2=Floating, 3=Clear
    public static final String KEY_SHADE_RIGHT = "shade_right";
    public static final String KEY_ICON_DP = "icon_dp";
    public static final String KEY_DRAWER_ICON_DP = "drawer_icon_dp";
    public static final String KEY_SHOW_LABELS = "show_labels";
    public static final String KEY_DOCK_APPS = "dock_apps";

    // Home Widgets
    public static final String KEY_W_CLOCK = "w_clock";
    public static final String KEY_W_CLOCK_STACKED = "w_clock_stacked";
    public static final String KEY_W_BATTERY = "w_battery";
    public static final String KEY_W_QUOTE = "w_quote";
    public static final String KEY_QUOTE_TEXT = "quote_text";
    public static final String KEY_W_SEARCH = "w_search";
    public static final String KEY_SEARCH_POS = "search_pos"; // 0=Bottom, 1=Top, 2=VertLeft, 3=VertRight
    public static final String KEY_SEARCH_STYLE = "search_style"; // 0=Frosted, 1=OLED, 2=AccentOutline
    public static final String KEY_SEARCH_GEMINI = "search_gemini";
    public static final String KEY_SEARCH_PLAY = "search_play";

    // Gestures (0=Shade, 1=AppDrawer, 2=Search, 3=Notifications, 4=Studio, 5=None)
    public static final String KEY_G_TAP = "g_tap";
    public static final String KEY_G_DOUBLE_TAP = "g_double_tap";
    public static final String KEY_G_SWIPE_UP = "g_swipe_up";
    public static final String KEY_G_SWIPE_DOWN = "g_swipe_down";
    public static final String KEY_G_SWIPE_LEFT = "g_swipe_left";
    public static final String KEY_G_SWIPE_RIGHT = "g_swipe_right";
    public static final String KEY_G_LONG_PRESS = "g_long_press";

    // Hidden Apps & External Widgets
    public static final String KEY_HIDDEN_APPS = "hidden_apps";
    public static final String KEY_EXT_WIDGETS = "ext_widget_ids";

    public static final int[] ACCENT_COLORS = {
        Color.parseColor("#FDBA74"), // Warm Amber (Video)
        Color.parseColor("#93C5FD"), // Steel Blue (Video)
        Color.parseColor("#FFFFFF"), // Pure White
        Color.parseColor("#A7F3D0"), // Emerald Mint
        Color.parseColor("#FDA4AF"), // Coral
    };

    public static SharedPreferences sp(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static int getAccentColor(Context ctx) {
        int idx = sp(ctx).getInt(KEY_ACCENT_INDEX, 0);
        if (idx < 0 || idx >= ACCENT_COLORS.length) idx = 0;
        return ACCENT_COLORS[idx];
    }

    public static List<String> getDefaultInstalledPackages(Context ctx) {
        List<String> out = new ArrayList<>();
        List<String> defaults = Arrays.asList(
            "com.google.android.dialer",
            "com.google.android.apps.messaging",
            "com.android.chrome",
            "com.google.android.GoogleCamera",
            "com.google.android.gm",
            "com.whatsapp",
            "com.openai.chatgpt",
            "com.google.android.apps.nbu.paisa.user",
            "com.google.android.youtube",
            "com.google.android.apps.photos",
            "com.google.android.apps.maps",
            "com.android.settings"
        );
        PackageManager pm = ctx.getPackageManager();
        for (String pkg : defaults) {
            if (pm.getLaunchIntentForPackage(pkg) != null) out.add(pkg);
        }
        return out;
    }

    public static List<String> getDockApps(Context ctx) {
        List<String> out = new ArrayList<>();
        String saved = sp(ctx).getString(KEY_DOCK_APPS, "");
        if (saved != null && !saved.trim().isEmpty()) {
            for (String p : saved.split(",")) {
                if (!p.trim().isEmpty()) out.add(p.trim());
            }
        } else {
            out.addAll(getDefaultInstalledPackages(ctx));
        }
        return out;
    }

    public static void saveDockApps(Context ctx, List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (String p : list) {
            if (sb.length() > 0) sb.append(",");
            sb.append(p);
        }
        sp(ctx).edit().putString(KEY_DOCK_APPS, sb.toString()).apply();
    }

    public static java.util.Set<String> getHiddenApps(Context ctx) {
        java.util.Set<String> set = new java.util.HashSet<>();
        String s = sp(ctx).getString(KEY_HIDDEN_APPS, "");
        if (s != null && !s.trim().isEmpty()) {
            for (String p : s.split(",")) {
                if (!p.trim().isEmpty()) set.add(p.trim());
            }
        }
        return set;
    }

    public static void setAppHidden(Context ctx, String pkg, boolean hide) {
        java.util.Set<String> set = getHiddenApps(ctx);
        if (hide) set.add(pkg);
        else set.remove(pkg);
        StringBuilder sb = new StringBuilder();
        for (String p : set) {
            if (sb.length() > 0) sb.append(",");
            sb.append(p);
        }
        sp(ctx).edit().putString(KEY_HIDDEN_APPS, sb.toString()).apply();
    }

    public static List<Integer> getExtWidgetIds(Context ctx) {
        List<Integer> ids = new ArrayList<>();
        String s = sp(ctx).getString(KEY_EXT_WIDGETS, "");
        if (s != null && !s.trim().isEmpty()) {
            for (String p : s.split(",")) {
                try {
                    if (!p.trim().isEmpty()) ids.add(Integer.parseInt(p.trim()));
                } catch (NumberFormatException ignored) {}
            }
        }
        return ids;
    }

    public static void saveExtWidgetIds(Context ctx, List<Integer> ids) {
        StringBuilder sb = new StringBuilder();
        for (Integer id : ids) {
            if (sb.length() > 0) sb.append(",");
            sb.append(id);
        }
        sp(ctx).edit().putString(KEY_EXT_WIDGETS, sb.toString()).apply();
    }

    public static String exportJson(Context ctx) {
        try {
            SharedPreferences s = sp(ctx);
            JSONObject obj = new JSONObject();
            for (String k : s.getAll().keySet()) {
                obj.put(k, s.getAll().get(k));
            }
            return obj.toString(2);
        } catch (Exception e) {
            return "{}";
        }
    }

    public static boolean importJson(Context ctx, String json) {
        try {
            JSONObject obj = new JSONObject(json);
            SharedPreferences.Editor ed = sp(ctx).edit();
            java.util.Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                Object v = obj.get(k);
                if (v instanceof Boolean) ed.putBoolean(k, (Boolean) v);
                else if (v instanceof Integer) ed.putInt(k, (Integer) v);
                else if (v instanceof String) ed.putString(k, (String) v);
            }
            ed.apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
