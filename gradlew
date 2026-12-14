#!/bin/sh
# Bu projede GitHub Actions Gradle'i kendisi kuruyor.
# Bilgisayarinda Gradle kuruluysa:  gradle assembleDebug
# Android Studio'da: Build -> Build APK(s)  yeterli.
# Gradle Wrapper jar'i bu pakette yok, o yuzden bu dosya tek basina derlemez.
echo "GitHub Actions kullaniyorsan bu dosyaya gerek yok."
echo "Bilgisayarda derlemek icin: gradle assembleDebug  veya Android Studio ile Build APK(s)"
exec gradle "$@"
