package in.arc.study;

import static in.arc.study.Data.*;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.temporal.*;
import java.util.*;

public class Alerts extends BroadcastReceiver {
  static final int flags = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;

  static PendingIntent open(Context c) {
    return PendingIntent.getActivity(c, 0, new Intent(c, Main.class), flags);
  }

  static PendingIntent action(Context c, String a, String key) {
    return PendingIntent.getBroadcast(
        c,
        0,
        new Intent(c, Alerts.class).setAction(a).setData(Uri.fromParts("arc", key, null)),
        flags);
  }

  static Notification.Builder base(Context c, String channel, String title, String text) {
    NotificationManager m = c.getSystemService(NotificationManager.class);
    NotificationChannel n =
        new NotificationChannel(channel, channel, channel.equals("Quiet") ? 2 : 4);
    if (channel.equals("Wake")) {
      n.setSound(
          Settings.System.DEFAULT_ALARM_ALERT_URI,
          new android.media.AudioAttributes.Builder().setUsage(4).build());
      n.enableVibration(true);
    }
    m.createNotificationChannel(n);
    return new Notification.Builder(c, channel)
        .setSmallIcon(R.drawable.arc)
        .setContentTitle(title)
        .setContentText(text)
        .setStyle(new Notification.BigTextStyle().bigText(text))
        .setContentIntent(open(c))
        .setAutoCancel(true);
  }

  static void note(Context c, String title, String text) {
    c.getSystemService(NotificationManager.class)
        .notify(title.hashCode(), base(c, "Updates", title, text).build());
  }

  static boolean exact(Context c) {
    return Build.VERSION.SDK_INT < 31
        || c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
  }

  static class Event {
    long time = Long.MAX_VALUE;
    String title, body, key;

    void offer(long t, String a, String b, String k) {
      if (t > now() && t < time) {
        time = t;
        title = a;
        body = b;
        key = k;
      }
    }

    void arm(Context c, String type) {
      AlarmManager am = c.getSystemService(AlarmManager.class);
      Intent i =
          new Intent(c, Alerts.class)
              .setAction(type)
              .putExtra("title", title)
              .putExtra("text", body)
              .putExtra("key", key);
      PendingIntent pi = PendingIntent.getBroadcast(c, 0, i, flags);
      am.cancel(pi);
      if (key == null) return;
      if (exact(c)) {
        if (type.equals("wake"))
          am.setAlarmClock(new AlarmManager.AlarmClockInfo(time, open(c)), pi);
        else am.setExactAndAllowWhileIdle(0, time, pi);
      } else if (!type.equals("wake")) am.setAndAllowWhileIdle(0, time, pi);
    }
  }

  static void plan(Context c) {
    init(c);
    Event wake = new Event(), lesson = new Event(), task = new Event(), daily = new Event();
    wake.offer(num("snooze", 0), "Wake up", "Snoozed alarm", "snooze");
    for (int i = 0; i <= 31; i++) {
      LocalDate d = today().plusDays(i);
      boolean first = true;
      for (String k : classes(d)) {
        String[] f = fields(k);
        String key = d + k;
        long t = ms(d, f[1]);
        if (first) {
          first = false;
          if (!yes("muteWake") && !yes("sleep" + d))
            wake.offer(
                t - num("offset", 120) * 60000, "First class · " + f[3], f[1] + "   " + f[4], key);
        } else if (!yes("muteClass") && !yes("ack" + key))
          for (int n : Rules.offsets((int) num("lead", 20), (int) num("interval", 5)))
            lesson.offer(t - n * 60000, f[3] + " in " + n + " min", f[1] + "   " + f[4], key);
      }
    }
    for (String k : tasks()) {
      String[] f = fields(k);
      long t = Long.parseLong(f[0]);
      for (String n : f[2].split(","))
        task.offer(t - Long.parseLong(n) * 60000, f[1], "Due " + stamp(t), k);
    }
    for (int i = 0; i < 2; i++)
      for (String h : new String[] {"am", "pm"})
        daily.offer(
            ms(
                today().plusDays(i),
                get(h).isEmpty() ? (h.equals("am") ? "07:00" : "21:00") : get(h)),
            h.equals("am") ? "Morning briefing" : "Evening digest",
            "",
            h);
    put("nextWake", wake.key == null ? 0 : wake.time);
    wake.arm(c, "wake");
    lesson.arm(c, "lesson");
    task.arm(c, "task");
    daily.arm(c, "daily");
    Widget.refresh(c);
  }

  public void onReceive(Context c, Intent i) {
    init(c);
    String a = i.getAction(),
        k = i.getStringExtra("key"),
        t = i.getStringExtra("title"),
        b = i.getStringExtra("text");
    NotificationManager m = c.getSystemService(NotificationManager.class);
    if (i.getData() != null) {
      String key = i.getData().getSchemeSpecificPart();
      if ("done".equals(a)) {
        put("done" + key, true);
        add("completed" + today(), 1);
      }
      if ("ack".equals(a)) put("ack" + key, true);
      if ("snooze".equals(a)) put("snooze", now() + 300000);
      m.cancel(key.hashCode());
    } else if ("wake".equals(a)) {
      PendingIntent full =
          PendingIntent.getActivity(
              c,
              1,
              new Intent(c, Ring.class).putExtra("key", k).putExtra("title", t).putExtra("text", b),
              flags);
      Notification n =
          base(c, "Wake", t, b)
              .setCategory(Notification.CATEGORY_ALARM)
              .setFullScreenIntent(full, true)
              .setContentIntent(full)
              .setAutoCancel(false)
              .setOngoing(true)
              .setTimeoutAfter(300000)
              .addAction(0, "Dismiss", action(c, "dismiss", k))
              .addAction(0, "Snooze 5 min", action(c, "snooze", k))
              .build();
      n.flags |= Notification.FLAG_INSISTENT;
      m.notify(k.hashCode(), n);
    } else if ("task".equals(a)) {
      long due = Long.parseLong(fields(k)[0]);
      for (String other : tasks()) {
        String[] f = fields(other);
        if (Long.parseLong(f[0]) == due)
          m.notify(
              other.hashCode(),
              base(c, "Tasks", f[1], b).addAction(0, "Done", action(c, "done", other)).build());
      }
    } else if ("lesson".equals(a)) {
      boolean l = a.equals("lesson");
      m.notify(
          k.hashCode(),
          base(c, l && yes("quiet") ? "Quiet" : l ? "Classes" : "Tasks", t, b)
              .addAction(0, l ? "I'm going" : "Done", action(c, l ? "ack" : "done", k))
              .build());
    } else if ("daily".equals(a))
      note(
          c,
          t,
          brief()
              + "\n"
              + Mail.digest()
              + (today().getDayOfWeek() == DayOfWeek.SUNDAY ? "\n" + weekly() : ""));
    plan(c);
  }
}
