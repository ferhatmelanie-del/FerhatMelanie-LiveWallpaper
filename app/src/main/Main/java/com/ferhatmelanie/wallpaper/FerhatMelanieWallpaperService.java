package com.ferhatmelanie.wallpaper;

import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.service.wallpaper.WallpaperService;
import android.view.MotionEvent;
import android.view.SurfaceHolder;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

/**
 * GERCEK Android Live Wallpaper.
 * WebView / kisayol degil. Dogrudan Canvas ile cizilir, Xiaomi 13 / HyperOS ile uyumlu.
 * Davetiye: krem zemin, altin cerceve, muhur (F & M), Ferhat & Melanie, 15 Mayis 2027, canli geri sayim.
 */
public class FerhatMelanieWallpaperService extends WallpaperService {

    @Override
    public Engine onCreateEngine() {
        return new FerhatEngine();
    }

    private class FerhatEngine extends Engine {

        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Runnable drawRunnable = new Runnable() {
            @Override public void run() { draw(); }
        };
        private boolean visible = false;
        private float xOffset = 0.5f; // parallax icin
        private final Random random = new Random();
        private final List<Petal> petals = new ArrayList<>();
        private long lastPetalTime = 0;
        private int width = 1080;
        private int height = 2400;

        // Davetiye renkleri - orijinal davetiyeye yakin krem + altin + koyu yesil
        private final int CREAM = Color.parseColor("#FDF8F0");
        private final int CREAM2 = Color.parseColor("#F3EAD9");
        private final int GOLD = Color.parseColor("#C9A86A");
        private final int GOLD_DARK = Color.parseColor("#A67C3B");
        private final int GREEN = Color.parseColor("#2F4A3A");
        private final int INK = Color.parseColor("#2B2B2B");
        private final int SOFT = Color.parseColor("#8A7A5A");

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private static class Petal {
            float x, y, size, speed, sway, phase, rot, rotSpeed;
            int alpha;
        }

        @Override
        public void onCreate(SurfaceHolder surfaceHolder) {
            super.onCreate(surfaceHolder);
            setTouchEventsEnabled(true);
        }

        @Override
        public void onVisibilityChanged(boolean visible) {
            this.visible = visible;
            if (visible) {
                handler.post(drawRunnable);
            } else {
                handler.removeCallbacks(drawRunnable);
            }
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int w, int h) {
            super.onSurfaceChanged(holder, format, w, h);
            this.width = w;
            this.height = h;
            initPetals();
        }

        @Override
        public void onOffsetsChanged(float xOffset, float yOffset,
                                     float xOffsetStep, float yOffsetStep,
                                     int xPixelOffset, int yPixelOffset) {
            super.onOffsetsChanged(xOffset, yOffset, xOffsetStep, yOffsetStep, xPixelOffset, yPixelOffset);
            this.xOffset = xOffset;
        }

