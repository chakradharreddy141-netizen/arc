package in.arc.study;

import static in.arc.study.Data.*;

import android.app.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.util.*;
import java.util.function.Consumer;

class Forms {
  static void date(Main a, LocalDate d, Consumer<LocalDate> set) {
    new DatePickerDialog(
            a,
            (v, y, m, n) -> set.accept(LocalDate.of(y, m + 1, n)),
            d.getYear(),
            d.getMonthValue() - 1,
            d.getDayOfMonth())
        .show();
  }

  static void clock(Main a, String old, Consumer<String> set) {
    LocalTime t = old.isEmpty() ? LocalTime.of(9, 0) : LocalTime.parse(old);
    new TimePickerDialog(
            a,
            (v, h, m) -> set.accept(String.format(Locale.US, "%02d:%02d", h, m)),
            t.getHour(),
            t.getMinute(),
            yes("24h"))
        .show();
  }

  static TextView choice(Main a, LinearLayout l, String value) {
    TextView t = a.label(l, value, 16, Main.ink);
    t.setGravity(Gravity.CENTER_VERTICAL);
    t.setMinHeight(a.dp(48));
    t.setPadding(a.dp(14), 0, a.dp(12), 0);
    a.paint(t, 0xff302e43, 14);
    t.setCompoundDrawablesWithIntrinsicBounds(0, 0, android.R.drawable.arrow_down_float, 0);
    return t;
  }

  static void select(Main a, LinearLayout l, String[] v, int i, String[] items, String[] values) {
    int index = Arrays.asList(values).indexOf(v[i]);
    TextView t = choice(a, l, index < 0 ? v[i] : items[index]);
    t.setOnClickListener(
        b ->
            new AlertDialog.Builder(a)
                .setItems(
                    items,
                    (d, n) -> {
                      v[i] = values[n];
                      t.setText(items[n]);
                    })
                .show());
  }

