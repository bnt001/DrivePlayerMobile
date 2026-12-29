package io.github.bnt001.driveplayermobile;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;

// Retain platform focus, scrolling and cancellation semantics for app-owned dialogs.
final class Sheet extends AlertDialog.Builder {
  final Main m;

  Sheet(Main m) {
    super(m, android.R.style.Theme_Material_Dialog_Alert);
    this.m = m;
  }

  @Override
  public Sheet setNegativeButton(int text, DialogInterface.OnClickListener listener) {
    if (text == android.R.string.cancel)
      super.setNegativeButton(Library.t("İptal", "Cancel"), listener);
    else super.setNegativeButton(text, listener);
    return this;
  }

  @Override
  public Sheet setSingleChoiceItems(
      CharSequence[] items, int checked, DialogInterface.OnClickListener click) {
    super.setSingleChoiceItems(
        new ArrayAdapter<CharSequence>(
            getContext(), android.R.layout.simple_list_item_single_choice, items) {
          public View getView(int index, View old, ViewGroup parent) {
            CheckedTextView row = (CheckedTextView) super.getView(index, old, parent);
            row.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
            row.setMinHeight(m.dp(56));
            row.setSingleLine(false);
            row.setTextSize(16);
            row.setTextColor(index == checked ? m.accent : 0xfffaf8ff);
            row.setCheckMarkTintList(ColorStateList.valueOf(m.accent));
            row.setBackground(m.round(m.panel));
            return row;
          }
        },
        checked,
        click);
    return this;
  }

  @Override
  public Sheet setTitle(CharSequence text) {
    LinearLayout top = new LinearLayout(getContext());
    top.setGravity(Gravity.CENTER_HORIZONTAL);
    top.setOrientation(1);
    top.setPadding(m.dp(16), m.dp(6), m.dp(16), m.dp(10));
    View mark = new View(m);
    mark.setBackground(m.round(Main.tint(m.panel, m.accent, .46f)));
    top.addView(mark, m.dp(40), m.dp(4));
    TextView label = new TextView(getContext());
    label.setText(text);
    label.setAccessibilityHeading(true);
    label.setTextSize(20);
    label.setTypeface(null, 1);
    label.setTextColor(m.accent);
    label.setMaxLines(2);
    label.setEllipsize(android.text.TextUtils.TruncateAt.END);
    label.setPadding(0, m.dp(16), 0, 0);
    top.addView(label, -1, -2);
    setCustomTitle(top);
    return this;
  }

  @Override
  public AlertDialog show() {
    AlertDialog d = create();
    d.getWindow().setWindowAnimations(0);
    d.show();
    Playing.reveal(d.getWindow().getDecorView());
    style(d);
    return d;
  }

  @Override
  public Sheet setItems(CharSequence[] entries, DialogInterface.OnClickListener click) {
    setAdapter(
        new ArrayAdapter<CharSequence>(getContext(), android.R.layout.simple_list_item_1, entries) {
          public View getView(int i, View convert, ViewGroup parent) {
            TextView view = (TextView) super.getView(i, convert, parent);
            view.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
            view.setSingleLine(false);
            view.setTextSize(16);
            view.setMinHeight(m.dp(56));
            view.setTextColor(0xfffaf8ff);
            view.setPadding(m.dp(16), m.dp(12), m.dp(12), m.dp(12));
            view.setGravity(Gravity.CENTER_VERTICAL);
            view.setBackground(
                new RippleDrawable(
                    ColorStateList.valueOf((m.accent & 0xffffff) | 0x33000000),
                    m.round(m.panel),
                    null));
            return view;
          }
        },
        click);
    return this;
  }

  @Override
  public AlertDialog create() {
    AlertDialog d = super.create();
    Window w = d.getWindow();
    w.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
    w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    GradientDrawable card = m.frost ? new Glass(m, true) : m.round(m.bg);
    if (m.frost) card.setColors(new int[] {0xfa343437, 0xfa111113, 0xfa1a1a1b});
    card.setCornerRadius(m.dp(24));
    card.setStroke(m.dp(1), Main.tint(m.panel, m.accent, 0.32f));
    w.setBackgroundDrawable(card);
    w.setDimAmount(.55f);
    WindowManager.LayoutParams lp = w.getAttributes();
    lp.y = m.dp(10);
    w.setAttributes(lp);
    return d;
  }

  void style(AlertDialog d) {
    Window w = d.getWindow();
    w.setLayout(
        Math.min(m.dp(550), m.dp(m.getResources().getConfiguration().screenWidthDp - 20)), -2);
    w.getDecorView().setClipToOutline(true);
    View content = d.findViewById(android.R.id.content);
    if (content != null) {
      content.setPadding(m.dp(6), m.dp(8), m.dp(6), m.dp(8));
      View parent = ((ViewGroup) content).getChildAt(0);
      if (parent != null) parent.setBackgroundColor(m.frost ? 0 : m.bg);
    }
    ListView list = d.getListView();
    if (list != null) {
      list.setPadding(m.dp(10), m.dp(8), m.dp(10), m.dp(8));
      list.setDivider(new ColorDrawable(m.frost ? 0 : m.bg));
      list.setDividerHeight(m.dp(5));
      list.setBackgroundColor(m.frost ? 0 : m.bg);
    }
    for (int n : new int[] {-1, -2, -3}) {
      Button b = d.getButton(n);
      if (b == null || b.getVisibility() != View.VISIBLE) continue;
      b.setAllCaps(false);
      b.setTextSize(14);
      b.setMinHeight(m.dp(48));
      b.setTextColor(n == -1 ? m.bg : m.accent);
      b.setBackground(m.round(n == -1 ? m.accent : m.bg));
      b.setPadding(m.dp(12), 0, m.dp(12), 0);
    }
  }
}
