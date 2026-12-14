# Ferhat & Melanie — Gerçek Android Canlı Duvar Kağıdı (Live Wallpaper)

Bu proje **kısayol / HTML değil**, Android'in kendi `WallpaperService` API'sini kullanan gerçek bir Canlı Duvar Kağıdıdır.
Xiaomi 13 / HyperOS / Android 13+ ile uyumludur.

## İçinde ne var?
- Krem zemin + altın çerçeve + köşe süslemeleri (davetiye dili)
- Ortada mühür: F & M — 15.05.2027
- Ferhat & Melanie isimleri, 15 Mayıs 2027 / 15 Mai 2027
- **CANLI geri sayım:** Gün • Saat • Dakika • Saniye, her saniye güncellenir
- Düşen altın yaprak / ışıltı animasyonu, dokununca ışıltı patlaması
- Ana ekran kaydırınca hafif paralaks
- Ayarlar: yaprak aç/kapa, saniye aç/kapa, dil (TR / FR / TR+FR)
- Hedef tarih: 15 Mayıs 2027, 14:00 Europe/Paris

## APK'yı GitHub'da alma - EVET, GitHub yapıyor (telefona / bilgisayara hiçbir şey kurmadan - ÖNERİLEN)

1. Bu klasörün tamamını GitHub'a yükleyin (yeni repo, `main` dalı).
   - GitHub'da: New repository → Upload files → bu klasördeki her şeyi sürükleyin.
2. GitHub'da repo → **Actions** sekmesi → **Build APK** → Run / otomatik çalışmasını bekleyin.
3. Bitince **Artifacts** → `Ferhat-Melanie-LiveWallpaper-APK` → indirin.
4. İnen ZIP içindeki `app-debug.apk` dosyasını Xiaomi 13'e gönderin (WhatsApp / USB / Drive).

## Telefonda kurulum (Xiaomi 13 / HyperOS)

1. `app-debug.apk` dosyasına dokunun → **Yükle** → Bilinmeyen kaynak uyarısı çıkarsa **İzin ver**.
2. Uygulama açılınca **CANLI DUVAR KAĞIDINI SEÇ VE AYARLA** butonuna basın.
   - Alternatif: **Ayarlar → Duvar Kağıdı → Canlı Duvar Kağıtları → Ferhat & Melanie Düğün**
3. Önizlemede **Duvar Kağıdını Ayarla** → **Ana ekran** (isterseniz Ana ekran + Kilit ekranı) seçin.
4. Ana ekrana dönün. İsimler, tarih ve geri sayım canlı olarak görünür.

### Önemli HyperOS notları
- Geri sayımın durmaması için: **Ayarlar → Uygulamalar → Ferhat & Melanie → Pil tasarrufu → Kısıtlama yok** yapın.
- Duvar kağıdı görünmüyorsa: Ana ekranda boş alana uzun basın → Duvar Kağıdı → Canlı Duvar Kağıtları'ndan tekrar seçin.
- Kilit ekranı + Ana ekran ikisini de seçerseniz ikisinde de görünür.

## Bilgisayarda derleme (Android Studio)

1. Android Studio → Open → bu klasörü seçin.
2. Gradle sync bitince: **Build → Build App Bundle(s) / APK(s) → Build APK(s)**
3. `app/build/outputs/apk/debug/app-debug.apk` oluşur.

## Dosyalar
- `app/src/main/java/.../FerhatMelanieWallpaperService.java` — Canlı duvar kağıdının kendisi (Canvas çizimi)
- `app/src/main/java/.../MainActivity.java` — Kurulum ekranı, canlı duvar kağıdı seçiciyi açar
- `app/src/main/AndroidManifest.xml` — BIND_WALLPAPER servisi
- `.github/workflows/build-apk.yml` — GitHub Actions ile otomatik APK derleme


## GitHub'da derleme notu
GitHub Actions, JDK 17 + Android SDK + Gradle 8.2'yi kendisi kurup `gradle assembleDebug` çalıştırır. Senden Android Studio / SDK kurmanı istemez. `gradlew` dosyasına gerek yoktur.

## GitHub'da APK nasil yapilir? (ONEMLI - 2 yol)

EVET, GitHub ucretsiz sunucusunda APK'yi kendisi derliyor. Sen Android Studio kurmuyorsun.

### Yol A - En garantili (GitHub web'de 30 saniye)
1. Bu ZIP'teki dosyalari GitHub repo'na yukle (main dali).
2. GitHub'da repo -> **Add file -> Create new file**
3. Dosya adina sunu yaz: `.github/workflows/build-apk.yml`
4. Icine `GITHUB-WORKFLOW-build-apk.yml` dosyasinin icindekini kopyala-yapistir -> **Commit**
5. Repo -> **Actions** sekmesi -> **Build APK** calisecek -> yesil tik olunca **Artifacts** -> `Ferhat-Melanie-LiveWallpaper-APK` -> indir -> icinden `app-debug.apk` cikar.

### Yol B - Otomatik
Eger `.github` klasoru yuklemede geldiyse, dosyalari yukler yuklemez Actions otomatik baslar. Baslamazsa Yol A'yi yap.

### Sonuc ne?
- `app-debug.apk` (imzali degil ama telefona kurulabilen Debug APK, Play Store icin degil, kendi telefonun icin)
- Yaklasik 1-3 dakika surer.
- Ucretsiz. GitHub hesabinin olmasi yeterli.
