package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.app.*;
import android.content.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class Main extends Activity {
  int bg = 0xff14131d, panel = 0xff242130, muted = 0xffbdb8cf;
  int accent, tab;
  final Shelf shelf = new Shelf(this);
  final Playing playing = new Playing(this);
  TextView shelves;
  final Drive drive = new Drive(this);
  final Updates updates = new Updates(this);
  boolean compact, large;

  protected void onSaveInstanceState(Bundle state) {
    state.putBoolean("checkingDrive", drive.checkingPermission());
    if (!drive.checkingPermission()) state.putString("pendingAccount", drive.pending);
    state.putString("export", shelf.exporting);
    shelf.edit.saveState(state);
    super.onSaveInstanceState(state);
  }

  LinearLayout root;
  FrameLayout host;
  CarScreen car;
  ImageButton carButton;

  public void onBackPressed() {
    if (car.shown) car.leave();
    else super.onBackPressed();
  }

  public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
    super.onRequestPermissionsResult(request, permissions, results);
    if (request != CarLink.REQUEST) return;
    if (results.length > 0
        && results[0] == android.content.pm.PackageManager.PERMISSION_GRANTED
        && CarLink.allowed(this)) CarLink.choose(this);
    else CarLink.denied(this);
  }

  TextView title, subtitle, empty, folderTab;
  ImageButton previous, play, next;
  Playing.Cover miniCover;
  LinearLayout mini;
  ImageButton shuffle, repeat;
  TextView[] tabs = new TextView[3];
  ProgressBar seek;
  EditText search;
  ArrayList<String> visible = new ArrayList<>();
  Handler handler = new Handler(Looper.getMainLooper());

  int dp(int n) {
    return Math.round(n * getResources().getDisplayMetrics().density);
  }

  GradientDrawable round(int color) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(dp(14));
    return d;
  }

  LinearLayout row() {
    LinearLayout r = new LinearLayout(this);
    r.setGravity(Gravity.CENTER_VERTICAL);
    root.addView(r, -1, dp(56));
    return r;
  }

  TextView label(LinearLayout r, String s, int size, float weight, Runnable click) {
    TextView v = new TextView(this);
    v.setText(s);
    v.setTextSize(size);
    v.setTextColor(0xfffaf8ff);
    v.setGravity(Gravity.CENTER);
    v.setSingleLine();
    v.setEllipsize(TextUtils.TruncateAt.END);
    if (click != null) {
      v.setOnClickListener(x -> click.run());
      v.setBackground(round(panel));
    }
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(weight == 0 ? dp(48) : 0, dp(48), weight);
    lp.setMargins(dp(2), 0, dp(2), 0);
    r.addView(v, lp);
    return v;
  }

  void selectedFeedback(View v, boolean selected) {
    if (selected != v.isSelected()
        && v.isShown()
        && !car.shown
        && android.animation.ValueAnimator.areAnimatorsEnabled()) {
      v.animate().cancel();
      v.setAlpha(.62f);
      v.animate().alpha(1).setDuration(130).start();
    }
    v.setSelected(selected);
  }

  void highlight(TextView v, boolean active) {
    selectedFeedback(v, active);
    v.setBackground(round(active ? accent : panel));
    v.setTextColor(active ? bg : muted);
  }

  public void onCreate(Bundle state) {
    super.onCreate(state);
    if (state != null) {
      shelf.exporting = state.getString("export");
      shelf.edit.restore(state);
    }
    if (state != null) drive.pending = state.getString("pendingAccount");
    render();
    if (state != null && state.getBoolean("checkingDrive")) drive.interrupted();
  }

  @Override
  protected void onDestroy() {
    if (drive.checkingPermission()) drive.checking.dismiss();
    super.onDestroy();
  }

  ListView list;

  void render() {
    String query = search == null ? "" : search.getText().toString();
    int position = list == null ? 0 : list.getFirstVisiblePosition();
    if (list != null) list.setAdapter(null);
    bg = 0xff14131d;
    panel = 0xff242130;
    if (prefs.getBoolean("oled", false)) {
      bg = 0xff000000;
      panel = 0xff151515;
    }
    compact = prefs.getBoolean("compact", false);
    large = prefs.getBoolean("large", false);
    accent = mint ? 0xff6de8c3 : 0xffc5a8ff;
    if (prefs.getBoolean("custom", false)) {
      int[] colors = Palette.saved();
      bg = colors[0];
      panel = colors[1];
      accent = colors[2];
    }
    root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setBackgroundColor(bg);
    root.setPadding(dp(12), dp(8), dp(12), dp(8));
    if (Build.VERSION.SDK_INT >= 35)
      root.setOnApplyWindowInsetsListener(
          (v, i) -> {
            android.graphics.Insets a =
                i.getInsets(
                    WindowInsets.Type.systemBars()
                        | WindowInsets.Type.ime()
                        | WindowInsets.Type.displayCutout());
            v.setPadding(a.left + dp(12), a.top, a.right + dp(12), a.bottom);
            return i;
          });
    LinearLayout head = row();
    TextView logo = label(head, "▶  Drive Player", 21, 1, null);
    logo.setTextColor(accent);
    logo.setGravity(Gravity.CENTER_VERTICAL);
    logo.setTypeface(null, 1);
    carButton = icon(head, 0);
    mode(carButton, R.drawable.car, false, t("Araba modu", "Car mode"));
    carButton.setOnClickListener(v -> car.enter());
    label(head, "＋", 24, 0, this::add).setContentDescription(t("Kaynak ekle", "Add source"));
    label(head, "⋮", 26, 0, this::settings).setContentDescription(t("Ayarlar", "Settings"));
    LinearLayout nav = row();
    String[] names = {t("Tümü", "All"), t("Favoriler", "Favorites"), t("Sıra", "Queue")};
    for (int i = 0; i < 3; i++) {
      int n = i;
      tabs[i] =
          label(
              nav,
              names[i],
              14,
              1,
              () -> {
                tab = n;
                refreshList();
              });
    }
    shelves = label(nav, t("Listeler", "Lists"), 14, 1, shelf::open);
    folderTab = label(nav, t("Klasörler", "Folders"), 14, 1.22f, shelf::folders);
    for (int i = 0; i < nav.getChildCount(); i++)
      ((TextView) nav.getChildAt(i))
          .setAutoSizeTextTypeUniformWithConfiguration(
              10, 14, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
    LinearLayout tools = row();
    search = new EditText(this);
    search.setSingleLine();
    search.setHint(t("Parça ara", "Search tracks"));
    search.setTextSize(16);
    search.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent));
    tools.addView(search, new LinearLayout.LayoutParams(0, dp(48), 1));
    shuffle = icon(tools, 0);
    shuffle.setOnClickListener(
        v -> {
          o.shuffle = !o.shuffle;
          o.refill();
          save(false);
        });
    repeat = icon(tools, 0);
    repeat.setOnClickListener(
        v -> {
          o.repeat = (o.repeat + 1) % 3;
          save(false);
        });
    search.addTextChangedListener(
        new TextWatcher() {
          public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

          public void onTextChanged(CharSequence s, int a, int b, int c) {}

          public void afterTextChanged(Editable s) {
            refreshList();
          }
        });
    list = new ListView(this);
    empty = new TextView(this);
    empty.setGravity(Gravity.CENTER);
    empty.setTextColor(muted);
    empty.setTextSize(17);
    empty.setOnClickListener(v -> add());
    root.addView(empty, new LinearLayout.LayoutParams(-1, 0, 1));
    root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
    list.setEmptyView(empty);
    list.setDivider(new ColorDrawable(bg));
    list.setDividerHeight(dp(6));
    list.setAdapter(adapter);
    mini = new LinearLayout(this);
    mini.setOrientation(1);
    mini.setBackground(round(panel));
    LinearLayout bar = new LinearLayout(this);
    bar.setGravity(Gravity.CENTER_VERTICAL);
    bar.setPadding(dp(7), 0, dp(4), 0);
    mini.addView(bar, -1, dp(66));
    miniCover = new Playing.Cover(this);
    miniCover.setOnClickListener(v -> playing.open());
    miniCover.setContentDescription(t("Oynatıcıyı aç", "Open player"));
    bar.addView(miniCover, dp(50), dp(50));
    LinearLayout details = new LinearLayout(this);
    details.setOrientation(1);
    details.setGravity(Gravity.CENTER_VERTICAL);
    details.setPadding(dp(8), 0, dp(2), 0);
    details.setOnClickListener(v -> playing.open());
    bar.addView(details, new LinearLayout.LayoutParams(0, -1, 1));
    title = new TextView(this);
    subtitle = new TextView(this);
    title.setTypeface(null, 1);
    title.setTextSize(16);
    title.setTextColor(0xfffaf8ff);
    subtitle.setTextSize(13);
    subtitle.setTextColor(muted);
    for (TextView v : new TextView[] {title, subtitle}) {
      v.setSingleLine();
      v.setEllipsize(TextUtils.TruncateAt.END);
      details.addView(v, -1, -2);
    }
    title.setOnClickListener(v -> playing.open());
    previous = transport(bar, R.drawable.previous, t("Önceki", "Previous"), "prev");
    play = transport(bar, R.drawable.start, t("Çal", "Play"), "toggle");
    GradientDrawable circle = round(accent);
    circle.setShape(GradientDrawable.OVAL);
    play.setBackground(circle);
    play.setColorFilter(bg);
    next = transport(bar, R.drawable.skip, t("Sonraki", "Next"), "next");
    seek = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    seek.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
    LinearLayout.LayoutParams line = new LinearLayout.LayoutParams(-1, dp(4));
    line.setMargins(dp(12), 0, dp(12), dp(4));
    mini.addView(seek, line);
    LinearLayout.LayoutParams box = new LinearLayout.LayoutParams(-1, -2);
    box.setMargins(0, dp(8), 0, dp(6));
    root.addView(mini, box);
    host = new FrameLayout(this);
    host.addView(root, -1, -1);
    car = new CarScreen(this);
    setContentView(host);
    search.setText(query);
    list.setSelection(position);
    car.display();
  }

  void settings() {
    new Options(this).show();
  }

  void clearLibrary() {
    new AlertDialog.Builder(this)
        .setMessage(
            t(
                "Listeler, favoriler, sıra ve çevrimdışı kopyalar silinir. Kaynaklar korunur.",
                "Clears playlists, favorites, queue and offline copies. Original files are kept."))
        .setPositiveButton(
            t("Temizle", "Clear"),
            (a, b) -> {
              stopService(new Intent(this, Audio.class));
              for (UriPermission p : getContentResolver().getPersistedUriPermissions())
                try {
                  getContentResolver().releasePersistableUriPermission(p.getUri(), 1);
                } catch (SecurityException ignored) {
                }
              o.current = "";
              Offline.clear(this, false);
              Catalog.lists.clear();
              o.titles.clear();
              o.stars.clear();
              o.queue.clear();
              o.history.clear();
              o.refill();
              save(true);
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }

  ImageButton transport(LinearLayout row, int drawable, String desc, String action) {
    ImageButton b = icon(row, 0);
    b.setImageResource(drawable);
    b.setColorFilter(0xfffaf8ff);
    b.setContentDescription(desc);
    b.setOnClickListener(v -> command(action, null));
    return b;
  }

  ImageButton icon(LinearLayout row, int weight) {
    ImageButton button = new ImageButton(this);
    button.setBackground(null);
    button.setScaleType(ImageView.ScaleType.CENTER);
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(weight == 0 ? dp(48) : 0, dp(48), weight);
    lp.setMargins(dp(2), 0, dp(2), 0);
    row.addView(button, lp);
    return button;
  }

  void mode(ImageButton v, int image, boolean selected, String description) {
    v.setBackground(round(selected ? accent : panel));
    selectedFeedback(v, selected);
    v.setContentDescription(description);
    v.setTooltipText(description);
    v.setImageResource(image);
    v.setColorFilter(selected ? bg : muted);
  }

  void add() {
    new AlertDialog.Builder(this)
        .setTitle(t("Kaynak ekle", "Add source"))
        .setItems(
            new String[] {
              "Google Drive", t("Yerel dosyalar", "Local files"), t("Klasör seç", "Choose folder")
            },
            (d, i) -> {
              if (i == 0) {
                drive.connect();
                return;
              }
              i--;
              Intent intent =
                  new Intent(
                      i == 0 ? Intent.ACTION_OPEN_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT_TREE);
              if (i == 0)
                intent
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("audio/*")
                    .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
              startActivityForResult(
                  intent.addFlags(
                      Intent.FLAG_GRANT_READ_URI_PERMISSION
                          | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),
                  100 + i);
            })
        .show();
  }

  protected void onActivityResult(int request, int result, Intent data) {
    super.onActivityResult(request, result, data);
    if (request == Portable.TREE || request == Portable.WRITE) {
      Portable job = shelf.pending;
      shelf.pending = null;
      if (job == null || result != RESULT_OK || data == null)
        shelf.toast(
            t(
                "Aktarım iptal edildi. Gerekirse yeniden dene.",
                "Export cancelled. Retry if needed."));
      else job.result(request, data);
      return;
    }
    if (request == Shelf.EXPORT || request == FolderEdit.PARENT || request == FolderEdit.CONSENT) {
      if (result != RESULT_OK || data == null) {
        shelf.toast(t("İşlem iptal edildi", "Operation cancelled"));
        return;
      }
      if (request == Shelf.EXPORT && data.getData() != null) shelf.write(data.getData());
      else if (request == FolderEdit.PARENT) shelf.edit.local(data);
      else if (request == FolderEdit.CONSENT) shelf.edit.consent(data);
      return;
    }
    if (request == 212) {
      updates.resume();
      return;
    }
    if (request == Drive.CHOOSE || request == Drive.CONSENT) {
      drive.result(request, result, data);
      return;
    }
    if (result != RESULT_OK || data == null) return;
    if (request != 100 && request != 101) return;
    ArrayList<Uri> selected = new ArrayList<>();
    ClipData clip = data.getClipData();
    if (clip != null)
      for (int i = 0; i < clip.getItemCount(); i++) selected.add(clip.getItemAt(i).getUri());
    else selected.add(data.getData());
    tab = 0;
    search.setText("");
    worker.execute(
        () -> {
          Map<String, String> found = new LinkedHashMap<>();
          for (Uri u : selected)
            try {
              scan(getContentResolver(), u, request == 101, found);
            } catch (RuntimeException ignored) {
            }
          Uri tree = selected.isEmpty() ? null : selected.get(0);
          String folder =
              request == 101 && tree != null && android.provider.DocumentsContract.isTreeUri(tree)
                  ? android.provider.DocumentsContract.buildDocumentUriUsingTree(
                          tree, android.provider.DocumentsContract.getTreeDocumentId(tree))
                      .toString()
                  : null;
          String folderName =
              folder == null ? "" : FolderEdit.label(getContentResolver(), Uri.parse(folder));
          handler.post(
              () -> {
                if (folder != null) Catalog.attach(folder, folderName, found.keySet());
                o.titles.putAll(found);
                o.refill();
                save(true);
                Toast.makeText(
                        getApplicationContext(),
                        found.isEmpty()
                            ? t("Ses bulunamadı veya izin yok", "No audio or access denied")
                            : found.size() + t(" parça", " tracks"),
                        0)
                    .show();
              });
        });
  }

  void command(String action, String id) {
    if (o.titles.isEmpty()) {
      add();
      return;
    }
    if (id == null && o.current.isEmpty()) {
      action = "open";
      id = o.titles.keySet().iterator().next();
    }
    Intent i = new Intent(this, Audio.class).setAction(action).putExtra("id", id);
    if (Audio.live == null) startForegroundService(i);
    else startService(i);
  }

  BaseAdapter adapter =
      new BaseAdapter() {
        public int getCount() {
          return visible.size();
        }

        public Object getItem(int i) {
          return visible.get(i);
        }

        public long getItemId(int i) {
          return i;
        }

        public View getView(int i, View old, ViewGroup parent) {
          String id = visible.get(i);
          LinearLayout r = (LinearLayout) old;
          if (r == null) {
            r = new LinearLayout(Main.this);
            r.setPadding(dp(8), dp(compact ? 0 : 6), dp(4), dp(compact ? 0 : 6));
            r.setBackground(round(panel));
            label(r, "", large ? 19 : 16, 1, null).setGravity(Gravity.CENTER_VERTICAL);
            icon(r, 0);
            icon(r, 0);
          }
          TextView name = (TextView) r.getChildAt(0);
          ImageButton star = (ImageButton) r.getChildAt(1), q = (ImageButton) r.getChildAt(2);
          name.setText((id.equals(o.current) ? "▶  " : "♫  ") + Catalog.title(id));
          name.setTextColor(id.equals(o.current) ? accent : 0xfffaf8ff);
          name.setOnClickListener(
              v -> {
                if (tab == 2) o.queue.remove(id);
                command("open", id);
              });
          star.setImageResource(o.stars.contains(id) ? R.drawable.liked : R.drawable.heart);
          star.setSelected(o.stars.contains(id));
          star.setColorFilter(accent);
          star.setContentDescription(t("Favori", "Favorite"));
          star.setOnClickListener(
              v -> {
                if (!o.stars.add(id)) o.stars.remove(id);
                save(false);
              });
          q.setImageResource(tab == 2 ? R.drawable.minus : R.drawable.plus);
          q.setColorFilter(muted);
          q.setContentDescription(
              tab == 2
                  ? t("Sıradan çıkar", "Dequeue")
                  : t("Çalma listesi ve işlemler", "Playlist and actions"));
          q.setOnClickListener(
              v -> {
                if (tab == 2) o.queue.remove(id);
                else {
                  shelf.addTo(id);
                  return;
                }
                save(false);
              });
          name.setOnLongClickListener(
              v -> {
                shelf.addTo(id);
                return true;
              });
          return r;
        }
      };

  void refreshList() {
    visible.clear();
    String query = search.getText().toString().trim().toLowerCase(Locale.ROOT);
    for (String id : tab == 2 ? o.queue : o.titles.keySet()) {
      if ((tab != 1 || o.stars.contains(id))
          && o.titles.get(id).toLowerCase(Locale.ROOT).contains(query)) visible.add(id);
    }
    for (int i = 0; i < 3; i++) highlight(tabs[i], i == tab);
    empty.setText(
        o.titles.isEmpty()
            ? t("＋  Müzik ekle\n\nDrive veya telefon", "＋  Add music\n\nDrive or phone")
            : t("Liste boş", "List empty"));
    adapter.notifyDataSetChanged();
    String lastTitle = title.getText().toString();
    boolean has = o.titles.containsKey(o.current);
    mini.setVisibility(has ? View.VISIBLE : View.GONE);
    miniCover.bind(has ? o.current : "");
    title.setText(has ? Catalog.title(o.current) : "");
    subtitle.setText(
        has ? (Offline.has(o.current) ? "↓  " : "") + Catalog.folderName(o.current) : "");
    if (!car.shown
        && title.isShown()
        && !lastTitle.isEmpty()
        && !lastTitle.contentEquals(title.getText())) Playing.reveal(title);
    mode(
        shuffle,
        R.drawable.shuffle,
        o.shuffle,
        t("Karışık", "Shuffle") + " · " + (o.shuffle ? t("Açık", "On") : t("Kapalı", "Off")));
    mode(
        repeat,
        o.repeat == 2 ? R.drawable.one : R.drawable.repeat,
        o.repeat != 0,
        t("Tekrar", "Repeat")
            + " · "
            + (o.repeat == 2
                ? t("Tek parça", "One")
                : o.repeat == 1 ? t("Tümü", "All") : t("Kapalı", "Off")));
    boolean active = Audio.live != null && Audio.live.playing;
    play.setImageResource(active ? R.drawable.pause : R.drawable.start);
    play.setContentDescription(active ? t("Duraklat", "Pause") : t("Çal", "Play"));
    car.refresh();
    playing.refresh();
  }

  Runnable tick =
      new Runnable() {
        public void run() {
          Audio a = Audio.live;
          if (!seek.isPressed()) {
            seek.setEnabled(a != null && a.ready);
            if (seek.isEnabled()) {
              seek.setMax(a.player.getDuration());
              seek.setProgress(a.player.getCurrentPosition());
            } else seek.setProgress(0);
          }
          playing.tick();
          handler.postDelayed(this, 750);
        }
      };

  protected void onStart() {
    super.onStart();
    CarLink.visible = this;
    CarLink.sync(this);
    refresh = this::refreshList;
    refreshList();
    if (!car.shown) {
      handler.removeCallbacks(tick);
      tick.run();
    }
  }

  protected void onStop() {
    handler.removeCallbacks(tick);
    if (CarLink.visible == this) {
      CarLink.visible = null;
      refresh = null;
      CarLink.sync(this);
    }
    super.onStop();
  }
}
