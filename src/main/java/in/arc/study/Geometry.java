package in.arc.study;

import java.util.*;

class Geometry {
  static class Cell {
    int x, y;
    String s;

    Cell(int x, int y, String s) {
      this.x = x;
      this.y = y;
      this.s = s;
    }
  }

  static String parse(List<Cell> cells) {
    List<Cell> days = new ArrayList<>(), times = new ArrayList<>();
    for (Cell c : cells) {
      if (c.s.matches(
          "(?i)Mon(day)?|Tue(sday)?|Wed(nesday)?|Thu(rsday)?|Fri(day)?|Sat(urday)?|Sun(day)?"))
        days.add(c);
      if (c.s.matches("\\d{1,2}:\\d{2}[-–]\\d{1,2}:\\d{2}")) times.add(c);
    }
    String split = Grid.rangeGrid(cells, days);
    if (!split.isEmpty()) return split;
    if (days.size() < 2 || times.isEmpty() || days.size() > 7 || times.size() > 30) return "";
    boolean columns =
        Math.abs(days.get(0).x - days.get(1).x) > Math.abs(days.get(0).y - days.get(1).y);
    cells.sort(Comparator.comparingInt(c -> c.x));
    StringBuilder rows = new StringBuilder();
    for (Cell d : days)
      for (Cell t : times) {
        StringJoiner text = new StringJoiner(" ");
        for (Cell c : cells) {
          if (days.contains(c) || times.contains(c)) continue;
          if ((columns ? c.x <= t.x || c.y <= d.y : c.x <= d.x || c.y <= t.y)) continue;
          if (nearest(c, days, columns) == d && nearest(c, times, !columns) == t) text.add(c.s);
        }
        if (text.length() == 0 || text.toString().matches("(?i)-|free|lunch|break")) continue;
        String[] v = t.s.split("[-–]");
        String row = d.s.substring(0, 3) + "|" + pad(v[0]) + "|" + pad(v[1]) + "|" + text + "||0";
        try {
          rows.append(Import.validate(row)).append("\n");
        } catch (Exception ignored) {
        }
      }
    return rows.toString();
  }

  static Cell nearest(Cell c, List<Cell> axis, boolean x) {
    return Collections.min(axis, Comparator.comparingInt(v -> Math.abs(x ? v.x - c.x : v.y - c.y)));
  }

  static String pad(String v) {
    return v.length() == 4 ? "0" + v : v;
  }
}
