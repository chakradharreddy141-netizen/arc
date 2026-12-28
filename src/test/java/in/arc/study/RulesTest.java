package in.arc.study;

import static org.junit.Assert.*;

import java.time.*;
import java.util.*;
import org.junit.Test;

public class RulesTest {
  @Test
  public void collisions() {
    for (int x = 0; x < 8; x++) {
      boolean daily = (x & 1) > 0, study = (x & 2) > 0, allowed = (x & 4) > 0;
      int decision = Rules.restriction(daily, study, allowed);
      assertEquals(daily, (decision & 1) > 0);
      assertEquals(study && !allowed, (decision & 2) > 0);
    }
  }

  @Test
  public void repeats() {
    assertEquals(Arrays.asList(20, 15, 10, 5), Rules.offsets(20, 5));
    assertEquals(Arrays.asList(12, 7, 2), Rules.offsets(12, 5));
  }

  @Test
  public void schedule() {
    LocalDate x = LocalDate.of(2026, 12, 28);
    assertTrue(Rules.occurs(x, x, x, "Mon", 1));
    assertFalse(Rules.occurs(x.plusWeeks(1), x, x, "Mon", 0));
    assertTrue(Rules.occurs(x.plusWeeks(1), x, x.plusWeeks(2), "Mon", 2));
  }

  @Test
  public void attendance() {
    assertEquals(2, Rules.attendance(6, 6, 75));
    assertEquals(-2, Rules.attendance(4, 6, 75));
    assertEquals(0, Rules.attendance(3, 4, 75));
  }

  @Test
  public void notice() {
    assertEquals(
        "2027-01-01 23:59", Mail.due("Due tomorrow at 11:59 pm", LocalDate.of(2026, 12, 31)));
    assertEquals("", Mail.due("due Friday", LocalDate.now()));
  }

  @Test
  public void classRow() {
    assertEquals("Sun|09:00|10:00|Math||0", Import.validate("Sun|09:00|10:00|Math||0"));
  }

  @Test(expected = IllegalArgumentException.class)
  public void reversed() {
    Import.validate("Tue|10:00|09:00|Math||0");
  }
}
