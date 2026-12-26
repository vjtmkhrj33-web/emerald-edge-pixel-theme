package com.emeraldedge.pixeltheme;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.drawable.Drawable;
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
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class EmeraldHomeActivity extends Activity {

    private LiveEffectView liveBg;
    private LinearLayout shadePanel;
    private LinearLayout drawerOverlay;
    private TextView hintText;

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
        hintText = findViewById(R.id.home_hint);

        setupTouchAndGestures();
        setupDrawer();
        setupSearchButtons();
    }

    @Override
    protected void onResume() {
        super.onResume();
        liveBg.start();
        applyShadeStyleAndApps();
    }

    @Override
    protected void onPause() {
        super.onPause();
        liveBg.stop();
    }

    private void applyShadeStyleAndApps() {
        SharedPreferences sp = getSharedPreferences(VerticalDockWidgetProvider.PREFS, MODE_PRIVATE);
        isRight = sp.getBoolean(ShadeDrawerActivity.KEY_SHADE_RIGHT, true);
        int style = sp.getInt(ShadeDrawerActivity.KEY_SHADE_STYLE, 0);

        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) shadePanel.getLayoutParams();
        lp.gravity = isRight ? Gravity.END : Gravity.START;
        if (style == 2) {
            int m = dp(12);
            lp.setMargins(m, dp(42), m, dp(32));
            shadePanel.setBackgroundResource(R.drawable.shade_floating_bg);
        } else if (style == 1) {
            lp.setMargins(0, 0, 0, 0);
            shadePanel.setBackgroundResource(R.drawable.shade_obsidian_bg);
        } else if (style == 3) {
            lp.setMargins(0, 0, 0, 0);
            shadePanel.setBackgroundColor(Color.TRANSPARENT);
        } else {
            lp.setMargins(0, 0, 0, 0);
            shadePanel.setBackgroundResource(R.drawable.shade_frosted_bg);
        }
        shadePanel.setLayoutParams(lp);

        int align = isRight ? Gravity.END : Gravity.START;
        ((LinearLayout.LayoutParams) findViewById(R.id.home_shade_date).getLayoutParams()).gravity = align;
        ((LinearLayout.LayoutParams) findViewById(R.id.home_shade_clock).getLayoutParams()).gravity = align;

        String quote = sp.getString(EmeraldEdgeWidgetProvider.KEY_CLOCK_QUOTE, "");
        TextView txtQuote = findViewById(R.id.home_shade_quote);
        if (quote != null && !quote.trim().isEmpty()) {
            txtQuote.setText(quote.trim());
            txtQuote.setVisibility(View.VISIBLE);
            ((LinearLayout.LayoutParams) txtQuote.getLayoutParams()).gravity = align;
        } else {
            txtQuote.setVisibility(View.GONE);
        }

        final List<String> apps = new ArrayList<>();
        String saved = sp.getString(VerticalDockWidgetProvider.KEY_DOCK_APPS, "");
        if (saved != null && !saved.trim().isEmpty()) {
            for (String p : saved.split(",")) {
                if (!p.trim().isEmpty()) apps.add(p.trim());
            }
        } else {
            apps.addAll(VerticalDockService.getDefaultInstalledPackages(this));
        }

        final PackageManager pm = getPackageManager();
        GridView grid = findViewById(R.id.home_shade_grid);
        grid.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return apps.size(); }
            @Override public Object getItem(int pos) { return apps.get(pos); }
            @Override public long getItemId(int pos) { return pos; }

            @Override
            public View getView(int pos, View convertView, ViewGroup parent) {
                View v = convertView != null ? convertView
                    : LayoutInflater.from(EmeraldHomeActivity.this).inflate(R.layout.shade_grid_item, parent, false);
                ImageView iv = v.findViewById(R.id.shade_item_icon);
                TextView tv = v.findViewById(R.id.shade_item_label);
                String pkg = apps.get(pos);
                try {
                    tv.setText(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString());
                } catch (Exception e) {
                    tv.setText(pkg);
                }
                bindLinesIcon(pm, iv, pkg);
                return v;
            }
        });

        grid.setOnItemClickListener((parent, view, pos, id) -> {
            launchPackage(apps.get(pos));
            if (shadeOpen) toggleShade(false);
        });
    }

    private void setupTouchAndGestures() {
        GestureDetector detector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                if (drawerOpen) return false;
                toggleShade(!shadeOpen);
                return true;
            }

            @Override
            public void onLongPress(MotionEvent e) {
                if (!drawerOpen) {
                    startActivity(new Intent(EmeraldHomeActivity.this, MainActivity.class));
                }
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null || e2 == null) return false;
                float dy = e2.getY() - e1.getY();
                if (dy < -110 && Math.abs(vy) > 350 && !drawerOpen) {
                    openDrawer();
                    return true;
                }
                return false;
            }
        });

        findViewById(R.id.home_touch_surface).setOnTouchListener((v, event) -> detector.onTouchEvent(event));
    }

    private void toggleShade(boolean show) {
        shadeOpen = show;
        float offX = isRight ? dp(260) : -dp(260);
        if (show) {
            hintText.setVisibility(View.GONE);
            shadePanel.setTranslationX(offX);
            shadePanel.setVisibility(View.VISIBLE);
            shadePanel.animate()
                .translationX(0f)
                .setDuration(220)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        } else {
            shadePanel.animate()
                .translationX(offX)
                .setDuration(180)
                .setInterpolator(new AccelerateInterpolator())
                .withEndAction(() -> {
                    shadePanel.setVisibility(View.GONE);
                    hintText.setVisibility(View.VISIBLE);
                })
                .start();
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

        GridView grid = findViewById(R.id.drawer_apps_grid);
        drawerAdapter = new BaseAdapter() {
            @Override public int getCount() { return filteredApps.size(); }
            @Override public Object getItem(int pos) { return filteredApps.get(pos); }
            @Override public long getItemId(int pos) { return pos; }

            @Override
            public View getView(int pos, View convertView, ViewGroup parent) {
                View v = convertView != null ? convertView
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
        grid.setOnItemClickListener((parent, view, pos, id) -> {
            launchPackage(filteredApps.get(pos).pkg);
            closeDrawer();
        });

        EditText search = findViewById(R.id.drawer_search_input);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                String q = s.toString().trim().toLowerCase();
                filteredApps.clear();
                for (AppEntry app : allApps) {
                    if (q.isEmpty() || app.label.toLowerCase().contains(q)) {
                        filteredApps.add(app);
                    }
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
        drawerOverlay.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(220)
            .setInterpolator(new DecelerateInterpolator())
            .start();
    }

    private void closeDrawer() {
        drawerOpen = false;
        EditText search = findViewById(R.id.drawer_search_input);
        search.setText("");
        drawerOverlay.animate()
            .alpha(0f)
            .translationY(dp(60))
            .setDuration(170)
            .withEndAction(() -> drawerOverlay.setVisibility(View.GONE))
            .start();
    }

    private void setupSearchButtons() {
        bindSearch(R.id.home_search_g, new Intent("android.search.action.GLOBAL_SEARCH"), "com.google.android.googlequicksearchbox");
        bindSearch(R.id.home_search_mic, new Intent("android.speech.action.WEB_SEARCH"), "com.google.android.googlequicksearchbox");
        bindSearch(R.id.home_search_gemini, getPackageManager().getLaunchIntentForPackage("com.google.android.apps.bard"), "com.google.android.apps.bard");
        bindSearch(R.id.home_search_lens, getPackageManager().getLaunchIntentForPackage("com.google.ar.lens"), "com.google.ar.lens");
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
        if (drawerOpen) {
            closeDrawer();
        } else if (shadeOpen) {
            toggleShade(false);
        }
        // Home launcher should never exit on Back
    }
}
