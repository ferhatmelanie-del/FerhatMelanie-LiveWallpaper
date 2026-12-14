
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
        private final Paint sparklePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tickerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private boolean visible = false;
        private boolean destroyed = false;

        private int currentPhoto = 0;
        private long photoCycleStart;

        private static final long PHOTO_INTERVAL = 10000;
        private static final long FADE_DURATION = 1800;

        private static final long CHARACTER_INTERVAL = 250;
        private static final long HOLD_DURATION = 3000;
        private static final long PAUSE_DURATION = 1000;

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

        // Tarih hareketi
        private float tickerX = Float.NaN;
        private long lastTickerTime;
        private float tickerCharacterWidth;
        private float tickerGroupWidth;

        // Kalp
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
            lastTickerTime = now;
        }

        private void configurePaints() {

            imagePaint.setFilterBitmap(true);
            imagePaint.setDither(true);

            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(
                    Typeface.create("sans-serif", Typeface.BOLD)
            );

            heartPaint.setTextAlign(Paint.Align.CENTER);

            heartPaint.setColor(
                    Color.rgb(230, 178, 91)
            );

            tickerPaint.setTextAlign(Paint.Align.LEFT);
            tickerPaint.setTypeface(
                    Typeface.create("sans-serif", Typeface.BOLD)
            );

            sparklePaint.setColor(
                    Color.rgb(255, 224, 155)
            );

            sparklePaint.setStyle(Paint.Style.FILL);

            sparklePaint.setShadowLayer(
                    7f * density,
                    0,
                    0,
                    Color.rgb(255, 194, 75)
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
                drawDateTicker(canvas);
                drawSparkles(canvas);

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

        // YEDEK ARKA PLAN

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

        // FOTOĞRAF GEÇİŞİ: 10 SANİYE

        private void updatePhotoTransition() {

            if (photos.size() <= 1) return;

            long now = System.currentTimeMillis();

            long elapsed = now - photoCycleStart;

            if (elapsed >= PHOTO_INTERVAL) {

                long steps = elapsed / PHOTO_INTERVAL;

                currentPhoto = (int) (
                        (currentPhoto + steps) % photos.size()
                );

                photoCycleStart += steps * PHOTO_INTERVAL;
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

                int nextIndex =
                        (currentPhoto + 1) % photos.size();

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

        // ÜST YÜZDE 35 SCRIM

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

        // TÜM YAZILAR AYNI ANDA ANİMASYON YAPAR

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

            // YAZMA VE SİLME
            if (animationPhase == WRITING) {

                if (now - typeTimer >= CHARACTER_INTERVAL) {

                    characterIndex++;
                    typeTimer = now;

                    if (characterIndex >= getMaximumTextLength()) {

                        characterIndex = getMaximumTextLength();

                        animationPhase = HOLDING;
                        typeTimer = now;
                    }
                }

            } else if (animationPhase == HOLDING) {

                if (now - typeTimer >= HOLD_DURATION) {

                    animationPhase = DELETING;
                    typeTimer = now;
                }

            } else if (animationPhase == DELETING) {

                if (now - typeTimer >= CHARACTER_INTERVAL) {

                    characterIndex--;
                    typeTimer = now;

                    if (characterIndex <= 0) {

                        characterIndex = 0;

                        animationPhase = PAUSE;
                        typeTimer = now;
                    }
                }

            } else if (animationPhase == PAUSE) {

                if (now - typeTimer >= PAUSE_DURATION) {

                    animationPhase = WRITING;
                    typeTimer = now;
                }
            }

            // KALP NABZI
            heartScale = 1f + 0.14f *
                    (float) Math.sin(now / 190.0);

        }

        // ALTIN IŞILTILI YAZI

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

        // ÇAKIŞMAYAN YAZI YERLEŞİMİ

        private void drawTexts(Canvas canvas) {

            float centerX = screenWidth / 2f;

            float top = 18f * density;

            // AŞKIMIZIN HİKAYESİ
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
                    top + 62f * density
            );

            // FERHAT
            configureGoldText(37f);

            drawTypewriterLine(
                    canvas,
                    lines[2],
                    centerX,
                    top + 190f * density
            );

            // TANIŞTIĞIMIZ GÜN
            configureGoldText(12f);

            drawTypewriterLine(
                    canvas,
                    lines[3],
                    centerX,
                    top + 258f * density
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

        // BÜYÜK KALP - İSİMLERİN ARASINDA

        private void drawHeart(Canvas canvas) {

            float centerX = screenWidth / 2f;

            // Melanie ve Ferhat arasındaki boşluk
            float centerY = 151f * density;

            heartPaint.setTextSize(
                    68f * density * heartScale
            );

            heartPaint.setColor(
                    Color.rgb(230, 178, 91)
            );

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

        // M + 13.06.2023 + F HAREKETLİ TARİH

        private void drawDateTicker(Canvas canvas) {

            long now = System.currentTimeMillis();

            tickerPaint.setTextAlign(Paint.Align.LEFT);
            tickerPaint.setTypeface(
                    Typeface.create("sans-serif", Typeface.BOLD)
            );

            tickerPaint.setTextSize(15f * density);

            float dateWidth = tickerPaint.measureText(date);

            tickerPaint.setTextSize(25f * density);

            float mWidth = tickerPaint.measureText("M");
            float fWidth = tickerPaint.measureText("F");

            float gap = 9f * density;

            tickerGroupWidth =
                    mWidth + gap + dateWidth + gap + fWidth;

            // Her 250 ms'de bir karakter genişliği ilerler.
            tickerPaint.setTextSize(15f * density);

            tickerCharacterWidth =
                    tickerPaint.measureText("0");

            if (Float.isNaN(tickerX)) {
                tickerX = -tickerGroupWidth;
            }

            long delta = now - lastTickerTime;

            delta = Math.max(0, Math.min(delta, 100));

            tickerX += tickerCharacterWidth *
                    delta / CHARACTER_INTERVAL;

            lastTickerTime = now;

            // Sağdan çıkınca soldan tekrar başlar.
            if (tickerX > screenWidth) {
                tickerX = -tickerGroupWidth;
            }

            float y = 239f * density;

            float x = tickerX;

            // BÜYÜK ALTIN M
            tickerPaint.setTextSize(25f * density);
            tickerPaint.setColor(
                    Color.rgb(255, 204, 100)
            );

            tickerPaint.setShadowLayer(
                    10f * density,
                    0,
                    0,
                    Color.rgb(255, 190, 70)
            );

            canvas.drawText("M", x, y, tickerPaint);

            x += mWidth + gap;

            // TARİH
            tickerPaint.setTextSize(15f * density);
            tickerPaint.setColor(
                    Color.rgb(255, 239, 195)
            );

            tickerPaint.setShadowLayer(
                    7f * density,
                    0,
                    1f * density,
                    Color.rgb(140, 90, 30)
            );

            canvas.drawText(date, x, y, tickerPaint);

            x += dateWidth + gap;

            // BÜYÜK ALTIN F
            tickerPaint.setTextSize(25f * density);
            tickerPaint.setColor(
                    Color.rgb(255, 204, 100)
            );

            tickerPaint.setShadowLayer(
                    10f * density,
                    0,
                    0,
                    Color.rgb(255, 190, 70)
            );

            canvas.drawText("F", x, y, tickerPaint);

            tickerPaint.setShadowLayer(0, 0, 0, Color.TRANSPARENT);
        }

        // HAFİF ALTIN IŞILTILAR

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

                float radius =
                        (1.2f + pulse * 2f) * density;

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

        // ANDROID SERVİS YAŞAM DÖNGÜSÜ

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

                lastTickerTime = System.currentTimeMillis();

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
