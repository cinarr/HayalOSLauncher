## 8.35.0 — 2026-12-15
### Yenilikler
- Canlı TV oynatıcısı yeni referans görsele göre baştan yapıldı: tam ekran video üstünde sol üstte HAYALOS işareti, üst ortada "Yayın akışı" çubuğu (kanal logosu, ŞİMDİ + ilerleme çubuğu ve sıradaki üç program), sağ üstte CANLI rozeti, saat ve "KB/s · çözünürlük · FPS" satırı
- Sağ kenarda ARAÇLAR (ses dili, altyazı, kalite, görüntü, hız, uyku zamanlayıcısı, önceki kanal, yeniden yükle, rehberi yenile) ve KÜTÜPHANE (favoriler, son izlenenler, kayıtlı listeler) sekmeleri
- Altta cam panel: TV / DİZİ / FİLM / RADYO sekmeleri, listendeki gerçek gruplardan sayılı kategori çipleri (Tümü, Favori TV, Favori Radyo, Ulusal, Haber, Spor…), kanal numaralı kanal kartları ve kontrol çubuğu (oynat/duraklat, önceki/sonraki, 10 sn geri/ileri, ses, görüntü oranı, favori, pencere içinde pencere, altyazı, ses dili, hız, kalite, bilgi, kanal listesi, ebeveyn kilidi, ayarlar)
- Her değer gerçektir: rehber (XMLTV) yoksa yalnızca "Rehber bilgisi yok" yazar; çözünürlük, kare hızı ve bant oynatıcıdan okunur; kayıtlı (canlı olmayan) yayınlarda CANLI yerine KAYIT yazar
- Yayın bilgisi paneli (çözünürlük, kodek, bant, sunucu adı); ses seviyesi çubuğu (OK ile düzenle, ←/→ ile ayarla)
- Kumanda: ↑/↓ kanal değiştirir ve üst bilgiyi gösterir, OK tam paneli açar, Menü Araçlar'ı açar, rakamlarla kanal numarası, medya tuşları çalışır; Geri önce paneli, sonra arayüzü kapatır
- Pencere içinde pencere ve yayın aktarma düğmeleri yalnızca cihaz destekliyorsa görünür

## 8.34.0 — 2026-12-14
### Yenilikler
- ORBIT alt çipleri artık Türkçe içerik bölümleri: Diziler, Filmler, Kanallar, Uygulamalar. Hangi çip seçilirse seçilsin ekran aynı kalır, yalnızca kartlar o bölümün içeriğiyle değişir
- Her bölümde kartlar en son kalınan yerden başlar: Diziler/Filmler'de izlemeye devam edilenler, Kanallar'da son izlenen kanallar, Uygulamalar'da son açılan ve favori uygulamalar; ardından öneriler gelir. Seçili bölüm hatırlanır
- Bölümde hiç içerik yoksa tüm bölümlerin içeriği gösterilir ve bu altta yazılır
- Alt yazı artık "Diziler • 12 içerik" gibi gerçek sayıyı gösterir (önceki "Ruh hali" yazısı kaldırıldı)

## 8.33.1 — 2026-12-14
### Düzeltmeler
- ORBIT renkleri referans görselden ölçülen piksel değerlerine yaklaştırıldı: dış halka artık buzlu cam gibi arkadaki ışımayı yansıtır (solda turkuaz, sağda pembe), merkez halkaların arası mor ışıklı, arka plan lacivert-mor, ses küresi inci tonlu

## 8.33.0 — 2026-12-14
### Yenilikler
- ORBIT artık varsayılan ana ekran (bir kez uygulanır, renk temasın korunur). VİTRİN PRO ve diğer stiller Ayarlar → Görünüm → Ana ekran stili ile seçilir
- ORBIT referans görselle üst üste bindirilerek ölçüldü ve düzeltildi: halka çapları ve elips biçimi, merkez kart konumu, yörünge kartlarının yana yatık (kenarları dik) biçimi, çip genişlikleri, noktalı yay
- ORBIT yazıları görseldeki gibi (Continue Watching, Tonight, Family, Focus, Sport, Mood: Cozy Night, 10:42 PM, Tue, May 20); Ayarlar → Görünüm → "ORBIT yazıları" ile Türkçeye çevrilir
- Seçili ruh hali çipi görseldeki gibi parlar

