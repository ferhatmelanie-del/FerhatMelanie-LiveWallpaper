
package com.ferhatmelanie.wallpaper;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

import java.util.ArrayList;
import java.util.List;

public class FerhatMelanieWallpaperService extends WallpaperService {

    @Override
    public Engine onCreateEngine() {
        return new WallpaperEngine();
    }

    private class WallpaperEngine extends Engine {

        private final Handler handler = new Handler(Looper.getMainLooper());
        private final List<Bitmap> photos = new ArrayList<>();

        private final Paint imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint heartPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private boolean visible;
        private boolean destroyed;

        private int currentPhoto = 0;
        private int nextPhoto = 0;

        private long photoChangeTime;
        private long lastFrameTime;

        private static final long PHOTO_INTERVAL = 8000;
        private static final long FADE_DURATION = 1500;

        private float screenWidth;
        private float screenHeight;
        private float density;

        private final String[] lines = {
                "AŞKIMIZIN HİKAYESİ",
                "MELANIE",
                "FERHAT",
                "Tanıştığımız Gün"
        };

        private final String date = "13.06.2023";

        private int lineIndex = 0;
        private int characterIndex = 0;

        private boolean deleting = false;
        private boolean waiting = false;
        private boolean cursorVisible = true;

        private long typeTimer;
        private long cursorTimer;

        private final Runnable frameRunnable = new Runnable() {
            @Override
            public void run() {
                if (!visible || destroyed) return;

                drawFrame();

                handler.postDelayed(this, 30);
            }
        };

        WallpaperEngine() {
            density = getResources().getDisplayMetrics().density;
            configurePaints();
            loadPhotos();
            photoChangeTime = System.currentTimeMillis();
            typeTimer = photoChangeTime;
            cursorTimer = photoChangeTime;
        }

        private void configurePaints() {
            imagePaint.setFilterBitmap(true);
            imagePaint.setDither(true);

            textPaint.setColor(Color.WHITE);
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            textPaint.setShadowLayer(5f, 0f, 2f, Color.BLACK);

            heartPaint.setColor(Color.rgb(255, 75, 120));
            heartPaint.setTextAlign(Paint.Align.CENTER);
            heartPaint.setShadowLayer(10f, 0f, 2f, Color.BLACK);

            scrimPaint.setShader(new LinearGradient(
                    0, 0, 0, 1,
                    new int[]{
                            Color.argb(195, 15, 5, 15),
                            Color.argb(110, 20, 10, 20),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.65f, 1f},
                    Shader.TileMode.CLAMP
            ));
        }

        private void loadPhotos() {
            for (int i = 1; i <= 8; i++) {
                Bitmap bitmap = null;

                try {
                    int resourceId = getResources().getIdentifier(
                            "foto" + i,
                            "drawable",
                            getPackageName()
                    );

                    if (resourceId == 0) continue;

                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inSampleSize = 2;
                    options.inPreferredConfig = Bitmap.Config.RGB_565;

                    bitmap = BitmapFactory.decodeResource(
                            getResources(),
                            resourceId,
                            options
                    );

                    if (bitmap != null && !bitmap.isRecycled()) {
                        photos.add(bitmap);
                    }

                } catch (Exception | OutOfMemoryError error) {
                    if (bitmap != null && !bitmap.isRecycled()) {
                        bitmap.recycle();
                    }
                }
            }
        }

