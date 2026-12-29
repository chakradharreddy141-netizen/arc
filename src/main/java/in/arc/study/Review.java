package in.arc.study;

import static in.arc.study.Data.*;

import android.app.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.util.*;

class Review {
  static void open(Main a, String draft, String source) {
    List<String> rows = new ArrayList<>();
    Set<String> seen = new HashSet<>();
    for (String k : keys(term())) seen.add(get(k));
    int duplicates = 0, invalid = 0;
    for (String s : draft.split("\n"))
      if (!s.trim().isEmpty())
        try {
          String v = Import.validate(s);
          if (seen.add(v)) rows.add(v);
          else duplicates++;
        } catch (Exception e) {
          invalid++;
        }
    if (rows.size() > 500) {
      a.say("Choose a smaller file with fewer than 500 classes.");
      return;
    }
    LinearLayout root = a.box(false);
    root.setPadding(a.dp(16), a.dp(12), a.dp(16), a.dp(10));
    a.label(root, rows.isEmpty() ? "No new classes" : "Check your week", 22, Main.ink);
    a.label(
        root,
        (duplicates > 0 ? duplicates + " already saved or repeated. " : "")
            + (invalid > 0 ? invalid + " unreadable rows skipped. " : "")
            + (rows.isEmpty()
                ? "Try a clear crop of the grid, or add one class at a time."
                : "Tap a class to edit it. Untick anything you don’t want to add."),
        14,
        Main.soft);
    ScrollView scroll = new ScrollView(a);
    LinearLayout list = a.box(false);
    scroll.addView(list);
    root.addView(
        scroll,
        new LinearLayout.LayoutParams(
            -1,
            rows.isEmpty() ? -2 : (int) (a.getResources().getDisplayMetrics().heightPixels * .48)));
    AlertDialog dialog = new AlertDialog.Builder(a).setView(root).create();
    List<CheckBox> checks = new ArrayList<>();
    LinearLayout bar = a.row(root);
    a.btn(bar, "Cancel", dialog::dismiss);
    if (!rows.isEmpty())
      a.btn(
          bar,
          "Add " + rows.size() + " classes",
          () -> {
            Set<String> saved = new HashSet<>();
            for (String key : keys(term())) saved.add(get(key));
            var batch = p.edit();
            int count = 0;
            for (int i = 0; i < rows.size(); i++)
              if (checks.get(i).isChecked() && saved.add(rows.get(i))) {
                batch.putString(term() + id(), rows.get(i));
                count++;
              }
            if (count == 0) {
              a.say("Select at least one new class.");
              return;
            }
            batch.apply();
            dialog.dismiss();
            a.week = false;
            a.shift = 0;
            for (int day = 0; day < 14; day++)
              if (!classes(today().plusDays(day)).isEmpty()) {
                a.shift = day;
                break;
              }
            a.refresh();
            a.scroll.scrollTo(0, 0);
            a.say(count + " classes added. Check your next alarm.");
          });
    else
      a.btn(
          bar,
          "Add a class",
          () -> {
            dialog.dismiss();
            a.course(term() + id(), today() + "|09:00|10:00|||0");
          });
    rows.sort(
        Comparator.comparingInt(
                (String line) -> "MonTueWedThuFriSatSun".indexOf(line.substring(0, 3)))
            .thenComparing(line -> line));
    String last = "";
    for (int i = 0; i < rows.size(); i++) {
      int n = i;
      String[] f = rows.get(i).split("\\|");
      if (!last.equals(f[0])) {
        last = f[0];
        a.label(list, Forms.weekday(last), 17, Main.purple);
      }
      LinearLayout line = a.row(list);
      CheckBox tick = new CheckBox(a);
      tick.setChecked(true);
      checks.add(tick);
      line.addView(tick);
      TextView info = a.label(line, description(rows.get(i)), 15, Main.ink);
      a.weight(info);
      tick.setContentDescription("Include " + f[3]);
      tick.setOnCheckedChangeListener(
          (b, on) -> {
            long count = checks.stream().filter(CheckBox::isChecked).count();
            ((TextView) bar.getChildAt(1))
                .setText("Add " + count + (count == 1 ? " class" : " classes"));
          });
      info.setOnClickListener(
          b ->
              a.form(
                  "Class",
                  Main.courseLabels(),
                  rows.get(n).split("\\|", -1),
                  x -> {
                    String v = Import.validate(String.join("|", x));
                    rows.set(n, v);
                    info.setText(description(v));
                  }));
    }
    if (!get("credential").isEmpty())
      a.btn(
          root,
          "Try Gemini with extracted text",
          () -> {
            dialog.dismiss();
            Gemini.preview(
                a,
                "Extract only class rows. Example Mon|09:00|10:00|Course|Room|0. Skip breaks. Use 0"
                    + " weekly, 1 odd, 2 even. Do not guess.\n"
                    + source,
                r -> open(a, r, source));
          });
    dialog.show();
    dialog
        .getWindow()
        .setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Main.panel));
  }

  static String description(String row) {
    String[] f = row.split("\\|");
    return f[3]
        + "\n"
        + f[0]
        + "   "
        + time(f[1])
        + " – "
        + time(f[2])
        + (f[4].isEmpty() ? "" : "\n" + f[4]);
  }
}
