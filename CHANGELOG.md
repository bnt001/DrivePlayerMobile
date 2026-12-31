# Değişiklikler / Changelog

## Sıradaki sürüm / Unreleased

<!-- Her sürüm için yeni bir bölüm ekle. Add a dated section for each release. -->

## 1.2.1-beta.3 · Android

### Türkçe
Araç modunda TV simgesine dokunduğunda simge ve ekranı açık tutma ayarı aynı anda güncellenir. Uygulamadan çıkıp geri dönmene gerek kalmaz. Beyaz ekran ve ışınlar açık, boş çerçeve kapalı anlamına gelir. Önceki tercihin korunur.

### English
Tapping the TV icon in car mode now updates the icon and screen timeout setting together without leaving the app. A white screen with rays means on. An empty outline means off. Your saved choice is preserved.

## 1.2.1-beta.2 · Android

### Türkçe
Araç modunda **Ekranı açık tut** anahtarının yerini küçük bir TV düğmesi aldı. Beyaz ekran ve ışınlar ayarın açık olduğunu, boş çerçeve kapalı olduğunu gösterir. Önceki tercihin korunur. İlk kullanımda açıktır.

### English
In car mode, tap the small TV between shuffle and repeat to toggle **Keep screen on**. A white screen with rays means on. An empty outline means off. Your existing choice is preserved. The default is on.

## 1.2.1-beta.1 · Android

### Türkçe
Araç modundaki **Ekranı açık tut** anahtarı varsayılan olarak açık. Tercihin hatırlanır. Araç modundan çıkınca veya uygulama arka plana geçince normal zaman aşımı geri gelir. Güç tuşuyla kilitleyebilirsin.

Android oynat komutunu Drive Player’a yönlendirirse, seçilen araç Bluetooth ses çıkışı bağlıyken kapanmış oturum son parçaya dönebilir. Sadece bağlantı kurmak müziği başlatmaz. Hangi uygulamanın komutu alacağını Android ve araç sistemi belirler. Gerçek teyple test gerekiyor.

### English
**Keep screen on** is enabled by default in car mode and remembers your choice. Normal timeout returns when you leave car mode or switch apps. The power button still locks the phone.

If Android routes a play command to Drive Player while the selected car Bluetooth audio output is connected, an inactive session can resume the last track. Connecting alone does not start playback. Android and the head unit determine which app receives the command. Hardware testing is still needed.

## 1.2.0 · Android

### Türkçe

Drive klasöründeki yeni ve değişen şarkıları çevrimdışı dinlemek için **Klasörler → Drive klasörü → Klasör işlemleri → Otomatik eşitleme → Etkinleştir** yolunu izle.

- Eşitleme her klasörde başlangıçta kapalıdır. Varsayılan bağlantı Wi-Fi. Android, pil ve ağ koşullarına göre yaklaşık saatte bir kontrol planlar. İstersen **Şimdi eşitle** seçeneğini kullan.
- Aynı hesaptaki doğrulanmış manuel indirmeler yeniden kullanılabilir. ✓ işareti çevrimdışı erişimi gösterir. Eşitlemeyi kapattığında manuel indirmeler korunur.
- Eşitleme yalnız Drive’dan telefona çalışır. Eşitleme kopyaları 300 MB müzik önbelleğinin dışındadır.

Mevcut uygulamayı kaldırmadan güncelle. Google OAuth doğrulaması henüz tamamlanmadı. Drive erişimi her hesapta kullanılamayabilir.

### English

To keep new and updated music available offline, open **Folders → Drive folder → Folder actions → Auto sync → Enable**.

- Sync is off by default for each folder and uses Wi-Fi unless you opt into mobile data. Android schedules checks roughly hourly, subject to battery and network conditions. Choose **Sync now** to request a check.
- Verified manual downloads from the same account can be reused. A ✓ marks songs available offline. Turning off sync keeps manual downloads.
- Sync works one way from Drive to your phone. Synced copies are separate from the 300 MB music cache.

Update without uninstalling. Google OAuth verification is still pending. Drive access may be unavailable for some accounts.

## 1.2.0-beta.3 · Android

- **TR** — Otomatik eşitlemeyle indirilen parçaların indirme işareti liste ve oynatıcılarda düzeltildi. Manuel kopya silindiğinde eşitlenmiş kopya varsa işaret kalır.
- **EN** — Fixed download indicators for synced tracks across the list and players. Removing a manual copy keeps the indicator when a synced copy remains.

## 1.2.0-beta.2 · Android

