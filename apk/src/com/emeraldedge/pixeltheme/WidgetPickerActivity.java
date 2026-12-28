package com.emeraldedge.pixeltheme;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class WidgetPickerActivity extends Activity {

    private static final int REQ_BIND_WIDGET = 910;
    private int appWidgetId = -1;
    private AppWidgetManager mgr;
    private final List<WidgetEntry> allWidgets = new ArrayList<>();
    private final List<WidgetEntry> filtered = new ArrayList<>();
    private BaseAdapter adapter;

    private static class WidgetEntry {
        final AppWidgetProviderInfo info;
        final String appName;
        final String widgetLabel;
        final String sizeLabel;
        WidgetEntry(AppWidgetProviderInfo info, String appName, String widgetLabel, String sizeLabel) {
            this.info = info;
            this.appName = appName;
            this.widgetLabel = widgetLabel;
            this.sizeLabel = sizeLabel;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_widget_picker);

        appWidgetId = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1);
        mgr = AppWidgetManager.getInstance(this);

        final PackageManager pm = getPackageManager();
        for (AppWidgetProviderInfo info : mgr.getInstalledProviders()) {
            String pkg = info.provider.getPackageName();
            String appName = pkg;
            try {
                appName = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
            } catch (Exception ignored) {}
            String wLabel = info.loadLabel(pm);
            int cols = Math.max(1, Math.round((info.minWidth + 30) / 70f));
            int rows = Math.max(1, Math.round((info.minHeight + 30) / 70f));
            allWidgets.add(new WidgetEntry(info, appName, wLabel != null ? wLabel : appName, cols + "×" + rows));
        }

        Collections.sort(allWidgets, (a, b) -> a.appName.compareToIgnoreCase(b.appName));
        filtered.addAll(allWidgets);

        ListView list = findViewById(R.id.widget_gallery_list);
        adapter = new BaseAdapter() {
            @Override public int getCount() { return filtered.size(); }
            @Override public Object getItem(int pos) { return filtered.get(pos); }
            @Override public long getItemId(int pos) { return pos; }
            @Override
            public View getView(int pos, View cv, ViewGroup parent) {
                View v = cv != null ? cv
                    : LayoutInflater.from(WidgetPickerActivity.this).inflate(R.layout.widget_gallery_card, parent, false);
                WidgetEntry item = filtered.get(pos);
                ((TextView) v.findViewById(R.id.wg_app_name)).setText(item.appName);
                ((TextView) v.findViewById(R.id.wg_size)).setText(item.sizeLabel);
                ((TextView) v.findViewById(R.id.wg_label)).setText(item.widgetLabel);

                ImageView appIc = v.findViewById(R.id.wg_app_icon);
                try {
                    appIc.setImageDrawable(pm.getApplicationIcon(item.info.provider.getPackageName()));
                } catch (Exception e) {
                    appIc.setImageResource(R.drawable.ic_launcher);
                }

                ImageView prev = v.findViewById(R.id.wg_preview);
                Drawable d = item.info.loadPreviewImage(WidgetPickerActivity.this, 0);
                if (d == null) d = item.info.loadIcon(WidgetPickerActivity.this, 0);
                prev.setImageDrawable(d);
                return v;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener((p, v, pos, id) -> selectWidget(filtered.get(pos).info));

        ((EditText) findViewById(R.id.widget_search_input)).addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                String q = s.toString().trim().toLowerCase();
                filtered.clear();
                for (WidgetEntry we : allWidgets) {
                    if (q.isEmpty() || we.appName.toLowerCase().contains(q) || we.widgetLabel.toLowerCase().contains(q)) {
                        filtered.add(we);
                    }
                }
                adapter.notifyDataSetChanged();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void selectWidget(AppWidgetProviderInfo info) {
        if (appWidgetId == -1) {
            setResult(RESULT_CANCELED);
            finish();
            return;
        }
        boolean allowed = mgr.bindAppWidgetIdIfAllowed(appWidgetId, info.provider);
        if (allowed) {
            Intent res = new Intent();
            res.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
            setResult(RESULT_OK, res);
            finish();
        } else {
            Intent bind = new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND);
            bind.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
            bind.putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider);
            startActivityForResult(bind, REQ_BIND_WIDGET);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_BIND_WIDGET) {
            if (resultCode == RESULT_OK) {
                Intent res = new Intent();
                res.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
                setResult(RESULT_OK, res);
            } else {
                Intent res = new Intent();
                res.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
                setResult(RESULT_CANCELED, res);
            }
            finish();
        }
    }

    @Override
    public void onBackPressed() {
        Intent res = new Intent();
        res.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        setResult(RESULT_CANCELED, res);
        super.onBackPressed();
    }
}
