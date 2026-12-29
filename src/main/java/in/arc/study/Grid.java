package in.arc.study;

import in.arc.study.Geometry.Cell;
import java.time.*;
import java.time.format.*;
import java.util.*;

class Grid {
  static String clock(String raw, String suffix) {
    String s = Geometry.pad(raw);
    int h = Integer.parseInt(s.substring(0, 2));
    if (!suffix.isEmpty()) {
      if (h > 12 || h == 0) throw new IllegalArgumentException();
      h = h % 12 + (suffix.equalsIgnoreCase("pm") ? 12 : 0);
    }
    return LocalTime.of(h, Integer.parseInt(s.substring(3)))
        .format(DateTimeFormatter.ofPattern("HH:mm", Locale.US));
  }

  static String rangeGrid(List<Cell> words, List<Cell> days) {
    if (days.size() < 2 || days.size() > 7) return "";
    days.sort(Comparator.comparingInt(v -> v.x));
    int left = days.get(0).x,
        top = days.get(0).y,
        gap = (days.get(days.size() - 1).x - left) / (days.size() - 1);
    if (gap < 10) return "";
    List<Cell> times = new ArrayList<>();
    for (Cell c : words)
      if (c.x < left - gap * .5 && c.y > top && c.s.matches("\\d{1,2}:\\d{2}")) times.add(c);
    times.sort(Comparator.comparingInt(c -> c.y));
    if (times.size() < 2 || times.size() % 2 != 0 || times.size() > 64) return "";
    List<Cell> rows = new ArrayList<>();
    for (int i = 0; i < times.size(); i += 2) {
      Cell start = times.get(i), stop = times.get(i + 1);
      String[] v = new String[2];
      int index = 0;
      for (Cell t : new Cell[] {start, stop}) {
        String meridian = "";
        for (Cell w : words)
          if (w.x > t.x
              && w.x < left - gap * .45
              && Math.abs(w.y - t.y) < gap * .055
              && w.s.matches("(?i)[ap]m[-–]?")) meridian = w.s.substring(0, 2);
        try {
          v[index++] = clock(t.s, meridian);
        } catch (Exception ex) {
          return "";
        }
      }
      if (v[0].compareTo(v[1]) >= 0) return "";
      rows.add(new Cell(0, (start.y + stop.y) / 2, v[0] + "|" + v[1]));
    }
    StringBuilder out = new StringBuilder();
    for (Cell row : rows) {
      List<Cell> line = new ArrayList<>();
      for (Cell w : words)
        if (w.x > left - gap * .5
            && w.y > top + gap * .13
            && Math.abs(w.y - row.y) < gap * .39
            && Geometry.nearest(w, rows, false) == row) line.add(w);
      if (line.stream().anyMatch(w -> w.s.equalsIgnoreCase("break"))
          && line.stream().noneMatch(w -> w.s.matches("[A-Za-z]+-\\d+:?"))) continue;
      for (Cell day : days) {
        List<Cell> group = new ArrayList<>();
        for (Cell w : line)
          if (Math.abs(w.x - day.x) <= gap * .51 && Geometry.nearest(w, days, true) == day)
            group.add(w);
        if (group.isEmpty()) continue;
        group.sort(Comparator.comparingInt(c -> c.y));
        String title = "", room = "", code = "";
        for (int j = 0; j < group.size(); ) {
          int y = group.get(j).y;
          List<Cell> band = new ArrayList<>();
          while (j < group.size() && group.get(j).y - y < gap * .045) band.add(group.get(j++));
          band.sort(Comparator.comparingInt(c -> c.x));
          StringJoiner sj = new StringJoiner(" ");
          for (Cell w : band) sj.add(w.s);
          String s = sj.toString().replace("|", " ").trim();
          if (code.isEmpty()
              && room.isEmpty()
              && !s.matches("(?i)(LAB|ROOM|HALL|SEMINAR|BLOCK)[- ].*")
              && s.matches("(?i)[A-Z]{1,8}[- ]\\d{2,4}:?")) code = s.replace(":", "");
          else if (s.matches("(?i)(LAB|ROOM|HALL|SEMINAR|BLOCK)[- ].*|[a-z]\\d{2,4}"))
            room = s.replaceAll("\\s*/\\s*", " / ");
          else title += (title.isEmpty() ? "" : " ") + s;
        }
        if (title.matches("(?i)free|lunch|break|-")) continue;
        String name = code + (code.isEmpty() || title.isEmpty() ? "" : " · ") + title;
        if (!name.isEmpty())
          out.append(day.s.substring(0, 3))
              .append("|")
              .append(row.s)
              .append("|")
              .append(name)
              .append("|")
              .append(room)
              .append("|0\n");
      }
    }
    return out.toString();
  }
}
