package in.arc.study;

import static org.junit.Assert.*;

import java.util.*;
import org.junit.Test;

public class InboxTest {
  Map<String, String> mail = new TreeMap<>();

  public InboxTest() {
    for (int i = 0; i < 500; i++)
      mail.put(
          "m" + i,
          (1700000000000L - i)
              + "|Action|Report "
              + i
              + "|Faculty|"
              + (i == 499 ? "Oldest message" : "Submit"));
  }

  Inbox load(int start, String query, String hidden) {
    return new Inbox(new ArrayList<>(mail.keySet()), mail::get, hidden::equals, query, start);
  }

  @Test
  public void noGapsOrRepeats() {
    List<String> all = new ArrayList<>();
    for (int offset = 0; ; offset += Inbox.SIZE) {
      Inbox i = load(offset, "", "");
      assertTrue(i.page().size() <= Inbox.SIZE);
      all.addAll(i.page());
      if (!i.older()) break;
    }
    assertEquals(500, all.size());
    for (int n = 0; n < 500; n++) assertEquals("m" + n, all.get(n));
  }

  @Test
  public void searchEntireHistory() {
    assertEquals(Collections.singletonList("m499"), load(498, "OLDEST", "").page());
    assertTrue(load(12, "unknown", "").page().isEmpty());
  }

  @Test
  public void hiddenAndRemoved() {
    mail.put("m498", "");
    Inbox i = load(498, "", "m499");
    assertTrue(i.hidden);
    assertEquals(492, i.offset);
    assertEquals("m497", i.page().get(5));
  }

  @Test
  public void tiesKeepInputOrder() {
    mail.put("m1", mail.get("m0"));
    assertEquals(Arrays.asList("m0", "m1"), load(0, "", "").page().subList(0, 2));
  }
}
