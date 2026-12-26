package com.emeraldedge.pixeltheme;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;
import java.io.File;
import java.util.Random;

public class EmeraldLiveWallpaperService extends WallpaperService {

    public static final String KEY_LIVE_RAIN = "live_rain_enabled";
    public static final String KEY_LIVE_BOKEH = "live_bokeh_enabled";
    public static final String KEY_LIVE_WALL_MODE = "live_wall_mode"; // 0=Fern, 1=OLED, 2=Custom

    @Override
    public Engine onCreateEngine() {
        return new RainEngine();
    }

    private class RainEngine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Random rng = new Random();
        private boolean visible = false;
        private int width = 0, height = 0;

        private Bitmap bgBitmap = null;
        private boolean rainEnabled = true;
        private boolean bokehEnabled = true;
        private int wallMode = 0;

        private static final int DROP_COUNT = 85;
        private static final int BOKEH_COUNT = 10;
        private final float[] dx = new float[DROP_COUNT];
        private final float[] dy = new float[DROP_COUNT];
        private final float[] dlen = new float[DROP_COUNT];
        private final float[] dspd = new float[DROP_COUNT];
        private final int[] dalpha = new int[DROP_COUNT];

        private final float[] bx = new float[BOKEH_COUNT];
        private final float[] by = new float[BOKEH_COUNT];
        private final float[] br = new float[BOKEH_COUNT];
        private final float[] bvy = new float[BOKEH_COUNT];

        private final Paint rainPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bokehPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bgPaint = new Paint(Paint.FILTER_BITMAP_FLAG);

        private final Runnable frameRunnable = new Runnable() {
            @Override
            public void run() {
                drawFrame();
                if (visible) {
                    handler.postDelayed(this, 16);
                }
            }
        };

        @Override
        public void onCreate(SurfaceHolder surfaceHolder) {
            super.onCreate(surfaceHolder);
            rainPaint.setStrokeCap(Paint.Cap.ROUND);
            rainPaint.setStrokeWidth(2.2f);
            reloadPrefsAndBg();
        }

        private void reloadPrefsAndBg() {
            SharedPreferences sp = getSharedPreferences(VerticalDockWidgetProvider.PREFS, MODE_PRIVATE);
            rainEnabled = sp.getBoolean(KEY_LIVE_RAIN, true);
            bokehEnabled = sp.getBoolean(KEY_LIVE_BOKEH, true);
            wallMode = sp.getInt(KEY_LIVE_WALL_MODE, 0);
            loadBackgroundBitmap();
        }

        private void loadBackgroundBitmap() {
            if (bgBitmap != null && !bgBitmap.isRecycled()) {
                bgBitmap.recycle();
                bgBitmap = null;
            }
            if (wallMode == 1) {
                return; // Pure OLED Black
            }
            if (wallMode == 2) {
                File f = new File(getFilesDir(), "live_custom_wall.jpg");
                if (f.exists()) {
                    BitmapFactory.Options opts = new BitmapFactory.Options();
                    opts.inSampleSize = 2;
                    bgBitmap = BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
                    if (bgBitmap != null) return;
                }
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = 2;
            bgBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.wall_home, opts);
        }

        private void initParticles(int w, int h) {
            for (int i = 0; i < DROP_COUNT; i++) {
                dx[i] = rng.nextFloat() * w;
                dy[i] = rng.nextFloat() * h;
                dlen[i] = 28f + rng.nextFloat() * 56f;
                dspd[i] = 22f + rng.nextFloat() * 26f;
                dalpha[i] = 45 + rng.nextInt(95);
            }
            for (int i = 0; i < BOKEH_COUNT; i++) {
                bx[i] = rng.nextFloat() * w;
                by[i] = rng.nextFloat() * h;
                br[i] = 36f + rng.nextFloat() * 75f;
                bvy[i] = 0.4f + rng.nextFloat() * 0.9f;
            }
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int w, int h) {
            super.onSurfaceChanged(holder, format, w, h);
            width = w;
            height = h;
            initParticles(w, h);
            drawFrame();
        }

        @Override
        public void onVisibilityChanged(boolean vis) {
            visible = vis;
            handler.removeCallbacks(frameRunnable);
            if (vis) {
                reloadPrefsAndBg();
                handler.post(frameRunnable);
            }
        }

        @Override
        public void onDestroy() {
            super.onDestroy();
            handler.removeCallbacks(frameRunnable);
            if (bgBitmap != null && !bgBitmap.isRecycled()) {
                bgBitmap.recycle();
                bgBitmap = null;
            }
        }

        private void drawFrame() {
            if (width <= 0 || height <= 0) return;
            SurfaceHolder holder = getSurfaceHolder();
            Canvas c = null;
            try {
                c = holder.lockCanvas();
                if (c == null) return;

                if (wallMode == 1 || bgBitmap == null) {
                    c.drawColor(Color.BLACK);
                } else {
                    // Center-crop draw
                    float scale = Math.max((float) width / bgBitmap.getWidth(), (float) height / bgBitmap.getHeight());
                    int dw = Math.round(bgBitmap.getWidth() * scale);
                    int dh = Math.round(bgBitmap.getHeight() * scale);
                    int left = (width - dw) / 2;
                    int top = (height - dh) / 2;
                    c.drawBitmap(bgBitmap, null, new Rect(left, top, left + dw, top + dh), bgPaint);
                }

                // Soft emerald bokeh orbs
                if (bokehEnabled) {
                    for (int i = 0; i < BOKEH_COUNT; i++) {
                        by[i] -= bvy[i];
                        if (by[i] < -br[i]) {
                            by[i] = height + br[i];
                            bx[i] = rng.nextFloat() * width;
                        }
                        bokehPaint.setColor(i % 2 == 0 ? Color.argb(22, 167, 243, 208) : Color.argb(18, 52, 211, 153));
                        c.drawCircle(bx[i], by[i], br[i], bokehPaint);
                    }
                }

                // Realistic diagonal falling rain streaks
                if (rainEnabled) {
                    for (int i = 0; i < DROP_COUNT; i++) {
                        dy[i] += dspd[i];
                        dx[i] -= dspd[i] * 0.14f;
                        if (dy[i] > height + dlen[i]) {
                            dy[i] = -dlen[i];
                            dx[i] = rng.nextFloat() * (width + 160);
                        }
                        rainPaint.setColor(Color.argb(dalpha[i], 215, 245, 232));
                        c.drawLine(dx[i], dy[i], dx[i] - dlen[i] * 0.14f, dy[i] + dlen[i], rainPaint);
                    }
                }
            } finally {
                if (c != null) {
                    try {
                        holder.unlockCanvasAndPost(c);
                    } catch (Exception ignored) {}
                }
            }
        }
    }
}