## 8.32.1 — 2026-12-14
### Düzeltmeler
- Ayarlar: "Kapak geçişi" satırı ORBIT stilini de kapsadığını belirtir

## 8.32.0 — 2026-12-13
### Yenilikler
- Yeni ana ekran stili: ORBIT (Ayarlar → Görünüm → Ana ekran stili). Sol dikey ray (Ana, Canlı TV, Ara, Oyunlar, Uygulamalar, HayStore), sağ üstte profil, hava ve saat, ortada cam halkalı "İzlemeye Devam Et" kartı, yörüngede eğik dört kart, altta ruh hali çipleri (Bu Akşam, Aile, Odak, Spor) ve sağ altta ses asistanı küresi
- Kartlar VİTRİN PRO ile aynı gerçek kaynaklardan gelir: Android TV önerileri, izlemeye devam edilenler, IPTV kanalları, TMDB/Cinemeta ve film/dizi uygulamaları; içerik yoksa uydurma kart gösterilmez, nasıl dolacağı yazılır
- Ruh hali çipleri içeriği süzer (Aile: çocuk/animasyon, Odak: belgesel/haber, Spor: spor kanalları ve yayınları); uyan içerik yoksa genel öneriler gösterilir ve bu yazılır. Seçim hatırlanır
- Alt çizelge günün akışıdır: gün doğumu ve akşam vakti işaretlenir, parlak nokta şu anı gösterir; "Ruh hali" yazısı seçime ve saate göre değişir
- Kapak kartı kumandaya 20 sn dokunulmazsa kendiliğinden döner (Ayarlar → Ana ekran → Kapak geçişi); medya ileri/geri tuşları da kartı değiştirir
- Ayarlar → Genel: "Ekran yönü" (Yatay kilitli); telefon ve tabletlerde ana ekranı yatay tutar
### Teknik
- VİTRİN PRO ve ORBIT aynı içerik kaynağını (HubFeed) kullanır; VİTRİN PRO görünümü ve davranışı değişmedi

## 8.31.0 — 2026-12-12
### Yenilikler
- Oyun odası kumandayla oynanan üç yeni oyunla genişledi: 2048, Yılan ve Blok Düşür (parça düşürme oyunu); XOX, Dört Taş, Hafıza ve Mangala yerinde
- Ok tuşları ve OK ile oynanır; Geri tuşu duraklatır, duraklatma ekranından devam edilir ya da yeniden başlanır
- Her oyun için en yüksek puan cihazda saklanır
- Blok Düşür: döndürmede duvar kaydırma, 10 satırda bir hızlanma, OK ile sert bırakma, sıradaki parça önizlemesi
### Düzeltmeler
- Oyun odası sekmeleri dar ekranda yana kaydırılır

## 8.30.1 — 2026-12-12
### Düzeltmeler
- Üst menü: içerik ekrana sığmazsa artık yan kaydırılır ve odakla birlikte kayar (önceden sağdaki sekmeler kesilebiliyordu)
- Üst menü: altın ya da döviz kutusu açıkken arama ve sesli asistan yalnızca simgeye iner, böylece her şey 16:9 ekranda yan yana sığar