- **TR** — Eşitleme, aynı hesaba ait manuel indirmeleri Drive dosya kimliği, boyut ve güncel sağlama toplamıyla denetler. Eşleşen sesleri yeniden indirmez veya ikinci kez saklamaz. Yeni ya da değişmiş sesler ayrı kaydedilir. İlerleme, yeni indirme sayısı ve Android’in bildirdiği duraklama nedeni gösterilir.
- **EN** — Sync checks manual downloads for the same account against the Drive file ID, size and current checksum. Matching audio is reused without a second download or copy. New or changed audio is stored separately. Progress, new download counts and Android stop reasons are displayed.

## 1.2.0-beta.1 · Android

- **TR** — Drive klasörleri için isteğe bağlı, tek yönlü çevrimdışı eşitleme. Her klasörde Wi-Fi veya mobil veri, son başarı, şimdi eşitleme ve iptal denetimleri var. Eksik taramada önceki kopyalar korunur.
- **EN** — Optional one-way offline sync for Drive folders. Choose network policy, review last success, refresh or cancel per folder. Incomplete scans preserve previous copies.

## 1.1.0 · Android

- **TR:** Drive parçaları tekrar dinlemek için cihazda geçici saklanır. Ayarlar → Müzik önbelleği bölümünde varsayılan 300 MB sınırı değiştirilebilir, kapatılabilir ve temizlenebilir. Sınır aşılınca en uzun süredir kullanılmayan parçalar kaldırılır. Önbellek temizlendiğinde çevrimdışı indirmeler korunur.
- **EN:** Drive tracks can be reused from an adjustable on-device playback cache. The default is 300 MB; Settings → Music cache lets you change the limit, disable or clear it. Least recently used tracks are evicted. Clearing the cache preserves offline downloads.

## 1.0.0 · Android

**Türkçe**

- Android 10 ve üzeri için yerel dosyalar, birden çok klasör, çevrimdışı kopyalar, listeler ve oynatma sırası tek uygulamada.
- Araç moduna girerken ve çıkarken hareket mesafesi azaldı. Geçiş yavaş başlar ve yumuşak biter. Kapalı seçilirse hareket yok.
- Google Drive erişimi onaylı test hesaplarıyla sınırlı. Genel erişim doğrulanmadı.
- Temiz başlangıç, seçimden vazgeçme, güncelleme seçimi ve kayıtlı kitaplık için ek kontroller.

**English**

- Local files, multiple folders, offline copies, playlists and a playback queue for Android 10 and later.
- Car mode now travels a shorter distance and eases in and out. Off skips the animation.
- Google Drive remains limited to approved test accounts. General availability has not been verified.
- Added checks for first launch, picker cancellation, update selection and library persistence.

[Önceki yayınların özgün notları / Original release archive](docs/RELEASE-ARCHIVE.md)

## 0.10.0-beta.9 · Android Beta

**Türkçe**

- Tam ekran kartı, yer olan dikey ekranlarda 8–10 dp yukarı taşındı. Kapak boyutu ve kart içindeki aralıklar korundu.
- Araç modunda Müzik → Tüm şarkılar simgesi yenilendi. Giriş ve dönüş artık daha yavaş (300 / 360 / 450 ms).
- Şarkı değişince plak ve parça bilgileri birlikte hafifçe kayar. Animasyonlar kapalıysa geçişler anlıktır. Ses ayarları değişmedi.
- OLED seçilince arka plan hemen siyah olur. Diğer temaya dönünce önceki fotoğraf veya duvar kâğıdı ve görünürlük ayarı korunur.

**English**

- The full player card sits 8–10 dp higher where portrait height permits. Cover size and internal spacing are unchanged.
- Car mode has a new Music → All tracks icon and slower entry and return transitions (300 / 360 / 450 ms).
- The record and track details move together briefly on track changes. Off disables transitions. Audio settings are unchanged.
- OLED immediately hides wallpapers on a black background. Switching back restores the saved wallpaper or photo and visibility.

## 0.10.0-beta.8 · Android Beta

**Türkçe**

- Klasör adının altındaki boşluk azaldı. İlerleme çubuğu ve oynatma düğmeleri yukarı taşındı. Beş yardımcı düğmenin üstünde daha fazla alan var.
- Dikey ekranda yeterli yükseklik varsa kare kapak 10 dp büyür. Kısa ekranlarda boyutu korunur.
- Tam oynatıcı ve araç modu aynı pencerede açılır. Arka plan sabit kalırken kontroller hafifçe kayar. Animasyonlar kapalıysa geçiş anlıktır.

