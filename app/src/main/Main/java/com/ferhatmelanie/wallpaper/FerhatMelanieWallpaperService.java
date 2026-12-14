
package com.ferhatmelanie.wallpaper;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.LinearGradient;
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
        private final Paint sparklePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint planePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint planeTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private boolean visible = false;
        private boolean destroyed = false;

        private int currentPhoto = 0;
        private long photoCycleStart;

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

        // Daktilo animasyonu
        private int characterIndex = 0;
        private int animationPhase = 0;

        private static final int WRITING = 0;
        private static final int HOLDING = 1;
        private static final int DELETING = 2;
        private static final int PAUSE = 3;

        private long typeTimer;
        private long cursorTimer;
        private boolean cursorVisible = true;

        // Uçak animasyonu
        private float planeX = -120f;
        private long lastPlaneTime;
        private static final float PLANE_SPEED = 115f;

        // Kalp animasyonu
        private float heartScale = 1f;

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

            long now = System.currentTimeMillis();

            photoCycleStart = now;
            typeTimer = now;
            cursorTimer = now;
            lastPlaneTime = now;
        }

        private void configurePaints() {

            imagePaint.setFilterBitmap(true);
            imagePaint.setDither(true);

            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(
                    Typeface.create("sans-serif", Typeface.BOLD)
            );
            textPaint.setColor(Color.WHITE);
            textPaint.setShadowLayer(
                    7f * density,
                    0,
                    2f * density,
                    Color.rgb(80, 48, 12)
            );

            heartPaint.setTextAlign(Paint.Align.CENTER);
            heartPaint.setColor(Color.rgb(218, 166, 75));
            heartPaint.setShadowLayer(
                    20f * density,
                    0,
                    0,
                    Color.rgb(255, 190, 75)
            );

            sparklePaint.setColor(Color.rgb(255, 224, 155));
            sparklePaint.setStyle(Paint.Style.FILL);
            sparklePaint.setShadowLayer(
                    7f * density,
                    0,
                    0,
                    Color.rgb(255, 194, 75)
            );

            planePaint.setColor(Color.rgb(235, 195, 115));
            planePaint.setStyle(Paint.Style.FILL);
            planePaint.setShadowLayer(
                    6f * density,
                    0,
                    2f * density,
                    Color.BLACK
            );

            planeTextPaint.setTextAlign(Paint.Align.CENTER);
            planeTextPaint.setColor(Color.rgb(255, 231, 179));
            planeTextPaint.setTypeface(
                    Typeface.create("sans-serif-medium", Typeface.BOLD)
            );
            planeTextPaint.setShadowLayer(
                    5f * density,
                    0,
                    1f * density,
                    Color.BLACK
            );

            scrimPaint.setShader(new LinearGradient(
                    0,
                    0,
                    0,
                    1,
                    new int[]{
                            Color.argb(195, 12, 10, 8),
                            Color.argb(105, 18, 14, 10),
                            Color.TRANSPARENT
                    },
                    new float[]{0f, 0.65f, 1f},
                    Shader.TileMode.CLAMP
            ));
        }

        // FOTOĞRAFLARI GÜVENLİ YÜKLE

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

                    BitmapFactory.Options options =
                            new BitmapFactory.Options();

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

        // ANA ÇİZİM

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

                updateAnimations();

                drawTexts(canvas);
                drawHeart(canvas);
                drawSparkles(canvas);
                drawFlyingPlane(canvas);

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

        // PEMBE - KREM - ALTIN YEDEK ARKA PLAN

        private void drawBackground(Canvas canvas) {

            backgroundPaint.setShader(new LinearGradient(
                    0,
                    0,
                    screenWidth,
                    screenHeight,
                    new int[]{
                            Color.rgb(235, 155, 180),
                            Color.rgb(250, 232, 210),
                            Color.rgb(205, 160, 95)
                    },
                    null,
                    Shader.TileMode.CLAMP
            ));

            canvas.drawRect(
                    0,
                    0,
                    screenWidth,
                    screenHeight,
                    backgroundPaint
            );

            backgroundPaint.setShader(null);
        }

        // 8 SANİYEDE FOTOĞRAF GEÇİŞİ

        private void updatePhotoTransition() {

            if (photos.size() <= 1) return;

            long now = System.currentTimeMillis();
            long elapsed = now - photoCycleStart;

            if (elapsed >= PHOTO_INTERVAL) {

                currentPhoto = (currentPhoto + 1) % photos.size();

                photoCycleStart = now;
            }
        }

        private void drawPhotos(Canvas canvas) {

            if (photos.isEmpty()) return;

            long elapsed =
                    System.currentTimeMillis() - photoCycleStart;

            Bitmap current = photos.get(currentPhoto);

            drawBitmapCrop(canvas, current, 255);

            if (photos.size() > 1 &&
                    elapsed >= PHOTO_INTERVAL - FADE_DURATION) {

                int alpha = (int) (
                        255f *
                        (elapsed - (PHOTO_INTERVAL - FADE_DURATION))
                        / FADE_DURATION
                );

                alpha = Math.max(0, Math.min(255, alpha));

                int nextIndex = (currentPhoto + 1) % photos.size();

                Bitmap next = photos.get(nextIndex);

                drawBitmapCrop(canvas, next, alpha);
            }
        }

        private void drawBitmapCrop(
                Canvas canvas,
                Bitmap bitmap,
                int alpha
        ) {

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
                    new RectF(
                            left,
                            top,
                            left + width,
                            top + height
                    ),
                    imagePaint
            );

            imagePaint.setAlpha(255);
        }

        // SADECE ÜST YÜZDE 35 KARARTMA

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

        // BÜTÜN YAZILAR AYNI ANDA YAZILIR

        private int getMaximumTextLength() {

            int max = 0;

            for (String line : lines) {
                max = Math.max(max, line.length());
            }

            return max;
        }

        private void updateAnimations() {

            long now = System.currentTimeMillis();

            // İMLEÇ
            if (now - cursorTimer >= 500) {

                cursorVisible = !cursorVisible;
                cursorTimer = now;
            }

            // DAKTİLO
            if (animationPhase == WRITING) {

                if (now - typeTimer >= 220) {

                    characterIndex++;
                    typeTimer = now;

                    if (characterIndex >= getMaximumTextLength()) {

                        characterIndex = getMaximumTextLength();
                        animationPhase = HOLDING;
                        typeTimer = now;
                    }
                }

            } else if (animationPhase == HOLDING) {

                if (now - typeTimer >= 3000) {

                    animationPhase = DELETING;
                    typeTimer = now;
                }

            } else if (animationPhase == DELETING) {

                if (now - typeTimer >= 110) {

                    characterIndex--;
                    typeTimer = now;

                    if (characterIndex <= 0) {

                        characterIndex = 0;
                        animationPhase = PAUSE;
                        typeTimer = now;
                    }
                }

            } else if (animationPhase == PAUSE) {

                if (now - typeTimer >= 1000) {

                    animationPhase = WRITING;
                    typeTimer = now;
                }
            }

            // KALP NABZI
            heartScale = 1f + 0.19f *
                    Math.max(0f, (float) Math.sin(now / 170.0));

            // UÇAK HAREKETİ
            float delta = Math.min(
                    0.1f,
                    Math.max(0f, (now - lastPlaneTime) / 1000f)
            );

            planeX += PLANE_SPEED * density * delta;

            float resetPosition = screenWidth + 120f * density;

            if (planeX > resetPosition) {
                planeX = -120f * density;
            }

            lastPlaneTime = now;
        }

        // ALTIN IŞILTILI YAZILAR

        private void configureGoldText(float size) {

            textPaint.setTextSize(size * density);

            textPaint.setShader(new LinearGradient(
                    0,
                    0,
                    screenWidth,
                    0,
                    new int[]{
                            Color.rgb(255, 247, 215),
                            Color.rgb(232, 190, 112),
                            Color.rgb(255, 226, 158),
                            Color.rgb(190, 135, 57),
                            Color.rgb(255, 244, 205)
                    },
                    null,
                    Shader.TileMode.CLAMP
            ));

            textPaint.setShadowLayer(
                    8f * density,
                    0,
                    2f * density,
                    Color.rgb(100, 65, 20)
            );
        }

        private void drawTexts(Canvas canvas) {

            float centerX = screenWidth / 2f;
            float top = 18f * density;

            // ÜST BAŞLIK
            configureGoldText(13f);

            drawTypewriterLine(
                    canvas,
                    lines[0],
                    centerX,
                    top + 8f * density
            );

            // MELANIE
            configureGoldText(37f);

            drawTypewriterLine(
                    canvas,
                    lines[1],
                    centerX,
                    top + 60f * density
            );

            // FERHAT
            configureGoldText(37f);

            drawTypewriterLine(
                    canvas,
                    lines[2],
                    centerX,
                    top + 190f * density
            );

            // ALT AÇIKLAMA
            configureGoldText(12f);

            drawTypewriterLine(
                    canvas,
                    lines[3],
                    centerX,
                    top + 238f * density
            );

            textPaint.setShader(null);
        }

        private void drawTypewriterLine(
                Canvas canvas,
                String fullText,
                float x,
                float y
        ) {

            int count = Math.min(
                    characterIndex,
                    fullText.length()
            );

            String displayed = fullText.substring(0, count);

            if (cursorVisible &&
                    (animationPhase == WRITING ||
                            animationPhase == DELETING)) {

                displayed += "|";
            }

            canvas.drawText(
                    displayed,
                    x,
                    y,
                    textPaint
            );
        }

        // BÜYÜK VE NABIZ GİBİ ATAN KALP

        private void drawHeart(Canvas canvas) {

            float centerX = screenWidth / 2f;

            float centerY = 130f * density;

            heartPaint.setTextSize(
                    82f * density * heartScale
            );

            heartPaint.setColor(Color.rgb(230, 178, 91));

            heartPaint.setShadowLayer(
                    22f * density,
                    0,
                    0,
                    Color.rgb(255, 200, 105)
            );

            canvas.drawText(
                    "♥",
                    centerX,
                    centerY,
                    heartPaint
            );
        }

        // ROMANTİK ALTIN IŞILTILAR

        private void drawSparkles(Canvas canvas) {

            long now = System.currentTimeMillis();

            float[] positions = {
                    0.23f, 0.09f,
                    0.75f, 0.12f,
                    0.15f, 0.17f,
                    0.84f, 0.20f,
                    0.31f, 0.25f,
                    0.68f, 0.27f,
                    0.20f, 0.30f,
                    0.78f, 0.31f
            };

            for (int i = 0; i < positions.length; i += 2) {

                float phase = now / 350f + i;

                float pulse = 0.5f +
                        0.5f * (float) Math.sin(phase);

                float radius = (1.2f + pulse * 2f) * density;

                float x = positions[i] * screenWidth;
                float y = positions[i + 1] * screenHeight;

                sparklePaint.setAlpha(
                        (int) (100 + pulse * 155)
                );

                canvas.drawCircle(
                        x,
                        y,
                        radius,
                        sparklePaint
                );

                if (pulse > 0.8f) {

                    float length = 4f * density;

                    canvas.drawLine(
                            x - length,
                            y,
                            x + length,
                            y,
                            sparklePaint
                    );

                    canvas.drawLine(
                            x,
                            y - length,
                            x,
                            y + length,
                            sparklePaint
                    );
                }
            }

            sparklePaint.setAlpha(255);
        }

        // TARİHİ KUYRUĞUNDA TAŞIYAN UÇAK

        private void drawFlyingPlane(Canvas canvas) {

            float y = 208f * density;

            canvas.save();

            // Uçağın arkasında tarih
            planeTextPaint.setTextSize(13f * density);

            canvas.drawText(
                    date,
                    planeX - 48f * density,
                    y + 4f * density,
                    planeTextPaint
            );

            // Sağa doğru uçan küçük uçak
            canvas.translate(planeX, y);

            Path plane = new Path();

            plane.moveTo(20f * density, 0);

            plane.lineTo(3f * density, -5f * density);

            plane.lineTo(6f * density, -1.5f * density);

            plane.lineTo(-15f * density, -10f * density);

            plane.lineTo(-10f * density, -2f * density);

            plane.lineTo(-22f * density, 0);

            plane.lineTo(-10f * density, 2f * density);

            plane.lineTo(-15f * density, 10f * density);

            plane.lineTo(6f * density, 1.5f * density);

            plane.lineTo(3f * density, 5f * density);

            plane.close();

            canvas.drawPath(plane, planePaint);

            canvas.restore();
        }

        // ANDROID DUVAR KAĞIDI YAŞAM DÖNGÜSÜ

        @Override
        public void onSurfaceChanged(
                SurfaceHolder holder,
                int format,
                int width,
                int height
        ) {

            super.onSurfaceChanged(
                    holder,
                    format,
                    width,
                    height
            );

            screenWidth = width;
            screenHeight = height;

            if (visible) {
                drawFrame();
            }
        }

        @Override
        public void onVisibilityChanged(boolean isVisible) {

            visible = isVisible;

            if (visible && !destroyed) {

                handler.removeCallbacks(frameRunnable);

                lastPlaneTime = System.currentTimeMillis();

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
