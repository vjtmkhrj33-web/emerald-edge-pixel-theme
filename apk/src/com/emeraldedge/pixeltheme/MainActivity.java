package com.emeraldedge.pixeltheme;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.WallpaperManager;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {

    private static final int REQ_PICK_WALLPAPER = 401;
    private SharedPreferences sp;
    private int currentIconDp = 38;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        sp = getSharedPreferences(VerticalDockWidgetProvider.PREFS, MODE_PRIVATE);

        // Standalone Home Launcher Controls
        findViewById(R.id.btn_set_default_home).setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
            } catch (Exception e) {
                Toast.makeText(this, "Settings → Apps → Default apps → Home app → Emerald Edge Home", Toast.LENGTH_LONG).show();
            }
        });
        findViewById(R.id.btn_launch_home).setOnClickListener(v ->
            startActivity(new Intent(this, EmeraldHomeActivity.class)));

        // Slide-Out Shade Studio
        String[] shadeNames = new String[] { "Frosted Glass", "Obsidian OLED", "Floating Glass Card", "Minimalist Clear" };
        TextView txtShadeStyle = findViewById(R.id.txt_shade_style);
        CheckBox chkShadeRight = findViewById(R.id.chk_shade_right);
        int curStyle = sp.getInt(ShadeDrawerActivity.KEY_SHADE_STYLE, 0);
        txtShadeStyle.setText("Style: " + shadeNames[Math.max(0, Math.min(3, curStyle))]);
        chkShadeRight.setChecked(sp.getBoolean(ShadeDrawerActivity.KEY_SHADE_RIGHT, true));
        chkShadeRight.setOnCheckedChangeListener((btn, isChecked) ->
            sp.edit().putBoolean(ShadeDrawerActivity.KEY_SHADE_RIGHT, isChecked).apply());

        findViewById(R.id.btn_pick_shade_style).setOnClickListener(v ->
            new AlertDialog.Builder(this)
                .setTitle("Choose Shade Style")
                .setItems(shadeNames, (dlg, which) -> {
                    sp.edit().putInt(ShadeDrawerActivity.KEY_SHADE_STYLE, which).apply();
                    txtShadeStyle.setText("Style: " + shadeNames[which]);
                })
                .show());

        findViewById(R.id.btn_preview_shade).setOnClickListener(v -> {
            sp.edit().putBoolean(ShadeDrawerActivity.KEY_SHADE_RIGHT, chkShadeRight.isChecked()).apply();
            startActivity(new Intent(this, ShadeDrawerActivity.class));
        });
        findViewById(R.id.btn_pin_shade_trigger).setOnClickListener(v ->
            pinWidget(ShadeTriggerWidgetProvider.class, "Emerald Shade + Button"));

        // 1-Tap Apply & Pin Hub
        findViewById(R.id.btn_apply_nova_icons).setOnClickListener(v -> applyIconPackInNova());
        findViewById(R.id.btn_pin_dock).setOnClickListener(v -> pinWidget(VerticalDockWidgetProvider.class, "Vertical Dock"));
        findViewById(R.id.btn_pin_search).setOnClickListener(v -> pinWidget(VerticalSearchWidgetProvider.class, "Vertical Search"));
        findViewById(R.id.btn_pin_clock).setOnClickListener(v -> pinWidget(EmeraldEdgeWidgetProvider.class, "Emerald Edge Clock"));

        // Dock Controls
        TextView txtIconSize = findViewById(R.id.txt_icon_size);
        SeekBar seekIconSize = findViewById(R.id.seek_icon_size);
        CheckBox chkDockPill = findViewById(R.id.chk_dock_pill);
        Button btnPickApps = findViewById(R.id.btn_pick_dock_apps);
        Button btnApplyDock = findViewById(R.id.btn_apply_dock);

        currentIconDp = sp.getInt(VerticalDockWidgetProvider.KEY_DOCK_ICON_DP, 38);
        seekIconSize.setProgress(Math.max(0, Math.min(28, currentIconDp - 28)));
        txtIconSize.setText("Dock Icon Size: " + currentIconDp + " dp");
        chkDockPill.setChecked(sp.getBoolean(VerticalDockWidgetProvider.KEY_DOCK_PILL_BG, false));

        seekIconSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                currentIconDp = 28 + progress;
                txtIconSize.setText("Dock Icon Size: " + currentIconDp + " dp");
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        btnPickApps.setOnClickListener(v -> showAppPickerDialog());
        btnApplyDock.setOnClickListener(v -> {
            sp.edit()
                .putInt(VerticalDockWidgetProvider.KEY_DOCK_ICON_DP, currentIconDp)
                .putBoolean(VerticalDockWidgetProvider.KEY_DOCK_PILL_BG, chkDockPill.isChecked())
                .apply();
            VerticalDockWidgetProvider.refreshAll(this);
            Toast.makeText(this, "Vertical Dock saved & applied!", Toast.LENGTH_SHORT).show();
        });

        // Search Bar Controls
        CheckBox chkGemini = findViewById(R.id.chk_search_gemini);
        CheckBox chkPlay = findViewById(R.id.chk_search_play);
        Button btnApplySearch = findViewById(R.id.btn_apply_search);

        chkGemini.setChecked(sp.getBoolean(VerticalSearchWidgetProvider.KEY_SEARCH_SHOW_GEMINI, true));
        chkPlay.setChecked(sp.getBoolean(VerticalSearchWidgetProvider.KEY_SEARCH_SHOW_PLAY, true));

        btnApplySearch.setOnClickListener(v -> {
            sp.edit()
                .putBoolean(VerticalSearchWidgetProvider.KEY_SEARCH_SHOW_GEMINI, chkGemini.isChecked())
                .putBoolean(VerticalSearchWidgetProvider.KEY_SEARCH_SHOW_PLAY, chkPlay.isChecked())
                .apply();
            VerticalSearchWidgetProvider.refreshAll(this);
            Toast.makeText(this, "Vertical Search saved & applied!", Toast.LENGTH_SHORT).show();
        });

        // Clock Quote Controls
        EditText edtQuote = findViewById(R.id.edt_clock_quote);
        edtQuote.setText(sp.getString(EmeraldEdgeWidgetProvider.KEY_CLOCK_QUOTE, ""));
        findViewById(R.id.btn_apply_clock_quote).setOnClickListener(v -> {
            sp.edit()
                .putString(EmeraldEdgeWidgetProvider.KEY_CLOCK_QUOTE, edtQuote.getText().toString().trim())
                .apply();
            EmeraldEdgeWidgetProvider.refreshAll(this);
            Toast.makeText(this, "Clock widget updated!", Toast.LENGTH_SHORT).show();
        });

        // Wallpapers Studio
        findViewById(R.id.btn_pick_custom_wall).setOnClickListener(v -> {
            Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            pick.addCategory(Intent.CATEGORY_OPENABLE);
            pick.setType("image/*");
            startActivityForResult(pick, REQ_PICK_WALLPAPER);
        });
        findViewById(R.id.btn_apply_home).setOnClickListener(v ->
            applyPresetWallpaper(WallpaperManager.FLAG_SYSTEM, false));
        findViewById(R.id.btn_apply_both).setOnClickListener(v ->
            applyPresetWallpaper(WallpaperManager.FLAG_SYSTEM | WallpaperManager.FLAG_LOCK, true));
        findViewById(R.id.btn_apply_oled).setOnClickListener(v -> {
            sp.edit().putInt(EmeraldLiveWallpaperService.KEY_LIVE_WALL_MODE, 1).apply();
            applyOledBlack();
        });

        // Live Theme Effect Buffet Controls
        String[] effectNames = new String[] { "Rain", "Snow", "Water Drops", "Emerald Fireflies", "Digital Pulse", "OLED Starfield" };
        TextView txtLiveEffect = findViewById(R.id.txt_live_effect);
        int curEffect = sp.getInt(EmeraldLiveWallpaperService.KEY_LIVE_EFFECT, 0);
        txtLiveEffect.setText("Live Theme Effect: " + effectNames[Math.max(0, Math.min(5, curEffect))]);

        findViewById(R.id.btn_pick_live_effect).setOnClickListener(v ->
            new AlertDialog.Builder(this)
                .setTitle("Live Theme Buffet")
                .setItems(effectNames, (dlg, which) -> {
                    sp.edit().putInt(EmeraldLiveWallpaperService.KEY_LIVE_EFFECT, which).apply();
                    txtLiveEffect.setText("Live Theme Effect: " + effectNames[which]);
                    Toast.makeText(this, "Live effect set to " + effectNames[which], Toast.LENGTH_SHORT).show();
                })
                .show());

        CheckBox chkBokeh = findViewById(R.id.chk_live_bokeh);
        chkBokeh.setChecked(sp.getBoolean(EmeraldLiveWallpaperService.KEY_LIVE_BOKEH, true));
        chkBokeh.setOnCheckedChangeListener((b, c) -> sp.edit().putBoolean(EmeraldLiveWallpaperService.KEY_LIVE_BOKEH, c).apply());

        findViewById(R.id.btn_set_live_rain).setOnClickListener(v -> {
            try {
                Intent intent = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
                intent.putExtra(
                    WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    new ComponentName(this, EmeraldLiveWallpaperService.class)
                );
                startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(this, "Open Wallpaper & style → Live wallpapers → Emerald Edge Live Rain", Toast.LENGTH_LONG).show();
            }
        });

        // Ecosystem Launchers
        findViewById(R.id.btn_open_muviz).setOnClickListener(v -> launchByKeyword("muviz", "Muviz Edge"));
        findViewById(R.id.btn_open_onestyle).setOnClickListener(v -> launchByKeyword("onestyle", "OneStyle Widgets"));
        findViewById(R.id.btn_open_nova).setOnClickListener(v -> {
            Intent launch = getPackageManager().getLaunchIntentForPackage("com.teslacoilsw.launcher");
            if (launch != null) startActivity(launch);
            else Toast.makeText(this, "Nova Launcher not found", Toast.LENGTH_SHORT).show();
        });
    }

    private void applyIconPackInNova() {
        try {
            Intent intent = new Intent("com.teslacoilsw.launcher.APPLY_ICON_THEME");
            intent.setPackage("com.teslacoilsw.launcher");
            intent.putExtra("com.teslacoilsw.launcher.extra.ICON_THEME_PACKAGE", getPackageName());
            intent.putExtra("com.teslacoilsw.launcher.extra.ICON_THEME_TYPE", "GO");
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Open Nova Settings → Look & feel → Icon style → Emerald Edge", Toast.LENGTH_LONG).show();
            Intent launch = getPackageManager().getLaunchIntentForPackage("com.teslacoilsw.launcher");
            if (launch != null) startActivity(launch);
        }
    }

    private void pinWidget(Class<?> providerClass, String label) {
        try {
            AppWidgetManager mgr = AppWidgetManager.getInstance(this);
            ComponentName provider = new ComponentName(this, providerClass);
            if (mgr.isRequestPinAppWidgetSupported()) {
                boolean ok = mgr.requestPinAppWidget(provider, null, null);
                if (!ok) {
                    Toast.makeText(this, "Long-press Nova home → Widgets → " + label, Toast.LENGTH_LONG).show();
                }
            } else {
                Toast.makeText(this, "Long-press Nova home → Widgets → " + label, Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Long-press Nova home → Widgets → " + label, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_WALLPAPER && resultCode == RESULT_OK && data != null && data.getData() != null) {
            final Uri uri = data.getData();
            String[] choices = new String[] {
                "Home Screen Only (Keep Muviz Lock/AOD)",
                "Lock Screen Only",
                "Both Home & Lock Screen"
            };
            new AlertDialog.Builder(this)
                .setTitle("Apply Custom Wallpaper")
                .setItems(choices, (dlg, which) -> {
                    int flags = which == 0 ? WallpaperManager.FLAG_SYSTEM
                        : (which == 1 ? WallpaperManager.FLAG_LOCK
                        : (WallpaperManager.FLAG_SYSTEM | WallpaperManager.FLAG_LOCK));
                    applyCustomUriWallpaper(uri, flags);
                })
                .show();
        }
    }

    private void applyCustomUriWallpaper(Uri uri, int flags) {
        new Thread(() -> {
            try {
                BitmapFactory.Options bounds = new BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                try (InputStream s1 = getContentResolver().openInputStream(uri)) {
                    BitmapFactory.decodeStream(s1, null, bounds);
                }
                int sample = 1;
                while (bounds.outWidth / sample > 2688 || bounds.outHeight / sample > 4096) {
                    sample *= 2;
                }
                BitmapFactory.Options opts = new BitmapFactory.Options();
                opts.inSampleSize = sample;
                Bitmap bmp;
                try (InputStream s2 = getContentResolver().openInputStream(uri)) {
                    bmp = BitmapFactory.decodeStream(s2, null, opts);
                }
                if (bmp == null) throw new IllegalStateException("Could not decode image");
                try (java.io.FileOutputStream fos = new java.io.FileOutputStream(new java.io.File(getFilesDir(), "live_custom_wall.jpg"))) {
                    bmp.compress(Bitmap.CompressFormat.JPEG, 92, fos);
                }
                sp.edit().putInt(EmeraldLiveWallpaperService.KEY_LIVE_WALL_MODE, 2).apply();
                WallpaperManager wm = WallpaperManager.getInstance(getApplicationContext());
                boolean liveActive = isOurLiveWallpaperActive(wm);
                if (liveActive && (flags & WallpaperManager.FLAG_SYSTEM) != 0) {
                    int lockOnly = flags & ~WallpaperManager.FLAG_SYSTEM;
                    if (lockOnly != 0) wm.setBitmap(bmp, null, true, lockOnly);
                } else {
                    wm.setBitmap(bmp, null, true, flags);
                }
                bmp.recycle();
                runOnUiThread(() -> Toast.makeText(this, liveActive ? "Live wallpaper background updated!" : "Custom wallpaper applied!", Toast.LENGTH_SHORT).show());
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private boolean isOurLiveWallpaperActive(WallpaperManager wm) {
        try {
            return wm.getWallpaperInfo() != null &&
                getPackageName().equals(wm.getWallpaperInfo().getPackageName());
        } catch (Exception e) {
            return false;
        }
    }

    private void applyOledBlack() {
        new Thread(() -> {
            try {
                WallpaperManager wm = WallpaperManager.getInstance(getApplicationContext());
                if (isOurLiveWallpaperActive(wm)) {
                    runOnUiThread(() -> Toast.makeText(this, "Live theme updated to Pure OLED Black!", Toast.LENGTH_SHORT).show());
                    return;
                }
                Bitmap oled = Bitmap.createBitmap(512, 1024, Bitmap.Config.ARGB_8888);
                oled.eraseColor(Color.BLACK);
                wm.setBitmap(oled, null, true, WallpaperManager.FLAG_SYSTEM);
                oled.recycle();
                runOnUiThread(() -> Toast.makeText(this, "Pure OLED Black applied to Home!", Toast.LENGTH_SHORT).show());
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void launchByKeyword(String keyword, String displayName) {
        PackageManager pm = getPackageManager();
        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo ri : pm.queryIntentActivities(mainIntent, 0)) {
            String pkg = ri.activityInfo.packageName.toLowerCase();
            String label = ri.loadLabel(pm).toString().toLowerCase();
            if (pkg.contains(keyword) || label.contains(keyword)) {
                Intent launch = pm.getLaunchIntentForPackage(ri.activityInfo.packageName);
                if (launch != null) {
                    startActivity(launch);
                    return;
                }
            }
        }
        Toast.makeText(this, displayName + " not found", Toast.LENGTH_SHORT).show();
    }

    private List<String> getCurrentDockPackages() {
        List<String> list = new ArrayList<>();
        String saved = sp.getString(VerticalDockWidgetProvider.KEY_DOCK_APPS, "");
        if (saved != null && !saved.trim().isEmpty()) {
            for (String p : saved.split(",")) {
                if (!p.trim().isEmpty()) list.add(p.trim());
            }
        } else {
            list.addAll(VerticalDockService.getDefaultInstalledPackages(this));
        }
        return list;
    }

    private void saveDockPackages(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (String p : list) {
            if (sb.length() > 0) sb.append(",");
            sb.append(p);
        }
        sp.edit().putString(VerticalDockWidgetProvider.KEY_DOCK_APPS, sb.toString()).apply();
        VerticalDockWidgetProvider.refreshAll(this);
    }

    private String getAppLabel(String pkg) {
        try {
            PackageManager pm = getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) {
            return pkg;
        }
    }

    private void showAppPickerDialog() {
        final List<String> current = getCurrentDockPackages();
        String[] items = new String[current.size()];
        for (int i = 0; i < current.size(); i++) {
            items[i] = (i + 1) + ". " + getAppLabel(current.get(i));
        }

        new AlertDialog.Builder(this)
            .setTitle("Dock Apps (Tap to Edit / Remove)")
            .setItems(items, (dlg, index) -> {
                String pkg = current.get(index);
                String[] actions = new String[] { "Move Up", "Move Down", "Remove from Dock" };
                new AlertDialog.Builder(this)
                    .setTitle(getAppLabel(pkg))
                    .setItems(actions, (d2, act) -> {
                        if (act == 0 && index > 0) {
                            Collections.swap(current, index, index - 1);
                            saveDockPackages(current);
                        } else if (act == 1 && index < current.size() - 1) {
                            Collections.swap(current, index, index + 1);
                            saveDockPackages(current);
                        } else if (act == 2) {
                            current.remove(index);
                            saveDockPackages(current);
                        }
                        showAppPickerDialog();
                    })
                    .show();
            })
            .setPositiveButton("+ Add App", (dlg, w) -> showAddAppDialog(current))
            .setNegativeButton("Done", null)
            .show();
    }

    private void showAddAppDialog(final List<String> current) {
        PackageManager pm = getPackageManager();
        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved = pm.queryIntentActivities(mainIntent, 0);

        List<String> labels = new ArrayList<>();
        List<String> pkgs = new ArrayList<>();
        Set<String> seen = new HashSet<>(current);

        Collections.sort(resolved, (a, b) ->
            a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString()));

        for (ResolveInfo ri : resolved) {
            String pkg = ri.activityInfo.packageName;
            if (!seen.add(pkg)) continue;
            pkgs.add(pkg);
            labels.add(ri.loadLabel(pm).toString());
        }

        new AlertDialog.Builder(this)
            .setTitle("Add App to Vertical Dock")
            .setItems(labels.toArray(new String[0]), (dlg, which) -> {
                current.add(pkgs.get(which));
                saveDockPackages(current);
                Toast.makeText(this, "Added " + labels.get(which), Toast.LENGTH_SHORT).show();
                showAppPickerDialog();
            })
            .setNegativeButton("Back", (dlg, w) -> showAppPickerDialog())
            .show();
    }

    private void applyPresetWallpaper(int flags, boolean separateLock) {
        new Thread(() -> {
            try {
                WallpaperManager wm = WallpaperManager.getInstance(getApplicationContext());
                if ((flags & WallpaperManager.FLAG_SYSTEM) != 0) {
                    sp.edit().putInt(EmeraldLiveWallpaperService.KEY_LIVE_WALL_MODE, 0).apply();
                    if (!isOurLiveWallpaperActive(wm)) {
                        wm.setResource(R.drawable.wall_home, WallpaperManager.FLAG_SYSTEM);
                    }
                }
                if ((flags & WallpaperManager.FLAG_LOCK) != 0) {
                    int resId = separateLock ? R.drawable.wall_lock : R.drawable.wall_home;
                    wm.setResource(resId, WallpaperManager.FLAG_LOCK);
                }
                runOnUiThread(() -> Toast.makeText(this, "Emerald Edge wallpaper applied!", Toast.LENGTH_SHORT).show());
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }
}
