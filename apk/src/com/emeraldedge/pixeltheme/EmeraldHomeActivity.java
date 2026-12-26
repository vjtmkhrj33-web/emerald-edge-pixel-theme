package com.emeraldedge.pixeltheme;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.drawable.Drawable;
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
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextClock;
import android.widget.TextView;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class EmeraldHomeActivity extends Activity {

    private LiveEffectView liveBg;
    private LinearLayout shadePanel;
    private LinearLayout drawerOverlay;

    private boolean shadeOpen = false;
    private boolean drawerOpen = false;
    private boolean isRight = true;

    private final List<AppEntry> allApps = new ArrayList<>();
    private final List<AppEntry> filteredApps = new ArrayList<>();
    private BaseAdapter drawerAdapter;

    private static class AppEntry {
        final String pkg;
        final String label;
        AppEntry(String pkg, String label) { this.pkg = pkg; this.label = label; }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_emerald_home);

        liveBg = findViewById(R.id.home_live_bg);
        shadePanel = findViewById(R.id.home_shade_panel);
        drawerOverlay = findViewById(R.id.home_drawer_overlay);

        setupTouchAndGestures();
        setupDrawer();
        setupSearchButtons();
    }

    @Override
    protected void onResume() {
        super.onResume();
        liveBg.start();
        applyAllPreferences();
    }

    @Override
    protected void onPause() {
        super.onPause();
        liveBg.stop();
    }

    private void applyAllPreferences() {
        SharedPreferences sp = PrefsManager.sp(this);
        int accent = PrefsManager.getAccentColor(this);
        int dockMode = sp.getInt(PrefsManager.KEY_DOCK_MODE, 0);
        int iconDp = sp.getInt(PrefsManager.KEY_ICON_DP, 38);
        boolean showLabels = sp.getBoolean(PrefsManager.KEY_SHOW_LABELS, true);
        isRight = sp.getBoolean(PrefsManager.KEY_SHADE_RIGHT, true);
        int shadeStyle = sp.getInt(PrefsManager.KEY_SHADE_STYLE, 0);

        // 1. Modular Home Widgets
        boolean wClock = sp.getBoolean(PrefsManager.KEY_W_CLOCK, true);
        boolean wStacked = sp.getBoolean(PrefsManager.KEY_W_CLOCK_STACKED, false);
        boolean wBattery = sp.getBoolean(PrefsManager.KEY_W_BATTERY, true);
        boolean wQuote = sp.getBoolean(PrefsManager.KEY_W_QUOTE, false);
        boolean wSearch = sp.getBoolean(PrefsManager.KEY_W_SEARCH, false);

        View singleClk = findViewById(R.id.w_clock_single);
        View stackedClk = findViewById(R.id.w_clock_stacked);
        TextClock stackedMin = findViewById(R.id.w_clock_stacked_min);
        TextClock dateTxt = findViewById(R.id.w_date);
        TextView batPill = findViewById(R.id.w_battery_pill);
        TextView quoteCard = findViewById(R.id.w_quote_card);
        View searchPill = findViewById(R.id.w_search_pill);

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

        searchPill.setVisibility(wSearch ? View.VISIBLE : View.GONE);

        // 2. Dock Modes (0=SlideShade, 1=BottomDock, 2=RightRail, 3=Hidden)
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
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, sz, 1f);
                iv.setLayoutParams(ilp);
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                bindLinesIcon(pm, iv, pkg);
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
                    bindLinesIcon(pm, iv, dockApps.get(pos));
                    return iv;
                }
            });
            rightRail.setOnItemClickListener((p, v, pos, id) -> launchPackage(dockApps.get(pos)));
        }

        // 3. Configure Slide Shade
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
        TextClock sDate = findViewById(R.id.home_shade_date);
        sDate.setTextColor(accent);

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
                tv.setVisibility(showLabels ? View.VISIBLE : View.GONE);
                try {
                    tv.setText(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString());
                } catch (Exception e) {
                    tv.setText(pkg);
                }
                bindLinesIcon(pm, iv, pkg);
                return v;
            }
        });
        shadeGrid.setOnItemClickListener((p, v, pos, id) -> {
            launchPackage(dockApps.get(pos));
            if (shadeOpen) toggleShade(false);
        });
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
                runGestureAction(PrefsManager.sp(EmeraldHomeActivity.this).getInt(PrefsManager.KEY_G_DOUBLE_TAP, 1));
                return true;
            }

            @Override
            public void onLongPress(MotionEvent e) {
                if (!drawerOpen) {
                    runGestureAction(PrefsManager.sp(EmeraldHomeActivity.this).getInt(PrefsManager.KEY_G_LONG_PRESS, 4));
                }
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null || e2 == null || drawerOpen) return false;
                float dy = e2.getY() - e1.getY();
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
            default: break; // 5 = None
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

    private void setupDrawer() {
        final PackageManager pm = getPackageManager();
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
            allApps.add(new AppEntry(pkg, ri.loadLabel(pm).toString()));
        }
        filteredApps.clear();
        filteredApps.addAll(allApps);

        final GridView grid = findViewById(R.id.drawer_apps_grid);
        drawerAdapter = new BaseAdapter() {
            @Override public int getCount() { return filteredApps.size(); }
            @Override public Object getItem(int pos) { return filteredApps.get(pos); }
            @Override public long getItemId(int pos) { return pos; }
            @Override
            public View getView(int pos, View cv, ViewGroup parent) {
                View v = cv != null ? cv
                    : LayoutInflater.from(EmeraldHomeActivity.this).inflate(R.layout.drawer_app_card, parent, false);
                ImageView iv = v.findViewById(R.id.drawer_card_icon);
                TextView tv = v.findViewById(R.id.drawer_card_label);
                AppEntry app = filteredApps.get(pos);
                tv.setText(app.label);
                bindLinesIcon(pm, iv, app.pkg);
                return v;
            }
        };
        grid.setAdapter(drawerAdapter);
        grid.setOnItemClickListener((p, v, pos, id) -> {
            launchPackage(filteredApps.get(pos).pkg);
            closeDrawer();
        });

        // Niagara-style A-Z Touch-Drag Alphabet Rail
        LinearLayout azRail = findViewById(R.id.drawer_az_rail);
        final String alpha = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
        for (int i = 0; i < alpha.length(); i++) {
            TextView tv = new TextView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            tv.setLayoutParams(lp);
            tv.setGravity(Gravity.CENTER);
            tv.setText(String.valueOf(alpha.charAt(i)));
            tv.setTextSize(9.5f);
            tv.setTextColor(Color.parseColor("#A7F3D0"));
            azRail.addView(tv);
        }
        azRail.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN || event.getAction() == MotionEvent.ACTION_MOVE) {
                float ratio = Math.max(0f, Math.min(0.999f, event.getY() / Math.max(1, v.getHeight())));
                char target = alpha.charAt((int) (ratio * alpha.length()));
                for (int i = 0; i < filteredApps.size(); i++) {
                    String lbl = filteredApps.get(i).label.toUpperCase();
                    if (!lbl.isEmpty() && lbl.charAt(0) >= target) {
                        grid.smoothScrollToPositionFromTop(i, 0, 80);
                        break;
                    }
                }
            }
            return true;
        });

        EditText search = findViewById(R.id.drawer_search_input);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                String q = s.toString().trim().toLowerCase();
                filteredApps.clear();
                for (AppEntry app : allApps) {
                    if (q.isEmpty() || app.label.toLowerCase().contains(q)) filteredApps.add(app);
                }
                drawerAdapter.notifyDataSetChanged();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        findViewById(R.id.drawer_btn_close).setOnClickListener(v -> closeDrawer());
        findViewById(R.id.drawer_btn_studio).setOnClickListener(v -> {
            closeDrawer();
            startActivity(new Intent(this, MainActivity.class));
        });
    }

    private void openDrawer() {
        if (shadeOpen) toggleShade(false);
        drawerOpen = true;
        drawerOverlay.setAlpha(0f);
        drawerOverlay.setTranslationY(dp(60));
        drawerOverlay.setVisibility(View.VISIBLE);
        drawerOverlay.animate().alpha(1f).translationY(0f).setDuration(220).setInterpolator(new DecelerateInterpolator()).start();
    }

    private void closeDrawer() {
        drawerOpen = false;
        ((EditText) findViewById(R.id.drawer_search_input)).setText("");
        drawerOverlay.animate().alpha(0f).translationY(dp(60)).setDuration(170)
            .withEndAction(() -> drawerOverlay.setVisibility(View.GONE)).start();
    }

    private void setupSearchButtons() {
        bindSearch(R.id.w_search_g, new Intent("android.search.action.GLOBAL_SEARCH"), "com.google.android.googlequicksearchbox");
        bindSearch(R.id.w_search_mic, new Intent("android.speech.action.WEB_SEARCH"), "com.google.android.googlequicksearchbox");
        bindSearch(R.id.w_search_gemini, getPackageManager().getLaunchIntentForPackage("com.google.android.apps.bard"), "com.google.android.apps.bard");
        bindSearch(R.id.w_search_lens, getPackageManager().getLaunchIntentForPackage("com.google.ar.lens"), "com.google.ar.lens");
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

    private void bindLinesIcon(PackageManager pm, ImageView iv, String pkg) {
        int customRes = IconRegistry.getDrawableForPackage(pkg);
        if (customRes != 0) {
            iv.clearColorFilter();
            iv.setImageResource(customRes);
        } else {
            try {
                Drawable d = pm.getApplicationIcon(pkg);
                ColorMatrix cm = new ColorMatrix();
                cm.setSaturation(0f);
                iv.setColorFilter(new ColorMatrixColorFilter(cm));
                iv.setImageDrawable(d);
            } catch (PackageManager.NameNotFoundException e) {
                iv.setImageResource(R.drawable.ic_launcher);
            }
        }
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
