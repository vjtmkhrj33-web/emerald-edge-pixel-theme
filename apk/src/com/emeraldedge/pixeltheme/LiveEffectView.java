package com.emeraldedge.pixeltheme;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.View;
import java.io.File;
import java.util.Random;

public class LiveEffectView extends View {

    private final Random rng = new Random();
    private boolean running = false;
    private Bitmap bgBitmap = null;
    private int effectType = 0;
    private boolean bokehEnabled = true;
    private int wallMode = 0;
    private long tick = 0;

    private static final int P_COUNT = 80;
    private static final int BOKEH_COUNT = 10;
    private final float[] px = new float[P_COUNT];
    private final float[] py = new float[P_COUNT];
    private final float[] plen = new float[P_COUNT];
    private final float[] pspd = new float[P_COUNT];
    private final float[] pphase = new float[P_COUNT];
    private final int[] palpha = new int[P_COUNT];

    private final float[] bx = new float[BOKEH_COUNT];
    private final float[] by = new float[BOKEH_COUNT];
    private final float[] br = new float[BOKEH_COUNT];
    private final float[] bvy = new float[BOKEH_COUNT];

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bokehPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bgPaint = new Paint(Paint.FILTER_BITMAP_FLAG);

    public LiveEffectView(Context context) {
        super(context);
        init();
    }