        private void drawFrame() {
            SurfaceHolder holder = getSurfaceHolder();
            Canvas canvas = null;

            try {
                canvas = holder.lockCanvas();

                if (canvas == null) return;

                screenWidth = canvas.getWidth();
                screenHeight = canvas.getHeight();

                drawBackground(canvas);
                updatePhotoTransition();
                drawPhotos(canvas);
                drawScrim(canvas);
                updateTypewriter();
                drawText(canvas);
                drawHeart(canvas);

            } catch (Exception | OutOfMemoryError ignored) {

            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas);
                    } catch (Exception ignored) {
                    }
                }
            }
        }

        private void drawBackground(Canvas canvas) {
            backgroundPaint.setShader(new LinearGradient(
                    0, 0,
                    screenWidth, screenHeight,
                    new int[]{
                            Color.rgb(235, 155, 180),
                            Color.rgb(250, 232, 210),
                            Color.rgb(205, 160, 95)
                    },
                    null,
                    Shader.TileMode.CLAMP
            ));

            canvas.drawRect(0, 0, screenWidth, screenHeight, backgroundPaint);
            backgroundPaint.setShader(null);
        }

        private void updatePhotoTransition() {
            if (photos.size() <= 1) return;

            long elapsed = System.currentTimeMillis() - photoChangeTime;

            if (elapsed >= PHOTO_INTERVAL) {
                currentPhoto = (currentPhoto + 1) % photos.size();
                nextPhoto = (currentPhoto + 1) % photos.size();
                photoChangeTime = System.currentTimeMillis();
            }
        }

        private void drawPhotos(Canvas canvas) {
            if (photos.isEmpty()) return;

            long elapsed = System.currentTimeMillis() - photoChangeTime;

            int alpha = 255;

            if (elapsed >= PHOTO_INTERVAL - FADE_DURATION) {
                alpha = (int) (255f *
                        (elapsed - (PHOTO_INTERVAL - FADE_DURATION)) /
                        FADE_DURATION);

                alpha = Math.max(0, Math.min(255, alpha));
            }

            Bitmap current = photos.get(currentPhoto);
            drawBitmapCrop(canvas, current, 255 - alpha);

            if (alpha > 0) {
                Bitmap next = photos.get(nextPhoto);
                drawBitmapCrop(canvas, next, alpha);
            }
        }

        private void drawBitmapCrop(Canvas canvas, Bitmap bitmap, int alpha) {
            if (bitmap == null || bitmap.isRecycled()) return;

            float scale = Math.max(
                    screenWidth / bitmap.getWidth(),
                    screenHeight / bitmap.getHeight()
            );

            float width = bitmap.getWidth() * scale;
            float height = bitmap.getHeight() * scale;

            float left = (screenWidth - width) / 2f;
            float top = (screenHeight - height) / 2f;

            imagePaint.setAlpha(alpha);

            canvas.drawBitmap(
                    bitmap,
                    null,
                    new RectF(left, top, left + width, top + height),
                    imagePaint
            );

            imagePaint.setAlpha(255);
        }

        private void drawScrim(Canvas canvas) {
            canvas.save();

            float scrimHeight = screenHeight * 0.35f;

            canvas.scale(1f, scrimHeight);

            canvas.drawRect(
                    0,
                    0,
                    screenWidth,
                    1,
                    scrimPaint
            );

            canvas.restore();
        }

        private void updateTypewriter() {
            long now = System.currentTimeMillis();

            if (now - cursorTimer >= 500) {
                cursorVisible = !cursorVisible;
                cursorTimer = now;
            }

            if (waiting) {
                if (now - typeTimer >= 3000) {
                    waiting = false;
                    deleting = true;
                    typeTimer = now;
                }
                return;
            }

            if (now < typeTimer + (deleting ? 110 : 220)) return;

            typeTimer = now;

            String current = lines[lineIndex];

            if (!deleting) {
                if (characterIndex < current.length()) {
                    characterIndex++;
                }

                if (characterIndex >= current.length()) {
                    waiting = true;
                    typeTimer = now;
                }

            } else {
                if (characterIndex > 0) {
                    characterIndex--;
                }

                if (characterIndex <= 0) {
                    deleting = false;
                    lineIndex = (lineIndex + 1) % lines.length;
                    typeTimer = now + 1000;
                }
            }
        }

        private void drawText(Canvas canvas) {
            float centerX = screenWidth / 2f;
            float top = 35f * density;

            textPaint.setColor(Color.WHITE);

            textPaint.setTextSize(13f * density);
            drawLine(canvas, 0, top);

            textPaint.setTextSize(38f * density);
            drawLine(canvas, 1, top + 55f * density);

            textPaint.setTextSize(20f * density);
            canvas.drawText(date, centerX, top + 195f * density, textPaint);

            textPaint.setTextSize(12f * density);
            drawLine(canvas, 3, top + 220f * density);

            textPaint.setTextSize(38f * density);
            drawLine(canvas, 2, top + 270f * density);
        }

        private void drawLine(Canvas canvas, int index, float y) {
            String displayed = "";

            if (index == lineIndex) {
                displayed = lines[index].substring(
                        0,
                        Math.min(characterIndex, lines[index].length())
                );

                if (cursorVisible) {
                    displayed += "|";
                }
            }

            textPaint.setColor(Color.WHITE);

            canvas.drawText(
                    displayed,
                    screenWidth / 2f,
                    y,
                    textPaint
            );
        }

        private void drawHeart(Canvas canvas) {
            float now = System.currentTimeMillis();

            float scale = 1f + 0.13f * (float) Math.sin(now / 250f);

            heartPaint.setTextSize(52f * density * scale);

            canvas.drawText(
                    "♥",
                    screenWidth / 2f,
                    screenHeight * 0.19f,
                    heartPaint
            );
        }

        @Override
        public void onSurfaceChanged(
                SurfaceHolder holder,
                int format,
                int width,
                int height
        ) {
            super.onSurfaceChanged(holder, format, width, height);
            drawFrame();
        }

        @Override
        public void onVisibilityChanged(boolean isVisible) {
            visible = isVisible;

            if (visible) {
                handler.removeCallbacks(frameRunnable);
                handler.post(frameRunnable);
            } else {
                handler.removeCallbacks(frameRunnable);
            }
        }

        @Override
        public void onDestroy() {
            destroyed = true;
            visible = false;

            handler.removeCallbacksAndMessages(null);

            for (Bitmap bitmap : photos) {
                if (bitmap != null && !bitmap.isRecycled()) {
                    bitmap.recycle();
                }
            }

            photos.clear();

            super.onDestroy();
        }
    }
}
