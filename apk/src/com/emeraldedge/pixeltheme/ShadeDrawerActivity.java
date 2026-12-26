package com.emeraldedge.pixeltheme;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

public class ShadeDrawerActivity extends Activity {

    public static final String KEY_SHADE_STYLE = "shade_style"; // 0=Frosted, 1=Obsidian, 2=Floating, 3=Clear
    public static final String KEY_SHADE_RIGHT = "shade_right";

    private boolean isRight = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SharedPreferences sp = getSharedPreferences(VerticalDockWidgetProvider.PREFS, MODE_PRIVATE);
        isRight = sp.getBoolean(KEY_SHADE_RIGHT, false);
        int style = sp.getInt(KEY_SHADE_STYLE, 0);

        overridePendingTransition(
            isRight ? R.anim.slide_in_right : R.anim.slide_in_left,
            0
        );
        setContentView(R.layout.activity_shade_drawer);

        LinearLayout panel = findViewById(R.id.shade_panel);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) panel.getLayoutParams();
        lp.gravity = isRight ? Gravity.END : Gravity.START;
        if (style == 2) { // Floating Glass Card
            int m = dp(14);
            lp.setMargins(m, dp(42), m, dp(32));
            panel.setBackgroundResource(R.drawable.shade_floating_bg);
        } else if (style == 1) { // Obsidian OLED
            lp.setMargins(0, 0, 0, 0);
            panel.setBackgroundResource(R.drawable.shade_obsidian_bg);
        } else if (style == 3) { // Minimalist Clear
            lp.setMargins(0, 0, 0, 0);
            panel.setBackgroundColor(Color.TRANSPARENT);
        } else { // Frosted Glass
            lp.setMargins(0, 0, 0, 0);
            panel.setBackgroundResource(R.drawable.shade_frosted_bg);
        }
        panel.setLayoutParams(lp);

        // Optional quote
        String quote = sp.getString(EmeraldEdgeWidgetProvider.KEY_CLOCK_QUOTE, "");
        TextView txtQuote = findViewById(R.id.shade_quote);
        if (quote != null && !quote.trim().isEmpty()) {
            txtQuote.setText(quote.trim());
            txtQuote.setVisibility(View.VISIBLE);
        }

        // Tap outside shade -> slide back out
        findViewById(R.id.shade_backdrop).setOnClickListener(v -> closeShade());
        panel.setOnClickListener(v -> {}); // absorb taps inside panel

        // Load apps
        List<String> apps = new ArrayList<>();
        String saved = sp.getString(VerticalDockWidgetProvider.KEY_DOCK_APPS, "");
        if (saved != null && !saved.trim().isEmpty()) {
            for (String p : saved.split(",")) {
                if (!p.trim().isEmpty()) apps.add(p.trim());
            }
        } else {
            apps.addAll(VerticalDockService.getDefaultInstalledPackages(this));
        }

        int iconDp = sp.getInt(VerticalDockWidgetProvider.KEY_DOCK_ICON_DP, 38);
        final int iconPx = dp(iconDp);

        GridView grid = findViewById(R.id.shade_apps_grid);
        grid.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return apps.size(); }
            @Override public Object getItem(int pos) { return apps.get(pos); }
            @Override public long getItemId(int pos) { return pos; }

            @Override
            public View getView(int pos, View convertView, ViewGroup parent) {
                View v = convertView != null ? convertView
                    : LayoutInflater.from(ShadeDrawerActivity.this).inflate(R.layout.shade_grid_item, parent, false);
                ImageView iv = v.findViewById(R.id.shade_item_icon);
                ViewGroup.LayoutParams ilp = iv.getLayoutParams();
                ilp.width = iconPx;
                ilp.height = iconPx;
                iv.setLayoutParams(ilp);

                String pkg = apps.get(pos);
                int customRes = IconRegistry.getDrawableForPackage(pkg);
                if (customRes != 0) {
                    iv.clearColorFilter();
                    iv.setImageResource(customRes);
                } else {
                    try {
                        Drawable d = getPackageManager().getApplicationIcon(pkg);
                        ColorMatrix cm = new ColorMatrix();
                        cm.setSaturation(0f);
                        iv.setColorFilter(new ColorMatrixColorFilter(cm));
                        iv.setImageDrawable(d);
                    } catch (PackageManager.NameNotFoundException e) {
                        iv.setImageResource(R.drawable.ic_launcher);
                    }
                }
                return v;
            }
        });

        grid.setOnItemClickListener((parent, view, pos, id) -> {
            Intent launch = getPackageManager().getLaunchIntentForPackage(apps.get(pos));
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(launch);
            }
            closeShade();
        });

        // Quick Search bar actions
        bindSearch(R.id.shade_search_g, new Intent("android.search.action.GLOBAL_SEARCH"), "com.google.android.googlequicksearchbox");
        bindSearch(R.id.shade_search_mic, new Intent("android.speech.action.WEB_SEARCH"), "com.google.android.googlequicksearchbox");
        bindSearch(R.id.shade_search_gemini, getPackageManager().getLaunchIntentForPackage("com.google.android.apps.bard"), "com.google.android.apps.bard");
        bindSearch(R.id.shade_search_lens, getPackageManager().getLaunchIntentForPackage("com.google.ar.lens"), "com.google.ar.lens");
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
            closeShade();
        });
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onBackPressed() {
        closeShade();
    }

    private void closeShade() {
        finish();
        overridePendingTransition(0, isRight ? R.anim.slide_out_right : R.anim.slide_out_left);
    }
}
