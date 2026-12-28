package com.emeraldedge.pixeltheme;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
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
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {

    private static final int REQ_PICK_WALLPAPER = 401;
    private SharedPreferences sp;

    private final String[] effectNames = { "Rain", "Snow", "Water Drops", "Emerald Fireflies", "Digital Pulse", "OLED Starfield", "Off (Static)" };
    private final String[] accentNames = { "Warm Amber (Video)", "Steel Blue (Video)", "Pure White", "Emerald Mint", "Coral" };
    private final String[] dockModes = { "Tap-to-Slide Shade", "Bottom Glass Dock", "Right Vertical Rail", "Hidden" };
    private final String[] shadeNames = { "Frosted Glass", "Obsidian OLED", "Floating Glass Card", "Minimalist Clear" };
    private final String[] gestureActions = { "Toggle Shade", "Open App Drawer", "Global Search", "Notifications", "Open Studio", "None", "Lock Screen" };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        sp = PrefsManager.sp(this);

        setupTabs();
        setupLookTab();
        setupLayoutTab();
        setupWidgetsTab();
        setupGesturesTab();

        findViewById(R.id.btn_set_default_home).setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
            } catch (Exception e) {
                Toast.makeText(this, "Settings → Apps → Default apps → Home app → Emerald OS", Toast.LENGTH_LONG).show();
            }
        });

        findViewById(R.id.btn_apply_home).setOnClickListener(v -> {
            EditText edtQuote = findViewById(R.id.edt_quote_text);
            sp.edit().putString(PrefsManager.KEY_QUOTE_TEXT, edtQuote.getText().toString().trim()).apply();
            startActivity(new Intent(this, EmeraldHomeActivity.class));
        });
    }

    private void setupTabs() {
        final Button[] tabs = {
            findViewById(R.id.tab_look),
            findViewById(R.id.tab_layout),
            findViewById(R.id.tab_widgets),
            findViewById(R.id.tab_gestures),
        };
        final View[] panes = {
            findViewById(R.id.pane_look),
            findViewById(R.id.pane_layout),
            findViewById(R.id.pane_widgets),
            findViewById(R.id.pane_gestures),
        };
        for (int i = 0; i < tabs.length; i++) {
            final int idx = i;
            tabs[i].setOnClickListener(v -> {
                for (int j = 0; j < tabs.length; j++) {
                    boolean active = (j == idx);
                    panes[j].setVisibility(active ? View.VISIBLE : View.GONE);
                    tabs[j].setBackgroundResource(active ? R.drawable.btn_mint_bg : R.drawable.btn_outline_bg);
                    tabs[j].setTextColor(active ? Color.parseColor("#064E3B") : Color.parseColor("#D1D5DB"));
                }
            });
        }
    }

    private void setupLookTab() {
        TextView txtEffect = findViewById(R.id.txt_live_effect);
        int curEf = Math.max(0, Math.min(effectNames.length - 1, sp.getInt(PrefsManager.KEY_LIVE_EFFECT, 0)));
        txtEffect.setText("Live Effect: " + effectNames[curEf]);
        findViewById(R.id.btn_pick_live_effect).setOnClickListener(v ->
            new AlertDialog.Builder(this)
                .setTitle("Live FX Buffet")
                .setItems(effectNames, (d, w) -> {
                    sp.edit().putInt(PrefsManager.KEY_LIVE_EFFECT, w).apply();
                    txtEffect.setText("Live Effect: " + effectNames[w]);
                })
                .show());

        CheckBox chkBokeh = findViewById(R.id.chk_live_bokeh);
        chkBokeh.setChecked(sp.getBoolean(PrefsManager.KEY_LIVE_BOKEH, true));
        chkBokeh.setOnCheckedChangeListener((b, c) -> sp.edit().putBoolean(PrefsManager.KEY_LIVE_BOKEH, c).apply());

        TextView txtAccent = findViewById(R.id.txt_accent);
        int curAcc = Math.max(0, Math.min(accentNames.length - 1, sp.getInt(PrefsManager.KEY_ACCENT_INDEX, 0)));
        txtAccent.setText("Accent Color: " + accentNames[curAcc]);
        findViewById(R.id.btn_pick_accent).setOnClickListener(v ->
            new AlertDialog.Builder(this)
                .setTitle("Accent Color")
                .setItems(accentNames, (d, w) -> {
                    sp.edit().putInt(PrefsManager.KEY_ACCENT_INDEX, w).apply();
                    txtAccent.setText("Accent Color: " + accentNames[w]);
                })
                .show());

        final CheckBox chkApplyLock = findViewById(R.id.chk_wall_apply_lock);
        findViewById(R.id.btn_pick_custom_wall).setOnClickListener(v -> {
            Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            pick.addCategory(Intent.CATEGORY_OPENABLE);
            pick.setType("image/*");
            startActivityForResult(pick, REQ_PICK_WALLPAPER);
        });
        findViewById(R.id.card_wall_superman).setOnClickListener(v -> {
            sp.edit().putInt(PrefsManager.KEY_WALL_MODE, 0).apply();
            if (chkApplyLock.isChecked()) applyLockResource(R.drawable.wall_home);
            Toast.makeText(this, "Wallpaper: Dark Superman", Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.card_wall_fern).setOnClickListener(v -> {
            sp.edit().putInt(PrefsManager.KEY_WALL_MODE, 3).apply();
            if (chkApplyLock.isChecked()) applyLockResource(R.drawable.wall_fern);
            Toast.makeText(this, "Wallpaper: Emerald Fern", Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.btn_wall_oled).setOnClickListener(v -> {
            sp.edit().putInt(PrefsManager.KEY_WALL_MODE, 1).apply();
            Toast.makeText(this, "Wallpaper: Pure OLED Black", Toast.LENGTH_SHORT).show();
        });
    }

    private void setupLayoutTab() {
        TextView txtDock = findViewById(R.id.txt_dock_mode);
        int curDock = Math.max(0, Math.min(dockModes.length - 1, sp.getInt(PrefsManager.KEY_DOCK_MODE, 0)));
        txtDock.setText("Dock Mode: " + dockModes[curDock]);
        findViewById(R.id.btn_pick_dock_mode).setOnClickListener(v ->
            new AlertDialog.Builder(this)
                .setTitle("Choose Dock Mode")
                .setItems(dockModes, (d, w) -> {
                    sp.edit().putInt(PrefsManager.KEY_DOCK_MODE, w).apply();
                    txtDock.setText("Dock Mode: " + dockModes[w]);
                })
                .show());

        TextView txtShade = findViewById(R.id.txt_shade_style);
        int curShade = Math.max(0, Math.min(shadeNames.length - 1, sp.getInt(PrefsManager.KEY_SHADE_STYLE, 0)));
        txtShade.setText("Shade Style: " + shadeNames[curShade]);
        findViewById(R.id.btn_pick_shade_style).setOnClickListener(v ->
            new AlertDialog.Builder(this)
                .setTitle("Shade Glass Style")
                .setItems(shadeNames, (d, w) -> {
                    sp.edit().putInt(PrefsManager.KEY_SHADE_STYLE, w).apply();
                    txtShade.setText("Shade Style: " + shadeNames[w]);
                })
                .show());

        CheckBox chkRight = findViewById(R.id.chk_shade_right);
        chkRight.setChecked(sp.getBoolean(PrefsManager.KEY_SHADE_RIGHT, true));
        chkRight.setOnCheckedChangeListener((b, c) -> sp.edit().putBoolean(PrefsManager.KEY_SHADE_RIGHT, c).apply());

        CheckBox chkLabels = findViewById(R.id.chk_show_labels);
        chkLabels.setChecked(sp.getBoolean(PrefsManager.KEY_SHOW_LABELS, true));
        chkLabels.setOnCheckedChangeListener((b, c) -> sp.edit().putBoolean(PrefsManager.KEY_SHOW_LABELS, c).apply());

        TextView txtSz = findViewById(R.id.txt_icon_size);
        SeekBar seekSz = findViewById(R.id.seek_icon_size);
        int dp = sp.getInt(PrefsManager.KEY_ICON_DP, 38);
        seekSz.setProgress(Math.max(0, Math.min(28, dp - 28)));
        txtSz.setText("Deck Icon Size: " + dp + " dp");
        seekSz.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                int v = 28 + progress;
                txtSz.setText("Deck Icon Size: " + v + " dp");
                sp.edit().putInt(PrefsManager.KEY_ICON_DP, v).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        TextView txtDrwSz = findViewById(R.id.txt_drawer_icon_size);
        SeekBar seekDrwSz = findViewById(R.id.seek_drawer_icon_size);
        int drwDp = sp.getInt(PrefsManager.KEY_DRAWER_ICON_DP, 32);
        seekDrwSz.setProgress(Math.max(0, Math.min(28, drwDp - 24)));
        txtDrwSz.setText("App Drawer Icon Size: " + drwDp + " dp");
        seekDrwSz.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                int v = 24 + progress;
                txtDrwSz.setText("App Drawer Icon Size: " + v + " dp");
                sp.edit().putInt(PrefsManager.KEY_DRAWER_ICON_DP, v).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        findViewById(R.id.btn_manage_dock_apps).setOnClickListener(v -> showAppManagerDialog());
    }

    private void setupWidgetsTab() {
        bindCheck(R.id.chk_w_clock, PrefsManager.KEY_W_CLOCK, true);
        bindCheck(R.id.chk_w_clock_stacked, PrefsManager.KEY_W_CLOCK_STACKED, false);
        bindCheck(R.id.chk_w_battery, PrefsManager.KEY_W_BATTERY, true);
        bindCheck(R.id.chk_w_search, PrefsManager.KEY_W_SEARCH, true);
        bindCheck(R.id.chk_search_gemini, PrefsManager.KEY_SEARCH_GEMINI, true);
        bindCheck(R.id.chk_search_play, PrefsManager.KEY_SEARCH_PLAY, true);
        bindCheck(R.id.chk_w_quote, PrefsManager.KEY_W_QUOTE, false);

        final String[] posNames = { "Bottom", "Top Under-Clock", "Vertical Left", "Vertical Right" };
        final Button btnPos = findViewById(R.id.btn_search_pos);
        int curPos = Math.max(0, Math.min(3, sp.getInt(PrefsManager.KEY_SEARCH_POS, 0)));
        btnPos.setText("Pos: " + posNames[curPos]);
        btnPos.setOnClickListener(v -> new AlertDialog.Builder(this)
            .setTitle("Search Bar Position")
            .setItems(posNames, (d, w) -> {
                sp.edit().putInt(PrefsManager.KEY_SEARCH_POS, w).apply();
                btnPos.setText("Pos: " + posNames[w]);
            }).show());

        final String[] styleNames = { "Frosted Glass", "OLED Black", "Accent Outline" };
        final Button btnStyle = findViewById(R.id.btn_search_style);
        int curStyle = Math.max(0, Math.min(2, sp.getInt(PrefsManager.KEY_SEARCH_STYLE, 0)));
        btnStyle.setText("Style: " + styleNames[curStyle]);
        btnStyle.setOnClickListener(v -> new AlertDialog.Builder(this)
            .setTitle("Search Bar Style")
            .setItems(styleNames, (d, w) -> {
                sp.edit().putInt(PrefsManager.KEY_SEARCH_STYLE, w).apply();
                btnStyle.setText("Style: " + styleNames[w]);
            }).show());

        EditText edtQuote = findViewById(R.id.edt_quote_text);
        edtQuote.setText(sp.getString(PrefsManager.KEY_QUOTE_TEXT, ""));
    }

    private void bindCheck(int viewId, final String key, boolean def) {
        CheckBox cb = findViewById(viewId);
        cb.setChecked(sp.getBoolean(key, def));
        cb.setOnCheckedChangeListener((b, c) -> sp.edit().putBoolean(key, c).apply());
    }

    private void setupGesturesTab() {
        bindGestureBtn(R.id.btn_g_tap, "Single Tap", PrefsManager.KEY_G_TAP, 0);
        bindGestureBtn(R.id.btn_g_double, "Double Tap", PrefsManager.KEY_G_DOUBLE_TAP, 6);
        bindGestureBtn(R.id.btn_g_up, "Swipe Up", PrefsManager.KEY_G_SWIPE_UP, 1);
        bindGestureBtn(R.id.btn_g_down, "Swipe Down", PrefsManager.KEY_G_SWIPE_DOWN, 3);
        bindGestureBtn(R.id.btn_g_left, "Swipe Left", PrefsManager.KEY_G_SWIPE_LEFT, 0);
        bindGestureBtn(R.id.btn_g_right, "Swipe Right", PrefsManager.KEY_G_SWIPE_RIGHT, 0);
        bindGestureBtn(R.id.btn_g_long, "Long Press", PrefsManager.KEY_G_LONG_PRESS, 4);

        findViewById(R.id.btn_export_backup).setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("EmeraldOS_Backup", PrefsManager.exportJson(this)));
            Toast.makeText(this, "Setup JSON copied to clipboard!", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btn_import_backup).setOnClickListener(v -> {
            final EditText input = new EditText(this);
            input.setHint("Paste Emerald OS backup JSON...");
            new AlertDialog.Builder(this)
                .setTitle("Restore Backup")
                .setView(input)
                .setPositiveButton("Restore", (d, w) -> {
                    if (PrefsManager.importJson(this, input.getText().toString())) {
                        Toast.makeText(this, "Backup restored! Reopening Studio...", Toast.LENGTH_SHORT).show();
                        recreate();
                    } else {
                        Toast.makeText(this, "Invalid JSON backup", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
        });
    }

    private void bindGestureBtn(int btnId, final String label, final String key, int def) {
        final Button btn = findViewById(btnId);
        int cur = Math.max(0, Math.min(gestureActions.length - 1, sp.getInt(key, def)));
        btn.setText(label + ": " + gestureActions[cur]);
        btn.setOnClickListener(v ->
            new AlertDialog.Builder(this)
                .setTitle(label + " Action")
                .setItems(gestureActions, (d, w) -> {
                    sp.edit().putInt(key, w).apply();
                    btn.setText(label + ": " + gestureActions[w]);
                })
                .show());
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_WALLPAPER && resultCode == RESULT_OK && data != null && data.getData() != null) {
            final Uri uri = data.getData();
            new Thread(() -> {
                try {
                    BitmapFactory.Options bounds = new BitmapFactory.Options();
                    bounds.inJustDecodeBounds = true;
                    try (InputStream s1 = getContentResolver().openInputStream(uri)) {
                        BitmapFactory.decodeStream(s1, null, bounds);
                    }
                    int sample = 1;
                    while (bounds.outWidth / sample > 2688 || bounds.outHeight / sample > 4096) sample *= 2;
                    BitmapFactory.Options opts = new BitmapFactory.Options();
                    opts.inSampleSize = sample;
                    Bitmap bmp;
                    try (InputStream s2 = getContentResolver().openInputStream(uri)) {
                        bmp = BitmapFactory.decodeStream(s2, null, opts);
                    }
                    if (bmp != null) {
                        try (FileOutputStream fos = new FileOutputStream(new File(getFilesDir(), "live_custom_wall.jpg"))) {
                            bmp.compress(Bitmap.CompressFormat.JPEG, 92, fos);
                        }
                        CheckBox chkLock = findViewById(R.id.chk_wall_apply_lock);
                        if (chkLock != null && chkLock.isChecked()) {
                            android.app.WallpaperManager.getInstance(getApplicationContext())
                                .setBitmap(bmp, null, true, android.app.WallpaperManager.FLAG_LOCK);
                        }
                        bmp.recycle();
                        sp.edit().putInt(PrefsManager.KEY_WALL_MODE, 2).apply();
                        runOnUiThread(() -> Toast.makeText(this, "Custom wallpaper saved (Live FX active!)", Toast.LENGTH_SHORT).show());
                    }
                } catch (Exception e) {
                    runOnUiThread(() -> Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
                }
            }).start();
        }
    }

    private void applyLockResource(final int resId) {
        new Thread(() -> {
            try {
                android.app.WallpaperManager.getInstance(getApplicationContext())
                    .setResource(resId, android.app.WallpaperManager.FLAG_LOCK);
            } catch (Exception ignored) {}
        }).start();
    }

    private String getAppLabel(String pkg) {
        try {
            PackageManager pm = getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) {
            return pkg;
        }
    }

    private void showAppManagerDialog() {
        final List<String> current = PrefsManager.getDockApps(this);
        String[] items = new String[current.size()];
        for (int i = 0; i < current.size(); i++) items[i] = (i + 1) + ". " + getAppLabel(current.get(i));

        new AlertDialog.Builder(this)
            .setTitle("Essential Apps (Tap to Edit / Remove)")
            .setItems(items, (dlg, index) -> {
                String pkg = current.get(index);
                String[] actions = { "Move Up", "Move Down", "Remove" };
                new AlertDialog.Builder(this)
                    .setTitle(getAppLabel(pkg))
                    .setItems(actions, (d2, act) -> {
                        if (act == 0 && index > 0) Collections.swap(current, index, index - 1);
                        else if (act == 1 && index < current.size() - 1) Collections.swap(current, index, index + 1);
                        else if (act == 2) current.remove(index);
                        PrefsManager.saveDockApps(this, current);
                        showAppManagerDialog();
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
        Collections.sort(resolved, (a, b) -> a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString()));

        List<String> labels = new ArrayList<>();
        List<String> pkgs = new ArrayList<>();
        Set<String> seen = new HashSet<>(current);
        for (ResolveInfo ri : resolved) {
            String pkg = ri.activityInfo.packageName;
            if (!seen.add(pkg)) continue;
            pkgs.add(pkg);
            labels.add(ri.loadLabel(pm).toString());
        }
        new AlertDialog.Builder(this)
            .setTitle("Add App")
            .setItems(labels.toArray(new String[0]), (dlg, which) -> {
                current.add(pkgs.get(which));
                PrefsManager.saveDockApps(this, current);
                showAppManagerDialog();
            })
            .setNegativeButton("Back", (dlg, w) -> showAppManagerDialog())
            .show();
    }
}