## 8.30.0 — 2026-12-12
### Yenilikler
- VİTRİN PRO artık varsayılan ana ekran: mevcut kullanıcılarda bir kez uygulanır, renk temasın korunur; Ayarlar → Görünüm'den istediğin stile dönebilirsin
- Referans görsele göre yeniden çizildi: yuvarlak üst menü (logo + hızlı erişim, ikonlu sekmeler, arama, Sesli Asistan, 5 günlük hava, namaz, saat, durum simgeleri), çerçeveli kapak ve sayfalayıcı, yatay "İzlemeye Devam Et" kartları, dikey raf etiketleri, renkli eğik tür çipleri, 2:1 kartlar ve eğik renkli dock
- Tasarım 1120×630 dp uzayında çizilip ekrana ölçekleniyor: TV, kutu ve farklı yoğunluklarda taşmadan tek ekrana sığar
- Dock kutularının rengi, uygulamanın kendi simgesinden hesaplanır
- Gram altın (TL) kutusu: Ayarlar'daki "Gram altın (VİTRİN PRO)" satırından açılır (varsayılan kapalı), xaus.com'dan çekilir; gösterge niteliğindedir
- HayStore: üst menüde yeni sekme. Açık kaynaklı ve resmî TV uygulamaları (SmartTube, Jellyfin, Lemuroid, TV Bro, NewPipe; Kodi, VLC, Moonlight, Netflix, YouTube ve diğerleri için Play Store bağlantısı); kategori, arama, kurulu/güncelleme durumu
- HayStore doğrudan kurulum: yalnızca listedeki projelerin kendi GitHub sürümlerinden, cihaz mimarisine uygun APK'yı indirir; paket adı ve (GitHub verirse) SHA-256 özeti doğrulanır; kurulum her zaman Android onayıyla yapılır
### Düzeltmeler
- Ana ekran kartları artık sabit dp yerine ekrana oranlı: raflar kaydırma gerektirmeden tek ekranda görünür

## 8.29.0 — 2026-12-12
### Yenilikler
- Canlı TV: Xtream Codes girişi (sunucu, kullanıcı, şifre) — M3U ve rehber adresleri otomatik oluşturulur
- Canlı TV: Listelerim — kullandığın çalma listeleri otomatik saklanır, tek tıkla geçiş, uzun basınca silme
- Canlı TV: +18 grupları gizle (kapalı gelir); ana ekran raflarında da geçerlidir
- Oynatıcı: uyku zamanlayıcısı (15 / 30 / 60 / 90 dk), önceki kanala dön (seçenekler menüsü ve kumandadaki son kanal tuşu)
- Oynatıcı: bağlantı koparsa kanalı otomatik 3 kez yeniden dener
### Düzeltmeler
- Yayın hatasında önce yeniden denenir, hata mesajı yalnızca denemeler bitince görünür

## 8.28.0 — 2026-12-12
### Yenilikler
- TMDB ile platform bazlı afiş ve içerik (Ayarlar → Genel → TMDB afiş ve içerik): kendi ücretsiz TMDB anahtarını girersen, cihazda kurulu Netflix, Prime Video, Disney+, Apple TV+, Max, Hulu, Exxen, BluTV, Tabii vb. platformların Türkiye'de popüler film ve dizileri afişli, puanlı ve türlü olarak FİLMLER / DİZİLER raflarında o uygulamanın adıyla çipli görünür; karta basınca ilgili uygulama açılır
- Platform adı TMDB listesiyle otomatik eşleşir; eşleşmeyen uygulamalar yalnızca uygulama kartı olarak kalır
- Bu ürün TMDB API'sini kullanır ancak TMDB tarafından onaylanmamış ya da sertifikalandırılmamıştır

## 8.27.0 — 2026-12-12
### Yenilikler
- VİTRİN PRO rafları artık boş kalmaz: FİLMLER, DİZİLER ve KANALLAR her zaman görünür ve cihazda kurulu film/dizi/canlı TV uygulamalarının (Netflix, Prime Video, Disney+, Hulu, Exxen, BluTV, Tabii, Stremio, Nuvio, Cloudstream, İnat TV / İnatbox, BelesTV, TV Heryerde, YouTube vb.) kartlarını gösterir; karta basınca uygulama açılır
- Uygulamaların Android TV'ye paylaştığı öneriler varsa afişli kartlar olarak bu uygulamaların adıyla çiplenir (Android bunu çoğu zaman yalnızca varsayılan ana ekrana verir)
- Çevrimiçi film/dizi önerileri (Ayarlar → Genel, kapalı gelir): Stremio Cinemeta kataloğundan afişli, puanlı, türlü popüler film ve diziler; karta basınca Stremio kuruluysa orada, değilse IMDb sayfasında açılır
### Düzeltmeler
- Raflar boşken artık nedenini açıklayan mesaj gösterilir

