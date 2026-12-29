<div align="center">

# Drive Player Mobile · Beta

**Android 10+**　·　**Türkçe / English**　·　**MIT**

[Beta APK indir / Download beta APK](https://raw.githubusercontent.com/bnt001/DrivePlayerMobile/v0.10.0-beta.9/release/DrivePlayerMobile-beta.apk)　·　[0.10.0-beta.9](https://github.com/bnt001/DrivePlayerMobile/releases/tag/v0.10.0-beta.9)　·　[Windows](https://github.com/bnt001/DrivePlayer)

[English ↓](#english)　·　[Drive yardımı / Help](docs/DRIVE.md)　·　[Yayıncı / Publisher](docs/SETUP.md)　·　[Değişiklikler / Changes](CHANGELOG.md)

</div>

## Türkçe

**Beta kurulumu** · v0.9.0 üzerinden geçerken yukarıdaki APK’yı indirip uygulamayı kaldırmadan kur. Sonraki betaları görmek için önizlemeleri açık bırak.

- **Listeler** sekmesinde + ile liste oluştur, karta dokunup parçaları aç. Dışa aktarma ve düzenleme liste içindeki üç nokta menüsünde.
- **Son uygulamalar** ekranından kaydırarak kapatınca oynatma durur. Ekran kilidinde ve ana ekranda devam eder. Medya kartı görünümünü Android belirler.
- **⚙ → Geçiş süresi** altında kaydırıp Kaydet’e dokun. **Kontrol sıklığı** elle, günlük, haftalık veya 30 günlük olabilir. Kontroller açılışta çalışır, otomatik kurulum yapılmaz.

[Çalma listeleri / Playlists](docs/playlists.png) · [Çevrimdışı / Offline](docs/offline.png)


Telefondaki ve Google Drive’daki parçalarını tek kitaplıkta topla. Parça adına dokunarak çal, kalple favorilerine kaydet veya satırdaki **＋** ile listeye veya sıraya ekle. Android’in medya oturumu arka plan ve kilit ekranı kontrollerini sağlar.

> **0.10.0-beta.9** • Kendi Google Cloud projen gerekmez. Drive erişimi test aşamasında. Bir kullanıcı 0.4.1’de izinli test hesabıyla bağlanıp klasör ekledi. Genel erişim henüz açık değil. Yerel müzik hesap gerektirmez. [Drive yardımı](docs/DRIVE.md)

### Glass

[Kısa ekran / Short screen](docs/short-player.png) · [Uzun ekran / Tall screen](docs/tall-player.png) · [320 dp](docs/narrow-player.png) · [393 dp](docs/wide-player.png)

OLED duvar kâğıdını gizler. Diğer temalarda kayıtlı seçim korunur. / OLED hides the wallpaper without clearing your preference.

[OLED](docs/oled-player.png) · [Araç müzik menüsü / Car music menu](docs/music-library.png) · [Parça değişimi / Track transition](docs/track-middle.png)

[Simülasyonda araç moduna geçiş / Simulated entry](docs/car-middle.png) · [Geri dönüş / Return](docs/return-middle.png)

Kontrol kartı gezinme çubuğunun üstüne sabitlendi. Tam oynatıcı ve araç modu aynı pencereyi kullanır. Geçişte yalnızca kontroller hafifçe kayar. Animasyonlar kapalıysa geçiş anlık. Eski altı hazır duvar kâğıdı aynı konumda yeni tasarımlarla değiştirildi. Kişisel fotoğraflar ve kayıtlı ayarlar korunur.

[Tam ekranda sıra / Queue over player](docs/now-queue.png) · [Arka plan galerisi / Wallpaper gallery](docs/palettes.png)

Sıra simgesine dokun. Oynatıcı açık kalır. Geri ile sırayı kapatabilirsin. / Tap Queue over the full player, then Back to close it without leaving the player.

**Ayarlar → Arka plan** menüsünde altı çevrimdışı 3B görseli önizleyebilirsin. **Fotoğraf seç** ile galeriden tek resim al, iki parmakla yakınlaştır, sürükle ve döndür. Yalnız **Uygula** seçimi kaydeder. Eski cihazlarda sistemin desteklediği seçici açılır.

<img src="docs/ice.png" width="23%" alt="Füme / Smoke"> <img src="docs/square.png" width="23%" alt="Kare kapak / Square artwork"> <img src="docs/editor.png" width="23%" alt="Düzenleme / Editor"> <img src="docs/car-music.png" width="23%" alt="Araçta müzik / Car browser">

Android 15 · Robolectric · Örnek veriler / Simulated views using sample data

[Gül incisi, gök mavisi, nane, şeftali ve leylak / Background previews](docs/palettes.png) · [Uzun parça adı / Long title](docs/long-title.png)

**[Görünüm → Arka plan](docs/background.png)** altında Grafit, Gece, Alacakaranlık veya Fotoğraf seç. Kaydırıcıyla %0–100 görünürlüğü anında dene. Fotoğraf en fazla 1440 piksele küçültülür ve uygulamanın yedeklenmeyen özel alanında kalır. Galeri izni gerekmez, görsel yüklenmez. Yazıların okunması için en yüksek ayarda da karartma sürer. Sıfırlama özgün fotoğrafa dokunmaz. OLED varsayılanı tam siyahtır.

Önceki betaları kullanıyorsan önizlemeleri açıp güncellemeleri kontrol et. Tam ekranda üç ana düğme 56 dp. Kare kapak üstte, indirme simgesi alt sırada. Araç modunda plak yuvarlak kalır. Ayarlar ve araç geçişleri için Animasyonlar bölümünü kullan.

- **⚙ → Tema → Glass · Cam** ile aç. Yeni görünüm isteğe bağlı. Mevcut temanız korunur.
- Işık yansımaları, yüzer sekme çubuğu ve mini oynatıcı, tam ekran oynatıcı, araç modu ve uygulama panelleri için yeni tasarım. Canlı ekran bulanıklaştırması kullanılmaz.
- **Saydamlığı azalt** ile opak yüzeylere geç. Android 14 ve üzerinde yüksek kontrast ayarında opak görünüm otomatik kullanılır.

<div align="center">
<img src="docs/glass-home.png" width="23%" alt="Kitaplık / Library">
<img src="docs/glass-playing.png" width="23%" alt="Çalıyor / Now playing">
<img src="docs/glass-car.png" width="23%" alt="Araç / Car">
<img src="docs/glass-settings.png" width="23%" alt="Ayarlar / Settings">

<sub>360 dp · Android 15 · Robolectric simülasyonu, örnek veriler / Simulated app views with sample data</sub>
</div>

[Klasör menüsü / Folder menu](docs/glass-dialog.png)

### OLED

<div align="center">
<img src="docs/library.png" width="23%" alt="OLED kitaplık ve oynatma düğmeleri / OLED library and playback controls">
<img src="docs/playing.png" width="23%" alt="Çalıyor / Now playing">
<img src="docs/folders.png" width="23%" alt="Klasörler / Folders">
<img src="docs/car.png" width="23%" alt="Araba modu / Car mode">

<sub>Android 15 · Robolectric üzerinde uygulamanın kendi ekranları ve örnek veriler / Actual app views rendered in Robolectric with sample data</sub>
</div>

[Kaynak ekleme paneli](docs/source-panel.png) · [Ayarlar](docs/settings.png) · [Özel renklerle araç modu](docs/car-custom.png)

### 0.10.0-beta.9 kullanım rehberi

- **⚙ → Animasyonlar** altında Kapalı, Hızlı, Orta veya Yavaş seç. Varsayılan Hızlı. Sistem hareketleri kapalıysa uygulama da buna uyar.
- **Araç → Müzik** ile şarkıları, klasörleri ve sırayı aç. Tam ekran oynatıcıdaki araç simgesiyle de geçiş yapabilirsin.
- Şarkı satırındaki aşağı ok indirir. Onay işareti çevrimdışı kopyayı gösterir. Çevrimdışıyken **İndirilenler** ilk sekmedir. İndirilmemiş Drive parçaları soluk görünür. Yeni klasör indirmelerinde indirilen ve toplam sayı ayrı görünür. Eski indirmelerin kaynağı bilinmediği için bunlar şarkılar grubunda kalır.
- **Klasör → ⋯ → Kaynağı aç** Drive uygulamasını veya tarayıcıyı, yerel klasörlerde desteklenen dosya yöneticisini açar. **Klasörü yenile** yeni şarkıları ekler, eski kayıtları silmez. **Konumu aç** seçilmiş paylaşımlı klasörü Android'e gönderir. Uygulamanın özel alanı dışarıdan açılamaz.


- Çevrimiçiyken Klasörler üçüncü sekme. Tam ekran oynatıcıyı kapaktan hızlıca aşağı kaydırarak küçült. Kalbin yanındaki çizgili **＋** sıraya tek dokunuşla ekler.
- Sırada ve klasörde **≡** tutamacını sürükle veya konum seçmek için dokun. Klasör sırası uygulamada saklanır. Klasörden çalmaya başlayınca bu sıra kullanılır.
- Yerel klasörde **＋** ile ses dosyası veya kitaplık parçası seç. **Uygulamada ekle** bir bağlantı ekler. **Kopyala** izinli hedefte yeni dosya oluşturur.
- Araç modunda plağın üzerinde bir tur 60 saniye sarar. Bırakınca uygulanır. Yalnız park halindeyken veya yolcu olarak kullan.
- Ayarlarda Bluetooth açıklamaları, yeni indirme konumu ve isteğe bağlı yumuşak geçiş var. Süre 1–10 saniye, başlangıç değeri 5. Otomatik çalmada desteklenen parçalar üst üste çalar. Drive için önceden veri indirilir. Eski indirmeler otomatik taşınmaz.

[Klasör içi](docs/in-folder.png) · [Sıra](docs/queue.png) · [Plak ile sarma](docs/seek-ring.png) · [Ayarlar](docs/settings.png)

İndirmeler varsayılan olarak uygulamanın özel alanında listelenir. Ayarlardan yeni kopyalar için yazılabilir yerel bir klasör seçebilirsin. Klasöre erişimi olanlar dosyaları görebilir. Dosyalar uygulaması açamazsa indirme listesini kullan. Erişim izni kaybolursa klasörü yeniden seç. Kısa parçalarda, tek parça tekrarında veya sonraki parça hazır değilse normal geçiş kullanılır.

### Klasörlerle çalış

Drive klasörlerinde parça ekleme kapalıdır. Drive kitaplığını açma, çalma ve yenileme devam eder.

**Klasörler** sekmesinde cihaz ve Drive kaynakları ayrı kartlarda görünür. Kartı açınca alttaki oynatıcı yerinde kalır. **‹** ile geri dön, **＋** ile yeni kaynak ekle. Klasör içindeki **⋯** menüsünden kaynağı açabilir, indirebilir veya izin varsa yeniden adlandırabilirsin.

**Sıra** için alt çubuktaki çizgili oynatma simgesine dokun. Aynı simge tam ekranda da var. Kalbin yanındaki çizgili **＋** ile sırayı genişlet. Sıradaki bir parçayı **−** ile çıkarmak özgün dosyayı etkilemez.

**＋ → Google Drive → Birden çok klasör seç** yolunu izle. Kutuyla seç, **›** ile alt klasörleri aç. **↑ Üst** ile dönüp başka klasörleri işaretle. **Ekle** yalnız işaretlediğin klasörlerin doğrudan içindeki erişilebilir sesleri ekler. Yeniden eklemek aynı Drive parçasını çoğaltmaz. **Klasörler** sekmesi kaynak adını, parça sayısını ve cihaz veya Drive bilgisini gösterir.

### Parçalar ve listeler

- Alt çubukta kapağa veya ada dokun. Zaman çubuğu tam ekranda. Tam ekrandaki klasör adına dokunup **⋯ → Kaynağı aç** seçeneğini kullan. Klasör yoksa eski kaynağı klasör olarak yeniden ekle. Yerel kapak bulunamazsa plak çizimi gösterilir.
- Satırdaki **＋** ile liste oluştur veya mevcut listeye ekle. **Klasörler** bölümünde klasörü, **＋** ile tek parçayı indir. **Listeler → İndirilenler** içinden çevrimdışı çal. Uygulama içindeki kopyayı silmek kaynağı etkilemez. Uygulamayı kaldırınca özel alandaki kopyalar silinir.
- **Listeler → liste adı → Parçaları ve listeyi dışa aktar → Klasör seç** ile telefonda veya klasör erişimi sunan bir sağlayıcıda yeni klasör oluştur. Çevrimdışı kopyalar önceliklidir. Numaralanmış parçalarla birlikte Playlist.m3u8 dosyasını aynı klasörde tut. Paylaşılan klasördekiler sesleri görebilir. Aktarım boyunca uygulamayı açık tut. İptal veya hata sonrası yarım klasör kalabilir.
- **Google Drive** düğmesi bağlı hesaba ayrı onayla doğrudan yüklemeyi dener. Bu deneysel seçenek için yayıncı OAuth kaydı ve `drive.file` izni gerekir. Bu sürümde gerçek hesapla doğrulanmadı.
- Listeyi M3U8 olarak Android dosya seçicisinden telefona veya görünüyorsa Drive’a kaydet. Yalnızca göreli dosya adları aktarılır. Başka oynatıcıda kullanmak için aynı adlı ses dosyalarını listenin yanına koy.
- Kaynak klasör adını değiştirmek dosya sağlayıcısındaki adı da değiştirir. Telefonda üst klasör izni gerekir. Drive’da aynı klasörü seçip izin ver. Hesabın ad değiştirme yetkisi gerekir.

### İlk kullanım

1. APK’yı indirip Android’in kurulum ekranını onayla. Resmî 0.1.0–0.9.0 kuruluysa kaldırmadan güncelle. v0.9.0 ve öncesi beta etiketini okuyamaz. İlk beta için yukarıdaki bağlantıyı kullan.
2. **＋ → Google Drive** ile hesabını seç ve okuma iznini incele. Klasörde bir parçaya dokun veya **Tümünü ekle** ile doğrudan içindeki ses dosyalarını ekle. Yeni dosyalar için klasörü yeniden aç.
3. **＋ → Yerel dosyalar** veya **Klasör seç** ile Android’in seçicisini kullan. Birden fazla klasör ekleyebilirsin. Arama ve favoriler listeyi filtreler.
4. Alt oynatıcıda ve tam ekranda çapraz oklar karışık çalmayı açar. Döngü simgesi kapalı, tümü ve tek parça arasında geçiş yapar. Etkin seçenek vurgu rengini alır.
5. **⚙ → Görünüm** bölümünde mor, nane veya tam siyah OLED seç. Sık liste, büyük başlıklar ve dil anında uygulanır. **Tema → Özel** ile arka planı, kartları ve vurguyu palet veya HEX koduyla seç. Önizlemeyi kontrol edip **Kaydet** seçeneğine dokun. Varsayılan değerlere dönmek için **Sıfırla → Kaydet** kullan.
6. **⚙ → Güncellemeleri kontrol et** ile yeni sürümü ara. Önizlemeleri dahil etmeyi kapatabilirsin. İndirme onayından sonra SHA-256, paket adı, sürüm ve imza kontrol edilir. Son kararı Android kurulum ekranında verirsin.

### Araba modu

**Park halindeyken ayarla.** Kitaplığın üstündeki araba simgesiyle büyük oynatma kontrollerini aç. **Çık** ile geri dön. [Özel renkler](docs/colors.png) kitaplıkta ve araç modunda uygulanır. Araç ekranı yüksek kontrast kullanır, arama veya ayar alanı içermez.

1. Android ayarlarında aracı eşleştir ve medya sesini aç.
2. **⚙ → Araba modu → Bluetooth cihazı seç** yolunu izle. Android 12 ve sonrasında Yakındaki cihazlar izni istenir. İzin vermesen de elle açabilirsin.
3. Eşleştirilmiş cihazı seç. Yalnızca bu cihazın Bluetooth medya bağlantısı (A2DP) etkin olduğunda otomatik geçiş yapılır. Sadece arama veya LE Audio bağlantısı yeterli değildir.
4. Bağlantı kesilince otomatik mod kapanır. Elle açtığın mod açık kalır. Elle çıktıysan bağlantı kesilip yeniden kurulana kadar otomatik geçiş durur. Otomatik açmayı kapatırsan seçilen cihaz kayıtlı kalır. Cihazı unutmak için ayrı seçeneği kullan.

Uygulama görünürken veya mevcut oynatma hizmeti çalışırken bağlantı olayları izlenir. Arka planda ekran açılmaz, müzik kendiliğinden başlamaz. Uygulama tamamen kapalıysa açtığında bağlantı yeniden kontrol edilir. Bu bir telefon görünümüdür. Android Auto entegrasyonu yoktur.

### Hesap seçildikten sonra şarkılar gelmiyorsa

İzin ekranını onayla ve **Drive’ım** içindeki klasörden **Tümünü ekle** seç. Erişim hatasında **Yardım** bölümüne bak. Test hesabın yoksa **＋ → Yerel dosyalar** ile telefondaki dosyaları veya Android seçicisinin sunduğu sağlayıcıları kullanabilirsin.

### Veri ve erişim

Bluetooth seçimi isteğe bağlıdır. Yalnızca seçilen cihazın adresi uygulamanın özel tercihlerinde tutulur. Konum, cihaz taraması veya ayrı bir Bluetooth hizmeti kullanılmaz.

Google’ın salt okunur kapsamı tüm Drive dosyalarını görme ve indirme yetkisi verir. Drive Player gezdiğin klasörleri sorgular, çalınacak ses dosyasını geçici olarak alır. Akış başına sınır 256 MiB. Büyük dosyalarda başlangıç gecikebilir. Hesap adı, kitaplık ve tercihler uygulamanın özel alanında tutulur. Google belirteçleri diske yazılmaz. **Hesabı ayır** Drive kayıtlarını kitaplıktan kaldırır ve izni iptal etmeyi dener. Özgün dosyalara dokunmaz.

## English

**Beta installation** · Install the linked APK over v0.9.0 without uninstalling. Leave previews enabled for subsequent betas.

- **Lists** opens inline. Use + to create a playlist and the menu inside it to edit or export.
- Swiping the task away stops playback. Home and screen lock keep audio running. Android controls the final media card layout.
- Drag **Fade length** and save. **Check frequency** defaults to manual. Choose daily, weekly or every 30 days for checks at launch. Installation always requires approval.

Play local and Google Drive audio in a single library. Tap a title to play, the heart to save a favorite or **＋** on a row to add it to a playlist or queue. Android media sessions provide background and lock screen controls.

> **OAuth testing** • OAuth is in testing. A user confirmed connection and folder import on 0.4.1 with an approved account. Public access is pending. Local playback needs no Google account.

- **Install** the APK above. Update official 0.1.0–0.9.0 in place. Use the link above for the first beta. Older updaters cannot read beta tags.
- **＋ → Google Drive** opens Google account selection. Review the permission, browse a folder and tap a track or **Add all**. Reopen a folder to import new tracks. Subfolders are separate.
- **Local files / Choose folder** use Android’s system picker. Add multiple folders, search by name, filter favorites and manage your queue.
- **Playback** uses crossed arrows for shuffle and a loop for repeat off, all or one. Active modes use the accent color.
- **Settings** offers lilac, mint and pure black OLED themes, compact rows, large titles, language and autoplay. Appearance and language changes keep Settings open. Use **Theme → Custom** to preview background, cards and accent from swatches or HEX. Tap **Save** to apply or **Reset → Save** to restore defaults.
- **Check for updates** queries GitHub on demand. Previews are optional. After you approve a download, the app checks SHA-256, package name, version and signing certificate. Android asks for installation approval.

[Source panel](docs/source-panel.png) · [Settings](docs/settings.png) · [Custom car theme](docs/car-custom.png)

### [Glass](#glass)

Full player controls sit above the navigation bar. The full player and car mode share a window. Only the controls slide, unless animations are off. Six original designs replace the old presets in place. Photos and saved visibility are preserved.

**Settings → Background** previews six offline 3D wallpapers. Choose a single gallery image, pinch to zoom, drag and rotate. Only **Apply** saves the selection. Older devices use an available system picker.

**[Appearance → Background](docs/background.png)** offers Graphite, Midnight, Twilight and a single photo picker. Adjust visibility live from 0 to 100%. A dark layer remains for contrast. Photos stay private on the device, scaled to at most 1440 pixels and excluded from backup. No gallery permission or upload. Reset keeps the original intact. OLED defaults to pure black.

On earlier betas enable previews and check for updates. The full player uses three equally sized 56 dp controls with square artwork and the download icon in the secondary row. Car mode keeps its circular record. Adjust settings and car mode transitions under Animations.

- Open **⚙ → Theme → Glass**. The new theme is optional. Your current theme stays selected.
- Soft highlights and floating controls across navigation, playback, car mode and app panels. No live screen blur.
- Turn on **Reduce transparency** for opaque surfaces. Higher system contrast on Android 14+ also activates this option visually.

### Using 0.10.0-beta.9

- **⚙ → Animations** offers Off, Fast (default), Medium and Slow. System animation disabling takes priority.
- **Car → Music** opens songs, folders and the queue. You can also enter car mode from the full player.
- The down arrow downloads a track. A check mark indicates a saved copy. Offline, **Downloads** is first and unavailable Drive tracks are dimmed. New folder downloads show saved and total counts. Earlier releases did not record download groups, so legacy copies appear under songs.
- **Folder → ⋯ → Open source** launches Drive or a browser, or a supporting local files app. **Refresh folder** adds new tracks without deleting entries. **Open location** requests the selected shared folder in Android. App-private storage is accessible only inside the app.


- Folders is the third tab online. Swipe down quickly on the artwork to minimize the player. The list-plus button beside the heart queues a track in one tap.
- Drag **≡** or tap it for move options. Queue and folder order persist independently. Starting a folder track queues the remaining tracks in that order.
- In a local folder tap **＋** to select audio or a library track. **Add in app** saves a reference. **Copy** creates a file in a writable destination.
- One turn on the record seeks 60 seconds. Release to apply. Only use when parked or as a passenger.
- Settings explain Bluetooth, download location and optional crossfade. Supported autoplay transitions overlap for 1–10 seconds, initially 5. Drive preloads data. Previous downloads stay in place.

[Inside a folder](docs/in-folder.png) · [Queue](docs/queue.png) · [Rotary seek](docs/seek-ring.png) · [Settings](docs/settings.png)

Private downloads open in the app. Choose a writable local folder in Settings for future copies. Anyone with folder access may see them. Use the downloads list if Files cannot open the location. Select the folder again if permission expires. Short tracks, repeat-one and tracks that are not ready use normal transitions.

### Work with folders

Add track is unavailable in Drive folders. Browsing, playback and refresh remain available.

Open **Folders** to see source cards with track counts. Tap a card to browse while keeping the player on screen. Use **‹** to return or **＋** to add a source. Inside a folder, **⋯** opens source actions.

Use the queue icon in the bottom bar or full player to open the queue. Tap the list-plus button next to the heart. **−** removes a queued item without deleting the source file.

Open **＋ → Google Drive → Select multiple folders**. Check folders, open subfolders with **›** and return with **↑ Up** to select more. **Add** imports only the accessible audio directly inside checked folders. Importing the same Drive track again keeps a single entry. **Folders** shows each source name, track count and device or Drive origin.

### Tracks and playlists

- Tap the artwork or title in the compact bottom bar for seeking, shuffle, repeat, then the folder name → **⋯ → Open source**. Re-add older sources as folders if the link is missing. Local embedded artwork falls back to a record illustration.
- Use **＋** on a row to create or extend a playlist or save a track offline. Use **Folders** for folder downloads and **Lists → Downloads** for offline playback. Removing a copy leaves the original intact. Uninstalling removes private copies.
- **Lists → playlist name → Export tracks and playlist → Choose folder** creates a fresh folder on your phone or a provider supporting folder access. Offline copies take priority. Keep the numbered audio files next to Playlist.m3u8. People with access to the destination may see the audio. Keep the app open. Cancellation or errors can leave a partial folder.
- **Google Drive** attempts direct upload to a connected account after separate confirmation. This experimental option requires publisher OAuth registration and `drive.file` consent. Live access remains unverified.
- Export a playlist via the system picker to your phone or Drive if listed. M3U8 contains relative filenames only. Place matching audio files beside it for another player.
- Renaming affects the original folder. Grant access to its parent on Android. Pick the same folder in Drive. The account must have rename permission.

### Car mode

**Set up while parked.** Tap the car icon at the top of the library to enter, then **Exit** to return. Large controls and a rotating vinyl record use your theme, including OLED and custom colors. This is a phone layout, without Android Auto integration.

1. Pair your car in Android settings and enable media audio.
2. Open **⚙ → Car mode → Choose Bluetooth device**. Android 12+ asks for Nearby devices permission. Manual mode also works without permission.
3. Choose a paired device. Only an active A2DP media connection to that device triggers automatic mode. Calls-only and LE Audio-only connections do not qualify.
4. Automatic mode ends on disconnect. Manual mode stays on until you exit. Exiting manually suppresses automatic re-entry until the next observed disconnect and reconnect. Turning off automatic entry retains the selection. Forget the device separately.

The app listens while visible or while the existing playback service runs. It checks again when opened. No background screen launch, autoplay on connection, location access, scanning or additional service. Only the selected address is stored in private preferences.

### Drive help

You do not need a personal Cloud project. Review consent, then choose **Add all** in a folder under **My Drive**. For access errors see [Drive help](docs/DRIVE.md). Use **＋ → Local files** for individual files through Android's picker.

Google’s read-only scope allows viewing and downloading all Drive files. The app queries folders you browse and temporarily stages audio for playback, up to 256 MiB per Drive track. Large files may start slowly. Account name, library and preferences stay in private app storage. The app does not persist Google tokens. **Disconnect** removes Drive entries and requests revocation without modifying original files.

[MIT](LICENSE) · [Google Play services terms](https://developers.google.com/android/guides/terms) · [AndroidX licenses](https://source.android.com/docs/setup/about/licenses)

## Görsel kaynakları / Artwork credits

[Altı özgün 3B görsel / Six original 3D wallpapers](src/main/assets/CREDITS.txt) · MIT
