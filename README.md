# HayalOS Orbit — Android TV Launcher

Yörünge (Orbit) mantığıyla çalışan, özgün tasarımlı bir Android TV ana ekran uygulaması.

## Özellikler
- **Orbit ana ekran:** Uygulamalar sonsuz bir yörüngede döner. Sol/Sağ döndürür, OK açar.
- **Sahneler:** Tümü, Favoriler, Sinema, Oyun, Müzik, Araçlar. Her sahne uygulamaları süzer ve renk temasını değiştirir.
- **Cihaz paneli:** Bellek, depolama ve ağ göstergeleri, hızlı sistem kısayolları, en çok kullanılan uygulamalar.
- **Uygulama yönetimi:** Favori, gizle, uygulama bilgisi, kaldır. Uzun basma veya Orbit altındaki düğmelerle.
- **Arama**, **bildirim merkezi** (isteğe bağlı izinle), animasyonlu arka planlar (Aurora, Yıldız tozu, OLED).
- **Ayarlar:** palet, arka plan, animasyon, saat biçimi, orbit boyutu/eğimi, sıralama ve daha fazlası. Hepsi gerçekten çalışır ve kalıcıdır.
- İnternet izni yok, yedekleme kapalı, veriler cihazda kalır.

## Derleme
GitHub Actions `main` dalına her push'ta debug APK üretir: **Actions → HayalOS Android APK → Artifacts**.
Yerelde: JDK 17, Android SDK 35, Gradle 8.9 ile `gradle assembleDebug`.