## 8.26.0 — 2026-12-12
### Yenilikler
- HayalOS Launcher logosu sıfırdan, temiz vektör çizimle yeniden oluşturuldu (H + oynat düğmesi, altın yörünge, gümüş HAYALOS yazısı, altın O içinde oynat simgesi, LAUNCHER); uygulama simgesi, TV afişi, sayfa başlıkları ve VİTRİN PRO üst çubuğu yeni, net ve şeffaf arka planlı logoyu kullanır
### Düzeltmeler
- Fotoğraftan kırpılan bulanık logo kenarları kaldırıldı

## 8.25.0 — 2026-12-12
### Yenilikler
- Yeni HayalOS Launcher markası: H + oynat düğmeli altın yörüngeli logo uygulama simgesi, TV afişi (banner), sayfa başlıklarındaki logo ve VİTRİN PRO üst çubuğundaki yazılı logo olarak kullanıldı
- Yeni açılış animasyonu: marka görseli yumuşakça belirir, yavaşça yakınlaşır ve görseldeki halka altın renkte dolar; herhangi bir tuşla atlanır, Ayarlar → Açılış animasyonu ile kapatılabilir
### Düzeltmeler
- Eski çizim logo tamamen yeni marka görseliyle değiştirildi

## 8.24.0 — 2026-12-10
### Yenilikler
- VİTRİN PRO yeni hedef tasarıma göre yenilendi: logo ve marka yazısı, mavi seçili ANA sekmesi, yuvarlak mikrofon düğmesi, tek kutuda hava durumu (sıcaklık + şehir), döviz, namaz vakti kutusu, saat ve bildirim rozeti
- Kapak: "ÖNE ÇIKAN" etiketi, büyük başlık, mavi İzle ve Detaylar düğmeleri, uzun nokta göstergesi
- İzlemeye Devam Et: saat simgeli başlık, kartlarda yüzde ve ilerleme çubuğu
- FİLMLER / DİZİLER / KANALLAR: simgeli etiket kartı, eğik renkli çipler ve çipleri kaydıran ok; KANALLAR'da DÜZENLE kartı
- Alt dock: Hızlı Erişim (hızlı ayarlar), uygulama grubu, Uygulamalar ve Tüm Uygulamalar düğmeleri
### Düzeltmeler
- Kısa ekranlarda uygulamalar düğmesi ikiye çıkmaz (yalnızca geniş ekranda)

## 8.23.0 — 2026-12-10
### Yenilikler
- Canlı TV: son kanalla aç (Ayarlar, kapalı gelir): açıkken SİNEMA ve VİTRİN PRO'daki Canlı TV düğmeleri kanal listesi yerine en son izlediğin kanalı doğrudan oynatır; geri tuşuyla listeye dönülür

## 8.22.0 — 2026-12-10
### Yenilikler
- VİTRİN PRO ana ekranında bir kanala uzun basınca favoriye eklenir / çıkarılır (KANALLAR rafında favoriler başa gelir)

## 8.21.0 — 2026-12-10
### Yenilikler
- Döviz kuru kutusu (Ayarlar → Saat ve selam → Döviz kuru, kapalı gelir): VİTRİN PRO üst çubuğunda USD ve EUR karşılığı TL; açınca yalnızca open.er-api.com'a kişisel veri içermeyen bir istek gider, 30 dakikada bir tazelenir
- Altın fiyatı eklenmedi: güvenilir ücretsiz bir kaynak olmadan sahte rakam göstermiyoruz