**English**

- Less space below the folder name. The timeline and transport buttons sit higher, leaving more space above the five secondary controls.
- Square artwork grows by 10 dp on taller portrait screens. Short screens retain the previous size.
- The full player and car mode share a single window. Controls slide gently over a stationary background. Switching is instant with animations off.

## 0.10.0-beta.7 · Android Beta

**Türkçe**

- Tam ekran oynatıcıda kartın yan boşlukları arttı. Şarkı adı ve klasör birbirine yaklaştı.
- İlerleme çubuğu ve oynatma düğmeleri yukarı taşındı. Alttaki beş düğmenin altında 14 dp boşluk var. Kart, gezinme alanından kısa ekranlarda 26 dp, diğer dikey ekranlarda 32 dp yukarıda.
- Tam ekrandan araç moduna geçerken ve geri dönerken tek kısa solma animasyonu çalışır. Kapalı ayarında geçiş anlıktır.
- Kare kapak boyutu ve düğme sırası korundu.

**English**

- The full player card has wider side margins and a tighter title and folder layout.
- The seek bar and playback controls sit higher. The five lower buttons have 14 dp of padding below them. The card clears the navigation area by 26 dp on short screens and 32 dp on taller portrait screens.
- A short fade runs in both directions between the full player and car mode. Off switches instantly.
- Square artwork size and button order are unchanged.

## 0.10.0-beta.6 · Android Beta

**Türkçe**

- Tam ekran kontrol kartı gezinme alanının 16 dp üzerinde durur. Kare kapak boyutu korunur. Glass indirme düğmesi iki durumda da diğer yardımcı düğmelerle aynı yüzeye sahip.
- Tam ekrandan araç moduna geçiş anlık. Sıra oynatıcının üzerinde açılır.
- Füme, Bordo, Gece mavisi, Petrol, Ametist ve Bronz önceki altı görselin yerini aldı. Eski seçim aynı konumdaki yeni görsele geçer. Fotoğrafın ve kayıtlı görünürlük ayarın korunur.
- Arka plan karartması azaltıldı. Kayıtlı değer yoksa fotoğraf ve hazır 3B görseller %92 görünürlükle başlar.

**English**

- Full player controls sit 16 dp above the navigation area. Square artwork keeps its size. The Glass download button matches the other secondary controls in both states.
- Enter car mode instantly from the full player. The queue still opens over the player.
- Smoke, Burgundy, Midnight blue, Teal, Amethyst and Bronze replace the previous six designs. An existing preset maps to the same position. Your photo and saved visibility value stay intact.
- Lighter dimming for backgrounds. Photos and 3D wallpapers start at 92% visibility unless you have saved a preference.

## 0.10.0-beta.5 · Android Beta

**Türkçe**

- Tam ekran oynatıcıda daha küçük kare kapak, tek satır başlık ve eşit boyutlu oynatma düğmeleri var.
- Sıra, oynatıcının üzerinde açılır. Geri ile aynı parçaya dönersin. Ana ekran sekmesi değişmez.
- Drive klasörlerinden parça ekleme kaldırıldı. Yerel klasörler ve liste dışa aktarma korunuyor.
- Arka plan önizlemeleri gruplandı. Gün halkaları ve Kutup ışığı adlı iki özgün 3B görsel eklendi.

**English**

- The full player has smaller square artwork, a single-line title and equally sized transport controls.
- The queue opens over the player. Back returns to the same song without changing library tabs.
- Removed Add track from Drive folders. Local folders and playlist export remain available.
- Grouped wallpaper previews include two new original 3D designs, Solar rings and Aurora.

## 0.10.0-beta.4 · Android Beta

**Türkçe**

- Tam ekranda kare kapak ve daha kısa bir kontrol alanı var. İndirme simgesi yardımcı sırada. Araç modundaki yuvarlak plak korundu.
- Sıra daha yavaş açılıyor. Hızlı ekran değişikliklerinde önceki geçiş iptal ediliyor. Araç modunda Müzik bölümünde kapaklı satırlar var. Park halindeyken kullan.
- Arka plan menüsünün başında dört çevrimdışı 3B görsel var. Fotoğraf seç → yakınlaştır, taşı veya döndür → Uygula. Vazgeçersen önceki görünüm korunur.
- Drive yükleme tanısı artık hesap, izin ve klasör seçimi adımlarını ayırıyor. Gerçek hesapta bildirilen sorunun giderildiği henüz doğrulanmadı.

