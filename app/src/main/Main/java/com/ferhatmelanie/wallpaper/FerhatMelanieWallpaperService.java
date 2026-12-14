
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
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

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
        private final Paint couplePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint countdownPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private boolean visible = false;
        private boolean destroyed = false;

        private int currentPhoto = 0;
        private long photoCycleStart;

        private static final long PHOTO_INTERVAL = 10000;
        private static final long FADE_DURATION = 1800;

        private static final long CHARACTER_INTERVAL = 250;
        private static final long HOLD_DURATION = 3000;
        private static final long PAUSE_DURATION = 1000;

        // Gelin ve damat her saat başında kavuşur.
        private static final long HOUR_DURATION = 3600000L;
        private static final long MEETING_DURATION = 4000L;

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

        private int characterIndex = 0;
        private int animationPhase = 0;

        private static final int WRITING = 0;
        private static final int HOLDING = 1;
        private static final int DELETING = 2;
        private static final int PAUSE = 3;

        private long typeTimer;
        private long cursorTimer;
        private boolean cursorVisible = true;

        private float tickerX = Float.NaN;
        private long lastTickerTime;
        private float tickerCharacterWidth;
        private float tickerGroupWidth;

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

            heartPaint.setColor(Color.rgb(230, 178, 91));

            tickerPaint.setTextAlign(Paint.Align.LEFT);
            tickerPaint.setTypeface(
                    Typeface.create("sans-serif", Typeface.BOLD)
            );

            couplePaint.setTextAlign(Paint.Align.CENTER);
            couplePaint.setTypeface(
                    Typeface.create("sans-serif", Typeface.NORMAL)
            );

            countdownPaint.setTextAlign(Paint.Align.CENTER);
            countdownPaint.setTypeface(
                    Typeface.create("sans-serif", Typeface.BOLD)
            );

            sparklePaint.setColor(Color.rgb(255, 224, 155));
            sparklePaint.setStyle(Paint.Style.FILL);

            sparklePaint.setShadowLayer(
                    7f * density,
                    0,
                    0,
                    Color.rgb(255, 194, 75)
            );

            scrimPaint.setShader(new LinearGradient(
                    0, 0, 0, 1,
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

                // Gelin ve damat animasyonu
                drawBrideAndGroom(canvas);

                // Düğün geri sayımı
                drawWeddingCountdown(canvas);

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

        // FOTOĞRAF GEÇİŞİ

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

        // ÜST BÖLÜMÜN KARARTMASI

        private void drawScrim(Canvas canvas) {

            canvas.save();

            float scrimHeight = screenHeight * 0.43f;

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

        private int getMaximumTextLength() {

            int max = 0;

            for (String line : lines) {
                max = Math.max(max, line.length());
            }

            return max;
        }

        // ANİMASYONLAR

        private void updateAnimations() {

            long now = System.currentTimeMillis();

            if (now - cursorTimer >= 500) {
                cursorVisible = !cursorVisible;
                cursorTimer = now;
            }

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

            heartScale = 1f + 0.14f *
                    (float) Math.sin(now / 190.0);
        }

        // ALTIN YAZI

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

        // İSİMLER VE BAŞLIK

        private void drawTexts(Canvas canvas) {

            float centerX = screenWidth / 2f;
            float top = 18f * density;

            configureGoldText(13f);

            drawTypewriterLine(
                    canvas,
                    lines[0],
                    centerX,
                    top + 8f * density
            );

            configureGoldText(37f);

            drawTypewriterLine(
                    canvas,
                    lines[1],
                    centerX,
                    top + 58f * density
            );

            configureGoldText(37f);

            drawTypewriterLine(
                    canvas,
                    lines[2],
                    centerX,
                    top + 172f * density
            );

            configureGoldText(12f);

            drawTypewriterLine(
                    canvas,
                    lines[3],
                    centerX,
                    top + 328f * density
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

        // KALP

        private void drawHeart(Canvas canvas) {

            float centerX = screenWidth / 2f;
            float centerY = 137f * density;

            heartPaint.setTextSize(
                    55f * density * heartScale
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

        // HAREKETLİ TANIŞMA TARİHİ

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

            if (tickerX > screenWidth) {
                tickerX = -tickerGroupWidth;
            }

            float y = 207f * density;
            float x = tickerX;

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

            tickerPaint.setTextSize(25f * density);
            tickerPaint.setColor(
                    Color.rgb(255, 204, 100)
            );

            canvas.drawText("F", x, y, tickerPaint);

            tickerPaint.setShadowLayer(
                    0, 0, 0, Color.TRANSPARENT
            );
        }

        // GELİN VE DAMAT: SAATTE BİR KAVUŞMA

        private void drawBrideAndGroom(Canvas canvas) {

            long now = System.currentTimeMillis();

            // Saatlik döngü, cihaz yeniden başlasa da saatle uyumlu.
            long elapsed = now % HOUR_DURATION;

            long travelDuration = HOUR_DURATION - MEETING_DURATION;

            float progress = Math.min(
                    1f,
                    (float) elapsed / travelDuration
            );

            float centerX = screenWidth / 2f;

            float startOffset = Math.min(
                    screenWidth * 0.38f,
                    145f * density
            );

            float meetOffset = 23f * density;

            // İki karakter birbirine yaklaşır.
            float leftX = centerX - startOffset +
                    (startOffset - meetOffset) * progress;

            float rightX = centerX + startOffset -
                    (startOffset - meetOffset) * progress;

            float y = 246f * density;

            couplePaint.setTextSize(27f * density);

            couplePaint.setShadowLayer(
                    8f * density,
                    0,
                    2f * density,
                    Color.rgb(90, 55, 20)
            );

            // Gelin
            canvas.drawText(
                    "👰🏻",
                    leftX,
                    y,
                    couplePaint
            );

            // Damat
            canvas.drawText(
                    "🤵🏻",
                    rightX,
                    y,
                    couplePaint
            );

            // Kavuşma anı
            if (elapsed >= travelDuration) {

                heartPaint.setTextSize(25f * density);
                heartPaint.setColor(
                        Color.rgb(255, 210, 115)
                );

                heartPaint.setShadowLayer(
                        15f * density,
                        0,
                        0,
                        Color.rgb(255, 190, 70)
                );

                canvas.drawText(
                        "♥",
                        centerX,
                        y - 12f * density,
                        heartPaint
                );
            }

            couplePaint.setShadowLayer(
                    0, 0, 0, Color.TRANSPARENT
            );
        }

        // BİR SONRAKİ KAVUŞMAYA GERİ SAYIM

        private void drawMeetingCountdown(Canvas canvas) {

            long now = System.currentTimeMillis();
            long elapsed = now % HOUR_DURATION;

            long travelDuration = HOUR_DURATION - MEETING_DURATION;

            float centerX = screenWidth / 2f;

            countdownPaint.setTextAlign(Paint.Align.CENTER);
            countdownPaint.setColor(
                    Color.rgb(255, 225, 165)
            );

            countdownPaint.setTextSize(10f * density);

            countdownPaint.setShadowLayer(
                    5f * density,
                    0,
                    1f * density,
                    Color.rgb(90, 55, 20)
            );

            float labelY = 267f * density;

            if (elapsed >= travelDuration) {

                countdownPaint.setTextSize(13f * density);

                canvas.drawText(
                        "KAVUŞTULAR ♥",
                        centerX,
                        labelY,
                        countdownPaint
                );

            } else {

                long remaining = HOUR_DURATION - elapsed;

                long hours = remaining / 3600000L;
                long minutes = (remaining / 60000L) % 60;
                long seconds = (remaining / 1000L) % 60;

                String time = String.format(
                        Locale.getDefault(),
                        "%02d:%02d:%02d",
                        hours,
                        minutes,
                        seconds
                );

                canvas.drawText(
                        "BİR SONRAKİ KAVUŞMAYA",
                        centerX,
                        labelY - 12f * density,
                        countdownPaint
                );

                countdownPaint.setTextSize(16f * density);
                countdownPaint.setColor(
                        Color.rgb(255, 215, 140)
                );

                canvas.drawText(
                        time,
                        centerX,
                        labelY + 9f * density,
                        countdownPaint
                );
            }

            countdownPaint.setShadowLayer(
                    0, 0, 0, Color.TRANSPARENT
            );
        }

        // DÜĞÜN TARİHİNE GERİ SAYIM

        private void drawWeddingCountdown(Canvas canvas) {

            long now = System.currentTimeMillis();

            Calendar wedding = Calendar.getInstance();

            wedding.set(2027, Calendar.MAY, 15, 0, 0, 0);
            wedding.set(Calendar.MILLISECOND, 0);

            long difference =
                    wedding.getTimeInMillis() - now;

            float centerX = screenWidth / 2f;

            countdownPaint.setTextAlign(Paint.Align.CENTER);

            countdownPaint.setColor(
                    Color.rgb(255, 225, 165)
            );

            countdownPaint.setShadowLayer(
                    7f * density,
                    0,
                    1f * density,
                    Color.rgb(100, 65, 20)
            );

            float titleY = 292f * density;

            countdownPaint.setTextSize(11f * density);

            canvas.drawText(
                    "DÜĞÜNÜMÜZE KALAN SÜRE",
                    centerX,
                    titleY,
                    countdownPaint
            );

            if (difference <= 0) {

                countdownPaint.setTextSize(17f * density);

                canvas.drawText(
                        "BUGÜN BİZİM GÜNÜMÜZ! ♥",
                        centerX,
                        titleY + 25f * density,
                        countdownPaint
                );

            } else {

                long totalSeconds = difference / 1000L;

                long days = totalSeconds / 86400L;
                long hours = (totalSeconds / 3600L) % 24;
                long minutes = (totalSeconds / 60L) % 60;
                long seconds = totalSeconds % 60;

                String countdown = String.format(
                        Locale.getDefault(),
                        "%d gün   %02d:%02d:%02d",
                        days,
                        hours,
                        minutes,
                        seconds
                );

                countdownPaint.setTextSize(17f * density);
                countdownPaint.setColor(
                        Color.rgb(255, 210, 125)
                );

                canvas.drawText(
                        countdown,
                        centerX,
                        titleY + 25f * density,
                        countdownPaint
                );

                countdownPaint.setTextSize(10f * density);
                countdownPaint.setColor(
                        Color.rgb(255, 239, 205)
                );

                canvas.drawText(
                        "15 MAYIS 2027  •  SONSUZLUĞA EVET",
                        centerX,
                        titleY + 44f * density,
                        countdownPaint
                );
            }

            countdownPaint.setShadowLayer(
                    0, 0, 0, Color.TRANSPARENT
            );
        }

        // IŞILTILAR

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

        // ANDROID YAŞAM DÖNGÜSÜ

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
