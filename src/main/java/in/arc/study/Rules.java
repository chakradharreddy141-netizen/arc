package in.arc.study;

import java.time.*;
import java.util.*;

public class Rules {
  static String countdown(long days) {
    return days == 0 ? "Exam today" : days == 1 ? "Exam tomorrow" : days + " days to exam";
  }

  static String channel(boolean quiet, boolean gradual, long minutes) {
    if (quiet || gradual && minutes >= 20) return "Quiet";
    if (gradual && minutes >= 15) return "Vibrate";
    if (gradual && minutes <= 5) return "Final call";
    return "Classes";
  }

  static int restriction(boolean exhausted, boolean studying, boolean allowed) {
    return (exhausted ? 1 : 0) | (studying && !allowed ? 2 : 0);
  }

  static List<Integer> offsets(int lead, int step) {
    List<Integer> r = new ArrayList<>();
    if (step <= 0 || lead > 180) throw new IllegalArgumentException();
    for (int i = lead; i > 0; i -= step) r.add(i);
    return r;
  }

  static boolean occurs(LocalDate day, LocalDate begin, LocalDate end, String weekday, int cycle) {
    if (day.isBefore(begin) || day.isAfter(end)) return false;
    int week =
        (int)
            java.time.temporal.ChronoUnit.WEEKS.between(
                begin.with(DayOfWeek.MONDAY), day.with(DayOfWeek.MONDAY));
    return day.getDayOfWeek().name().startsWith(weekday.toUpperCase(Locale.ROOT))
        && (cycle == 0 || week % 2 == cycle - 1);
  }

  static int attendance(int present, int total, int target) {
    if (target == 100) return present == total ? 0 : Integer.MIN_VALUE;
    int diff = 100 * present - target * total;
    return diff >= 0 ? diff / target : -((-diff + 99 - target) / (100 - target));
  }
}
