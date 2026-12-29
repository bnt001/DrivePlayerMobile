package io.github.bnt001.driveplayermobile;

import java.util.*;

class Order {
  final ArrayList<String> queue = new ArrayList<>(),
      history = new ArrayList<>(),
      bag = new ArrayList<>();
  final Map<String, String> titles = new LinkedHashMap<>();
  final Set<String> stars = new HashSet<>();
  String current = "";
  int repeat;
  boolean shuffle;

  String peek() {
    if (repeat == 2) return current;
    if (!queue.isEmpty()) return queue.get(0);
    if (shuffle) return bag.isEmpty() ? null : bag.get(0);
    boolean take = !titles.containsKey(current);
    for (String id : titles.keySet()) {
      if (take) return id;
      take = id.equals(current);
    }
    return repeat == 1 && !titles.isEmpty() ? titles.keySet().iterator().next() : null;
  }

  String step(int delta, boolean automatic) {
    if (automatic && repeat == 2) return current;
    if (delta < 0 && !history.isEmpty()) return history.remove(history.size() - 1);
    String next;
    if (delta > 0 && !queue.isEmpty()) next = queue.remove(0);
    else if (shuffle && delta > 0) {
      if (bag.isEmpty()) {
        if (automatic && repeat == 0) return null;
        refill();
      }
      next = bag.isEmpty() ? current : bag.remove(0);
    } else {
      List<String> ids = new ArrayList<>(titles.keySet());
      if (ids.isEmpty()) return null;
      int n = ids.indexOf(current) + delta;
      if (automatic && n >= ids.size() && repeat == 0) return null;
      next = ids.get(Math.floorMod(n, ids.size()));
    }
    bag.remove(next);
    if (delta > 0 && !current.isEmpty()) {
      history.add(current);
      if (history.size() > 200) history.remove(0);
    }
    return next;
  }

  void refill() {
    bag.clear();
    bag.addAll(titles.keySet());
    bag.remove(current);
    Collections.shuffle(bag);
  }
}
