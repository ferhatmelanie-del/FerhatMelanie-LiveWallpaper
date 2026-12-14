package com.ferhatmelanie.wallpaper;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Acilis ekrani: kullaniciyi dogrudan Android Canli Duvar Kagidi secicisine goturur.
 * Bu activity sadece yonlendirir, duvar kagidi kendisi WallpaperService'tir.
 */
public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 64, 48, 48);
        root.setBackgroundColor(Color.parseColor("#FDF8F0"));
        root.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView title = new TextView(this);
        title.setText("Ferhat  &  Melanie");
        title.setTextSize(32);
        title.setTextColor(Color.parseColor("#2F4A3A"));
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 16);

        TextView sub = new TextView(this);
        sub.setText("15 Mayıs 2027  •  15 Mai 2027\nCanlı Duvar Kağıdı");
        sub.setTextSize(18);
        sub.setTextColor(Color.parseColor("#A67C3B"));
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 0, 0, 32);

        TextView how = new TextView(this);
        how.setText("Nasıl kurulur?\n\n1) Alttaki butona basın.\n2) Listeden \"Ferhat & Melanie Düğün\"ü seçin.\n3) \"Duvar Kağıdını Ayarla\" → Ana Ekran seçin.\n\nXiaomi / HyperOS:\nAyarlar → Duvar Kağıdı → Canlı Duvar Kağıtları yolundan da seçebilirsiniz.\n\nNot: Bu gerçek bir Canlı Duvar Kağıdıdır (WallpaperService). Ana ekranda ikon / kısayol oluşturmaz, duvar kağıdının kendisi olur.");
        how.setTextSize(16);
        how.setTextColor(Color.parseColor("#2B2B2B"));
        how.setPadding(0, 0, 0, 32);

        Button btn = new Button(this);
        btn.setText("CANLI DUVAR KAĞIDINI SEÇ VE AYARLA");
        btn.setTextSize(16);
        btn.setBackgroundColor(Color.parseColor("#C9A86A"));
        btn.setTextColor(Color.WHITE);
        btn.setPadding(24, 24, 24, 24);
        btn.setOnClickListener(v -> openPicker());

        Button btn2 = new Button(this);
        btn2.setText("Ayarlar (Yaprak / Dil / Saniye)");
        btn2.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));

        root.addView(title);
        root.addView(sub);
        root.addView(how);
        root.addView(btn);
        root.addView(btn2);
        scroll.addView(root);
        setContentView(scroll);
    }

    private void openPicker() {
        try {
            Intent intent = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
            intent.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    new ComponentName(this, FerhatMelanieWallpaperService.class));
            startActivity(intent);
        } catch (Exception e) {
            // Eski cihazlarda fallback: genel duvar kagidi secici
            Intent intent = new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER);
            startActivity(intent);
        }
    }
}
