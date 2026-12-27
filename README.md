<div align="center">

# Drive Player Mobile

**Android 10+**　·　**Türkçe / English**　·　**MIT**

[APK indir / Download APK](https://raw.githubusercontent.com/bnt001/DrivePlayerMobile/v0.2.1/release/DrivePlayerMobile.apk)　·　[0.2.1 Preview](https://github.com/bnt001/DrivePlayerMobile/releases/tag/v0.2.1)　·　[Windows](https://github.com/bnt001/DrivePlayer)

[English ↓](#english)　·　[Google OAuth & Build](docs/SETUP.md)　·　[Değişiklikler / Changes](CHANGELOG.md)

</div>

## Türkçe

Telefondaki ve Google Drive’daki parçalarını tek kitaplıkta topla. Parça adına dokunarak çal, kalple favorilerine kaydet veya satırdaki **＋** ile sıraya ekle. Android’in medya oturumu arka plan ve kilit ekranı kontrollerini sağlar.

> **0.2.1 önizlemesi** • Drive için uygulama sahibinin [Android OAuth kaydını](docs/SETUP.md) tamamlaması ve test hesabına erişim vermesi gerekir. Gerçek Google hesabıyla oynatma ve fiziksel cihaz kurulumu henüz doğrulanmadı. Yerel müzik için Google hesabı gerekmez.

<div align="center">
<img src="docs/library.png" width="31%" alt="OLED kitaplık ve oynatma düğmeleri / OLED library and playback controls">
<img src="docs/settings.png" width="31%" alt="Ayarlar / Settings">
<img src="docs/colors.png" width="31%" alt="Özel renkler / Custom colors">

<sub>Android 15 · Robolectric üzerinde uygulamanın kendi ekranları ve örnek veriler / Actual app views rendered in Robolectric with sample data</sub>
</div>

### İlk kullanım

1. APK’yı indirip Android’in kurulum ekranını onayla. Resmî 0.1.0 veya 0.2.0 kuruluysa kaldırmadan güncelle. 0.2.0’da önizlemeler açıkken ayarlardan da güncelleyebilirsin.
2. **＋ → Google Drive** ile hesabını seç ve okuma iznini incele. Klasörde bir parçaya dokun veya **Tümünü ekle** ile doğrudan içindeki ses dosyalarını ekle. Yeni dosyalar için klasörü yeniden aç.
3. **＋ → Yerel dosyalar** veya **Klasör seç** ile Android’in seçicisini kullan. Birden fazla klasör ekleyebilirsin. Arama ve favoriler listeyi filtreler.
4. Alt sırada çapraz oklar karışık çalmayı açar. Döngü simgesi kapalı, tümü ve tek parça arasında geçiş yapar. Etkin seçenek vurgu rengini alır.
5. **⋮ → Görünüm** bölümünde mor, nane veya tam siyah OLED seç. Sık liste, büyük başlıklar ve dil anında uygulanır. **Özel renkler** ile arka planı, kartları ve vurguyu palet veya HEX koduyla seç. Önizlemeyi kontrol edip **Kaydet** seçeneğine dokun. Varsayılan değerlere dönmek için **Sıfırla → Kaydet** kullan.
6. **⋮ → Güncellemeleri kontrol et** ile yeni sürümü ara. Önizlemeleri dahil etmeyi kapatabilirsin. İndirme onayından sonra SHA-256, paket adı, sürüm ve imza kontrol edilir. Son kararı Android kurulum ekranında verirsin.

### Hesap seçildikten sonra şarkılar gelmiyorsa

Hesap seçmek tek başına izin vermez. **Kurulum** bağlantısı OAuth adımlarını açar. Google 10 hatasında Android paketini ve imza SHA-1 değerini kontrol et. Drive API devre dışıysa Google Cloud projesinde etkinleştir. Okuma izni eksikse Google onayını yenile. Bağlantı başarılı olduğunda **Drive’ım** açılır. Klasöre girip **Tümünü ekle** seçeneğini kullan.

### Veri ve erişim

Google’ın salt okunur kapsamı tüm Drive dosyalarını görme ve indirme yetkisi verir. Drive Player gezdiğin klasörleri sorgular, çalınacak ses dosyasını geçici olarak alır. Akış başına sınır 256 MiB. Büyük dosyalarda başlangıç gecikebilir. Hesap adı, kitaplık ve tercihler uygulamanın özel alanında tutulur. Google belirteçleri diske yazılmaz. **Hesabı ayır** Drive kayıtlarını kitaplıktan kaldırır ve izni iptal etmeyi dener. Özgün dosyalara dokunmaz.

## English

Play local and Google Drive audio in a single library. Tap a title to play, the heart to save a favorite or **＋** on a row to queue it. Android media sessions provide background and lock screen controls.

> **Preview** • The publisher must [register the Android OAuth client](docs/SETUP.md) and allow the test account. Playback with a real Google account and physical installation remain unverified. Local playback needs no Google account.

- **Install** the APK above. Update official 0.1.0 or 0.2.0 in place. On 0.2.0 you can also enable previews and check for updates in Settings.
- **＋ → Google Drive** opens Google account selection. Review the permission, browse a folder and tap a track or **Add all**. Reopen a folder to import new tracks. Subfolders are separate.
- **Local files / Choose folder** use Android’s system picker. Add multiple folders, search by name, filter favorites and manage your queue.
- **Playback** uses crossed arrows for shuffle and a loop for repeat off, all or one. Active modes use the accent color.
- **Settings** offers lilac, mint and pure black OLED themes, compact rows, large titles, language and autoplay. Appearance and language changes keep Settings open. Use **Custom colors** to preview background, cards and accent from swatches or HEX. Tap **Save** to apply or **Reset → Save** to restore defaults.
- **Check for updates** queries GitHub on demand. Previews are optional. After you approve a download, the app checks SHA-256, package name, version and signing certificate. Android asks for installation approval.

**No songs after selecting an account?** Use **Setup** to check Android OAuth registration. For Google error 10, check the package and SHA-1. Enable Drive API if disabled. Grant read access if missing. Once authorized, open a folder under **My Drive** and choose **Add all**.

Google’s read-only scope allows viewing and downloading all Drive files. The app queries folders you browse and temporarily stages audio for playback, up to 256 MiB per Drive track. Large files may start slowly. Account name, library and preferences stay in private app storage. The app does not persist Google tokens. **Disconnect** removes Drive entries and requests revocation without modifying original files.

[MIT](LICENSE) · [Google Play services terms](https://developers.google.com/android/guides/terms) · [AndroidX licenses](https://source.android.com/docs/setup/about/licenses)
