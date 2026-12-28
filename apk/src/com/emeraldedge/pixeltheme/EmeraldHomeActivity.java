package com.emeraldedge.pixeltheme;

import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.os.BatteryManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class EmeraldHomeActivity extends Activity {

    private static final int APPWIDGET_HOST_ID = 2026;
    public static final int REQ_PICK_WIDGET = 901;
    private static final int REQ_CREATE_WIDGET = 902;

    private LiveEffectView liveBg;
    private LinearLayout shadePanel;
    private FrameLayout drawerOverlay;
    private TextView azBubble;

    private AppWidgetManager appWidgetManager;
    private AppWidgetHost appWidgetHost;

    private boolean shadeOpen = false;
    private boolean drawerOpen = false;
    private boolean isRight = true;
    private String selectedCategory = "All";

    private final List<AppEntry> allApps = new ArrayList<>();
    private final List<DrawerRow> drawerRows = new ArrayList<>();
    private BaseAdapter drawerAdapter;

    private static class DrawerRow {
        final String headerLetter;
        final AppEntry left;
        final AppEntry right;
        DrawerRow(String headerLetter) { this.headerLetter = headerLetter; this.left = null; this.right = null; }
        DrawerRow(AppEntry left, AppEntry right) { this.headerLetter = null; this.left = left; this.right = right; }
    }

    private static final String[] CATEGORIES = { "All", "AI", "Google", "Finance", "Social", "Shopping", "Media", "Tools" };

    private static class AppEntry {
        final String pkg;
        final String label;
        final String category;
        AppEntry(String pkg, String label, String category) {
            this.pkg = pkg;
            this.label = label;
            this.category = category;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            android.view.WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        );
        setContentView(R.layout.activity_emerald_home);

        appWidgetManager = AppWidgetManager.getInstance(this);
        appWidgetHost = new AppWidgetHost(this, APPWIDGET_HOST_ID);

        liveBg = findViewById(R.id.home_live_bg);
        shadePanel = findViewById(R.id.home_shade_panel);
        drawerOverlay = findViewById(R.id.home_drawer_overlay);
        azBubble = findViewById(R.id.drawer_az_bubble);

        setupTouchAndGestures();
        setupDrawer();
        setupSearchButtons();
    }

    @Override
    protected void onStart() {
        super.onStart();
        try { appWidgetHost.startListening(); } catch (Exception ignored) {}
    }

    @Override
    protected void onStop() {
        super.onStop();
        try { appWidgetHost.stopListening(); } catch (Exception ignored) {}
    }

    @Override
    protected void onResume() {
        super.onResume();
        liveBg.start();
        loadInstalledApps();
        applyAllPreferences();
        renderExternalWidgets();
    }

    @Override
    protected void onPause() {
        super.onPause();
        liveBg.stop();
    }

    public void launchExternalWidgetPicker() {
        int appWidgetId = appWidgetHost.allocateAppWidgetId();
        Intent pickIntent = new Intent(this, WidgetPickerActivity.class);
        pickIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        startActivityForResult(pickIntent, REQ_PICK_WIDGET);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null) {
            if (requestCode == REQ_PICK_WIDGET) {
                int id = data.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1);
                if (id != -1) {
                    AppWidgetProviderInfo info = appWidgetManager.getAppWidgetInfo(id);
                    if (info != null && info.configure != null) {
                        Intent cfg = new Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE);
                        cfg.setComponent(info.configure);
                        cfg.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
                        startActivityForResult(cfg, REQ_CREATE_WIDGET);
                    } else {
                        saveNewExternalWidget(id);
                    }
                }
            } else if (requestCode == REQ_CREATE_WIDGET) {
                int id = data.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1);
                if (id != -1) saveNewExternalWidget(id);
            }
        } else if (resultCode == RESULT_CANCELED && data != null) {
            int id = data.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1);
            if (id != -1) appWidgetHost.deleteAppWidgetId(id);
        }
    }

    private void saveNewExternalWidget(int id) {
        List<Integer> ids = PrefsManager.getExtWidgetIds(this);
        if (!ids.contains(id)) ids.add(id);
        PrefsManager.saveExtWidgetIds(this, ids);
        renderExternalWidgets();
    }

    private void renderExternalWidgets() {
        LinearLayout container = findViewById(R.id.w_external_widgets);
        container.removeAllViews();
        final List<Integer> ids = PrefsManager.getExtWidgetIds(this);
        for (final Integer id : ids) {
            AppWidgetProviderInfo info = appWidgetManager.getAppWidgetInfo(id);
            if (info == null) continue;
            AppWidgetHostView hostView = appWidgetHost.createView(this, id, info);
            hostView.setAppWidget(id, info);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                Math.max(dp(110), info.minHeight)
            );
            lp.bottomMargin = dp(10);
            hostView.setLayoutParams(lp);
            hostView.setOnLongClickListener(v -> {
                new AlertDialog.Builder(this)
                    .setTitle(info.loadLabel(getPackageManager()))
                    .setItems(new String[] { "Remove Widget" }, (d, w) -> {
                        appWidgetHost.deleteAppWidgetId(id);
                        List<Integer> cur = PrefsManager.getExtWidgetIds(this);
                        cur.remove(id);
                        PrefsManager.saveExtWidgetIds(this, cur);
                        renderExternalWidgets();
                    })
                    .show();
                return true;
            });
            container.addView(hostView);
        }
    }

    private void applyAllPreferences() {
        SharedPreferences sp = PrefsManager.sp(this);
        int accent = PrefsManager.getAccentColor(this);
        int dockMode = sp.getInt(PrefsManager.KEY_DOCK_MODE, 0);
        int iconDp = sp.getInt(PrefsManager.KEY_ICON_DP, 38);
        boolean showLabels = sp.getBoolean(PrefsManager.KEY_SHOW_LABELS, true);
        isRight = sp.getBoolean(PrefsManager.KEY_SHADE_RIGHT, true);
        int shadeStyle = sp.getInt(PrefsManager.KEY_SHADE_STYLE, 0);

        boolean wClock = sp.getBoolean(PrefsManager.KEY_W_CLOCK, true);
        boolean wStacked = sp.getBoolean(PrefsManager.KEY_W_CLOCK_STACKED, false);
        boolean wBattery = sp.getBoolean(PrefsManager.KEY_W_BATTERY, true);
        boolean wQuote = sp.getBoolean(PrefsManager.KEY_W_QUOTE, false);
        boolean wSearch = sp.getBoolean(PrefsManager.KEY_W_SEARCH, true);
        int searchPos = sp.getInt(PrefsManager.KEY_SEARCH_POS, 0);
        int searchStyle = sp.getInt(PrefsManager.KEY_SEARCH_STYLE, 0);
        boolean showGemini = sp.getBoolean(PrefsManager.KEY_SEARCH_GEMINI, true);
        boolean showPlay = sp.getBoolean(PrefsManager.KEY_SEARCH_PLAY, true);

        View singleClk = findViewById(R.id.w_clock_single);
        View stackedClk = findViewById(R.id.w_clock_stacked);
        TextClock stackedMin = findViewById(R.id.w_clock_stacked_min);
        TextClock dateTxt = findViewById(R.id.w_date);
        TextView batPill = findViewById(R.id.w_battery_pill);
        TextView quoteCard = findViewById(R.id.w_quote_card);
        View searchBottom = findViewById(R.id.w_search_pill);
        View searchTop = findViewById(R.id.w_search_top);
        View searchVert = findViewById(R.id.w_search_vert);

        singleClk.setVisibility(wClock && !wStacked ? View.VISIBLE : View.GONE);
        stackedClk.setVisibility(wClock && wStacked ? View.VISIBLE : View.GONE);
        stackedMin.setTextColor(accent);
        dateTxt.setTextColor(accent);
        dateTxt.setVisibility(wClock ? View.VISIBLE : View.GONE);

        if (wBattery) {
            batPill.setVisibility(View.VISIBLE);
            batPill.setText(getBatterySummary());
        } else {
            batPill.setVisibility(View.GONE);
        }

        String quote = sp.getString(PrefsManager.KEY_QUOTE_TEXT, "");
        if (wQuote && quote != null && !quote.trim().isEmpty()) {
            quoteCard.setText(quote.trim());
            quoteCard.setVisibility(View.VISIBLE);
        } else {
            quoteCard.setVisibility(View.GONE);
        }
        int searchBgRes = searchStyle == 1 ? R.drawable.search_oled_bg
            : (searchStyle == 2 ? R.drawable.search_accent_bg : R.drawable.search_pill_vertical_bg);

        searchBottom.setVisibility(wSearch && searchPos == 0 ? View.VISIBLE : View.GONE);
        searchTop.setVisibility(wSearch && searchPos == 1 ? View.VISIBLE : View.GONE);
        searchVert.setVisibility(wSearch && (searchPos == 2 || searchPos == 3) ? View.VISIBLE : View.GONE);

        searchBottom.setBackgroundResource(searchBgRes);
        searchTop.setBackgroundResource(searchBgRes);
        searchVert.setBackgroundResource(searchBgRes);

        if (searchPos == 2 || searchPos == 3) {
            android.widget.RelativeLayout.LayoutParams vlp = (android.widget.RelativeLayout.LayoutParams) searchVert.getLayoutParams();
            vlp.removeRule(android.widget.RelativeLayout.ALIGN_PARENT_START);
            vlp.removeRule(android.widget.RelativeLayout.ALIGN_PARENT_END);
            vlp.addRule(searchPos == 3 ? android.widget.RelativeLayout.ALIGN_PARENT_END : android.widget.RelativeLayout.ALIGN_PARENT_START);
            searchVert.setLayoutParams(vlp);
        }

        int gemVis = showGemini ? View.VISIBLE : View.GONE;
        int playVis = showPlay ? View.VISIBLE : View.GONE;
        findViewById(R.id.w_search_gemini).setVisibility(gemVis);
        findViewById(R.id.w_search_play).setVisibility(playVis);
        findViewById(R.id.w_search_top_gemini).setVisibility(gemVis);
        findViewById(R.id.w_search_top_play).setVisibility(playVis);
        findViewById(R.id.w_search_vert_gemini).setVisibility(gemVis);
        findViewById(R.id.w_search_vert_play).setVisibility(playVis);

        final List<String> dockApps = PrefsManager.getDockApps(this);
        final PackageManager pm = getPackageManager();
        LinearLayout bottomDock = findViewById(R.id.w_bottom_dock);
        ListView rightRail = findViewById(R.id.w_right_rail);

        bottomDock.setVisibility(dockMode == 1 ? View.VISIBLE : View.GONE);
        rightRail.setVisibility(dockMode == 2 ? View.VISIBLE : View.GONE);
        if (dockMode != 0 && shadeOpen) toggleShade(false);

        if (dockMode == 1) {
            bottomDock.removeAllViews();
            int count = Math.min(5, dockApps.size());
            int sz = dp(Math.min(44, iconDp));
            for (int i = 0; i < count; i++) {
                final String pkg = dockApps.get(i);
                ImageView iv = new ImageView(this);
                iv.setLayoutParams(new LinearLayout.LayoutParams(0, sz, 1f));
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                IconRenderer.bindIcon(this, pm, iv, pkg, getLabel(pm, pkg));
                iv.setOnClickListener(v -> launchPackage(pkg));
                bottomDock.addView(iv);
            }
        } else if (dockMode == 2) {
            rightRail.setAdapter(new BaseAdapter() {
                @Override public int getCount() { return dockApps.size(); }
                @Override public Object getItem(int pos) { return dockApps.get(pos); }
                @Override public long getItemId(int pos) { return pos; }
                @Override
                public View getView(int pos, View cv, ViewGroup parent) {
                    ImageView iv = cv instanceof ImageView ? (ImageView) cv : new ImageView(EmeraldHomeActivity.this);
                    int sz = dp(Math.min(40, iconDp));
                    iv.setLayoutParams(new ListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, sz + dp(8)));
                    iv.setPadding(dp(8), dp(4), dp(8), dp(4));
                    iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    String pkg = dockApps.get(pos);
                    IconRenderer.bindIcon(EmeraldHomeActivity.this, pm, iv, pkg, getLabel(pm, pkg));
                    return iv;
                }
            });
            rightRail.setOnItemClickListener((p, v, pos, id) -> launchPackage(dockApps.get(pos)));
        }

        // Sliding Shade
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) shadePanel.getLayoutParams();
        lp.gravity = isRight ? Gravity.END : Gravity.START;
        if (shadeStyle == 2) {
            int m = dp(12);
            lp.setMargins(m, dp(42), m, dp(32));
            shadePanel.setBackgroundResource(R.drawable.shade_floating_bg);
        } else if (shadeStyle == 1) {
            lp.setMargins(0, 0, 0, 0);
            shadePanel.setBackgroundResource(R.drawable.shade_obsidian_bg);
        } else if (shadeStyle == 3) {
            lp.setMargins(0, 0, 0, 0);
            shadePanel.setBackgroundColor(Color.TRANSPARENT);
        } else {
            lp.setMargins(0, 0, 0, 0);
            shadePanel.setBackgroundResource(R.drawable.shade_frosted_bg);
        }
        shadePanel.setLayoutParams(lp);
        ((TextClock) findViewById(R.id.home_shade_date)).setTextColor(accent);

        GridView shadeGrid = findViewById(R.id.home_shade_grid);
        shadeGrid.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return dockApps.size(); }
            @Override public Object getItem(int pos) { return dockApps.get(pos); }
            @Override public long getItemId(int pos) { return pos; }
            @Override
            public View getView(int pos, View cv, ViewGroup parent) {
                View v = cv != null ? cv
                    : LayoutInflater.from(EmeraldHomeActivity.this).inflate(R.layout.shade_grid_item, parent, false);
                ImageView iv = v.findViewById(R.id.shade_item_icon);
                TextView tv = v.findViewById(R.id.shade_item_label);
                String pkg = dockApps.get(pos);
                String lbl = getLabel(pm, pkg);
                tv.setVisibility(showLabels ? View.VISIBLE : View.GONE);
                tv.setText(lbl);
                IconRenderer.bindIcon(EmeraldHomeActivity.this, pm, iv, pkg, lbl);
                return v;
            }
        });
        shadeGrid.setOnItemClickListener((p, v, pos, id) -> {
            launchPackage(dockApps.get(pos));
            if (shadeOpen) toggleShade(false);
        });
        shadeGrid.setOnItemLongClickListener((p, v, pos, id) -> {
            String pkg = dockApps.get(pos);
            new AlertDialog.Builder(this)
                .setTitle(getLabel(pm, pkg))
                .setItems(new String[] { "Move Up", "Move Down", "Remove from Deck" }, (d, act) -> {
                    if (act == 0 && pos > 0) Collections.swap(dockApps, pos, pos - 1);
                    else if (act == 1 && pos < dockApps.size() - 1) Collections.swap(dockApps, pos, pos + 1);
                    else if (act == 2) dockApps.remove(pos);
                    PrefsManager.saveDockApps(this, dockApps);
                    applyAllPreferences();
                })
                .show();
            return true;
        });
    }

    private String getLabel(PackageManager pm, String pkg) {
        try {
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) {
            return pkg;
        }
    }

    private String getBatterySummary() {
        try {
            Intent bat = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (bat != null) {
                int level = bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                int status = bat.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                int pct = Math.round(level * 100f / Math.max(1, scale));
                boolean chg = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL;
                return (chg ? "⚡ " : "") + pct + "%  ·  Pixel";
            }
        } catch (Exception ignored) {}
        return "Pixel";
    }

    private void setupTouchAndGestures() {
        GestureDetector detector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }

            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                if (drawerOpen) return false;
                runGestureAction(PrefsManager.sp(EmeraldHomeActivity.this).getInt(PrefsManager.KEY_G_TAP, 0));
                return true;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                if (drawerOpen) return false;
                runGestureAction(PrefsManager.sp(EmeraldHomeActivity.this).getInt(PrefsManager.KEY_G_DOUBLE_TAP, 6));
                return true;
            }

            @Override
            public void onLongPress(MotionEvent e) {
                if (!drawerOpen) {
                    new AlertDialog.Builder(EmeraldHomeActivity.this)
                        .setTitle("Emerald OS")
                        .setItems(new String[] { "Open Emerald OS Studio", "+ Add External App Widget" }, (d, w) -> {
                            if (w == 0) startActivity(new Intent(EmeraldHomeActivity.this, MainActivity.class));
                            else launchExternalWidgetPicker();
                        })
                        .show();
                }
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null || e2 == null || drawerOpen) return false;
                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();
                if (Math.abs(dx) > Math.abs(dy) && Math.abs(dx) > 95 && Math.abs(vx) > 280) {
                    if (dx < 0) runGestureAction(PrefsManager.sp(EmeraldHomeActivity.this).getInt(PrefsManager.KEY_G_SWIPE_LEFT, 0));
                    else runGestureAction(PrefsManager.sp(EmeraldHomeActivity.this).getInt(PrefsManager.KEY_G_SWIPE_RIGHT, 0));
                    return true;
                }
                if (dy < -110 && Math.abs(vy) > 350) {
                    runGestureAction(PrefsManager.sp(EmeraldHomeActivity.this).getInt(PrefsManager.KEY_G_SWIPE_UP, 1));
                    return true;
                } else if (dy > 110 && Math.abs(vy) > 350) {
                    runGestureAction(PrefsManager.sp(EmeraldHomeActivity.this).getInt(PrefsManager.KEY_G_SWIPE_DOWN, 3));
                    return true;
                }
                return false;
            }
        });
        findViewById(R.id.home_touch_surface).setOnTouchListener((v, event) -> detector.onTouchEvent(event));
    }

    private void runGestureAction(int action) {
        switch (action) {
            case 0: toggleShade(!shadeOpen); break;
            case 1: openDrawer(); break;
            case 2:
                Intent s = new Intent("android.search.action.GLOBAL_SEARCH");
                s.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try { startActivity(s); } catch (Exception ignored) {}
                break;
            case 3: expandNotifications(); break;
            case 4: startActivity(new Intent(this, MainActivity.class)); break;
            case 6:
                if (!EmeraldAccessibilityService.lockScreen()) {
                    new AlertDialog.Builder(this)
                        .setTitle("Enable Screen Lock Gesture")
                        .setMessage("Turn on 'Emerald OS Screen Lock' in Accessibility once so Double Tap can lock your screen while keeping Fingerprint unlock working.")
                        .setPositiveButton("Open Accessibility", (d, w) ->
                            startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                        .setNegativeButton("Cancel", null)
                        .show();
                }
                break;
            default: break;
        }
    }

    private void expandNotifications() {
        try {
            Object sb = getSystemService("statusbar");
            Class<?> clz = Class.forName("android.app.StatusBarManager");
            Method m = clz.getMethod("expandNotificationsPanel");
            m.invoke(sb);
        } catch (Exception ignored) {}
    }

    private void toggleShade(boolean show) {
        shadeOpen = show;
        float offX = isRight ? dp(260) : -dp(260);
        if (show) {
            shadePanel.setTranslationX(offX);
            shadePanel.setVisibility(View.VISIBLE);
            shadePanel.animate().translationX(0f).setDuration(220).setInterpolator(new DecelerateInterpolator()).start();
        } else {
            shadePanel.animate().translationX(offX).setDuration(180).setInterpolator(new AccelerateInterpolator())
                .withEndAction(() -> shadePanel.setVisibility(View.GONE)).start();
        }
    }

    private void loadInstalledApps() {
        PackageManager pm = getPackageManager();
        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved = pm.queryIntentActivities(mainIntent, 0);
        Collections.sort(resolved, (a, b) ->
            a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString()));

        Set<String> seen = new HashSet<>();
        allApps.clear();
        for (ResolveInfo ri : resolved) {
            String pkg = ri.activityInfo.packageName;
            if (!seen.add(pkg)) continue;
            String lbl = ri.loadLabel(pm).toString();
            String cat = classifyApp(pkg, lbl, ri.activityInfo.applicationInfo);
            allApps.add(new AppEntry(pkg, lbl, cat));
        }
        filterDrawerApps("");
    }

    private String classifyApp(String pkg, String lbl, ApplicationInfo ai) {
        String p = pkg.toLowerCase();
        String l = lbl.toLowerCase();
        if (p.contains("openai") || p.contains("claude") || p.contains("perplexity") || p.contains("grok") || p.contains("bard") || l.contains("gemini") || p.contains("tailwind") || l.contains("meta ai")) return "AI";
        if (p.contains("google") || p.contains("android.chrome") || p.contains("android.vending") || l.contains("pixel")) return "Google";
        if (p.contains("paisa") || p.contains("phonepe") || p.contains("cred") || p.contains("dreamplug") || p.contains("bank") || p.contains("hdfc") || p.contains("icici") || p.contains("sbi") || p.contains("axis") || p.contains("amex") || p.contains("groww") || p.contains("kuvera") || p.contains("smartspends") || p.contains("jupiter") || p.contains("stablemoney") || p.contains("nps") || p.contains("lic")) return "Finance";
        if (p.contains("whatsapp") || p.contains("instagram") || p.contains("facebook") || p.contains("twitter") || p.contains("linkedin") || p.contains("pinterest") || p.contains("barcelona")) return "Social";
        if (p.contains("amazon") || p.contains("flipkart") || p.contains("swiggy") || p.contains("zomato") || p.contains("zepto") || p.contains("meesho") || p.contains("licious") || p.contains("slikk") || p.contains("firstcry") || p.contains("firstclub")) return "Shopping";
        if (ai != null) {
            if (ai.category == ApplicationInfo.CATEGORY_AUDIO || ai.category == ApplicationInfo.CATEGORY_VIDEO || ai.category == ApplicationInfo.CATEGORY_GAME || p.contains("hotstar") || p.contains("vlc")) return "Media";
            if (ai.category == ApplicationInfo.CATEGORY_SOCIAL) return "Social";
        }
        return "Tools";
    }

    private void filterDrawerApps(String query) {
        String q = query.trim().toLowerCase();
        Set<String> hidden = PrefsManager.getHiddenApps(this);
        List<AppEntry> matches = new ArrayList<>();
        for (AppEntry app : allApps) {
            boolean isHidden = hidden.contains(app.pkg);
            if (isHidden && q.isEmpty()) continue;
            if (!q.isEmpty()) {
                if (app.label.toLowerCase().contains(q)) matches.add(app);
            } else if ("All".equals(selectedCategory) || selectedCategory.equals(app.category)) {
                matches.add(app);
            }
        }
        drawerRows.clear();
        String lastLetter = "";
        int i = 0;
        while (i < matches.size()) {
            AppEntry first = matches.get(i);
            String l = first.label.isEmpty() ? "#" : first.label.substring(0, 1).toUpperCase();
            if (!l.equals(lastLetter)) {
                lastLetter = l;
                drawerRows.add(new DrawerRow(l));
            }
            AppEntry second = null;
            if (i + 1 < matches.size()) {
                AppEntry cand = matches.get(i + 1);
                String cl = cand.label.isEmpty() ? "#" : cand.label.substring(0, 1).toUpperCase();
                if (cl.equals(lastLetter)) {
                    second = cand;
                    i += 2;
                } else {
                    i += 1;
                }
            } else {
                i += 1;
            }
            drawerRows.add(new DrawerRow(first, second));
        }
        if (drawerAdapter != null) drawerAdapter.notifyDataSetChanged();
    }

    private void showDrawerAppMenu(final AppEntry app) {
        boolean isHidden = PrefsManager.getHiddenApps(this).contains(app.pkg);
        String hideLabel = isHidden ? "Unhide App" : "Hide App from Drawer";
        new AlertDialog.Builder(this)
            .setTitle(app.label)
            .setItems(new String[] { "Add to Sliding Deck", hideLabel }, (d, which) -> {
                if (which == 0) {
                    List<String> dock = PrefsManager.getDockApps(this);
                    if (!dock.contains(app.pkg)) {
                        dock.add(app.pkg);
                        PrefsManager.saveDockApps(this, dock);
                        applyAllPreferences();
                    }
                    Toast.makeText(this, "Added " + app.label + " to Sliding Deck", Toast.LENGTH_SHORT).show();
                } else {
                    PrefsManager.setAppHidden(this, app.pkg, !isHidden);
                    filterDrawerApps(((EditText) findViewById(R.id.drawer_search_input)).getText().toString());
                    Toast.makeText(this, isHidden ? "App unhidden" : "Hidden (type name in Search to launch)", Toast.LENGTH_SHORT).show();
                }
            })
            .show();
    }

    private void setupDrawer() {
        final PackageManager pm = getPackageManager();
        final ListView list = findViewById(R.id.drawer_apps_list);

        // Category Chips
        final LinearLayout catBar = findViewById(R.id.drawer_category_bar);
        final List<Button> catBtns = new ArrayList<>();
        for (final String cat : CATEGORIES) {
            Button b = new Button(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30));
            lp.setMarginEnd(dp(6));
            b.setLayoutParams(lp);
            b.setText(cat);
            b.setTextSize(11f);
            b.setAllCaps(false);
            b.setPadding(dp(12), 0, dp(12), 0);
            b.setBackgroundResource("All".equals(cat) ? R.drawable.btn_mint_bg : R.drawable.btn_outline_bg);
            b.setTextColor("All".equals(cat) ? Color.parseColor("#064E3B") : Color.parseColor("#D1D5DB"));
            b.setOnClickListener(v -> {
                selectedCategory = cat;
                for (Button cb : catBtns) {
                    boolean act = cb.getText().toString().equals(cat);
                    cb.setBackgroundResource(act ? R.drawable.btn_mint_bg : R.drawable.btn_outline_bg);
                    cb.setTextColor(act ? Color.parseColor("#064E3B") : Color.parseColor("#D1D5DB"));
                }
                filterDrawerApps(((EditText) findViewById(R.id.drawer_search_input)).getText().toString());
            });
            catBtns.add(b);
            catBar.addView(b);
        }

        drawerAdapter = new BaseAdapter() {
            @Override public int getCount() { return drawerRows.size(); }
            @Override public Object getItem(int pos) { return drawerRows.get(pos); }
            @Override public long getItemId(int pos) { return pos; }
            @Override public int getViewTypeCount() { return 2; }
            @Override public int getItemViewType(int pos) { return drawerRows.get(pos).headerLetter != null ? 0 : 1; }

            @Override
            public View getView(int pos, View cv, ViewGroup parent) {
                DrawerRow row = drawerRows.get(pos);
                if (row.headerLetter != null) {
                    TextView tv = cv instanceof TextView ? (TextView) cv
                        : (TextView) LayoutInflater.from(EmeraldHomeActivity.this).inflate(R.layout.drawer_section_header, parent, false);
                    tv.setText(row.headerLetter);
                    tv.setTextColor(PrefsManager.getAccentColor(EmeraldHomeActivity.this));
                    return tv;
                }
                View v = (cv != null && !(cv instanceof TextView)) ? cv
                    : LayoutInflater.from(EmeraldHomeActivity.this).inflate(R.layout.drawer_pair_row, parent, false);

                int iconPx = dp(PrefsManager.sp(EmeraldHomeActivity.this).getInt(PrefsManager.KEY_DRAWER_ICON_DP, 32));
                bindPairCard(pm, v.findViewById(R.id.drawer_card_1), v.findViewById(R.id.drawer_icon_1), v.findViewById(R.id.drawer_label_1), row.left, iconPx);
                bindPairCard(pm, v.findViewById(R.id.drawer_card_2), v.findViewById(R.id.drawer_icon_2), v.findViewById(R.id.drawer_label_2), row.right, iconPx);
                return v;
            }
        };
        list.setAdapter(drawerAdapter);

        // A-Z Slider with Floating Accent Bubble
        LinearLayout azRail = findViewById(R.id.drawer_az_rail);
        final String alpha = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
        for (int i = 0; i < alpha.length(); i++) {
            TextView tv = new TextView(this);
            tv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            tv.setGravity(Gravity.CENTER);
            tv.setText(String.valueOf(alpha.charAt(i)));
            tv.setTextSize(9.5f);
            tv.setTextColor(Color.parseColor("#FDBA74"));
            azRail.addView(tv);
        }
        azRail.setOnTouchListener((v, event) -> {
            int act = event.getAction();
            if (act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_MOVE) {
                float ratio = Math.max(0f, Math.min(0.999f, event.getY() / Math.max(1, v.getHeight())));
                char target = alpha.charAt((int) (ratio * alpha.length()));
                azBubble.setText(String.valueOf(target));
                azBubble.setVisibility(View.VISIBLE);
                for (int i = 0; i < drawerRows.size(); i++) {
                    String h = drawerRows.get(i).headerLetter;
                    if (h != null && !h.isEmpty() && h.charAt(0) >= target) {
                        list.setSelection(i);
                        break;
                    }
                }
            } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                azBubble.setVisibility(View.GONE);
            }
            return true;
        });

        // Drag handle to pull down & close
        findViewById(R.id.drawer_drag_handle).setOnClickListener(v -> closeDrawer());

        EditText search = findViewById(R.id.drawer_search_input);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                filterDrawerApps(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        findViewById(R.id.drawer_btn_close).setOnClickListener(v -> closeDrawer());
        findViewById(R.id.drawer_btn_studio).setOnClickListener(v -> {
            closeDrawer();
            startActivity(new Intent(this, MainActivity.class));
        });
    }

    private void bindPairCard(PackageManager pm, View card, ImageView iv, TextView tv, final AppEntry app, int iconPx) {
        if (app == null) {
            card.setVisibility(View.INVISIBLE);
            card.setOnClickListener(null);
            card.setOnLongClickListener(null);
            return;
        }
        card.setVisibility(View.VISIBLE);
        ViewGroup.LayoutParams ilp = iv.getLayoutParams();
        ilp.width = iconPx;
        ilp.height = iconPx;
        iv.setLayoutParams(ilp);
        tv.setText(app.label);
        try {
            iv.clearColorFilter();
            iv.setImageDrawable(pm.getApplicationIcon(app.pkg));
        } catch (Exception e) {
            IconRenderer.bindIcon(this, pm, iv, app.pkg, app.label);
        }
        card.setOnClickListener(v -> {
            launchPackage(app.pkg);
            closeDrawer();
        });
        card.setOnLongClickListener(v -> {
            showDrawerAppMenu(app);
            return true;
        });
    }

    private void openDrawer() {
        if (shadeOpen) toggleShade(false);
        drawerOpen = true;
        drawerOverlay.setAlpha(0f);
        drawerOverlay.setTranslationY(dp(80));
        drawerOverlay.setVisibility(View.VISIBLE);
        drawerOverlay.animate().alpha(1f).translationY(0f).setDuration(240).setInterpolator(new DecelerateInterpolator()).start();
    }

    private void closeDrawer() {
        drawerOpen = false;
        azBubble.setVisibility(View.GONE);
        ((EditText) findViewById(R.id.drawer_search_input)).setText("");
        drawerOverlay.animate().alpha(0f).translationY(dp(80)).setDuration(180)
            .withEndAction(() -> drawerOverlay.setVisibility(View.GONE)).start();
    }

    private void setupSearchButtons() {
        // Consume taps on the Search Bar containers so they open Search instead of triggering the Sliding Deck
        int[] containers = { R.id.w_search_pill, R.id.w_search_top, R.id.w_search_vert };
        for (int cid : containers) {
            bindSearch(cid, new Intent("android.search.action.GLOBAL_SEARCH"), "com.google.android.googlequicksearchbox");
        }

        int[][] groups = {
            { R.id.w_search_g, R.id.w_search_mic, R.id.w_search_gemini, R.id.w_search_play, R.id.w_search_lens },
            { R.id.w_search_top_g, R.id.w_search_top_mic, R.id.w_search_top_gemini, R.id.w_search_top_play, R.id.w_search_top_lens },
            { R.id.w_search_vert_g, R.id.w_search_vert_mic, R.id.w_search_vert_gemini, R.id.w_search_vert_play, R.id.w_search_vert_lens },
        };
        for (int[] g : groups) {
            bindSearch(g[0], new Intent("android.search.action.GLOBAL_SEARCH"), "com.google.android.googlequicksearchbox");
            bindSearch(g[1], new Intent("android.intent.action.VOICE_ASSIST").setPackage("com.google.android.googlequicksearchbox"), "com.google.android.googlequicksearchbox");
            bindSearch(g[2], getPackageManager().getLaunchIntentForPackage("com.google.android.apps.bard"), "com.google.android.apps.bard");
            bindSearch(g[3], getPackageManager().getLaunchIntentForPackage("com.android.vending"), "com.android.vending");
            bindSearch(g[4], getPackageManager().getLaunchIntentForPackage("com.google.ar.lens"), "com.google.ar.lens");
        }
    }

    private void bindSearch(int viewId, Intent primary, String fallbackPkg) {
        findViewById(viewId).setOnClickListener(v -> {
            Intent target = primary;
            if (target == null || target.resolveActivity(getPackageManager()) == null) {
                target = getPackageManager().getLaunchIntentForPackage(fallbackPkg);
            }
            if (target != null) {
                target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(target);
            }
        });
    }

    private void launchPackage(String pkg) {
        Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(launch);
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onBackPressed() {
        if (drawerOpen) closeDrawer();
        else if (shadeOpen) toggleShade(false);
    }
}
