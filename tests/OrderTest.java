package io.github.bnt001.driveplayermobile;

import java.util.*;

public class OrderTest {
  @org.junit.Test
  public void order() {
    Order o = new Order();
    assert o.step(1, false) == null;
    for (String s : new String[] {"A", "B", "C"}) o.titles.put(s, s);
    o.current = "A";
    assert o.step(-1, false).equals("C");
    o.queue.add("C");
    o.current = o.step(1, true);
    assert o.current.equals("C") && o.queue.isEmpty();
    assert o.step(1, true) == null;
    assert o.step(-1, false).equals("A");
    o.repeat = 1;
    assert o.step(1, true).equals("A");
    o.repeat = 2;
    assert o.step(1, true).equals("C");
    o.repeat = 0;
    o.shuffle = true;
    o.refill();
    o.current = o.step(1, true);
    String first = o.current;
    assert !first.equals("C");
    o.current = o.step(1, true);
    assert !o.current.equals(first) && !o.current.equals("C");
    assert o.step(1, true) == null;
    System.out.println("10 order checks passed");
  }
}