    public LiveEffectView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        paint.setStrokeCap(Paint.Cap.ROUND);
        reload();
    }

    public void reload() {
        SharedPreferences sp = PrefsManager.sp(getContext());
        effectType = sp.getInt(PrefsManager.KEY_LIVE_EFFECT, 0);
        bokehEnabled = sp.getBoolean(PrefsManager.KEY_LIVE_BOKEH, true);
        wallMode = sp.getInt(PrefsManager.KEY_WALL_MODE, 0);

        if (bgBitmap != null && !bgBitmap.isRecycled()) {
            bgBitmap.recycle();
            bgBitmap = null;
        }
        if (wallMode == 1) return;
        if (wallMode == 2) {
            File f = new File(getContext().getFilesDir(), "live_custom_wall.jpg");
            if (f.exists()) {
                BitmapFactory.Options opts = new BitmapFactory.Options();
                opts.inSampleSize = 2;
                bgBitmap = BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
                if (bgBitmap != null) return;
            }
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = 2;
        int resId = (wallMode == 3) ? R.drawable.wall_fern : R.drawable.wall_home;
        bgBitmap = BitmapFactory.decodeResource(getResources(), resId, opts);
    }

    public void start() {
        running = true;
        reload();
        postInvalidateOnAnimation();
    }

    public void stop() {
        running = false;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) return;
        for (int i = 0; i < P_COUNT; i++) {
            px[i] = rng.nextFloat() * w;
            py[i] = rng.nextFloat() * h;
            plen[i] = 20f + rng.nextFloat() * 52f;
            pspd[i] = 2f + rng.nextFloat() * 24f;
            pphase[i] = rng.nextFloat() * 6.28f;
            palpha[i] = 45 + rng.nextInt(110);
        }
        for (int i = 0; i < BOKEH_COUNT; i++) {
            bx[i] = rng.nextFloat() * w;
            by[i] = rng.nextFloat() * h;
            br[i] = 36f + rng.nextFloat() * 75f;
            bvy[i] = 0.4f + rng.nextFloat() * 0.9f;
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return;
        tick++;

        if (wallMode == 1 || bgBitmap == null) {
            c.drawColor(Color.BLACK);
        } else {
            float scale = Math.max((float) width / bgBitmap.getWidth(), (float) height / bgBitmap.getHeight());
            int dw = Math.round(bgBitmap.getWidth() * scale);
            int dh = Math.round(bgBitmap.getHeight() * scale);
            int left = (width - dw) / 2;
            int top = (height - dh) / 2;
            c.drawBitmap(bgBitmap, null, new Rect(left, top, left + dw, top + dh), bgPaint);
        }

        if (bokehEnabled) {
            for (int i = 0; i < BOKEH_COUNT; i++) {
                by[i] -= bvy[i];
                if (by[i] < -br[i]) {
                    by[i] = height + br[i];
                    bx[i] = rng.nextFloat() * width;
                }
                bokehPaint.setColor(i % 2 == 0 ? Color.argb(28, 251, 146, 60) : Color.argb(26, 59, 130, 246));
                c.drawCircle(bx[i], by[i], br[i], bokehPaint);
            }
        }

        switch (effectType) {
            case 1: // Snow
                paint.setStyle(Paint.Style.FILL);
                for (int i = 0; i < P_COUNT; i++) {
                    py[i] += 1.6f + (pspd[i] * 0.14f);
                    px[i] += (float) Math.sin(tick * 0.03 + pphase[i]) * 1.1f;
                    if (py[i] > height + 16) { py[i] = -16; px[i] = rng.nextFloat() * width; }
                    paint.setColor(Color.argb(palpha[i] + 40, 235, 250, 244));
                    c.drawCircle(px[i], py[i], 2.5f + (plen[i] * 0.07f), paint);
                }
                break;
            case 2: // Water Drops
                for (int i = 0; i < 42; i++) {
                    py[i] += (i % 4 == 0) ? (2.2f + pspd[i] * 0.12f) : 0.35f;
                    if (py[i] > height + 24) { py[i] = -24; px[i] = rng.nextFloat() * width; }
                    float rad = 4.5f + (plen[i] * 0.13f);
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(Color.argb(42, 200, 245, 225));
                    c.drawCircle(px[i], py[i], rad, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(1.5f);
                    paint.setColor(Color.argb(120, 220, 255, 240));
                    c.drawCircle(px[i], py[i], rad, paint);
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(Color.argb(180, 255, 255, 255));
                    c.drawCircle(px[i] - rad * 0.3f, py[i] - rad * 0.3f, rad * 0.22f, paint);
                }
                break;
            case 3: // Fireflies
                paint.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 48; i++) {
                    py[i] -= (0.8f + pspd[i] * 0.06f);
                    px[i] += (float) Math.sin(tick * 0.025 + pphase[i]) * 1.4f;
                    if (py[i] < -20) { py[i] = height + 20; px[i] = rng.nextFloat() * width; }
                    int pulse = (int) (70 + 130 * (0.5 + 0.5 * Math.sin(tick * 0.07 + pphase[i])));
                    paint.setColor(Color.argb(pulse / 3, 167, 243, 208));
                    c.drawCircle(px[i], py[i], 14f, paint);
                    paint.setColor(Color.argb(pulse, 190, 255, 220));
                    c.drawCircle(px[i], py[i], 4.0f, paint);
                }
                break;
            case 4: // Digital Pulse
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2.6f);
                for (int i = 0; i < 55; i++) {
                    py[i] += 8f + pspd[i] * 0.45f;
                    if (py[i] > height + plen[i] * 2) { py[i] = -plen[i] * 2; px[i] = rng.nextFloat() * width; }
                    paint.setColor(Color.argb(palpha[i], 110, 231, 183));
                    c.drawLine(px[i], py[i], px[i], py[i] + plen[i] * 1.6f, paint);
                }
                break;
            case 5: // Starfield
                paint.setStyle(Paint.Style.FILL);
                for (int i = 0; i < P_COUNT; i++) {
                    py[i] -= 0.4f + pspd[i] * 0.03f;
                    if (py[i] < -10) { py[i] = height + 10; px[i] = rng.nextFloat() * width; }
                    int tw = (int) (60 + 140 * (0.5 + 0.5 * Math.sin(tick * 0.05 + pphase[i])));
                    paint.setColor(Color.argb(tw, 230, 250, 242));
                    c.drawCircle(px[i], py[i], 1.8f + (plen[i] * 0.03f), paint);
                }
                break;
            case 6: // Off (Static Wallpaper Only)
                break;
            default: // Rain
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2.2f);
                for (int i = 0; i < P_COUNT; i++) {
                    float spd = 18f + pspd[i];
                    py[i] += spd;
                    px[i] -= spd * 0.14f;
                    if (py[i] > height + plen[i]) { py[i] = -plen[i]; px[i] = rng.nextFloat() * (width + 160); }
                    paint.setColor(Color.argb(palpha[i], 215, 245, 232));
                    c.drawLine(px[i], py[i], px[i] - plen[i] * 0.14f, py[i] + plen[i], paint);
                }
                break;
        }

        if (running) {
            postInvalidateOnAnimation();
        }
    }
}