## 8.20.0 — 2026-12-10
### Yenilikler
- VİTRİN PRO hedef tasarıma yaklaştırıldı: üst çubukta logo, CANLI TV / UYGULAMALAR / İÇERİK / OYUN / AYARLAR, arama kutusu, Asistan düğmesi, 5 günlük hava, sıradaki namaz, saat ve durum simgeleri (geniş ekranlarda)
- Kapak kartı afişli: Android TV önerisinin afişi, "İzle" düğmesi, "1 / N" sayacı ve noktalar
- "İzlemeye Devam Et" 3×2 ızgara: afişli kartlar ve altın ilerleme çubuğu (izleme süresi bilinen içeriklerde), ayrıca son izlenen IPTV kanalları
- FİLMLER ve DİZİLER rafları Android TV önerilerinden (afişli) ve IPTV film/dizi kanallarından dolar; KANALLAR rafı favori kanallarla başlar ve "DÜZENLE" kartı içerir
- Alt dock eğik simge karolarına geçti
### Düzeltmeler
- Raflarda veri yoksa boş sahte kart yerine açıklayıcı mesaj gösterilir

## 8.19.0 — 2026-12-09
### Yenilikler
- VİTRİN PRO kapak kartı artık seçilen sürede (5 / 8 / 15 sn) kendiliğinden bir sonraki öneriye geçer; ayar SİNEMA ile ortaktır, Kapalı seçilirse yalnızca ‹ › ile geçilir

## 8.18.0 — 2026-12-09
### Yenilikler
- Yeni ana ekran stili VİTRİN PRO (Ayarlar → Görünüm → Ana ekran stili): üstte menü çubuğu (ANA, TV, UYG., İÇERİK, OYUN, AYAR, ARA) ve saat, kapak kartı (‹ › ve noktalarla), "İzlemeye devam et", eğik çipli FİL / DİZİ / KAN rafları ve alt dock
- Raflar IPTV listenden dolar: film ve dizi kanalları grup adlarına göre ayrılır, çipler gerçek grup adlarıdır; KAN rafı favori kanallarındır. Kanala basınca doğrudan oynatılır
- Toplam 10 stil × 8 renk = 80 tema
### Düzeltmeler
- Kapak kartında yazı ile kontrollerin üst üste binmesi önlendi (metin ve kontroller ayrı satırlarda)

## 8.17.0 — 2026-12-07
### Yenilikler
- Ekran hep açık (Ayarlar → Genel): HayalOS açıkken ekranın kendiliğinden kararmasını engeller; kapalı gelir. Başka bir uygulamaya geçince sistemin kendi ayarı geçerli olur

## 8.16.0 — 2026-12-07
### Yenilikler
- Ayarlar'da yeni "Veri ve gizlilik" sekmesi: kullanım geçmişini temizle, favorileri temizle, gizli uygulamaları göster, özel adları sıfırla, klasörleri sil; her işlem iki adımlı onayla yapılır, kaç kayıt olduğu satırda görünür
- Verilerin yalnızca bu cihazda saklandığı bilgisi ve son hata kaydı kısayolu aynı yerde

## 8.15.0 — 2026-12-07
### Yenilikler
- Yeni ana ekran stili İMMERSİF: kumandayla gezdiğin uygulama üstte büyük sahnede açılır ve arka plan uygulamanın simge rengini alır; altta tek sıra kart şeridi
- Toplam 9 stil × 8 renk = 72 tema

## 8.14.0 — 2026-12-07
### Yenilikler
- Yeni ana ekran stili IZGARA: üstte saat ve kategori sekmeleri (Tümü, Favoriler, Son, Sinema, Oyun, Müzik, Araç), altında tam ekran uygulama ızgarası; boş sekmeler gizlenir
- Toplam 8 stil × 8 renk = 64 tema

