package in.arc.study;

import java.time.*;
import java.util.*;
import java.util.regex.*;

class Dates {
  static String named(String s, LocalDate received) {
    Matcher m =
        Pattern.compile(
                "(?i)\\b(\\d{1,2})(?:st|nd|rd|th)?[ -]+([a-z]{3,9})[ ,-]+(20\\d{2})(?: at| by|,)?"
                    + " +(\\d{1,2})(?::(\\d{2}))? *(am|pm)?\\b")
            .matcher(s);
    if (!m.find()) return "";
    try {
      String month = m.group(2).toUpperCase(Locale.ROOT);
      int hour = Integer.parseInt(m.group(4));
      if (m.group(6) != null) {
        if (hour > 12 || hour < 1) return "";
        hour = hour % 12 + (m.group(6).equalsIgnoreCase("pm") ? 12 : 0);
      } else if (m.group(5) == null) return "";
      for (Month mo : Month.values())
        if (mo.name().equals(month) || mo.name().substring(0, 3).equals(month)) {
          String value =
              LocalDate.of(Integer.parseInt(m.group(3)), mo, Integer.parseInt(m.group(1)))
                  + " "
                  + LocalTime.of(hour, m.group(5) == null ? 0 : Integer.parseInt(m.group(5)))
                      .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
          return m.find() ? "" : value;
        }
    } catch (Exception ignored) {
    }
    return "";
  }
}
