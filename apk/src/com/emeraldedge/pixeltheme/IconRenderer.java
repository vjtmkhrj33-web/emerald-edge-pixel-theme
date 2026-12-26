package com.emeraldedge.pixeltheme;

import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.LruCache;
import android.widget.ImageView;

public final class IconRenderer {

    private static final LruCache<String, Bitmap> CACHE = new LruCache<>(128);

    public static void bindIcon(Context ctx, PackageManager pm, ImageView iv, String pkg, String label) {
        int customRes = IconRegistry.getDrawableForPackage(pkg);
        if (customRes != 0) {
            iv.clearColorFilter();
            iv.setImageResource(customRes);
            return;
        }

        // Dynamic adaptive Lines-style icon for any unmapped or newly installed app
        Bitmap cached = CACHE.get(pkg);
        if (cached != null && !cached.isRecycled()) {
            iv.clearColorFilter();
            iv.setImageBitmap(cached);
            return;
        }

        Bitmap bmp = generateAdaptiveLinesIcon(label, PrefsManager.getAccentColor(ctx));
        CACHE.put(pkg, bmp);
        iv.clearColorFilter();
        iv.setImageBitmap(bmp);
    }

    public static void clearCache() {
        CACHE.evictAll();
    }

    private static Bitmap generateAdaptiveLinesIcon(String label, int accentColor) {
        int S = 192;
        Bitmap bmp = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        // Thin minimalist rounded-square outline matching our Lines pack
        Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(6f);
        strokePaint.setColor(Color.parseColor("#F5FAF7"));
        c.drawRoundRect(new RectF(40, 40, S - 40, S - 40), 26f, 26f, strokePaint);

        // Subtle accent corner dot
        Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setColor(accentColor);
        c.drawCircle(S - 54, 54, 5.5f, dotPaint);

        // Crisp 1-2 letter monogram from app label
        String mono = extractMonogram(label);
        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.parseColor("#F5FAF7"));
        textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        textPaint.setTextSize(mono.length() == 1 ? 58f : 44f);
        textPaint.setTextAlign(Paint.Align.CENTER);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float cy = (S / 2f) - (fm.ascent + fm.descent) / 2f;
        c.drawText(mono, S / 2f, cy, textPaint);

        return bmp;
    }

    private static String extractMonogram(String label) {
        if (label == null || label.trim().isEmpty()) return "?";
        String[] parts = label.trim().split("\\s+");
        if (parts.length >= 2 && !parts[0].isEmpty() && !parts[1].isEmpty()) {
            return ("" + Character.toUpperCase(parts[0].charAt(0)) + Character.toUpperCase(parts[1].charAt(0)));
        }
        String clean = label.trim().replaceAll("[^A-Za-z0-9]", "");
        if (clean.length() >= 2) return clean.substring(0, 2).toUpperCase();
        if (clean.length() == 1) return clean.toUpperCase();
        return label.substring(0, 1).toUpperCase();
    }
}
