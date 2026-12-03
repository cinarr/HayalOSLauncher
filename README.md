# HAYALOS — COSMIC INFINITY (v6.0.0)
**BEYOND THE SCREEN** · Android TV / Google TV / TV Box ana ekran (HOME) uygulaması

Kotlin + Jetpack Compose · minSdk 26 · paket: `com.hayalos.launcher`

## 5 ana ekran stili × 5 renk teması
Ana ekran stili ve renk teması birbirinden bağımsızdır (toplam 25 birleşim).
- **Stiller:** SİNEMA, MERKEZ, ŞERİT, VİTRİN, SAHNE (düzen, köşe yuvarlaklığı, saat ve dock biçimi)
- **Renk temaları:** COSMIC, AURORA, OKYANUS, OBSİDYEN, GÜN BATIMI (arka plan ve renk paleti)
Eski kayıtlı temalar otomatik olarak en yakın stil + renge taşınır.

Stil: Ayarlar → Genel → Ana ekran stili (CH+/CH− de değiştirir). Renk: Renk teması (üst çubuk düğmesi, hızlı ayarlar, kontrol merkezi).

## Gerçek çalışan özellikler
- Ana ekran widget'ları: saat/tarih, **hava durumu** (Open-Meteo, internet gerekir), **namaz vakitleri** (çevrimdışı astronomik hesap, 24 şehir), sistem durumu (RAM/depolama/pil/ağ), **şu an çalan medya** (MediaSession + oynat/duraklat/önceki/sonraki), son uygulamalar, favoriler, hızlı erişim, durum simgeleri (Wi‑Fi, Bluetooth, USB, pil, bildirim sayacı)
- Wi‑Fi / Bluetooth / ses simgelerine basınca telefon tarzı Hızlı Ayarlar paneli açılır (ses kaydırıcısı ve sessize alma gerçek çalışır)
- Yeni widget'lar: analog saat, takvim, dünya saati, kişisel not, zamanlayıcı
- Akıllı sahneler: Sinema, Oyun, Gece, Minimal, Tasarruf, Varsayılan
- Widget Studio: her widget'ı aç/kapat
- Uygulama merkezi: Tümü, Kullanıcı, Sistem, Oyun, Medya, Favoriler, Son kullanılan, Son yüklenen, Gizli · arama · sıralama
- Uygulama menüsü (uzun bas / Menü tuşu): favori, dock'a ekle/çıkar/taşı, yeniden adlandır, gizle, uygulama bilgisi, kaldır
- Dock, Orbit (dairesel gezinme), kontrol merkezi (Menü tuşu), bildirim merkezi, açılış animasyonu
- Ayarlar kalıcıdır; JSON yedekleme/geri yükleme (bozuk yedek kontrolü), tuş test ekranı
- Veri bulunamazsa sahte bilgi gösterilmez. Veriler cihazda kalır.

