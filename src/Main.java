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
  final Downloads downloads = new Downloads(this);
  TextView now;
  ImageButton gear;
  final Shelf shelf = new Shelf(this);
  final Playing playing = new Playing(this);
  TextView shelves, downloaded;
  final FolderGrant grant = new FolderGrant(this);
  final Songs songs = new Songs(this);
  final Drive drive = new Drive(this);
  final Updates updates = new Updates(this);
  boolean compact, large;

  protected void onSaveInstanceState(Bundle state) {
    songs.save(state);
    grant.save(state);
    state.putInt("tab", tab);
    state.putString("source", source);
    state.putInt("returnTab", returnTab);
    state.putString("returnSource", returnSource);
    state.putString("returnQuery", returnQuery);
    state.putBoolean("checkingDrive", drive.checkingPermission());
    if (!drive.checkingPermission()) state.putString("pendingAccount", drive.pending);
    state.putString("export", shelf.exporting);
    shelf.edit.saveState(state);
    super.onSaveInstanceState(state);
  }

  LinearLayout root;
  final Transition transition = new Transition();
  FrameLayout host;
  CarScreen car;
  ImageButton carButton;

  public void onBackPressed() {
    if (car.shown) car.leave();
    else if (tab == 2) leaveQueue();
    else if (tab == 3 || tab == 5 || tab == 7) section(0, null);
    else if (tab == 6) section(5, null);
    else if (tab == 8) section(7, null);
    else if (tab == 4) section(3, null);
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
  TextView[] tabs = new TextView[2];
  ImageButton queue;
  LinearLayout bar;
  final Sources sources = new Sources(this);
  int returnTab;
  String source, returnSource, returnQuery;

  static int tint(int base, int accent, float fraction) {
    return android.graphics.Color.rgb(
        (int)
            (android.graphics.Color.red(base) * (1 - fraction)
                + android.graphics.Color.red(accent) * fraction),
        (int)
            (android.graphics.Color.green(base) * (1 - fraction)
                + android.graphics.Color.green(accent) * fraction),
        (int)
            (android.graphics.Color.blue(base) * (1 - fraction)
                + android.graphics.Color.blue(accent) * fraction));
  }

  void section(int index, String key) {
    int from = tab;
    tab = index;
    source = key;
    search.setText("");
    search.clearFocus();
    getSystemService(android.view.inputmethod.InputMethodManager.class)
        .hideSoftInputFromWindow(root.getWindowToken(), 0);
    refreshList();
    list.setSelection(0);
    if (!car.shown
        && (options == null || !options.dialog.isShowing())
        && (playing.dialog == null || !playing.dialog.isShowing())) {
      View page = list.getVisibility() == View.VISIBLE ? list : empty;
      transition.enter(
          page, dp(index < from ? -26 : 26), 0, 1, index == 2 || from == 2 ? 460 : 235);
    }
  }

  void leaveQueue() {
    section(returnTab, returnSource);
    if (returnQuery != null) search.setText(returnQuery);
  }

  void openQueue() {
    if (tab == 2) {
      leaveQueue();
      return;
    }
    returnTab = tab;
    returnSource = source;
    returnQuery = search.getText().toString();
    section(2, null);
  }

  ProgressBar seek;
  EditText search;
  ArrayList<String> visible = new ArrayList<>();
  Handler handler = new Handler(Looper.getMainLooper());

  int dp(int n) {
    return Math.round(n * getResources().getDisplayMetrics().density);
  }

  boolean glass, frost;

  GradientDrawable round(int color) {
    if (frost && color == panel) return new Glass(this, false);
    if (frost && color == accent) {
      GradientDrawable active =
          new GradientDrawable(
              GradientDrawable.Orientation.TL_BR, new int[] {0xffffffff, 0xffd2d3d6, accent});
      active.setCornerRadius(dp(24));
      return active;
    }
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

  void glyph(TextView v, int icon) {
    v.setText("");
    android.graphics.drawable.Drawable d = getDrawable(icon).mutate();
    d.setTint(accent);
    d.setBounds(0, 0, dp(24), dp(24));
    v.setPadding(dp(12), 0, dp(12), 0);
    v.setCompoundDrawables(d, null, null, null);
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
    if (s.equals("＋")) glyph(v, R.drawable.plus);
    if (s.equals("≡")) glyph(v, R.drawable.drag);
    if (s.equals("‹")) glyph(v, R.drawable.back);
    r.addView(v, lp);
    return v;
  }

  void selectedFeedback(View v, boolean selected) {
    if (selected != v.isSelected() && v.isShown() && !car.shown && Motion.on()) {
      v.animate().cancel();
      v.setAlpha(.62f);
      v.animate().alpha(1).setDuration(Motion.ms(130)).start();
    }
    v.setSelected(selected);
  }

  void highlight(TextView v, boolean active) {
    selectedFeedback(v, active);
    v.setBackground(frost && !active ? null : round(active ? accent : panel));
    v.setTextColor(active ? bg : muted);
  }

  public void onCreate(Bundle state) {
    super.onCreate(state);
    if (state != null) {
      songs.restore(state);
      grant.restore(state);
      tab = state.getInt("tab");
      source = state.getString("source");
      returnTab = state.getInt("returnTab");
      returnSource = state.getString("returnSource");
      returnQuery = state.getString("returnQuery");
      shelf.exporting = state.getString("export");
      shelf.edit.restore(state);
    }
    if (state != null) drive.pending = state.getString("pendingAccount");
    render();
    Backdrop.load(this, null);
    if (state == null) updates.launch();
    if (state != null && state.getBoolean("checkingDrive")) drive.interrupted();
  }

  @Override
  protected void onDestroy() {
    if (drive.checkingPermission()) drive.checking.dismiss();
    transition.cancel();
    if (isFinishing()) grant.releaseSource();
    grant.close();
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
    glass = prefs.getBoolean("glass", false);
    frost =
        glass
            && !prefs.getBoolean("solidGlass", false)
            && (Build.VERSION.SDK_INT < 34
                || getSystemService(android.app.UiModeManager.class).getContrast() < .5f);
    muted = glass ? 0xffd7d7da : 0xffbdb8cf;
    if (glass) {
      bg = 0xff0b0b0d;
      panel = 0xff212124;
      accent = 0xfff6f6f7;
    }
    root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    Glass.backdrop(this, root);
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
    TextView logo = label(head, "Drive Player", 20, 1, null);
    android.graphics.drawable.Drawable mark = getDrawable(R.drawable.icon);
    mark.setBounds(0, 0, dp(27), dp(27));
    logo.setCompoundDrawables(mark, null, null, null);
    logo.setCompoundDrawablePadding(dp(5));
    logo.setTextColor(frost ? 0xffffffff : accent);
    logo.setGravity(Gravity.CENTER_VERTICAL);
    logo.setTypeface(null, 1);
    carButton = icon(head, 0);
    mode(carButton, R.drawable.car, false, t("Araba modu", "Car mode"));
    carButton.setOnClickListener(v -> car.enter());
    label(head, "＋", 24, 0, this::add).setContentDescription(t("Kaynak ekle", "Add source"));
    gear = icon(head, 0);
    mode(gear, R.drawable.gear, false, t("Ayarlar", "Settings"));
    gear.setOnClickListener(v -> settings());
    LinearLayout nav = row();
    if (frost) {
      nav.setBackground(new Glass(this, true));
      nav.setPadding(dp(3), 0, dp(3), 0);
      nav.setElevation(dp(5));
    }
    downloaded = label(nav, t("İndirilenler", "Downloads"), 13, 1.48f, () -> section(7, null));
    downloaded.setVisibility(View.GONE);
    String[] names = {t("Tümü", "All"), t("Favoriler", "Favorites")};
    for (int i = 0; i < tabs.length; i++) {
      int n = i;
      tabs[i] =
          label(
              nav,
              names[i],
              14,
              1,
              () -> {
                section(n, null);
              });
    }
    folderTab = label(nav, t("Klasörler", "Folders"), 14, 1.22f, () -> section(3, null));
    shelves = label(nav, t("Listeler", "Lists"), 14, 1, () -> section(5, null));
    if (frost) shelves.setBackground(null);
    for (int i = 0; i < nav.getChildCount(); i++)
      ((TextView) nav.getChildAt(i))
          .setAutoSizeTextTypeUniformWithConfiguration(
              10, 14, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
    LinearLayout tools = row();
    search = new EditText(this);
    search.setSingleLine();
    search.setHint(t("Parça ara", "Search tracks"));
    search.setTextSize(16);
    GradientDrawable field = round(panel);
    field.setStroke(dp(1), tint(panel, accent, .24f));
    search.setBackground(field);
    search.setPadding(dp(15), 0, dp(10), 0);
    search.setHintTextColor(muted);
    search.setTextColor(0xfffaf8ff);
    sources.attach(tools);
    tools.addView(search, new LinearLayout.LayoutParams(0, dp(48), 1));
    search.addTextChangedListener(
        new TextWatcher() {
          public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

          public void onTextChanged(CharSequence s, int a, int b, int c) {}

          public void afterTextChanged(Editable s) {
            refreshList();
          }
        });
    list = new ListView(this);
    Arrange.enable(this, list);
    empty = new TextView(this);
    empty.setGravity(Gravity.CENTER);
    empty.setTextColor(muted);
    empty.setTextSize(17);
    empty.setOnClickListener(
        v -> {
          if (tab == 5) shelf.create(null);
          else if (tab == 6 || tab == 7 || tab == 8) section(0, null);
          else if (tab == 2) section(0, null);
          else add();
        });
    now = new TextView(this);
    now.setTextColor(accent);
    now.setTextSize(16);
    now.setTypeface(null, 1);
    now.setGravity(Gravity.CENTER_VERTICAL);
    now.setPadding(dp(13), 0, dp(8), 0);
    now.setSingleLine();
    now.setEllipsize(TextUtils.TruncateAt.END);
    now.setBackground(round(tint(panel, accent, .12f)));
    now.setOnClickListener(v -> playing.open());
    root.addView(now, -1, dp(50));
    root.addView(empty, new LinearLayout.LayoutParams(-1, 0, 1));
    root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
    list.setEmptyView(empty);
    list.setDivider(new ColorDrawable(frost ? 0 : bg));
    list.setDividerHeight(dp(6));
    list.setAdapter(adapter);
    mini = new LinearLayout(this);
    mini.setOrientation(1);
    mini.setBackground(frost ? new Glass(this, true) : round(panel));
    if (frost) mini.setElevation(dp(8));
    bar = new LinearLayout(this);
    bar.setGravity(Gravity.CENTER_VERTICAL);
    bar.setPadding(dp(7), 0, dp(4), 0);
    mini.addView(bar, -1, dp(57));
    miniCover = new Playing.Cover(this);
    miniCover.circular = true;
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
    LinearLayout foot = new LinearLayout(this);
    foot.setGravity(Gravity.CENTER_VERTICAL);
    foot.setPadding(dp(7), 0, dp(7), dp(3));
    mini.addView(foot, -1, dp(52));
    shuffle = icon(foot, 1);
    shuffle.setOnClickListener(
        v -> {
          o.shuffle = !o.shuffle;
          o.refill();
          save(false);
        });
    repeat = icon(foot, 1);
    repeat.setOnClickListener(
        v -> {
          o.repeat = (o.repeat + 1) % 3;
          save(false);
        });
    queue = icon(foot, 1);
    queue.setOnClickListener(v -> openQueue());
    LinearLayout.LayoutParams box = new LinearLayout.LayoutParams(-1, -2);
    box.setMargins(dp(4), dp(8), dp(4), dp(15));
    root.addView(mini, box);
    host = new FrameLayout(this);
    host.addView(root, -1, -1);
    car = new CarScreen(this);
    setContentView(host);
    search.setText(query);
    list.setSelection(position);
    car.display();
  }

  Options options;

  void settings() {
    options = new Options(this);
    options.show();
  }

  void clearLibrary() {
    new Sheet(this)
        .setMessage(
            t(
                "Listeler, favoriler, sıra ve özel kopyalar silinir. Seçilen klasördeki kopyalar"
                    + " kalır.",
                "Clears playlists, favorites, queue and private copies. Files in your chosen folder"
                    + " stay."))
        .setPositiveButton(
            t("Temizle", "Clear"),
            (a, b) -> {
              stopService(new Intent(this, Audio.class));
              for (UriPermission p : getContentResolver().getPersistedUriPermissions())
                try {
                  if (!p.getUri().toString().equals(Storage.location()))
                    getContentResolver().releasePersistableUriPermission(p.getUri(), 1);
                } catch (SecurityException ignored) {
                }
              o.current = "";
              FolderSync.clear(this);
              Offline.clear(this, false);
              DriveCache.clear(this);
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
    GradientDrawable tile = round(selected ? accent : panel);
    if (v == shuffle || v == queue || v == repeat) {
      tile = round(selected ? tint(panel, accent, .13f) : panel);
      if (selected) tile.setStroke(dp(1), accent);
    }
    v.setBackground(
        frost && !selected && (v == shuffle || v == queue || v == repeat) ? null : tile);
    selectedFeedback(v, selected);
    v.setContentDescription(description);
    v.setTooltipText(description);
    v.setImageResource(image);
    v.setColorFilter(selected ? (v == shuffle || v == queue || v == repeat ? accent : bg) : muted);
  }

  void add() {
    new Sheet(this)
        .setTitle(t("Kaynak ekle", "Add source"))
        .setNegativeButton(t("Kapat", "Close"), null)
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
    if (request == Backdrop.PICK) {
      if (result == RESULT_OK && data != null && data.getData() != null)
        Backdrop.load(this, data.getData());
      return;
    }
    if (request == Storage.PICK) {
      if (result == RESULT_OK && data != null) Storage.select(this, data);
      return;
    }
    if (request == Songs.WRITE || request == FolderEdit.CONSENT) {
      grant.result(request, result, data);
      return;
    }
    if (request == Songs.FILE || request == Songs.TARGET) {
      songs.result(request, result, data);
      return;
    }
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
    if (request == Shelf.EXPORT || request == FolderEdit.PARENT) {
      if (result != RESULT_OK || data == null) {
        shelf.toast(t("İşlem iptal edildi", "Operation cancelled"));
        return;
      }
      if (request == Shelf.EXPORT && data.getData() != null) shelf.write(data.getData());
      else if (request == FolderEdit.PARENT) shelf.edit.local(data);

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
            r =
                new LinearLayout(Main.this) {
                  boolean stacked;

                  protected void onMeasure(int w, int h) {
                    int width = MeasureSpec.getSize(w);
                    stacked = tab == 4 && width < dp(392) && width >= dp(250);
                    if (!stacked) {
                      super.onMeasure(w, h);
                      return;
                    }
                    int unit = dp(48), rest = width - getPaddingLeft() - getPaddingRight();
                    for (int j = 0; j < 6; j++)
                      getChildAt(j)
                          .measure(
                              MeasureSpec.makeMeasureSpec(
                                  j == 0 ? rest - unit : j == 4 ? unit : rest / 4,
                                  MeasureSpec.EXACTLY),
                              MeasureSpec.makeMeasureSpec(unit, MeasureSpec.EXACTLY));
                    setMeasuredDimension(width, unit * 2 + getPaddingTop() + getPaddingBottom());
                  }

                  protected void onLayout(boolean changed, int l, int t, int r, int b) {
                    if (!stacked) {
                      super.onLayout(changed, l, t, r, b);
                      return;
                    }
                    int x = getPaddingLeft(),
                        y = getPaddingTop(),
                        end = r - l - getPaddingRight(),
                        u = dp(48),
                        w = (end - x) / 4;
                    getChildAt(0).layout(x, y, end - u, y + u);
                    getChildAt(4).layout(end - u, y, end, y + u);
                    for (int j = 0; j < 4; j++)
                      getChildAt(j == 3 ? 5 : j + 1)
                          .layout(x + j * w, y + u, x + (j + 1) * w, y + 2 * u);
                  }
                };
            r.setPadding(dp(8), dp(compact ? 0 : 6), dp(4), dp(compact ? 0 : 6));
            r.setBackground(frost ? round(0x90141416) : round(panel));
            LinearLayout texts = new LinearLayout(Main.this);
            texts.setOrientation(1);
            texts.setGravity(Gravity.CENTER_VERTICAL);
            texts.setPadding(dp(9), 0, 0, 0);
            r.addView(texts, new LinearLayout.LayoutParams(0, dp(compact ? 48 : 56), 1));
            for (int j = 0; j < 2; j++) {
              TextView line = new TextView(Main.this);
              line.setSingleLine();
              line.setEllipsize(TextUtils.TruncateAt.END);
              line.setTextSize(j == 0 ? (large ? 19 : 16) : 13);
              line.setTypeface(null, j == 0 ? 1 : 0);
              texts.addView(line, -1, -2);
            }
            icon(r, 0);
            icon(r, 0);
            icon(r, 0);
            label(r, "≡", 23, 0, null);
            icon(r, 0);
            for (int j = 1; j < 6; j++)
              ((LinearLayout.LayoutParams) r.getChildAt(j).getLayoutParams())
                  .setMargins(0, 0, 0, 0);
          }
          LinearLayout name = (LinearLayout) r.getChildAt(0);
          ImageButton star = (ImageButton) r.getChildAt(1), q = (ImageButton) r.getChildAt(3);
          ImageButton quick = (ImageButton) r.getChildAt(2);
          quick.setVisibility(tab == 2 ? View.GONE : View.VISIBLE);
          quick.setImageResource(R.drawable.enqueue);
          quick.setColorFilter(o.queue.contains(id) ? accent : muted);
          quick.setContentDescription(t("Sıraya ekle", "Add to queue") + " · " + Catalog.title(id));
          quick.setOnClickListener(v -> shelf.enqueue(id));
          TextView handle = (TextView) r.getChildAt(4);
          handle.setVisibility(tab == 2 || tab == 4 ? View.VISIBLE : View.GONE);
          handle.setTextColor(accent);
          if (handle.getVisibility() == View.VISIBLE) new Arrange(Main.this, id).bind(handle);
          TextView track = (TextView) name.getChildAt(0), detail = (TextView) name.getChildAt(1);
          ImageButton dl = (ImageButton) r.getChildAt(5);
          boolean saved = Offline.available(Main.this, id);
          dl.setActivated(saved);
          dl.setImageResource(saved ? R.drawable.saved : R.drawable.download);
          dl.setColorFilter(saved ? accent : muted);
          dl.setContentDescription(Offline.label(Main.this, id) + " · " + Catalog.title(id));
          dl.setOnClickListener(v -> shelf.download(id));
          boolean current = id.equals(o.current);
          if (frost) r.setBackground(round(current ? 0xdd424246 : 0xad101012));
          track.setText((current ? "▶  " : "") + Catalog.title(id));
          track.setTextColor(current ? accent : 0xfffaf8ff);
          if (unavailable(id)) track.setTextColor(tint(panel, muted, .65f));
          name.setContentDescription(
              Catalog.title(id)
                  + (unavailable(id) ? t(" · İnternet gerekli", " · Internet required") : ""));
          dl.setEnabled(!unavailable(id));
          dl.setAlpha(dl.isEnabled() ? 1f : .4f);
          detail.setVisibility(compact ? View.GONE : View.VISIBLE);
          detail.setText(Catalog.folderName(id));
          detail.setTextColor(accent);
          name.setFocusable(true);
          name.setOnClickListener(
              v -> {
                if (unavailable(id)) {
                  shelf.toast(
                      t(
                          "İnternet gerekli. İndirilenler sekmesini aç.",
                          "Internet required. Open Downloads."));
                  return;
                }
                if (tab == 4 || tab == 6 || tab == 8) {
                  shelf.play(new ArrayList<>(visible), i);
                  return;
                }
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

  boolean unavailable(String id) {
    return downloads.offline && id.startsWith("drive:") && !Offline.available(this, id);
  }

  void refreshList() {
    if (tab == 6 && !Catalog.lists.containsKey(source)) tab = 5;
    downloaded.setVisibility(downloads.offline || tab == 7 || tab == 8 ? View.VISIBLE : View.GONE);
    highlight(downloaded, tab == 7 || tab == 8);
    highlight(shelves, tab == 5 || tab == 6);
    if (tab == 7 || tab == 8) downloads.collect();
    if (tab == 8 && source != null && !downloads.folders.containsKey(source)) tab = 7;
    visible.clear();
    if (tab == 4 && !Catalog.folders.containsKey(source)) tab = 3;
    sources.update();
    String query = search.getText().toString().trim().toLowerCase(Locale.ROOT);
    for (String id :
        tab == 2
            ? o.queue
            : tab == 4
                ? Catalog.members(source)
                : tab == 6
                    ? Catalog.lists.get(source)
                    : tab == 8
                        ? (source == null ? downloads.single : downloads.folders.get(source))
                        : o.titles.keySet()) {
      if (tab != 3
          && tab != 5
          && tab != 7
          && o.titles.containsKey(id)
          && (tab != 1 || o.stars.contains(id))
          && o.titles.get(id).toLowerCase(Locale.ROOT).contains(query)) visible.add(id);
    }
    for (int i = 0; i < tabs.length; i++) highlight(tabs[i], i == tab);
    empty.setText(
        o.titles.isEmpty()
            ? t("＋  Müzik ekle\n\nDrive veya telefon", "＋  Add music\n\nDrive or phone")
            : t("Liste boş", "List empty"));
    if (tab == 2)
      empty.setText(t("Sıra boş · ＋ ile parça ekle", "Queue empty · Add a track with ＋"));
    if (tab == 3) empty.setText(t("＋  Kaynak ekle", "＋  Add source"));
    if (tab == 4) empty.setText(t("Parça bulunamadı", "No tracks found"));
    if (tab == 5) empty.setText(t("Çalma listesi oluştur", "Create playlist"));
    if (tab == 6) empty.setText(t("Şarkının yanındaki + ile ekle", "Add with + on a track"));
    if (tab == 8) empty.setText(t("Henüz indirme yok", "No downloads yet"));
    adapter.notifyDataSetChanged();
    String lastTitle = title.getText().toString();
    boolean has = o.titles.containsKey(o.current);
    now.setVisibility(tab == 2 && has ? View.VISIBLE : View.GONE);
    now.setText(
        has
            ? t("▶  Şimdi çalıyor   ·   ", "▶  Now playing   ·   ") + Catalog.title(o.current)
            : "");
    bar.setVisibility(has ? View.VISIBLE : View.GONE);
    seek.setVisibility(has ? View.VISIBLE : View.GONE);
    mode(queue, R.drawable.queue, tab == 2, t("Sıra", "Queue") + " · " + o.queue.size());
    miniCover.bind(has ? o.current : "");
    title.setText(has ? Catalog.title(o.current) : "");
    subtitle.setText(
        has
            ? (Offline.available(this, o.current) ? "↓  " : "") + Catalog.folderName(o.current)
            : "");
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

  boolean foreground;

  protected void onResume() {
    super.onResume();
    foreground = true;
    car.applyScreenPolicy();
  }

  protected void onPause() {
    foreground = false;
    car.applyScreenPolicy();
    super.onPause();
  }

  protected void onStart() {
    super.onStart();
    downloads.watch(true);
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
      if (car.shown) ((CarScreen.Dial) car.cover).cancelScrub();
      refresh = null;
      CarLink.sync(this);
    }
    downloads.watch(false);
    super.onStop();
  }
}
