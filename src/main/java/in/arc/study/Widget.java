package in.arc.study;

import static in.arc.study.Data.*;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.temporal.*;
import java.util.*;

public class Widget extends AppWidgetProvider {
  public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
    refresh(c);
  }

  public static class Next extends Widget {}

  public static class Due extends Widget {}

  public static class Study extends Widget {}

  static void update(Context c, Class<?> cls, String text) {
    RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
    v.setTextViewText(R.id.info, text);
    v.setOnClickPendingIntent(R.id.info, Alerts.open(c));
    AppWidgetManager.getInstance(c).updateAppWidget(new ComponentName(c, cls), v);
  }

  static void refresh(Context c) {
    init(c);
    update(c, Next.class, "NEXT CLASS\n" + next());
    StringBuilder due = new StringBuilder("DEADLINES");
    int n = 0;
    for (String k : tasks()) {
      if (n++ == 3) break;
      String[] f = fields(k);
      due.append("\n" + f[1] + " · " + stamp(Long.parseLong(f[0])));
    }
    update(c, Due.class, due.toString());
    update(
        c,
        Study.class,
        "FOCUS\n"
            + (num("until", 0) > now() ? "Until " + stamp(num("until", 0)) : "Ready to study")
            + "\n"
            + num("minutes" + today(), 0)
            + " min studied");
    RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
    v.setTextViewText(
        R.id.info,
        "ARC    /    "
            + (num("until", 0) > now() ? "Study until " + stamp(num("until", 0)) : "Today")
            + "\n"
            + brief()
            + "\n"
            + num("minutes" + today(), 0)
            + " min studied");
    v.setOnClickPendingIntent(R.id.info, Alerts.open(c));
    AppWidgetManager.getInstance(c).updateAppWidget(new ComponentName(c, Widget.class), v);
  }
}
