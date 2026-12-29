package in.arc.study;

import android.app.Application;
import java.time.LocalDate;
import java.util.*;

public class Fixture extends Application {
  public void onCreate() {
    super.onCreate();
    Data.init(this);
    if (Data.yes("seeded")) return;
    var e = Data.p.edit();
    Random r = new Random(81);
    String body =
        "Submit tomorrow at 5:00 pm. "
            + String.join(
                "", Collections.nCopies(45, "Please include your results in the report. "))
            + "https://example.org/form";
    for (int i = 0; i < 500; i++)
      e.putString(
          "mail/" + Long.toHexString(r.nextLong()),
          (Data.now() - i * 60000L)
              + "|Action|Lab report "
              + i
              + "|Faculty <faculty@example.org>|"
              + body);
    String[] days = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
    String[] names = {
      "Introduction to Algorithms",
      "Operating Systems",
      "Project Management",
      "Network Security",
      "Computer Architecture",
      "Data Structures",
      "Compiler Design",
      "Linear Algebra"
    };
    for (int i = 0; i < days.length; i++)
      for (int k = 0; k < (i == 5 ? 5 : 8); k++) {
        String key = Data.term() + i + "-" + k;
        int h = 8 + k + (k >= 5 ? 1 : 0);
        e.putString(
            key,
            String.format(
                Locale.US,
                "%s|%02d:00|%02d:00|%s|Room %d|0",
                days[i],
                h,
                h + 1,
                names[k],
                101 + k));
        LocalDate day = Data.today().with(java.time.DayOfWeek.MONDAY).plusDays(i);
        for (int w = 1; w <= 10; w++)
          e.putString("att/" + key + "/" + day.minusWeeks(w), w % 4 == 0 ? "A" : "P");
      }
    e.putString("begin", Data.today().minusDays(90).toString())
        .putString("end", Data.today().plusDays(90).toString())
        .putString("asked", "true")
        .putString("seeded", "true")
        .commit();
  }
}
