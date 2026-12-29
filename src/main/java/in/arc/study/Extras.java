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

class Extras {
  static void notice(Main a, String k) {
    String[] f = fields(k);
    new AlertDialog.Builder(a)
        .setTitle(f[2])
        .setMessage(Preview.sender(f[3]) + "\n\n" + f[4])
        .setPositiveButton("Close", null)
        .show();
  }

  static void options(Main a, String k) {
    new AlertDialog.Builder(a)
        .setTitle(fields(k)[3])
        .setItems(
            new String[] {
              "Repeat timing",
              yes("mute" + k) ? "Enable reminders" : "Mute reminders",
              "Remove class series"
            },
            (d, i) -> {
              if (i == 1) a.toggle("mute" + k);
              else if (i == 2) a.confirm("Remove this class and future alerts?", () -> put(k, ""));
              else
                a.form(
                    "Override course timing",
                    new String[] {"Lead minutes", "Repeat interval"},
                    new String[] {
                      "" + num("lead" + k, num("lead", 20)),
                      "" + num("interval" + k, num("interval", 5))
                    },
                    v -> {
                      int l = a.number(v[0], 1, 180), step = a.number(v[1], 1, 180);
                      put("lead" + k, l);
                      put("interval" + k, step);
                    });
            })
        .show();
  }

  static void history(Main a) {
    StringBuilder text = new StringBuilder();
    for (String h : keys("archive/")) {
      String[] f = fields(h);
      text.append(f[1] + " – " + f[2] + "\n");
      for (String k : keys("course/" + f[0] + "/")) {
        List<String> att = keys("att/" + k + "/");
        long attended = att.stream().filter(x -> get(x).equals("P")).count();
        text.append(
            fields(k)[3]
                + " · "
                + fields(k)[0]
                + " "
                + fields(k)[1]
                + " · "
                + attended
                + "/"
                + att.size()
                + " attended\n");
      }
    }
    new AlertDialog.Builder(a)
        .setTitle("Archived semesters")
        .setMessage(text.length() > 0 ? text.toString() : "No archived terms yet.")
        .setPositiveButton("Close", null)
        .show();
  }

  static void actions(
      Main a, LinearLayout card, String mail, String[] f, String due, boolean hasTasks) {
    String text = f[2] + " " + f[4];
    if (!get("attachment" + mail).isEmpty())
      a.btn(card, "Read attached notice locally", () -> Attachments.load(a, mail));
    if (hasTasks
        && text.toLowerCase(Locale.ROOT)
            .matches(".*(extend|reschedul|deadline|due |postpon|changed).*"))
      a.btn(
          card,
          "Revise an existing deadline",
          () -> {
            List<String> ts = tasks();
            new AlertDialog.Builder(a)
                .setTitle("Choose task to update")
                .setItems(
                    ts.stream().map(k -> fields(k)[1]).toArray(String[]::new),
                    (d, i) -> {
                      String t = ts.get(i);
                      a.task(
                          t,
                          fields(t)[1],
                          due.isEmpty() ? a.editable(Long.parseLong(fields(t)[0])) : due);
                    })
                .show();
          });
    if (f[1].equals("Schedule change") || f[1].equals("Exam"))
      a.btn(
          card,
          "Review timetable change",
          () -> {
            List<String> ks = new ArrayList<>();
            List<String> labels = new ArrayList<>();
            for (int i = 0; i <= 31; i++) {
              LocalDate day = today().plusDays(i);
              for (String k : classes(day)) {
                String[] v = fields(k);
                ks.add(day + k);
                labels.add(day + " " + time(v[1]) + " " + v[3]);
              }
            }
            labels.add("Add an event");
            new AlertDialog.Builder(a)
                .setTitle("Which class changes?")
                .setItems(
                    labels.toArray(new String[0]),
                    (dlg, index) -> {
                      if (index == ks.size()) {
                        a.course(
                            term() + id(),
                            (due.isEmpty() ? today() : due.substring(0, 10))
                                + "|09:00|10:00|"
                                + f[2]
                                + "||0");
                        return;
                      }
                      String key = ks.get(index),
                          date = key.substring(0, 10),
                          k = key.substring(10);
                      String[] v = fields(k);
                      new AlertDialog.Builder(a)
                          .setTitle(labels.get(index))
                          .setItems(
                              new String[] {"Cancel this occurrence", "Move or change room"},
                              (dialog, op) -> {
                                if (op == 0)
                                  a.confirm(
                                      "Cancel "
                                          + labels.get(index)
                                          + " and recalculate your wake-up alarm?",
                                      () -> put("skip" + key, true));
                                else
                                  a.form(
                                      "Replace this occurrence",
                                      new String[] {"Date", "Start", "End", "Room"},
                                      new String[] {date, v[1], v[2], v[4]},
                                      x -> {
                                        LocalDate day = LocalDate.parse(x[0]);
                                        if (day.isBefore(today()) || day.isAfter(date("end", 120)))
                                          throw new IllegalArgumentException();
                                        String row =
                                            Import.validate(
                                                x[0] + "|" + x[1] + "|" + x[2] + "|" + v[3] + "|"
                                                    + x[3] + "|0");
                                        p.edit()
                                            .putString("skip" + key, "true")
                                            .putString(term() + id(), row)
                                            .apply();
                                      });
                              })
                          .show();
                    })
                .show();
          });
  }
}