        @Override
        public void onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                // Dokununca kucuk isilti patlamasi
                for (int i = 0; i < 12; i++) {
                    Petal p = new Petal();
                    p.x = event.getX() + (random.nextFloat() - 0.5f) * 220;
                    p.y = event.getY() + (random.nextFloat() - 0.5f) * 220;
                    p.size = 4 + random.nextFloat() * 10;
                    p.speed = 0.6f + random.nextFloat() * 1.2f;
                    p.sway = random.nextFloat() * 2;
                    p.phase = random.nextFloat() * 6.28f;
                    p.rot = random.nextFloat() * 360;
                    p.rotSpeed = (random.nextFloat() - 0.5f) * 6;
                    p.alpha = 255;
                    petals.add(p);
                }
            }
            super.onTouchEvent(event);
        }

        private void initPetals() {
            if (!petals.isEmpty()) return;
            for (int i = 0; i < 28; i++) {
                Petal p = new Petal();
                p.x = random.nextFloat() * width;
                p.y = random.nextFloat() * height;
                p.size = 3 + random.nextFloat() * 9;
                p.speed = 0.35f + random.nextFloat() * 0.9f;
                p.sway = 0.5f + random.nextFloat() * 1.5f;
                p.phase = random.nextFloat() * 6.28f;
                p.rot = random.nextFloat() * 360;
                p.rotSpeed = (random.nextFloat() - 0.5f) * 3;
                p.alpha = 70 + random.nextInt(90);
                petals.add(p);
            }
        }

        private void draw() {
            SurfaceHolder holder = getSurfaceHolder();
            Canvas canvas = null;
            try {
                canvas = holder.lockCanvas();
                if (canvas != null) {
                    drawFrame(canvas);
                }
            } finally {
                if (canvas != null) {
                    try { holder.unlockCanvasAndPost(canvas); } catch (Exception ignored) {}
                }
            }
            handler.removeCallbacks(drawRunnable);
            if (visible) {
                // Geri sayim saniyelik + yapraklar akici olsun diye 33ms (~30fps).
                // HyperOS pil optimizasyonu icin gorunmezken tamamen durur.
                handler.postDelayed(drawRunnable, 33);
            }
        }

        private SharedPreferences prefs() {
            return PreferenceManager.getDefaultSharedPreferences(FerhatMelanieWallpaperService.this);
        }

        private void drawFrame(Canvas canvas) {
            boolean petalsOn = true;
            boolean showSeconds = true;
            String lang = "both";
            try {
                SharedPreferences p = prefs();
                petalsOn = p.getBoolean("petals", true);
                showSeconds = p.getBoolean("show_seconds", true);
                lang = p.getString("language", "both");
            } catch (Exception ignored) {}

            float w = width;
            float h = height;
            float cx = w / 2f;
            // Parallax: ana ekran kaydikca zemin cok hafif kayar (max 30px)
            float parallax = (xOffset - 0.5f) * 60f;

            // 1) Zemin - krem degrade
            Paint bg = new Paint();
            bg.setShader(new LinearGradient(0, 0, 0, h, CREAM, CREAM2, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, bg);

            // 2) Cok hafif doku - buyuk yumusak daireler
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.parseColor("#F9EEDD"));
            canvas.drawCircle(cx + parallax, h * 0.12f, w * 0.55f, paint);
            canvas.drawCircle(cx - parallax, h * 0.88f, w * 0.60f, paint);

            // 3) Dis altin cerceve + ic ince cerceve (davetiye cercevesi)
            float m = w * 0.055f;
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(GOLD);
            paint.setStrokeWidth(w * 0.006f);
            RectF outer = new RectF(m, h * 0.045f, w - m, h * 0.955f);
            canvas.drawRoundRect(outer, 28, 28, paint);
            paint.setStrokeWidth(2f);
            paint.setColor(GOLD_DARK);
            RectF inner = new RectF(m + w * 0.022f, h * 0.045f + w * 0.022f, w - m - w * 0.022f, h * 0.955f - w * 0.022f);
            canvas.drawRoundRect(inner, 22, 22, paint);

            // Koselerde kucuk suslemeler (elmas / nokta)
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(GOLD);
            float cs = w * 0.018f;
            float[][] corners = {
                {outer.left + w*0.04f, outer.top + h*0.02f},
                {outer.right - w*0.04f, outer.top + h*0.02f},
                {outer.left + w*0.04f, outer.bottom - h*0.02f},
                {outer.right - w*0.04f, outer.bottom - h*0.02f},
            };
            for (float[] c : corners) {
                canvas.save();
                canvas.translate(c[0], c[1]);
                canvas.rotate(45);
                canvas.drawRect(-cs/2, -cs/2, cs/2, cs/2, paint);
                canvas.restore();
            }

            // 4) Ust yazi - Bizim Gunumuz / Notre Jour
            float topY = h * 0.115f;
            drawCentered(canvas, "✦  BİZİM GÜNÜMÜZ  •  NOTRE JOUR  ✦", cx + parallax*0.4f, topY, w*0.036f, GREEN, true, 2f);

            // 5) MUHUR - ortada daire, F & M
            float sealCy = h * 0.235f;
            float sealR = Math.min(w, h) * 0.155f;
            // Dis halka
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(GOLD);
            paint.setStrokeWidth(w * 0.008f);
            canvas.drawCircle(cx, sealCy, sealR, paint);
            paint.setStrokeWidth(2f);
            canvas.drawCircle(cx, sealCy, sealR - w*0.025f, paint);
            // Ic dolgu
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.parseColor("#FFFBF2"));
            canvas.drawCircle(cx, sealCy, sealR - w*0.032f, paint);
            // Muhur harfleri
            drawCentered(canvas, "F  &  M", cx, sealCy - sealR*0.08f, sealR*0.62f, GREEN, true, 0f);
            drawCentered(canvas, "—  15 . 05 . 2027  —", cx, sealCy + sealR*0.52f, sealR*0.22f, GOLD_DARK, true, 1f);
            // Muhur altinda kucuk cizgi + nokta
            paint.setColor(GOLD);
            canvas.drawLine(cx - sealR*0.7f, sealCy + sealR*1.28f, cx + sealR*0.7f, sealCy + sealR*1.28f, paint);

            // 6) ISIMLER - en buyuk, davetiyenin kalbi
            float nameY = h * 0.435f;
            // Script hissi icin italik serif
            drawCentered(canvas, "Ferhat", cx, nameY, w*0.135f, INK, false, 0f);
            // & altin
            drawCentered(canvas, "&", cx, nameY + w*0.135f, w*0.075f, GOLD_DARK, true, 0f);
            drawCentered(canvas, "Melanie", cx, nameY + w*0.135f + w*0.135f, w*0.135f, INK, false, 0f);

            // 7) TARIH - 15 Mayis 2027
            float dateY = nameY + w*0.135f + w*0.135f + h*0.045f;
            drawCentered(canvas, "15  MAYIS  2027", cx, dateY, w*0.062f, GREEN, true, 3f);
            drawCentered(canvas, "15  MAI  2027  •  SAINT-SAVINIEN", cx, dateY + h*0.022f, w*0.031f, SOFT, true, 1f);

            // 8) Hikaye cumlesi - kisa, 2 satir
            float storyY = dateY + h*0.055f;
            drawCentered(canvas, "Göl kenarında başlayan hikayemiz,", cx, storyY, w*0.036f, INK, false, 0f);
            drawCentered(canvas, "en sevdiklerimizle taçlanıyor.", cx, storyY + h*0.021f, w*0.036f, INK, false, 0f);

            // 9) GERI SAYIM - 4 kutu, CANLI
            long diff = getRemainingMillis();
            long days = TimeUnit.MILLISECONDS.toDays(diff);
            long hours = TimeUnit.MILLISECONDS.toHours(diff) % 24;
            long minutes = TimeUnit.MILLISECONDS.toMinutes(diff) % 60;
            long seconds = TimeUnit.MILLISECONDS.toSeconds(diff) % 60;
            if (diff < 0) { days = 0; hours = 0; minutes = 0; seconds = 0; }

            String[] labelsTr = {"GÜN", "SAAT", "DAKİKA", "SANİYE"};
            String[] labelsFr = {"JOURS", "HEURES", "MIN", "SEC"};
            String[] values = {
                String.format(Locale.US, "%02d", days),
                String.format(Locale.US, "%02d", hours),
                String.format(Locale.US, "%02d", minutes),
                String.format(Locale.US, "%02d", seconds)
            };
            int count = showSeconds ? 4 : 3;

            float countdownTop = storyY + h*0.045f;
            float boxW = (w * 0.80f - (count - 1) * w*0.025f) / count;
            float boxH = h * 0.082f;
            float totalW = boxW * count + (count - 1) * w*0.025f;
            float startX = cx - totalW/2f;

            // Baslik
            String countTitle = "DÜĞÜNE KALAN  •  COMPTE À REBOURS";
            if ("tr".equals(lang)) countTitle = "DÜĞÜNE KALAN SÜRE";
            if ("fr".equals(lang)) countTitle = "COMPTE À REBOURS";
            drawCentered(canvas, countTitle, cx, countdownTop - h*0.012f, w*0.032f, GOLD_DARK, true, 1f);

            for (int i = 0; i < count; i++) {
                float bx = startX + i * (boxW + w*0.025f);
                RectF box = new RectF(bx, countdownTop, bx + boxW, countdownTop + boxH);
                // Kutu
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.WHITE);
                paint.setAlpha(235);
                canvas.drawRoundRect(box, 18, 18, paint);
                paint.setAlpha(255);
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(GOLD);
                paint.setStrokeWidth(2.5f);
                canvas.drawRoundRect(box, 18, 18, paint);
                // Deger - buyuk
                drawCentered(canvas, values[i], bx + boxW/2f, countdownTop + boxH*0.58f, boxW*0.42f, INK, true, 0f);
                // Etiket
                String lab = labelsTr[i];
                if ("fr".equals(lang)) lab = labelsFr[i];
                if ("both".equals(lang)) lab = labelsTr[i] + " • " + labelsFr[i];
                drawCentered(canvas, lab, bx + boxW/2f, countdownTop + boxH*0.86f, w*0.024f, SOFT, true, 0f);
            }

            // 10) Alt bilgi - RSVP hatirlatma
            float bottomY = h * 0.915f;
            drawCentered(canvas, "RSVP  •  15 MART 2027'YE KADAR", cx, bottomY, w*0.031f, GREEN, true, 1f);
            drawCentered(canvas, "Ferhat  ♥  Melanie", cx, bottomY + h*0.020f, w*0.035f, GOLD_DARK, false, 0f);

            // 11) Yapraklar / isiltilar - en ustte, hafif
            if (petalsOn) {
                long now = System.currentTimeMillis();
                float t = now / 1000f;
                for (Petal p : petals) {
                    p.y += p.speed;
                    p.x += (float) Math.sin(t + p.phase) * p.sway * 0.35f;
                    p.rot += p.rotSpeed;
                    if (p.y > h + 20) { p.y = -20; p.x = random.nextFloat() * w; }
                    if (p.y < -30) { p.y = h + 20; }
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(GOLD);
                    paint.setAlpha(p.alpha);
                    canvas.save();
                    canvas.translate(p.x, p.y);
                    canvas.rotate(p.rot);
                    // Kucuk yaprak / elips
                    canvas.drawOval(new RectF(-p.size/2, -p.size*0.28f, p.size/2, p.size*0.28f), paint);
                    canvas.restore();
                    paint.setAlpha(255);
                }
                // Arada yeni isilti ekle
                if (now - lastPetalTime > 1800 && petals.size() < 45) {
                    lastPetalTime = now;
                    Petal p = new Petal();
                    p.x = random.nextFloat() * w;
                    p.y = -10;
                    p.size = 3 + random.nextFloat() * 7;
                    p.speed = 0.4f + random.nextFloat() * 0.8f;
                    p.sway = 0.6f + random.nextFloat() * 1.2f;
                    p.phase = random.nextFloat() * 6.28f;
                    p.rot = random.nextFloat() * 360;
                    p.rotSpeed = (random.nextFloat() - 0.5f) * 3;
                    p.alpha = 80 + random.nextInt(80);
                    petals.add(p);
                }
            }
        }

        private long getRemainingMillis() {
            // Dugun: 15 Mayis 2027, 14:00 Europe/Paris (davetiyedeki gun)
            Calendar target = Calendar.getInstance(TimeZone.getTimeZone("Europe/Paris"));
            target.set(2027, Calendar.MAY, 15, 14, 0, 0);
            target.set(Calendar.MILLISECOND, 0);
            return target.getTimeInMillis() - System.currentTimeMillis();
        }

        private void drawCentered(Canvas canvas, String text, float cx, float y, float textSize, int color, boolean bold, float letterSpacing) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
            paint.setTextSize(textSize);
            paint.setTextAlign(Paint.Align.CENTER);
            // Davetiye hissi: serif + italik karisim
            Typeface base = Typeface.create("serif", bold ? Typeface.BOLD : Typeface.NORMAL);
            paint.setTypeface(base);
            if (letterSpacing != 0) {
                try { paint.setLetterSpacing(letterSpacing * 0.08f); } catch (Exception ignored) {}
            } else {
                try { paint.setLetterSpacing(0); } catch (Exception ignored) {}
            }
            // Yazi golgesi - okunabilirlik icin cok hafif
            paint.setShadowLayer(2f, 0, 1f, Color.parseColor("#22000000"));
            canvas.drawText(text, cx, y, paint);
            paint.setShadowLayer(0, 0, 0, 0);
            try { paint.setLetterSpacing(0); } catch (Exception ignored) {}
        }
    }
}