## v5 ile eklenenler
- **Profiller**: Ana / Çocuk / Misafir, SHA-256 PIN, ayrı ayarlar-favoriler-dock
- **Remote Mapper**: renkli/medya/rakam tuşlarına eylem atama (yalnızca HayalOS öndeyken)
- **İnteraktif kartlar**: hava ve namaz kartları odaklanılabilir, OK ile **Kart merkezi** açılır; **haber (RSS, HTTPS)** kartı otomatik döner, OK ile haberi tarayıcıda açar; **döviz** kartı (USD/EUR/GBP→TRY, ECB/Frankfurter) animasyonlu değer ve değişim oku; **Devam et** kartı (HayalOS'tan açılan video/müzik uygulamaları)
- **Dock**: 1–3 sıra, 6 stil (Tema, Cam hap, Yüzen, Minimal, Klasik, Keskin), parlama, simge biçimi/boyut/arka plan/etiket
- **Icon Studio** (simge biçimi, arka plan, boyut) ve **Duvar kâğıdı merkezi** (dosya seçici veya klasörden görsel, profil başına, karartma, bulanıklık [Android 12+], doldur/sığdır)
- **Ses kontrol merkezi** (Standart/Sinema/Gece/Müzik/Kullanıcı medya ses profilleri, açılış sesi; diyalog güçlendirme Android'de olmadığı için sunulmaz), **Fotoğraf çerçevesi** widget'ı, haber kaynağı olarak BBC Spor (skor değil, başlık), birim testleri (CI'da çalışır)
- **Özel simge** (uygulamaya uzun bas → Özel simge seç, profil başına), **video çerçevesi** (sessiz, döngü), **özel RSS adresi** (yalnızca https)
- **Maç sonuçları** kartı (TheSportsDB herkese açık anahtar, son oynanan maçlar; canlı skor değildir) ve **tema bazlı duvar kâğıdı**, **günlük duvar kâğıdı** (çerçeve fotoğraflarından, her gün sıradaki)
- **Güncelleme sistemi:** açılışta ve 6 saatte bir GitHub sürümlerine bakar (kapatılabilir); yeni sürümde durum çubuğunda simge, bildirim merkezinde satır, Android bildirimi (izin varsa) ve toast. APK kurulumunu Android onaylar.
- **Bildirim merkezi:** olay tabanlı yenileme (yoklama yok), bildirime OK ile aç, tek tek silme, tümünü temizleme
- **Hız:** uygulama arka plandayken hava, haber, döviz, spor, medya ve sistem yoklaması durur
- **LeTa Launcher esinli özellikler:** odak ışığı (odaktaki uygulamanın baskın rengi arka planı aydınlatır), canlı hava sahnesi (gerçek havaya göre yağmur/kar/sis/güneş/yıldızlı gece), tema belleği (her tema kendi simge/odak/dock ayarını hatırlar), kanal tuşlarıyla (CH+/CH-) tema değiştirme, simge plakaları (fildişi, koyu), 4 seviye duvar kâğıdı bulanıklığı, fotoğraf çerçevesinde tablo çerçevesi ve paspartu
- **Oyun odası** (XOX: hiç kaybetmeyen minimax; Dört Taş), **çocuk süre sınırı** (Android kullanım istatistiği, PIN ile süre ekleme; açık uygulamayı durdurmaz), **telefonla düzenleme** (yerel ağ, 6 haneli kod, yalnızca sayfa açıkken)
- **TV güvenli alanı** ayarı, **Performance Lab** (RAM grafiği, açılış süreleri, yığın belleği), **TV Input Manager** (cihazın bildirdiği girişler), **Update Center** (GitHub sürüm denetimi; kurulumu Android onaylar), **Güvenlik (ADB)** sekmesi (salt okunur durum + sistem ekranlarına kısayol)

## Yapılmayanlar (bilinçli)
Plex/Jellyfin/Kodi/Home Assistant bağlantıları (sunucu olmadan doğrulanamadığı için), gerçek canlı skorlar (ücretli API gerekir), sürükle-bırak widget düzeni (düzenler temaya özgü sabittir), Room/DataStore geçişi (mevcut kullanıcı verisini riske atmamak için SharedPreferences korundu), simge paketleri.

## Derleme
GitHub Actions her `main` push'unda debug APK üretir: Actions → HayalOS Android APK → Artifacts.
Yerelde: JDK 17, Android SDK 35, Gradle 8.9 → `gradle assembleDebug`.


## v6.5 — İçerik önerileri
Ana ekranda Android TV'nin "Sıradaki" ve önizleme içeriklerini (film, dizi, kanal) hareketli afiş kartlarıyla gösteren **İçerik önerileri** şeridi. Veri uygulamaların sisteme verdiği öneriler olduğundan, Android bu okuma iznini yalnızca varsayılan ana ekrana verebilir; izin yoksa şerit bunu açıkça yazar, sahte içerik göstermez. Afişler yalnızca HTTPS veya sistem içeriğinden alınır. Widget Merkezi'nden kapatılabilir.

## v7.0 — SİNEMA ana ekranı
Hedef tasarıma göre yeniden yazılan ilk stil: sinematik büyük öneri alanı (Android TV "Sıradaki"/önizleme verisinden, 8 sn'de bir otomatik geçiş, yavaş yakınlaşma animasyonu), sol menü, öne çıkan uygulama kartları, **Sıradaki öneriler** şeridi, sonraki namaz kartı, Kur'an kartı ve cam hızlı erişim dock'u.
Dürüst notlar: Kur'an kartı yalnızca yüklü bir Kur'an uygulaması varsa onu açar (sahte ayet/ilerleme göstermez); IMDb puanı, yaş sınırı gibi etiketler öneri verisinde olmadığı için gösterilmez; önerileri Android yalnızca varsayılan ana ekrana açabilir.

## v7.1
ŞERİT, VİTRİN ve SAHNE stillerinin büyük kapak alanı da Android TV önerisi varsa aynı sinematik kapağı gösterir; öneri yoksa önceki gradyan kapağa döner.

## v7.2 — Güncelleme merkezi
- **Uygulama içi güncelleme:** yeni sürüm GitHub'dan indirilir, SHA-256 doğrulanır, Android'in kendi kurulum onayıyla kurulur (APK'yı elle indirmek gerekmez). Kurulum için HayalOS'a "bilinmeyen kaynaklardan yükleme" izni gerekir; ekran otomatik açılır.
- **Önce / Sonra** karşılaştırması, indirme ilerlemesi, **Yenilikler / Düzeltmeler** notları. Güncellemeden sonraki ilk açılışta da gösterilir.
- Sürüm notları `app/src/main/assets/CHANGELOG.md` dosyasından gelir; CI her yeni `versionName` için GitHub Release oluşturup APK'yı ekler. **Her yayında versionName artırılmalı ve CHANGELOG'a bölüm eklenmelidir.**
- Sürümler artık depodaki sabit anahtarla (`app/hayalos-release.jks`) imzalanır; böylece güncellemeler üstüne kurulur. Depo herkese açık olduğundan bu anahtar gizli değildir: ciddi dağıtım için anahtarı GitHub Secrets'a taşıyın.