## 8.13.0 — 2026-12-06
### Yenilikler
- Ayarlar yeniden düzenlendi: Görünüm ayrıldı → Görünüm (stil, renk, cam, animasyon), Okunurluk ve erişim (yazı, ölçek, odak, karartma) ve Saat ve selam (saat, tarih, karşılama adı)
- Yeni ayarlar: Saat boyutu (küçük / normal / büyük), Tarih biçimi (uzun / kısa / sayısal), Uygulama adları (hep / yalnızca odakta / gizle)
### Düzeltmeler
- "Kanal tuşları" bilgisi Kumanda ayarlarına taşındı
- Şehir ayarı Genel sekmesinde toplandı

## 8.12.0 — 2026-12-06
### Yenilikler
- 2 yeni ana ekran stili: RAFLAR (klasik Android TV raf düzeni: Favoriler, Son kullanılanlar, En çok kullanılanlar, Sinema, Oyunlar, Müzik, Araçlar; boş raflar gizlenir) ve ODAK (ortada büyük saat, altta tek sıra büyük simgeler)
- Stiller ve renkler birlikte 7 × 8 = 56 tema oluşturur; hepsi mevcut animasyonlu arka planları kullanır

## 8.11.0 — 2026-12-06
### Yenilikler
- 3 yeni renk teması: ZÜMRÜT (derin yeşil + altın), SAKURA (düşen taç yapraklı pembe-mor) ve BUZUL (buz mavisi); her biri kendi animasyonlu arka planıyla 5 stilin hepsinde çalışır (toplam 40 tema)
### Düzeltmeler
- Mevcut seçili tema ve stil korunur; kayıtlı tema otomatik yeni düzene taşınır

## 8.10.0 — 2026-12-06
### Yenilikler
- Animasyon hızı (Ayarlar → Görünüm): Hızlı, Normal, Yavaş veya Kapalı; odak büyümesini, afiş geçişlerini ve yavaş yakınlaşan afişleri etkiler. Zayıf TV'lerde Kapalı akıcılığı artırır

## 8.9.0 — 2026-12-06
### Yenilikler
- Odak çerçevesi (Ayarlar → Görünüm): Standart, Kalın, Parlak ve Beyaz (yüksek karşıtlık) — uzaktan veya zayıf görüşte seçili öğeyi bulmayı kolaylaştırır

## 8.8.0 — 2026-12-06
### Yenilikler
- Karşılama adı (Ayarlar → Görünüm): ana ekran selamı "Günaydın, Ahmet" gibi kişiselleşir; boş bırakırsan eskisi gibi kalır

## 8.7.0 — 2026-12-06
### Yenilikler
- Cihaz bilgisi sayfası (Ayarlar → Sistem): model, Android sürümü, mimari, ekran çözünürlüğü, RAM, depolama, çalışma süresi; tek tuşla paylaşılabilir

## 8.6.0 — 2026-12-06
### Yenilikler
- Saniyeli saat: ana ekran saatinde saniyeyi gösterme seçeneği (Ayarlar → Görünüm, kapalı gelir)

## 8.5.0 — 2026-12-06
### Yenilikler
- Hızlı ayarlara Sesli asistan kısayolu (cihazın asistanını açar)
- Hızlı ayarlara Ekran yansıtma kısayolu (Cast ayarları)
### Düzeltmeler
- Cihazda asistan ya da yansıtma ayarı yoksa uygulama çökmek yerine açıklayıcı uyarı gösterir

## 8.4.0 — 2026-12-06
### Yenilikler
- Arayüz ölçeği (%85 / %100 / %115 / %130): 720p, 1080p ve 4K TV'lere göre tüm arayüzü büyütüp küçültür; satırda ekranın gerçek çözünürlüğü ve dpi değeri görünür
- Tuş ipuçları: ekranın köşesinde o sayfaya uygun kumanda ipucu (kapalı gelir)

