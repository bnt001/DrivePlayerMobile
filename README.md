# Drive Player Mobile · 0.1.0

Android 10+ için Türkçe ve İngilizce müzik oynatıcı. [Windows sürümünün](https://github.com/bnt001/DrivePlayer) mor renkli kitaplık görünümünden ve işlevlerinden esinlenen bağımsız Java uygulaması. Android Views, MediaPlayer ve MediaSession kullanır. Ek çalışma zamanı kitaplığı, web görünümü, ücretli servis veya reklam yok. RAM ve CPU tüketimi telefonda ölçülmedi.

## Telefonda başla

1. Önizleme APK'sını telefonda açıp yükle. Yalnızca kaynağına güvendiğin paketi kullan. Bu yapının imzası önizlemeye özel. Farklı anahtarla derlenen sürüme geçerken kaldırıp tekrar kurmak gerekebilir ve kitaplık ayarları kaybolur.
2. Drive uygulamasında Google hesabına giriş yap. Drive Player'da **＋ → Google Drive veya yerel dosyalar** yolunu izle. Android seçicinin yan menüsünden Drive hesabını ve müzik klasörünü aç. Bir parçaya uzun basıp diğerlerini de seçebilirsin.
3. **＋ → Klasör seç** ile desteklenen yerel klasörleri tek tek ekle. Yalnızca doğrudan içindeki parçalar taranır. Yeni dosyalar için klasörü tekrar seç. Drive klasör seçimine izin vermiyorsa içindeki dosyaları çoklu seç. Drive menüde görünmüyorsa kullanma hakkına sahip olduğun dosyaları telefona kaydedip yerel olarak ekle.
4. Parça adına dokunarak çal. Kalp favoriye ekler. Satırdaki artı sıraya alır, Sıra sekmesindeki eksi çıkarır. Sıra bittikten sonra kitaplık sırası devam eder. Arama ve favoriler görünümü filtreler. Tekrar düğmesi kapalı, tümü ve tek parça arasında geçiş yapar.
5. Üç nokta menüsünden dil ve vurgu rengini değiştir, çalmayı durdur veya kitaplık erişimlerini temizle. Temizleme özgün dosyalara dokunmaz.

## Google hesabı ve erişim

Bu sürümde oturumu ve OAuth yetkilendirmesini telefondaki Google Drive uygulaması yönetir. Ayrı Google Cloud projesi, Android OAuth istemcisi, SHA-1 kaydı, JSON veya gizli anahtar gerekmez. Uygulama içinde Google giriş ekranı ve Drive API ile klasör eşitlemesi yoktur. Android Storage Access Framework üzerinden seçilen içerik için kalıcı okuma hakkı istenir. Ağ erişimini Drive sağlayıcısı yönetir. Erişim iptal edilirse yeniden seç. Sağlayıcı kalıcı izni desteklemiyorsa yerel kopya kullan.

Parça adları, içerik URI'leri ve tercihler uygulamanın özel alanında tutulur. Doğrudan aranabilir olmayan akışlar için geçici dosya sınırı 256 MiB. Bulut sağlayıcısına göre başlangıç gecikebilir. Yalnızca erişim iznin olan müzikleri kullan.

## Derleme

Linux, Bash, zip, JDK 21, Android SDK Platform 35 ve Build Tools 35.0.0. ANDROID_HOME SDK dizinini göstermeli. Aşağıdaki örnek kendi imza anahtarını proje dışında oluşturur. Anahtar ve parolasını güvenle sakla. Sonraki derlemelerde keytool adımını atla.

```bash
export KEYSTORE="$HOME/drive-player-mobile.p12"
keytool -genkeypair -alias mobile -keystore "$KEYSTORE" -keyalg RSA -validity 10000
read -rsp 'Anahtar deposu parolası ' KS_PASS
export KS_PASS
./build.sh
unset KS_PASS
```

Betik sıra testlerini çalıştırır, APK üretir, imzayı doğrular ve SHA-256 özetini gösterir. Çıktı build/DrivePlayerMobile.apk. Paket io.github.bnt001.driveplayermobile. İsteğe bağlı tests/Smoke.java için Robolectric 4.14.1 ve JUnit 4.13.2 gerekir. Bu test ana ekranı ve hizmete giden komutu sınar. Betik yalnızca tests/Test.java testlerini çalıştırır.

## Cihaz kontrolü

Kendi kısa ses dosyanla yerel seçim, Drive seçimi, yeniden açılış, kulaklık çıkarma, ekran kilitliyken duraklatma ve ileri geçişi dene. Bu önizleme fiziksel Samsung cihazında doğrulanmadı. Masaüstündeki yükleme, bağlantıdan ekleme ve çapraz geçiş yoktur.

MIT lisansı için LICENSE dosyasına bak.
