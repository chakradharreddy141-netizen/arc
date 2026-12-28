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

  static void refresh(Context c) {
    init(c);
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
