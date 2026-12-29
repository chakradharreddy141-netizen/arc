package in.arc.study;

import static in.arc.study.Data.*;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.temporal.*;
import java.util.*;

class Data {
  static SharedPreferences p;

  static void init(Context c) {
    p = c.getSharedPreferences("arc", 0);
  }

  static String get(String k) {
    return p.getString(k, "");
  }

  static void put(String k, Object v) {
    p.edit().putString(k, String.valueOf(v)).apply();
  }

  static long num(String k, long d) {
    try {
      return Long.parseLong(get(k));
    } catch (Exception e) {
      return d;
    }
  }

  static boolean yes(String k) {
    return get(k).equals("true");
  }

  static String id() {
    return UUID.randomUUID().toString();
  }

  static List<String> keys(String prefix) {
    List<String> a = new ArrayList<>();
    for (String k : p.getAll().keySet()) if (k.startsWith(prefix) && !get(k).isEmpty()) a.add(k);
    Collections.sort(a);
    return a;
  }

  static String[] fields(String k) {
    return get(k).split("\\|", -1);
  }

  static long ms(LocalDate d, String t) {
    return d.atTime(LocalTime.parse(t)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
  }

  static String time(String v) {
    return LocalTime.parse(v)
        .format(
            java.time.format.DateTimeFormatter.ofPattern(
                yes("24h") ? "HH:mm" : "h:mm a", Locale.US));
  }

  static String day(LocalDate d) {
    return d.format(java.time.format.DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.US));
  }

  static String stamp(long t) {
    return Instant.ofEpochMilli(t)
        .atZone(ZoneId.systemDefault())
        .format(
            java.time.format.DateTimeFormatter.ofPattern(
                yes("24h") ? "EEE d MMM · HH:mm" : "EEE d MMM · h:mm a", Locale.US));
  }

  static long now() {
    return System.currentTimeMillis();
  }

  static LocalDate today() {
    return LocalDate.now();
  }

  static String term() {
    return "course/" + get("term") + "/";
  }

  static LocalDate date(String key, int offset) {
    return get(key).isEmpty() ? today().plusDays(offset) : LocalDate.parse(get(key));
  }

  static List<String> classes(LocalDate d) {
    List<String> a = new ArrayList<>();
    if (yes("off" + d)) return a;
    LocalDate start = date("begin", 0), end = date("end", 120);
    if (d.isBefore(start) || d.isAfter(end)) return a;
    String date = d.toString(), weekday = d.getDayOfWeek().name().substring(0, 3);
    for (String k : keys(term())) {
      String value = get(k);
      if (!value.regionMatches(true, 0, weekday, 0, 3) && !value.startsWith(date + "|")) continue;
      String[] f = fields(k);
      if (!yes("skip" + d + k)
          && (f[0].equals(date) || Rules.occurs(d, start, end, f[0], Integer.parseInt(f[5]))))
        a.add(k);
    }
    a.sort(Comparator.comparing(k -> get(k).substring(get(k).indexOf("|") + 1)));
    return a;
  }

  static String next() {
    for (int i = 0; i < 31; i++) {
      LocalDate d = today().plusDays(i);
      for (String k : classes(d)) {
        String[] f = fields(k);
        long t = ms(d, f[1]);
        if (t > now()) return stamp(t) + "   " + f[3] + " · " + f[4];
      }
    }
    return "No upcoming class in the next 31 days";
  }

  static List<String> tasks() {
    List<String> a = keys("task/");
    a.removeIf(k -> yes("done" + k));
    a.sort(Comparator.comparingLong(k -> Long.parseLong(fields(k)[0])));
    return a;
  }

  static String brief() {
    List<String> a = tasks();
    return a.size()
        + " open tasks"
        + (a.isEmpty()
            ? ""
            : " · " + fields(a.get(0))[1] + " · " + stamp(Long.parseLong(fields(a.get(0))[0])))
        + "\n"
        + next();
  }

  static String weekly() {
    long mins = 0, attempts = 0, done = 0;
    for (int i = 0; i < 7; i++) {
      LocalDate d = today().minusDays(i);
      mins += num("minutes" + d, 0);
      attempts += num("attempts" + d, 0);
      done += num("completed" + d, 0);
    }
    return mins
        + " min studied   ·   "
        + done
        + " tasks completed\n"
        + attempts
        + " distractions prevented in 7 days";
  }

  static void add(String key, long n) {
    put(key, num(key, 0) + n);
  }

  static void finishStudy() {
    long end = num("until", 0);
    if (end > 0) {
      add("minutes" + today(), Math.max(0, Math.min(now(), end) - num("started", now())) / 60000);
      put("until", 0);
    }
  }
}