  static void open(
      Main a, String title, String[] names, String[] defaults, Consumer<String[]> save) {
    String[] values = defaults.clone();
    LinearLayout l = a.box(false);
    l.setPadding(a.dp(20), a.dp(14), a.dp(20), a.dp(16));
    ScrollView sv = new ScrollView(a);
    sv.addView(l);
    a.label(l, title, 22, Main.ink);
    EditText[] inputs = new EditText[values.length];
    for (int j = 0; j < values.length; j++) {
      int i = j;
      String name = names[i], v = values[i];
      boolean dayChoice = name.startsWith("Mon"),
          repeat = name.startsWith("Every week"),
          due = name.startsWith("Due ·"),
          routine = name.startsWith("HH:mm"),
          holiday = name.startsWith("Dates ·");
      String caption =
          dayChoice
              ? "Class day"
              : repeat
                  ? "Repeat"
                  : due
                      ? "Due date and time"
                      : routine
                          ? "Study starts at"
                          : holiday
                              ? "Choose a holiday"
                              : name.startsWith("Allowed in")
                                  ? "Allow during study?"
                                  : name.startsWith("Minutes before ·")
                                      ? "Remind me"
                                      : name.split(" · YYYY")[0];
      a.label(l, caption, 14, Main.purple);
      if (dayChoice) {
        TextView t = choice(a, l, v.length() == 3 ? weekday(v) : day(LocalDate.parse(v)));
        t.setOnClickListener(
            b ->
                new AlertDialog.Builder(a)
                    .setTitle("Choose when this class meets")
                    .setItems(
                        new String[] {
                          "Monday",
                          "Tuesday",
                          "Wednesday",
                          "Thursday",
                          "Friday",
                          "Saturday",
                          "Sunday",
                          "One date only…"
                        },
                        (d, n) -> {
                          if (n == 7)
                            date(
                                a,
                                values[i].length() == 3 ? today() : LocalDate.parse(values[i]),
                                x -> {
                                  values[i] = x.toString();
                                  t.setText(day(x));
                                });
                          else {
                            values[i] =
                                DayOfWeek.of(n + 1)
                                    .getDisplayName(java.time.format.TextStyle.SHORT, Locale.US);
                            t.setText(weekday(values[i]));
                          }
                        })
                    .show());
      } else if (repeat)
        select(
            a,
            l,
            values,
            i,
            new String[] {"Every week", "Odd weeks only", "Even weeks only"},
            new String[] {"0", "1", "2"});
      else if (name.startsWith("Allowed in"))
        select(a, l, values, i, new String[] {"Yes", "No"}, new String[] {"1", "0"});
      else if (name.startsWith("Minutes before ·")) {
        TextView t = choice(a, l, reminders(v));
        t.setOnClickListener(
            b -> {
              String[] labels = {
                "At the deadline",
                "30 minutes before",
                "1 hour before",
                "3 hours before",
                "1 day before",
                "3 days before",
                "Custom minutes…"
              };
              int[] mins = {0, 30, 60, 180, 1440, 4320};
              TreeSet<Integer> chosen = new TreeSet<>();
              for (String x : values[i].split(",")) chosen.add(Integer.parseInt(x));
              boolean[] checked = new boolean[6];
              for (int z = 0; z < 6; z++) checked[z] = chosen.contains(mins[z]);
              new AlertDialog.Builder(a)
                  .setTitle("Choose reminders")
                  .setMultiChoiceItems(
                      Arrays.copyOf(labels, 6),
                      checked,
                      (d, k, on) -> {
                        if (on) chosen.add(mins[k]);
                        else chosen.remove(mins[k]);
                      })
                  .setPositiveButton(
                      "Apply",
                      (d, w) -> {
                        if (chosen.isEmpty()) chosen.add(0);
                        values[i] =
                            chosen.stream()
                                .map(Object::toString)
                                .collect(java.util.stream.Collectors.joining(","));
                        t.setText(reminders(values[i]));
                      })
                  .setNeutralButton(
                      "Custom",
                      (d, w) ->
                          a.form(
                              "Custom reminders",
                              new String[] {"Minutes before, separated by commas"},
                              new String[] {values[i]},
                              x -> {
                                for (String m : x[0].split(",", -1)) a.number(m, 0, 525600);
                                values[i] = x[0];
                                t.setText(reminders(values[i]));
                              }))
                  .show();
            });
      } else if (due || holiday || name.contains("YYYY") || name.equals("Date")) {
        LocalDate start = v.isEmpty() ? today() : LocalDate.parse(v.substring(0, 10));
        String[] pair = {start.toString(), due && !v.isEmpty() ? v.substring(11, 16) : ""};
        TextView t = choice(a, l, v.isEmpty() ? "Choose date" : day(start));
        t.setOnClickListener(
            b ->
                date(
                    a,
                    LocalDate.parse(pair[0]),
                    x -> {
                      pair[0] = x.toString();
                      values[i] = pair[0] + (due ? " " + pair[1] : "");
                      t.setText(day(x));
                    }));
        if (due) {
          a.label(l, "Time", 14, Main.purple);
          TextView q = choice(a, l, pair[1].isEmpty() ? "Choose time" : time(pair[1]));
          q.setOnClickListener(
              b ->
                  clock(
                      a,
                      pair[1],
                      x -> {
                        pair[1] = x;
                        values[i] = pair[0] + " " + x;
                        t.setText(day(LocalDate.parse(pair[0])));
                        q.setText(time(x));
                      }));
        }
      } else if (routine || name.equals("Start") || name.equals("End") || name.endsWith("digest")) {
        TextView t = choice(a, l, v.isEmpty() ? "Choose time" : time(v));
        t.setOnClickListener(
            b ->
                clock(
                    a,
                    values[i],
                    x -> {
                      values[i] = x;
                      t.setText(time(x));
                    }));
        if (routine)
          a.btn(
              l,
              "Turn off daily study",
              () -> {
                values[i] = "";
                t.setText("Off");
              });
      } else {
        EditText e = new EditText(a);
        inputs[i] = e;
        e.setText(v);
        e.setTextSize(16);
        e.setTextColor(Main.ink);
        e.setMinHeight(a.dp(48));
        e.setPadding(a.dp(12), a.dp(8), a.dp(12), a.dp(8));
        a.paint(e, 0xff302e43, 12);
        if (name.equals("Course / section")) e.setHint("e.g. Digital Design");
        if (name.equals("Room")) e.setHint("Optional");
        if (v.matches("[0-9]+")
            && name.toLowerCase(Locale.ROOT)
                .matches(".*(minute|repeat|day|attendance|interval|budget|limit).*"))
          e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        l.addView(e);
      }
    }
    TextView error = a.label(l, "", 14, 0xffffaba3);
    error.setVisibility(View.GONE);
    var actions = a.row(l);
    AlertDialog d = new AlertDialog.Builder(a).setView(sv).create();
    a.btn(actions, "Cancel", d::dismiss);
    a.btn(
        actions,
        "Save",
        () -> {
          try {
            for (int i = 0; i < values.length; i++)
              if (inputs[i] != null) values[i] = inputs[i].getText().toString().trim();
            if (title.equals("Class")) {
              if (values[3].isEmpty()) throw new Bad("Enter a course name.");
              if (values[2].compareTo(values[1]) <= 0)
                throw new Bad("End time must be later than start time.");
            }
            if (title.equals("Reminder")) {
              if (values[0].isEmpty()) throw new Bad("Give this task a name.");
              if (values[1].length() != 16
                  || !LocalDateTime.parse(values[1].replace(' ', 'T')).isAfter(LocalDateTime.now()))
                throw new Bad("Choose a date and time in the future.");
            }
            if (holidayEmpty(names, values)) throw new Bad("Choose a date.");
            save.accept(values);
            d.dismiss();
            a.refresh();
          } catch (Exception ex) {
            error.setText(
                ex instanceof Bad ? ex.getMessage() : "Check the values above and try again.");
            error.setVisibility(View.VISIBLE);
            error.requestFocus();
          }
        });
    d.show();
    d.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Main.panel));
  }

  static boolean holidayEmpty(String[] names, String[] values) {
    return names[0].startsWith("Dates ·") && values[0].isEmpty();
  }

  static class Bad extends IllegalArgumentException {
    Bad(String s) {
      super(s);
    }
  }

  static String weekday(String v) {
    for (DayOfWeek d : DayOfWeek.values())
      if (d.name().startsWith(v.toUpperCase(Locale.US)))
        return d.getDisplayName(java.time.format.TextStyle.FULL, Locale.US);
    return v;
  }

  static String reminders(String v) {
    StringJoiner s = new StringJoiner(" · ");
    for (String n : v.split(",")) {
      int m = Integer.parseInt(n);
      s.add(
          m == 0
              ? "At deadline"
              : m % 1440 == 0 ? m / 1440 + "d" : m % 60 == 0 ? m / 60 + "h" : m + "m");
    }
    return s.toString();
  }
}