**English**

- Square artwork and compact controls in the full player. Download is in the secondary row. Car mode retains its circular record.
- The queue opens more slowly. A new screen cancels the previous transition. Car music browsing now features cover art. Browse while parked.
- Four offline 3D wallpapers appear first. Choose a photo, zoom, drag or rotate, then apply. Cancel keeps the previous background.
- Drive upload diagnostics distinguish account, authorization and folder selection. The reported live-account issue remains unconfirmed.

“Glass ribbons” by BudgetPixel AI, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). [Source](https://budgetpixel.com/images/iridescent-glass-ribbons-wallpaper-d1e1868b). Rotated, resized and converted to WebP.

## 0.10.0-beta.3 · Android Beta

**Türkçe**

- Oynat/duraklat, önceki ve sonraki düğmelerinin her biri 56 dp. Tam ekran oynatıcıda yuvarlak kapak, 22–42 sp arasında yerleşen parça adı ve 17 sp klasör adı araç modundaki ölçüleri izler. Araç modu değişmedi.
- Ayarlar → Arka plan menüsünde gül incisi, gök mavisi, nane, şeftali ve leylak önizlemelerini deneyebilirsin. Önceki arka planlar ve fotoğraf ayarı korunur.
- Drive’a kopyalarken uygulama önce mevcut klasör yetkisini denetler. Google seçicisi açılırsa aynı hesapta hedef klasörün kendisini seç. Telefon dosyasını okuma, Google hesabı, klasör erişimi ve yükleme hataları ayrı gösterilir. Gerçek Google hesabında doğrulama bekleniyor.
- Beta.2’de önizlemeleri açıp güncellemeleri denetle veya imzalı APK’yı mevcut uygulamanın üzerine kur.

**English**

- Play/pause, previous and next now each measure 56 dp. The full player follows car mode sizing with a circular cover, an adaptive 22–42 sp title and 17 sp folder name. Car mode is unchanged.
- Preview Rose pearl, Sky blue, Mint, Peach and Lilac in Settings → Background. Existing backgrounds and photo settings are preserved.
- Copy to Drive checks existing folder access first. If Google Picker opens, select the destination folder itself with the connected account. Source read, account, folder and upload failures are distinguished. Live Google account validation is pending.
- On beta.2 enable preview updates or install the signed APK over the existing app.

## 0.10.0-beta.2 · Android Beta

**Türkçe**

- Ayarlar → Görünüm → Arka plan bölümünde Grafit, Gece, Alacakaranlık veya tek fotoğraf seç. Görünürlüğü %0–100 arasında ayarla. Okunabilirlik için fotoğrafın üzerinde koyu katman kalır. Sıfırlama yalnız uygulamanın yerel kopyasını siler.
- Glass artık siyah cam ve ince beyaz yansımalara sahip. OLED varsayılanı tam siyah. Başlıkta özgün uygulama simgesi geri geldi.
- Tam ekran oynatıcıda önceki, oynat/duraklat ve sonraki düğmeleri ayrı sırada. Ayarlar ve araç modu daha yumuşak açılıp kapanır.
- Drive seçiciden dönerken hesap ve klasörle birlikte seçilen parça veya yeni ad da kontrol edilir. Yalnız hedef klasöre verilen drive.file izni kullanılır. Google hesabıyla yazma testi bekliyor.
- Beta.1’de önizlemeleri açıp güncellemeleri kontrol et. v0.9.0 ve öncesinde bu APK’yı mevcut uygulamanın üzerine kur.

**English**

- In Settings → Appearance → Background choose Graphite, Midnight, Twilight or one photo. Adjust visibility from 0 to 100%. A dark overlay keeps text readable. Reset deletes only the private copy.
- Glass uses black surfaces and fine white reflections. OLED still defaults to pure black. The original icon returns to the header.
- The full player separates transport controls from secondary actions. Settings and car mode transitions are gentler.
- Drive checks the requested track or new name alongside the exact account and folder on return from Picker. Writes require drive.file for that folder. Live Google account testing is pending.
- From beta.1 enable previews and check for updates. On v0.9.0 or earlier install this APK over the existing app.

## 0.10.0-beta.1 · Android Beta

**Türkçe**

Bu bir **beta** sürümüdür. v0.9.0 ve önceki güncelleyiciler beta etiketini tanımaz. APK’yı bu sayfadan indirip mevcut uygulamanın üzerine kur. Uygulamayı kaldırma.

- Glass arka planı koyulaştı, OLED siyahı korundu. **⚙ → Tema** içinde Glass’ın altında Özel’i bulabilirsin. Kapaklar dairesel, plak görseli daha büyük. Araç moduna giriş ve çıkış animasyonlu.
- **Listeler** kitaplıkta açılır. İnternet yokken **İndirilenler** ilk sekmedir. Çevrimdışı kopyası olmayan Drive parçaları soluk görünür.
- Son uygulamalar ekranından kaydırarak kapatmak müziği durdurur. Ana ekrana dönmek ve ekranı kilitlemek çalmayı sürdürür. Android medya paneli kapak ve parça bilgilerini alır.
- **Geçiş süresi** kaydırıcısı 1–10 saniye. Güncelleme kontrolü varsayılan olarak elle yapılır. Günlük, haftalık veya 30 günlük seçenekler süre dolduktan sonraki açılışta çalışır.
- Drive’a kopyalama ve klasör adını değiştirme aynı Google klasör seçicisini kullanır. Bağlı hesapla yalnızca hedef klasörü seç. Boş sonuç ve eksik izinler bildirilir. İşlem yarıda kalırsa yeniden denemeden önce klasörü yenile.

**English**

This is a **beta**. Updaters through v0.9.0 cannot parse beta tags. Download the APK here and install over the existing app without uninstalling.

- Quieter Glass backdrop, unchanged OLED black, Custom below Glass under **Settings → Theme**, circular artwork and a larger record with animated car mode transitions.
- **Lists** opens in the library. **Downloads** comes first offline. Unavailable Drive tracks are dimmed.
- Swiping away the task stops playback. Home and screen lock keep it running. Android receives cover art and track information for native media controls.
- Drag **Fade length** from 1 to 10 seconds. Update checks default to manual. Daily, weekly and 30-day checks run on launch when due.
- Drive copies and folder renames now share the folder picker. Confirm only the intended folder with the connected account. Empty results and permission errors are reported. Refresh before retrying an interrupted operation.

Google OAuth test aşamasında. Gerçek hesapta Drive yazma ve telefonda sistem medya paneli doğrulanmadı. / OAuth is in testing. Live Drive writes and physical-device media controls remain unverified.

## 0.9.0 · Glass / Cam

**Türkçe**

- **⚙ → Glass · Cam temasını aç** ile yeni görünümü dene. Mini oynatıcı inceldi ve yükseldi. Tam ekran oynatıcıyı kapaktan aşağı kaydır. Animasyonları kapatabilir veya hızlı, orta, yavaş seçebilirsin.
- **Araç → Müzik** ile parça, klasör veya sıra seç. Plak çalarken döner. Plak üzerinde bir tur 60 saniye sarar. Süreyi görüp bırakınca uygular. Sadece park halindeyken veya yolcu olarak kullan.
- Sırada çalan parça ayrıca görünür. Satırdaki aşağı okla indir. Çevrimdışı geçişte kayıtlı müzik varsa kitaplıkta İndirilenler açılır. Yeni klasör indirmeleri ayrı gruplarda, eski kopyalar şarkılar altında.
- Klasör menüsünden kaynağı aç veya yeni parçaları denetlemek için yenile. **Kopyala** için Google seçicisinde bağlı hesapla aynı klasörü onayla. Klasöre yazma yetkisi gerekir. Uygulamada ekleme özgün dosyayı değiştirmez.

**English**

- **⚙ → Try Glass** opens the refreshed look. The mini player is slimmer and lifted. Swipe down on the artwork to minimize. Choose Off, Fast, Medium or Slow animations.
- **Car → Music** opens songs, folders or queue. The record spins during playback. Turn it to preview a seek and release to apply, one minute per turn. Use only while parked or as a passenger.
- Now playing appears above the queue. Download directly from a row. Downloads opens in the library on loss of validated connectivity if you have saved music. New folder jobs are grouped separately. Legacy copies appear under songs.
- Open a source directly or refresh to check for new tracks. For **Copy**, approve the same folder with the connected account in Google Picker. Folder edit rights are required. Adding in app leaves the original untouched.

[Glass öncesi geri dönüş noktası / Pre-Glass checkpoint](https://github.com/bnt001/DrivePlayerMobile/releases/tag/v0.7.0) · Android 15 Robolectric. Google OAuth test aşamasında. Yeni klasör izni gerçek hesapta doğrulanmadı. / OAuth remains in testing. Live folder authorization is unverified.

## 0.8.0 · Glass

**Türkçe**

- **⋮ → Görünüm → Tema → Glass** ile aç. Yeni görünüm isteğe bağlı. Mevcut temanız korunur.
- Işık yansımaları, yüzer sekme çubuğu ve mini oynatıcı, tam ekran oynatıcı, araç modu ve uygulama panelleri için yeni tasarım. Canlı ekran bulanıklaştırması kullanılmaz.
- **Saydamlığı azalt** ile opak yüzeylere geç. Android 14 ve üzerinde yüksek kontrast ayarında opak görünüm otomatik kullanılır.

**English**

- Open **⋮ → Appearance → Theme → Glass**. The new theme is optional. Your current theme stays selected.
- Soft highlights and floating controls across navigation, playback, car mode and app panels. No live screen blur.
- Turn on **Reduce transparency** for opaque surfaces. Higher system contrast on Android 14+ also activates this option visually.

[Glass öncesi / Pre-Glass v0.7.0](https://github.com/bnt001/DrivePlayerMobile/releases/tag/v0.7.0) · `d122e1edd747ffa1578750def7e51ee8d88df720`

Eski görünüm için temayı değiştirin. Kod geri dönüşü gerekirse yayıncı bu etiketi daha yüksek bir versionCode ile aynı anahtarla imzalayıp veri uyumluluğunu sınamalı. Uygulamayı kaldırmayın.

Switch themes to restore the previous look. For a code rollback the publisher should rebuild that tag with a higher versionCode, sign with the same key and verify data compatibility. Keep the app installed.

Android 15 Robolectric · Simülasyon ekranları ve testler / Simulated views and tests. Google OAuth test aşamasında / still in testing.

## 0.7.0 · Android · Pre-Glass checkpoint

**Türkçe**

- Klasörler üçüncü sekme. Tam ekran oynatıcıyı kapaktan hızlıca aşağı kaydırarak küçült. Kalbin yanındaki çizgili **＋** sıraya tek dokunuşla ekler.
- Sırada ve klasörde **≡** tutamacını sürükle veya konum seçmek için dokun. Klasör sırası uygulamada saklanır. Klasörden çalmaya başlayınca bu sıra kullanılır.
- Klasörde **＋** ile ses dosyası veya kitaplık parçası seç. **Uygulamada ekle** bir bağlantı ekler. **Kopyala** izinli hedefte yeni dosya oluşturur. Drive yazma yetkisi sadece önceden yetkilendirilmiş klasörlerde ve ayrı onayla kullanılabilir.
- Araç kapağının çevresinde bir tur 60 saniye sarar. Bırakınca uygulanır. Yalnız park halindeyken veya yolcu olarak kullan.
- Ayarlarda Bluetooth açıklamaları, yeni indirme konumu ve isteğe bağlı yumuşak geçiş var. Süre 1–10 saniye, başlangıç değeri 5. Otomatik çalmada desteklenen parçalar üst üste çalar. Drive için önceden veri indirilir. Eski indirmeler otomatik taşınmaz.

**English**

- Folders is the third tab. Swipe down quickly on the artwork to minimize the player. The list-plus button beside the heart queues a track in one tap.
- Drag **≡** or tap it for move options. Queue and folder order persist independently. Starting a folder track queues the remaining tracks in that order.
- In a folder tap **＋** to select audio or a library track. **Add in app** saves a reference. **Copy** creates a file in a writable destination. Drive writes require an already authorized folder and separate consent.
- One turn on the car dial seeks 60 seconds. Release to apply. Only use when parked or as a passenger.
- Settings explain Bluetooth, download location and optional crossfade. Supported autoplay transitions overlap for 1–10 seconds, initially 5. Drive preloads data. Previous downloads stay in place.

**v0.7.0** · Liquid Glass öncesi sabit sürüm. Google OAuth hâlâ test aşamasında. Otomatik testler simülasyonda çalıştırıldı. Android daha eski APK’yı doğrudan kurmayı engelleyebilir. Uygulamayı kaldırmak özel verileri siler.

Checkpoint before Liquid Glass. Google OAuth remains in testing. Automated checks ran in simulation. Android may block installing an older APK over a newer one. Uninstalling erases private data.

## 0.6.0 · Android Preview

**Türkçe**

- **Klasörler** artık kitaplığın içinde. Karttan klasörü aç, **‹** ile dön. **＋** kaynak ekler. Klasör içindeki **⋯** kaynağı açma, indirme ve ad değiştirme işlemlerini gösterir.
- Kapak, parça ve oynatma düğmeleri yerinde kaldı. Karıştırma, tekrar ve sıra simgeleri altta. Tam ekrandaki sıra simgesi de aynı sırayı açar. Geri dönünce önceki görünüm korunur.
- Şarkı satırları klasör adını da gösterir. Uygulamanın menüleri, onayları ve araç modu seçilen renkleri kullanır. Android ve Google sistem ekranları değişmedi.
- Drive girişi ve erişim kapsamları aynı. Google OAuth test hesaplarıyla sınırlı. Yeni düzen örnek verilerle Android simülasyonunda sınandı.

**English**

- **Folders** opens in the library. Tap a card to browse and **‹** to return. **＋** adds a source. Inside a folder use **⋯** to open, download or rename the source.
- Artwork and transport controls stay in place. Shuffle, repeat and queue sit below them. The full player opens the same queue. Back returns to the previous view.
- Track rows include folder names. App menus, confirmations and car mode follow your colors. Android and Google system screens are unchanged.
- Drive sign-in and scopes are unchanged. OAuth remains limited to test accounts. The new layout was tested with synthetic data in Android simulation.

## 0.5.0 · Android Preview

**Türkçe**

- Kapak, parça adı, klasör ve üç oynatma düğmesi alt çubukta tek sırada. Kapak veya ad tam ekranı açar. İlerlemek için tam ekrandaki zaman çubuğunu kullan.
- Aramanın yanındaki ve tam ekrandaki karıştırma ile tekrar düğmeleri araç moduyla aynı durumu gösterir.
- **＋ → Google Drive → Birden çok klasör seç**. Kutuları işaretle, alt klasörlere **›** ile gir, **↑ Üst** ile dön. **Ekle** yalnız seçilen klasörlerin doğrudan içindeki erişilebilir parçaları getirir. Önceden eklenenler korunur. İptal veya okuma hatası kitaplığı değiştirmez.
- **Klasörler** sekmesinde cihaz ve Drive kaynaklarını parça sayılarıyla gör. Çalma listeleri **Listeler** bölümünde.
- İzin kontrolü ekran yenilenirken kesilirse yeniden deneme sunulur. Hatalar işlem adımını gösterir. Google OAuth hâlâ test aşamasında. 0.4.1’de bir test hesabıyla bağlantı ve tek klasör ekleme kullanıcı tarafından doğrulandı. Bu sürümde çoklu seçim örnek verilerle sınandı.

**English**

- One compact bottom bar shows artwork, title, folder and playback controls. Tap artwork or title to open the full player and seek.
- Shuffle and repeat beside search and in the full player share state with car mode.
- **＋ → Google Drive → Select multiple folders**. Check rows, use **›** to browse children and **↑ Up** to return. **Add** imports accessible tracks directly inside checked folders. Earlier imports stay. Cancelling or a read failure leaves the library unchanged.
- Open **Folders** for device and Drive sources with track counts. Playlists stay under **Lists**.
- Interrupted authorization checks offer a retry after screen recreation. Errors identify the failed step. Google OAuth is still in testing. A user confirmed sign-in and single-folder import on 0.4.1 with a test account. Multi-selection was tested with simulated data.

## 0.4.1 · Android Preview

**TR** Listeler → liste adı → Parçaları ve listeyi dışa aktar → Klasör seç. Yeni klasöre numaralı ses kopyaları ve en son göreli Playlist.m3u8 yazılır. Kaynaklar korunur. Yalnız M3U8 seçeneği de duruyor. İptal veya bağlantı kesintisinde kısmi dosyalar kalabilir. Mini oynatıcı, sekmeler ve mod düğmelerine kısa geçişler eklendi. Sistem animasyon ayarı ve araç modu gözetilir.

**EN** Lists → playlist name → Export tracks and playlist → Choose folder. A new folder holds numbered audio copies and a relative Playlist.m3u8 written last. Originals stay intact. M3U8-only export remains available. Cancellation or interruption can leave partial files. Mini-player, tabs and mode buttons now have brief transitions respecting system animation preferences and car mode.

**Drive** Android klasör sağlayıcısı destekliyorsa hedef olarak seçilebilir. Bağlı hesapta doğrudan Drive yükleme ayrı onay ve drive.file izni ister. Yayıncı OAuth kaydı eksik. Fiziksel cihaz ve gerçek Drive denenmedi.

Use Drive as a destination if its Android provider supports folder selection. Direct upload on a connected account requires separate confirmation and drive.file consent. Publisher OAuth setup is incomplete. No physical device or live Drive verification.

## 0.4.0 · Android Preview

**TR** Alt başlıktan tam ekran oynatıcıya ve kaynak klasöre ulaş. Araç modu sistem çubuklarına göre yerleşir. Ses uzantıları yalnızca görünümde gizlenir. Satırdaki ＋ ile kalıcı liste oluştur, parçayı sıraya ekle veya çevrimdışı kaydet. Klasör indirmeleri iptal edilebilir. Listeyi Android seçicisinden M3U8 olarak dışa aktar. Dosya adları göreli, sesler dahil değil.

Kaynak adı değişikliği telefonda üst klasör iznine, Drive’da önceden uygulamaya yetkilendirilmiş klasöre ve ek onaya bağlıdır. Çoğu Drive klasörü için Drive’da elle değiştir. Google 8 iç hata mesajı güncellendi. Yayıncı OAuth kaydı eksik. Gerçek hesap, sağlayıcılar ve fiziksel cihaz test edilmedi.

**EN** Tap the bottom title for full-screen playback and folder navigation. Car mode respects system bars. Audio extensions are hidden in display names. Use ＋ to manage persistent playlists, queue tracks and save offline. Folder downloads support cancellation. M3U8 export via Android’s picker includes relative names only, without audio.

Source rename requires parent access on device or separate consent for an already app-authorized Drive folder. Most Drive folders need manual rename in Drive. Google 8 internal error guidance updated. Publisher OAuth setup remains incomplete. Real accounts, providers and physical devices remain untested.

## 0.3.0 · Android Preview

- Üst çubuktan açılan yüksek kontrastlı araba modu, geniş oynatma düğmeleri ve elle çıkış eklendi.
- İsteğe bağlı otomatik geçiş, yalnızca seçilen cihazın Bluetooth medya bağlantısıyla çalışır. Bağlantı ekranı uyandırmaz veya çalmayı başlatmaz.
- Kullanıcı Drive yardımı yayıncı OAuth kurulumundan ayrıldı. Genel Google erişimi doğrulanmadı. Fiziksel telefon ve araç testleri bekliyor.

**English** • Added a high-contrast car layout and optional automatic switching for one paired A2DP device. No background screen launch or connection-triggered playback. Listener help is separate from publisher OAuth registration. Public Google access and physical vehicle/phone testing remain unverified.

## 0.2.1 · Android Preview

- Hesap seçimi veya izin ekranı kapandığında, Google boş yanıt döndürdüğünde ya da yetkilendirme başarısız olduğunda açıklama, yeniden deneme ve kurulum bağlantısı gösterilir. Google Cloud kaydı hâlâ gereklidir.
- Sık liste, büyük parça adları ve dil değişikliklerinde ayarlar açık kalır.
- Arka plan, kart ve vurgu için renk paletleri, HEX girişi, kontrast kontrolü, canlı önizleme ve kalıcı özel tema eklendi.

**English** • Account cancellation, empty responses and authorization failures now show guidance with retry and setup actions. Google Cloud registration remains required. Settings stays open during language, density and font changes. Preview, save or reset custom colors with swatches, HEX and contrast checks.

## 0.2.0 · Android Preview

- Google Drive için hesap seçimi, izin, klasör gezintisi ve bağlantıyı kesme eklendi. Yerel dosya seçimi ayrıldı.
- Görünüm ve oynatma seçenekleri, tam siyah OLED ve durum gösteren karışık/tekrar simgeleri eklendi.
- GitHub sürümlerini kontrol etme ve kullanıcının onayladığı doğrulanmış APK kurulumu eklendi.
- İlk güncelleme elle kurulur. Android OAuth kaydı gerekir. Gerçek hesap ve telefon testleri bekliyor.

**English** • Separate Google Drive authorization and local picker. Browse folders, disconnect an account, switch to OLED, adjust playback and use visual shuffle/repeat controls. Check GitHub releases and approve verified updates. Install this first update manually. Android OAuth setup is required. Live account and device testing remain pending.


## 0.1.0 · Android önizlemesi

- Yerel klasörler ve Android dosya seçicisindeki Drive kaynakları eklendi.
- Arama, favoriler, sıraya ekleme ve çıkarma, karışık çalma ve üç tekrar modu eklendi.
- Arka plan hizmeti, medya oturumu, bildirim ve zaman çubuğu eklendi.
- Türkçe ve İngilizce arayüz ile mor ve nane vurguları eklendi.
- Doğrudan Drive API bağlantısı ve otomatik klasör eşitleme bu sürümde yok.