## 8.3.0 — 2026-12-06
### Yenilikler
- Gece karartma (kapalı / hafif / orta / güçlü) ve Otomatik gece (23:00-07:00 arası en az orta); yalnızca HayalOS arayüzünü karartır
- Modlar yeniden düzenlendi: Sinema, Oyun, Gece ve Minimal modları artık yeni stil + renk temasıyla çalışır; Sinema hafif, Gece orta karartma uygular
### Düzeltmeler
- Mod açıklamaları güncel stil ve tema adlarını gösteriyor
- Sinema modu eski stile geçiyordu; artık SİNEMA stilini kullanıyor

## 8.2.0 — 2026-12-06
### Yenilikler
- Hata kaydı: uygulama beklenmedik biçimde kapanırsa hata dökümü cihazda saklanır; Ayarlar → Sistem → Son hata kaydı'ndan görüntüleyip paylaşabilir ya da temizleyebilirsin (hiçbir şey kendiliğinden gönderilmez)

## 8.1.0 — 2026-12-05
### Yenilikler
- Uygulama klasörleri: bir uygulamaya uzun bas → Klasörler…; kendi klasörlerini oluştur, uygulama ekle/çıkar. Klasörler Uygulama merkezinde sekme olarak görünür, istersen silebilirsin
- Ayarlar → Sistem: yerel IP adresi satırı

## 8.0.0 — 2026-12-05
### Yenilikler
- Canlı TV (IPTV) oynatıcısı: kendi M3U/M3U8 listeni ekle (adres, dosya ya da telefondan), Media3 (ExoPlayer) ile tam ekran oynat; HLS, DASH ve TS akışları
- Kanal grupları, arama, favoriler (uzun bas), son izlenenler; ↑/↓ ve CH+/CH− ile kanal değiştirme, 0-9 ile kanal numarası, OK ile kanal listesi
- XMLTV program rehberi (.xml / .xml.gz): listede ve bilgi bandında "şimdi / sıradaki"
- Ses dili, altyazı ve görüntü oranı seçimi; hata olursa yeniden yükleme
- Telefonla düzenle sayfasından liste adresi gönderme
- SİNEMA menüsünde ve dock'ta "Canlı TV"; çocuk profilinde ebeveyn PIN'i ister
### Notlar
- HayalOS kanal listesi sağlamaz; yalnızca senin eklediğin listeyi oynatır. Http (şifresiz) yayınların açılabilmesi için uygulama artık şifresiz bağlantıya izin verir; HayalOS'un kendi verileri yine yalnızca https ile çekilir

## 7.9.0 — 2026-12-04
### Yenilikler
- Görünüm ayarları: Yazı boyutu (küçük → çok büyük) ve Köşe yuvarlaklığı (keskin → çok yuvarlak); tüm arayüze uygulanır
- SİNEMA stili ayarları: sol menüyü gizle, kapak geçiş süresi (kapalı/5/8/15 sn), uygulama kartı boyutu

## 7.8.0 — 2026-12-04
### Yenilikler
- İçerik merkezi raf görünümü: içerikler uygulamanın kendi kanal adlarıyla ("Sıradaki", "Popüler", "Türkçe diziler" gibi) raflara ayrılır; ızgara görünümüne geçilebilir
- Yüklü içerik sağlayıcıları şeridi (Netflix, YouTube, Disney+, Prime Video, Stremio, Exxen, Blu TV, TOD, Gain, beIN vb.): her birinin kaç içerik paylaştığı görünür; paylaşmayanlar tek tuşla açılır
- Afiş yoksa küçük resim (thumbnail) kullanılır; en çok 600 içerik okunur
### Notlar
- Uygulamalar içeriklerini Android TV'ye kendileri verir. Hiç paylaşmayan bir uygulamanın içeriği HayalOS'ta gösterilemez

## 7.7.0 — 2026-12-04
### Yenilikler
- Arama artık içerik önerilerinde de arıyor: film, dizi ve kanal adları afiş kartlarıyla çıkar
- Sesle ara: mikrofon düğmesiyle uygulama veya içerik adını söyleyerek arama (cihazda sesli arama bileşeni varsa)

