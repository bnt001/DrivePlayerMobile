package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import android.view.*;
import android.widget.*;
import java.util.*;

final class Arrange {
  final Main m;
  final String id, folder;
  final int section;

  Arrange(Main m, String id) {
    this.m = m;
    this.id = id;
    section = m.tab;
    folder = m.source;
  }

  boolean move(int index) {
    if (section != m.tab || !(section == 2 || section == 4) || !Objects.equals(folder, m.source))
      return false;
    List<String> items = section == 2 ? o.queue : Catalog.members(folder);
    if (!items.contains(id) || index < 0 || index >= items.size() || !items.equals(m.visible))
      return false;
    items.remove(id);
    items.add(index, id);
    if (section == 4) Catalog.layout.put(folder, new ArrayList<>(items));
    save(section == 4);
    return true;
  }

  void bind(TextView handle) {
    handle.setContentDescription(
        t("Sırala · sürükle veya dokun", "Reorder · drag or tap") + " · " + Catalog.title(id));
    handle.setOnClickListener(
        v -> {
          int i = m.visible.indexOf(id);
          m.shelf.menu(
              Catalog.title(id),
              Arrays.asList(
                  t("Yukarı", "Move up"),
                  t("Aşağı", "Move down"),
                  t("En başa", "Move to top"),
                  t("En sona", "Move to bottom")),
              choice ->
                  move(
                      choice == 0
                          ? i - 1
                          : choice == 1 ? i + 1 : choice == 2 ? 0 : m.visible.size() - 1));
        });
    handle.setOnTouchListener(
        new View.OnTouchListener() {
          float y;
          boolean drag;

          public boolean onTouch(View v, MotionEvent e) {
            switch (e.getActionMasked()) {
              case MotionEvent.ACTION_DOWN:
                y = e.getRawY();
                drag = false;
                v.getParent().requestDisallowInterceptTouchEvent(true);
                return true;
              case MotionEvent.ACTION_MOVE:
                if (!drag
                    && Math.abs(e.getRawY() - y) > ViewConfiguration.get(m).getScaledTouchSlop()) {
                  drag =
                      v.startDragAndDrop(
                          null, new View.DragShadowBuilder((View) v.getParent()), Arrange.this, 0);
                }
                return true;
              case MotionEvent.ACTION_UP:
                if (!drag) v.performClick();
              case MotionEvent.ACTION_CANCEL:
                v.getParent().requestDisallowInterceptTouchEvent(false);
                return true;
              default:
                return true;
            }
          }
        });
  }

  static void enable(Main m, ListView list) {
    list.setOnDragListener(
        (v, event) -> {
          if (!(event.getLocalState() instanceof Arrange)) return false;
          Arrange move = (Arrange) event.getLocalState();
          if (move.m != m) return false;
          int action = event.getAction();
          if (action == DragEvent.ACTION_DRAG_STARTED) return true;
          int y = (int) event.getY();
          int index = list.pointToPosition(list.getWidth() / 2, y);
          if (action == DragEvent.ACTION_DRAG_LOCATION) {
            if (y < m.dp(32)) list.scrollListBy(-m.dp(8));
            else if (y > list.getHeight() - m.dp(32)) list.scrollListBy(m.dp(8));
          }
          for (int i = 0; i < list.getChildCount(); i++) {
            View row = list.getChildAt(i);
            boolean highlight =
                action == DragEvent.ACTION_DRAG_LOCATION
                    && i + list.getFirstVisiblePosition() == index;
            if (row.isActivated() != highlight) {
              row.setActivated(highlight);
              row.setBackground(m.round(highlight ? Main.tint(m.panel, m.accent, .25f) : m.panel));
            }
          }
          if (action == DragEvent.ACTION_DROP) {
            if (index < 0
                && list.getChildCount() > 0
                && y >= list.getChildAt(list.getChildCount() - 1).getBottom())
              index = list.getLastVisiblePosition();
            return move.move(index);
          }
          return true;
        });
  }
}
