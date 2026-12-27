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
  final int bg = 0xff14131d, panel = 0xff242130, muted = 0xffbdb8cf;
  int accent, tab;
  LinearLayout root;
  TextView play, title, shuffle, repeat, empty;
  TextView[] tabs = new TextView[3];
  SeekBar seek;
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

  void highlight(TextView v, boolean active) {
    v.setBackground(round(active ? accent : panel));
    v.setTextColor(active ? bg : muted);
  }

  public void onCreate(Bundle state) {
    super.onCreate(state);
    accent = mint ? 0xff6de8c3 : 0xffc5a8ff;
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
    search = new EditText(this);
    search.setSingleLine();
    search.setHint(t("Parça ara", "Search tracks"));
    search.setTextSize(16);
    search.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent));
    root.addView(search, -1, dp(48));
    search.addTextChangedListener(
        new TextWatcher() {
          public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

          public void onTextChanged(CharSequence s, int a, int b, int c) {}

          public void afterTextChanged(Editable s) {
            refreshList();
          }
        });
    ListView list = new ListView(this);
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
    LinearLayout info = row();
    title = label(info, "", 16, 1, null);
    title.setTextColor(accent);
    seek = new SeekBar(this);
    seek.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
    root.addView(seek, -1, dp(36));
    seek.setOnSeekBarChangeListener(
        new SeekBar.OnSeekBarChangeListener() {
          public void onStartTrackingTouch(SeekBar s) {}

          public void onProgressChanged(SeekBar s, int n, boolean u) {}

          public void onStopTrackingTouch(SeekBar s) {
            if (Audio.live != null) Audio.live.seek(s.getProgress());
          }
        });
    LinearLayout bar = row();
    shuffle =
        label(
            bar,
            t("Karışık", "Shuffle"),
            12,
            1,
            () -> {
              o.shuffle = !o.shuffle;
              o.refill();
              save(false);
            });
    label(bar, "|◀", 18, 0, () -> command("prev", null))
        .setContentDescription(t("Önceki", "Previous"));
    play = label(bar, "▶", 21, 1, () -> command("toggle", null));
    highlight(play, true);
    label(bar, "▶|", 18, 0, () -> command("next", null))
        .setContentDescription(t("Sonraki", "Next"));
    repeat =
        label(
            bar,
            "",
            12,
            1,
            () -> {
              o.repeat = (o.repeat + 1) % 3;
              save(false);
            });
    setContentView(root);
  }

  void settings() {
    new AlertDialog.Builder(this)
        .setTitle(t("Ayarlar", "Settings"))
        .setItems(
            new String[] {
              english ? "Türkçe" : "English",
              mint ? t("Mor tema", "Lilac theme") : t("Nane tema", "Mint theme"),
              t("Çalmayı durdur", "Stop playback"),
              t("Kitaplığı temizle", "Clear library")
            },
            (d, i) -> {
              if (i == 3) {
                new AlertDialog.Builder(this)
                    .setMessage(
                        t(
                            "Favoriler ve sıra da silinir. Dosyalar korunur.",
                            "Also clears favorites and queue. Files are kept."))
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
                          o.titles.clear();
                          o.stars.clear();
                          o.queue.clear();
                          o.history.clear();
                          o.refill();
                          save(true);
                        })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
                return;
              }
              if (i == 2) {
                stopService(new Intent(this, Audio.class));
                return;
              }
              if (i == 0) english = !english;
              else mint = !mint;
              save(false);
              recreate();
            })
        .show();
  }

  void add() {
    new AlertDialog.Builder(this)
        .setTitle(t("Kaynak ekle", "Add source"))
        .setItems(
            new String[] {
              t("Google Drive veya yerel dosyalar", "Google Drive or local files"),
              t("Klasör seç", "Choose folder")
            },
            (d, i) -> {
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
    if (result != RESULT_OK || data == null) return;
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
          handler.post(
              () -> {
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
            r.setPadding(dp(8), dp(5), dp(4), dp(5));
            r.setBackground(round(panel));
            label(r, "", 16, 1, null).setGravity(Gravity.CENTER_VERTICAL);
            label(r, "", 22, 0, null);
            label(r, "", 20, 0, null);
          }
          TextView name = (TextView) r.getChildAt(0),
              star = (TextView) r.getChildAt(1),
              q = (TextView) r.getChildAt(2);
          name.setText((id.equals(o.current) ? "▶  " : "♫  ") + o.titles.get(id));
          name.setTextColor(id.equals(o.current) ? accent : 0xfffaf8ff);
          name.setOnClickListener(
              v -> {
                if (tab == 2) o.queue.remove(id);
                command("open", id);
              });
          star.setText(o.stars.contains(id) ? "♥" : "♡");
          star.setTextColor(accent);
          star.setContentDescription(t("Favori", "Favorite"));
          star.setOnClickListener(
              v -> {
                if (!o.stars.add(id)) o.stars.remove(id);
                save(false);
              });
          q.setText(tab == 2 ? "−" : "＋");
          q.setContentDescription(
              tab == 2 ? t("Sıradan çıkar", "Dequeue") : t("Sıraya ekle", "Enqueue"));
          q.setOnClickListener(
              v -> {
                if (tab == 2) o.queue.remove(id);
                else if (!o.queue.contains(id)) o.queue.add(id);
                save(false);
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
    title.setText(o.titles.getOrDefault(o.current, t("Parça seçilmedi", "No track selected")));
    highlight(shuffle, o.shuffle);
    highlight(repeat, o.repeat != 0);
    repeat.setText(
        o.repeat == 2 ? "↻ 1" : o.repeat == 1 ? t("↻ Tümü", "↻ All") : t("Tekrar", "Repeat"));
    boolean active = Audio.live != null && Audio.live.playing;
    play.setText(active ? "Ⅱ" : "▶");
    play.setContentDescription(active ? t("Duraklat", "Pause") : t("Çal", "Play"));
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
          handler.postDelayed(this, 750);
        }
      };

  protected void onStart() {
    super.onStart();
    refresh = this::refreshList;
    refreshList();
    tick.run();
  }

  protected void onStop() {
    handler.removeCallbacks(tick);
    refresh = null;
    super.onStop();
  }
}
