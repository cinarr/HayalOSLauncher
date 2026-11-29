# HayalOS Launcher — Android TV başlangıç projesi

HayalOS Launcher, Android TV ve TV Box cihazları için yerel Android HOME launcher projesidir.

## Bu ilk sürümde
- Android HOME uygulaması olarak kaydolma
- Android TV / Leanback launcher kategorisi
- Android 8.0 (API 26) ve üzeri için minimum SDK
- Yüklü uygulamaları keşfetme ve açma
- 16:9 TV odaklı HayalOS ana ekranı
- D-pad odak görünümü ve yatay uygulama listesi

## Bilgisayar olmadan APK oluşturma (telefonla)
Bu projede GitHub Actions iş akışı hazırdır. GitHub sunucusu APK'yı sizin yerinize derler.

1. Telefonda tarayıcıdan https://github.com adresine girip ücretsiz hesap açın veya oturum açın.
2. **New repository** ile `HayalOSLauncher` adında bir depo oluşturun. Public veya Private olabilir.
3. Depoda **Add file > Upload files** seçeneğini kullanın.
4. Bu ZIP'i telefonunuza çıkarın. ZIP'in içindeki proje dosyalarını (özellikle `app`, `.github`, `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`) deponun kök dizinine yükleyin. ZIP dosyasının kendisini değil, içindekileri yükleyin.
5. **Commit changes** ile kaydedin. `main` dalına yapılan kayıt otomatik olarak derlemeyi başlatır.
6. Depoda **Actions** sekmesini açın, **Build HayalOS APK** işleminin tamamlanmasını bekleyin.
7. Tamamlanan işlem sayfasının altındaki **Artifacts** bölümünden `HayalOS-debug-APK` dosyasını indirin.
8. İndirilen ZIP'i telefonda açın; içindeki `app-debug.apk` dosyasını TV Box'a aktarın ve kurun.

Derlemeyi elle başlatmak için: **Actions > Build HayalOS APK > Run workflow**.

## Yerel derleme
Android Studio, JDK 17, Android SDK Platform 35 ve Gradle 8.9 gerekir.
`gradle --no-daemon :app:assembleDebug`

## HOME launcher olarak seçme
APK'yı yükledikten sonra cihazın Home tuşuna basın. Android'in sunduğu seçim ekranında **HayalOS Launcher** seçin. Cihaz üreticisine göre ekran ve davranış değişebilir.

## Dürüst sürüm notu
Bu paket v0.1.0 kaynak kodudur; bu oturumda Android derlemesi ve fiziksel TV/TV Box testi yapılmadı. GitHub Actions derlemesi başarılı olursa debug APK elde edilir. Farklı üreticilerin Android TV cihazlarında ayrıca test edilmelidir.