## 7.6.0 — 2026-12-04
### Yenilikler
- Ekran koruyucu: boşta kalınca (3/5/10/20 dk) fotoğraf çerçevesi tam ekran, saatle birlikte açılır; herhangi bir tuş kapatır
- Açılışta uygulama başlat: TV açılınca seçtiğin uygulama (dock veya favorilerden) otomatik açılır
### Notlar
- Açılışta başlatma yalnızca cihaz açıldıktan sonraki ilk 3 dakikada çalışır; launcher sonradan bellekten atılırsa rastgele uygulama açmaz

## 7.5.0 — 2026-12-04
### Yenilikler
- İçerik merkezi: akış uygulamalarının Android TV'ye verdiği film, dizi ve kanal önerilerinin tamamı afiş kartlarıyla; süzgeçler: İzlemeye devam, Yeni çıkanlar, En yüksek puan, Filmler, Diziler, Canlı ve kanal
- Uygulamaya göre süzme (hangi uygulamadan kaç içerik var); kartlarda uygulama simgesi, puan ve izleme ilerlemesi
- SİNEMA ana ekranında sol menüde "İçerik" ve öneri şeridinde "Tümü" bağlantısı
### Notlar
- Puan, çıkış tarihi ve izleme ilerlemesi yalnızca ilgili uygulama paylaşırsa görünür; paylaşılmayan bilgi uydurulmaz

## 7.4.0 — 2026-12-04
### Yenilikler
- Telefonla düzenle: telefondan seçtiğin fotoğrafları doğrudan TV'deki fotoğraf çerçevesine gönderebilirsin (aynı Wi-Fi, kod korumalı)
### Düzeltmeler
- Telefon sunucusu istek başlıklarını artık eksiksiz okuyor

## 7.3.0 — 2026-12-04
### Yenilikler
- Icon Studio'ya "Simge efekti": Neon (vurgu renginde ışıltı), Metal plaka ve Cam plaka

## 7.2.0 — 2026-12-03
### Yenilikler
- Güncelleme merkezi yenilendi: yeni sürümü uygulamanın içinden indirip kurabilirsin, APK'yı elle indirmene gerek yok
- Önce / Sonra karşılaştırması: yüklü sürüm ile yeni sürüm yan yana görünür
- Her sürümün yenilik ve düzeltme notları güncelleme merkezinde, güncelleme bildiriminde ve güncellemeden sonraki ilk açılışta gösterilir
- İndirme ilerlemesi ve SHA-256 doğrulaması; kurulum onayını Android sistemi sormaya devam eder
### Düzeltmeler
- Sürümler artık sabit bir anahtarla imzalanıyor; bundan sonraki güncellemeler mevcut kurulumun üstüne yüklenebilir (önceki, rastgele imzalı sürümü bir kez kaldırıp yeniden kurman gerekir)

## 7.1.0 — 2026-12-03
### Yenilikler
- ŞERİT, VİTRİN ve SAHNE stillerinde de sinematik öneri kapağı (Android TV önerisi varsa)

## 7.0.0 — 2026-12-03
### Yenilikler
- SİNEMA ana ekranı: büyük öneri alanı, sol menü, öne çıkan uygulamalar, Sıradaki öneriler, namaz ve Kur'an kartları, cam dock

## 6.5.0 — 2026-12-03
### Yenilikler
- Android TV "Sıradaki" ve önizleme içeriklerini gösteren hareketli kartlar

## 6.4.0 — 2026-12-03
### Yenilikler
- Çerçeve fotoğraflarından günlük duvar kâğıdı

## 6.3.0 — 2026-12-03
### Yenilikler
- Mangala oyunu (Kalaha kurallarıyla)

## 6.2.0 — 2026-12-03
### Yenilikler
- Hafıza oyunu

## 6.1.0 — 2026-12-03
### Yenilikler
- 5 ana ekran stili ve 5 renk teması birbirinden bağımsız (25 birleşim)
### Düzeltmeler
- Eski kayıtlı temalar en yakın stil ve renge otomatik taşınır
