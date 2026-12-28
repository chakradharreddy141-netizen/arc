package in.arc.study;

import static org.junit.Assert.*;

import java.time.*;
import java.util.*;
import org.junit.Test;

public class ReleaseTest {
  @Test
  public void countdown() {
    assertEquals("Exam tomorrow", Rules.countdown(1));
    assertEquals("Exam today", Rules.countdown(0));
    assertEquals("3 days to exam", Rules.countdown(3));
  }

  LocalDate date = LocalDate.of(2028, 2, 28);

  @Test
  public void leap() {
    assertEquals("2028-02-29 00:00", Mail.due("tomorrow at 12:00 am", date));
  }

  @Test
  public void ambiguous() {
    assertEquals("", Mail.due("today 12:00 tomorrow 14:00", date));
  }

  @Test
  public void invalidClock() {
    assertEquals("", Mail.due("today at 25:00", date));
    assertEquals("", Mail.due("tomorrow 15:00 pm", date));
  }

  @Test
  public void named() {
    assertEquals("2028-02-29 18:00", Mail.due("due 29th February 2028 by 6 pm", date));
  }

  @Test
  public void badDate() {
    assertEquals("", Mail.due("Due 29 Feb 2027 at 14:00", date));
  }

  @Test
  public void revisedExam() {
    assertEquals("Schedule change", Mail.category("Quiz postponed"));
    assertEquals("Exam", Mail.category("Viva tomorrow"));
  }

  @Test
  public void allGraduations() {
    assertEquals("Quiet", Rules.channel(false, true, 20));
    assertEquals("Vibrate", Rules.channel(false, true, 15));
    assertEquals("Classes", Rules.channel(false, true, 10));
    assertEquals("Final call", Rules.channel(false, true, 5));
    assertEquals("Quiet", Rules.channel(true, true, 5));
  }

  @Test
  public void simultaneous() {
    Alerts.Event e = new Alerts.Event();
    long t = System.currentTimeMillis() + 50000;
    e.offer(t + 1, "", "", "late");
    e.offer(t, "", "", "a");
    e.offer(t, "", "", "b");
    e.offer(t, "", "", "a");
    e.offer(t + 5, "", "", "c");
    assertEquals(Arrays.asList("a", "b"), e.batch);
  }

  @Test
  public void past() {
    Alerts.Event e = new Alerts.Event();
    e.offer(1, "", "", "old");
    assertTrue(e.batch.isEmpty());
  }

  @Test
  public void geometry() {
    for (boolean swap : new boolean[] {false, true}) {
      List<Geometry.Cell> cells = new ArrayList<>();
      int j = 0;
      for (String name : new String[] {"Mon", "Tue", "9:00-10:00", "Math", "Lab"}) {
        int x = new int[] {60, 130, 10, 62, 125}[j], y = new int[] {12, 11, 80, 81, 79}[j++];
        cells.add(new Geometry.Cell(swap ? y : x, swap ? x : y, name));
      }
      String parsed = Geometry.parse(cells);
      assertTrue(parsed.contains("Mon|09:00|10:00|Math||0"));
      assertTrue(parsed.contains("Tue|09:00|10:00|Lab||0"));
    }
  }

  @Test
  public void emptyGrid() {
    assertTrue(Geometry.parse(new ArrayList<>()).isEmpty());
  }

  @Test
  public void semester() {
    for (int i = 0; i < 28; i++) {
      LocalDate day = date.plusDays(i);
      assertEquals(i % 14 == 0, Rules.occurs(day, date, date.plusDays(27), "Mon", 1));
      assertEquals(i % 14 == 7, Rules.occurs(day, date, date.plusDays(27), "Mon", 2));
    }
  }

  @Test
  public void attendanceThresholds() {
    for (int t = 1; t < 100; t++)
      for (int n = 1; n <= 50; n++)
        for (int p = 0; p <= n; p++) {
          int r = Rules.attendance(p, n, t);
          if (r >= 0) {
            assertTrue(100 * p >= t * (n + r));
            assertTrue(100 * p < t * (n + r + 1));
          } else {
            assertTrue(100 * (p - r) >= t * (n - r));
            assertTrue(100 * (p - r - 1) < t * (n - r - 1));
          }
        }
  }

  @Test(expected = IllegalArgumentException.class)
  public void rejectZeroRepeat() {
    Rules.offsets(10, 0);
  }

  @Test(expected = IllegalArgumentException.class)
  public void rejectMissingCourse() {
    Import.validate("Mon|10:00|11:00|||1");
  }

  @Test
  public void repeated() {
    for (int i = 1; i <= 180; i++)
      for (int n = 1; n <= 180; n++) {
        List<Integer> offsets = Rules.offsets(i, n);
        assertEquals((i + n - 1) / n, offsets.size());
        assertTrue(offsets.get(offsets.size() - 1) > 0);
      }
  }
}
