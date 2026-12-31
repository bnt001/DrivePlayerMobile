<div align="center">

# Drive Player Mobile

[**1.1.0 APK indir / Download APK**](https://raw.githubusercontent.com/bnt001/DrivePlayerMobile/v1.1.0/release/DrivePlayerMobile.apk) · [1.1.0](https://github.com/bnt001/DrivePlayerMobile/releases/tag/v1.1.0)

**Android 10+ · Türkçe / English · MIT**

[English](#english) · [Sürümler / Releases](https://github.com/bnt001/DrivePlayerMobile/releases) · [Değişiklikler / Changelog](CHANGELOG.md) · [Kaynak / Source](src) · [Windows](https://github.com/bnt001/DrivePlayer)

<img src="docs/ice.png" width="24%" alt="Kitaplık / Library"> <img src="docs/tall-player.png" width="24%" alt="Tam ekran / Now playing"> <img src="docs/now-queue.png" width="24%" alt="Çalma sırası / Queue"> <img src="docs/glass-car.png" width="24%" alt="Araç modu / Car mode">

</div>

## Türkçe

Telefonundaki müzikleri ve erişim iznin olan Drive klasörlerini tek kitaplıkta dinle. Listeler oluştur, sıradaki parçaları düzenle ve çevrimdışı dinlemek için kopyalar indir.

### 1.2.0 beta · Klasör eşitleme

Beta 2’de aynı hesaptaki manuel indirmeler, Drive’daki güncel içerikle eşleşirse yerinde kullanılır. **Denetleniyor** sırasında Drive dosya bilgileri alınır. Yeni ses indirmelerinin sayısı sonuçta ayrıca gösterilir. Sağlama toplamı yoksa manuel kopyaya güvenilmez. Android 12 ve üzerinde iş durursa sistemin verdiği neden veya kod gösterilir.

**Klasörler → Drive klasörü → Klasör işlemleri → Otomatik eşitleme → Etkinleştir**. Başlangıçta her klasörde kapalıdır. İlk kopyalama ve yaklaşık saatlik denetimler için Android uygun ağ, pil ve depolama koşullarını bekler. Uygulama açık kalmak zorunda değildir. Her klasörde yalnız Wi-Fi kullanılır. İstersen **Mobil veriye izin ver** seçeneğini aç.

- Yalnız bu klasördeki sesler eşitlenir. Alt klasörleri ayrı etkinleştir. Drive'a hiçbir şey yazılmaz.
- Durum satırına dokunarak son başarıyı ve varsa hatayı yenile. **Şimdi eşitle** yeni kontrol planlar. **İptal et ve kapat** yalnız eşitleme kopyalarını kaldırır.
- **İndirilenler → İndirilen klasörler** üzerinden çevrimdışı dinle. Özel kopyalar 300 MB sınırının dışındadır. Yeni bir sürüm alınırken eski ve yeni dosyalar için birlikte alan gerekir.
- Google'ın herkese açık OAuth doğrulaması tamamlanmadı. Beta gerçek Drive hesabı ve telefonda doğrulanmayı bekliyor. Yukarıdaki 1.1.0 bağlantısı kararlı sürümdür.

**1.1.0** Google Drive erişimi hesap politikalarına ve Google doğrulamasına bağlıdır. Tüm hesaplarda erişim doğrulanmadı. Yerel müzikler için Google hesabı gerekmez.

### Tekrar dinlerken daha az veri

**Ayarlar → Müzik önbelleği** varsayılan olarak 300 MB kullanabilir. Tamamen alınmış bir Drive parçası hâlâ aynı hesabın önbelleğindeyse tekrar dinlerken yeniden indirilmez. Kullanılan alanı görebilir, önbelleği temizleyebilir veya kapatabilirsin. Sınır seçenekleri 100, 200, 300, 500, 1000 ve 2000 MB.

Yer gerektiğinde en uzun süredir kullanılmayan parçalar çıkarılır. Android de geçici kopyaları silebilir. İnternetsiz dinlemek için **İndir** düğmesini kullan. Önbelleği temizlemek bu indirmeleri silmez. Drive’da bir dosyanın içeriğini aynı kimlikle değiştirirsen yeni kaydı almak için önbelleği temizle.

### İlk dinleme

1. [Yayınlardan](https://github.com/bnt001/DrivePlayerMobile/releases) istediğin sürümün APK bağlantısını aç. Dosya özetini sürüm notlarıyla karşılaştır. Kurulumu Android'de onayla. Aynı imzalı daha yeni sürüme geçerken uygulamayı kaldırma.
2. **＋ → Yerel dosyalar** veya **Klasör seç** ile müzik ekle. Drive için **＋ → Google Drive** üzerinden hesap seç, izinleri incele ve klasörleri işaretle. [Bağlantı yardımı](docs/DRIVE.md)
3. Şarkıyı başlat. Alttaki kapağa dokunarak oynatıcıyı büyüt. Aşağı kaydırarak kitaplığa dön. Sıra simgesi çalan parçayı ve sonrakileri gösterir.
4. Ekran kilitlendiğinde müzik sürer. Uygulamayı son uygulamalardan kaydırarak kapatırsan durur. Araç modunu, Bluetooth eşleştirmesini ve plakla sarmayı park halindeyken kullan.

### Görünüm ve gizlilik

OLED arka planı siyaha çevirir. Glass veya başka bir temaya dönünce önceki duvar kâğıdı geri gelir. Galeriden seçilen fotoğrafın düzenlenmiş kopyası cihazda kalır.

Android dosya seçicisiyle yalnız seçtiğin dosya ve klasörlere erişim verirsin. Drive okuma izni tüm Drive dosyalarını görme ve indirme yetkisi verir. Desteklenen yazma işlemleri ayrıca izin ister. Bluetooth izni seçili cihaza bağlanmayı algılamak içindir. Güncelleme denetimi GitHub'a bağlanır. Kurulum için Android onayı gerekir.

<div align="center">
<img src="docs/oled-player.png" width="23%" alt="OLED"> <img src="docs/glass-home.png" width="23%" alt="Glass"> <img src="docs/palettes.png" width="23%" alt="Duvar kâğıtları / Wallpapers"> <img src="docs/glass-settings.png" width="23%" alt="Ayarlar / Settings">

*Android simülasyonu ve örnek kitaplık · Android simulation with synthetic library data*
</div>

## English

Play local music and authorized Google Drive folders in one library. Build playlists, rearrange upcoming tracks and download offline copies.

### 1.2.0 beta · Folder sync

Beta 2 reuses matching manual downloads from the same account in place. **Checking** uses Drive metadata. New audio downloads are counted separately. A missing checksum prevents manual reuse. On Android 12 and newer, interrupted jobs show the system stop reason or code.

**Folders → Drive folder → Folder actions → Auto sync → Enable**. Off by default for each folder. Android schedules the first copy and roughly hourly checks subject to connectivity, battery and storage constraints, even when the app is closed. Wi-Fi only unless you choose **Allow mobile data** for that folder.

- Only direct audio files are included. Enable subfolders separately. Sync never writes to Drive.
- Tap the status row to refresh the last success and any error. **Sync now** schedules a check. **Cancel and turn off** removes only sync copies.
- Listen offline in **Downloads → Downloaded folders**. Private copies are outside the 300 MB cache limit. Leave room for both old and new revisions during updates.
- Public Google OAuth verification is pending. Real account and phone tests are still needed. The 1.1.0 link above is the stable version.

**1.1.0** Drive access depends on account policies and Google verification. Access for all accounts has not been confirmed. Local playback requires no Google account.

### Use less data on replay

**Settings → Music cache** defaults to 300 MB. A fully retrieved Drive track plays without a second download while it remains in the same account’s cache. Check usage, clear or disable the cache, or choose 100, 200, 300, 500, 1000 or 2000 MB.

The least recently used tracks go first. Android can also reclaim temporary storage. Use **Download** for offline listening. Clearing the cache preserves those downloads. If you replace the contents of a Drive file without changing its ID, clear the cache to fetch the new version.

### First listen

1. Open the APK link for your chosen [release](https://github.com/bnt001/DrivePlayerMobile/releases). Compare its SHA-256 with the release notes and approve installation in Android. Keep the existing app installed when updating to a newer build signed by the same publisher.
2. Choose **＋ → Local files** or **Choose folder**. For Drive, select **＋ → Google Drive**, review consent and select folders. [Connection help](docs/DRIVE.md)
3. Play a track and tap the bottom artwork to expand the player. Swipe down to return. Open the queue to see the current track and move upcoming songs.
4. Playback continues on the lock screen. Swiping the task away stops it. Configure Bluetooth, browse car mode and scrub the record while parked.

### Appearance and privacy

OLED hides the wallpaper on a black background. Switching themes restores it. Edited personal wallpapers stay on the device.

The Android picker grants access to selected local files and folders. Google Drive read access allows viewing and downloading all Drive files. Supported writes use separate consent. Bluetooth permission detects a selected connection. Update checks contact GitHub and installation requires Android approval.

## Geliştirme / Development

[JDK 21 · Gradle 8.11.1 · Android SDK 35](docs/SETUP.md) · [Katkı / Contributing](CONTRIBUTING.md) · [Güvenlik / Security](SECURITY.md)

```sh
git clone https://github.com/bnt001/DrivePlayerMobile.git
cd DrivePlayerMobile
gradle testDebugUnitTest assembleDebug
```

Kendi derlemende Drive kullanmak için yayıncı kurulumunu izle. / For Drive in a custom build, register your own Android signing certificate in the [publisher setup](docs/SETUP.md).

[MIT](LICENSE) · [Görseller / Artwork credits](src/main/assets/CREDITS.txt) · [1.0 öncesi notlar / Earlier releases](docs/RELEASE-ARCHIVE.md)
