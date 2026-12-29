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
        new NotificationChannel(
            channel,
            channel,
            channel.equals("Quiet")
                ? NotificationManager.IMPORTANCE_LOW
                : NotificationManager.IMPORTANCE_HIGH);
    if (channel.equals("Wake")) {
      n.setSound(
          Settings.System.DEFAULT_ALARM_ALERT_URI,
          new android.media.AudioAttributes.Builder()
              .setUsage(android.media.AudioAttributes.USAGE_ALARM)
              .build());
      n.enableVibration(true);
    }
    if (channel.equals("Vibrate")) {
      n.setSound(null, null);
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
    ArrayList<String> batch = new ArrayList<>();

    void offer(long t, String a, String b, String k) {
      if (t <= now() || t > time) return;
      if (t < time) {
        batch.clear();
        time = t;
        title = a;
        body = b;
        key = k;
      }
      if (!batch.contains(k)) batch.add(k);
    }

    void arm(Context c, String type) {
      AlarmManager am = c.getSystemService(AlarmManager.class);
      Intent i =
          new Intent(c, Alerts.class)
              .setAction(type)
              .putExtra("title", title)
              .putExtra("text", body)
              .putExtra("batch", batch)
              .putExtra("at", time)
              .putExtra("key", key);
      PendingIntent pi = PendingIntent.getBroadcast(c, 0, i, flags);
      am.cancel(pi);
      if (key == null) return;
      if (exact(c)) {
        if (type.equals("wake"))
          am.setAlarmClock(new AlarmManager.AlarmClockInfo(time, open(c)), pi);
        else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi);
      } else if (!type.equals("wake")) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi);
    }
  }

  static void plan(Context c) {
    init(c);
    indexed(() -> planIndexed(c));
  }

  private static void planIndexed(Context c) {
    Event wake = new Event(), lesson = new Event(), task = new Event(), daily = new Event();
    wake.offer(num("alarmTest", 0), "Arc test alarm", "Alarm delivery check", "test");
    wake.offer(num("snooze", 0), "Wake up", "Snoozed alarm", "snooze");
    for (int i = 0; i <= 31; i++) {
      LocalDate d = today().plusDays(i);
      if (i > 0
          && wake.time < ms(d, "00:00") - num("offset", 120) * 60000
          && lesson.time < ms(d, "00:00") - 180 * 60000) break;
      boolean first = true;
      for (String k : classes(d)) {
        String[] f = fields(k);
        String key = d + k;
        long t = ms(d, f[1]);
        if (first) {
          first = false;
          if (!yes("muteWake") && !yes("sleep" + d))
            wake.offer(
                t - num("offset", 120) * 60000,
                "First class · " + f[3],
                time(f[1]) + "   " + f[4],
                key);
        } else if (!yes("mute" + k) && !yes("muteClass") && !yes("ack" + key))
          for (int n :
              Rules.offsets(
                  (int) num("lead" + k, num("lead", 20)),
                  (int) num("interval" + k, num("interval", 5))))
            lesson.offer(t - n * 60000, f[3] + " in " + n + " min", time(f[1]) + "   " + f[4], key);
      }
    }
    for (String k : tasks()) {
      String[] f = fields(k);
      long t = Long.parseLong(f[0]);
      task.offer(num("later" + k, 0), f[1], "Due " + stamp(t), k);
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
    Event study = new Event();
    if (num("until", 0) > now()) study.offer(num("until", 0), "Finish", "", "finish");
    if (!get("routine").isEmpty())
      for (int j = 0; j < 2; j++)
        study.offer(ms(today().plusDays(j), get("routine")), "Start", "", "start");
    study.arm(c, "study");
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
      if ("later".equals(a)) put("later" + key, now() + 600000);
      if ("done".equals(a) && !yes("done" + key)) {
        put("done" + key, true);
        add("completed" + today(), 1);
      }
      if ("ack".equals(a)) put("ack" + key, true);
      if ("snooze".equals(a) && num("repeats", 0) < num("maxSnooze", 3)) {
        add("repeats", 1);
        put("snooze", now() + num("snoozeLength", 5) * 60000);
      }
      m.cancel(key.hashCode());
    } else if ("study".equals(a)) {
      if ("start".equals(k) && num("until", 0) <= now()) {
        finishStudy();
        if (Guard.live) {
          put("started", now());
          put("until", now() + 60000 * num("duration", 60));
          note(c, "Study started", "Until " + stamp(num("until", 0)));
        } else note(c, "Scheduled study skipped", "Enable accessibility protection in Arc.");
      } else if ("finish".equals(k) && num("until", 0) > 0 && num("until", 0) <= now()) {
        finishStudy();
        note(c, "Session complete", weekly());
      }
    } else if ("wake".equals(a)) {
      if (!"snooze".equals(k)) put("repeats", 0);
      PendingIntent full =
          PendingIntent.getActivity(
              c,
              1,
              new Intent(c, Ring.class).putExtra("key", k).putExtra("title", t).putExtra("text", b),
              flags);
      Notification.Builder alarm =
          base(c, "Wake", t, b)
              .setCategory(Notification.CATEGORY_ALARM)
              .setFullScreenIntent(full, true)
              .setContentIntent(full)
              .setAutoCancel(false)
              .setOngoing(true)
              .setTimeoutAfter(300000)
              .addAction(0, "Dismiss", action(c, "dismiss", k));
      if (num("repeats", 0) < num("maxSnooze", 3))
        alarm.addAction(0, "Snooze " + num("snoozeLength", 5) + " min", action(c, "snooze", k));
      Notification n = alarm.build();
      n.flags |= Notification.FLAG_INSISTENT;
      m.notify(k.hashCode(), n);
    } else if ("task".equals(a) || "lesson".equals(a)) {
      ArrayList<String> group = i.getStringArrayListExtra("batch");
      if (group == null) {
        group = new ArrayList<>();
        if (k != null) group.add(k);
      }
      for (String key : group) {
        if ("task".equals(a)) {
          if (get(key).isEmpty() || yes("done" + key)) continue;
          String[] f = fields(key);
          m.notify(
              key.hashCode(),
              base(c, "Tasks", f[1], "Due " + stamp(Long.parseLong(f[0])))
                  .addAction(0, "Done", action(c, "done", key))
                  .addAction(0, "Snooze 10 min", action(c, "later", key))
                  .build());
        } else {
          if (key.length() < 11 || yes("ack" + key)) continue;
          LocalDate date = LocalDate.parse(key.substring(0, 10));
          String course = key.substring(10);
          if (!classes(date).contains(course)) continue;
          String[] f = fields(course);
          long start = ms(date, f[1]);
          if (start <= now()) continue;
          long minutes = (start - now() + 59999) / 60000;
          String channel = Rules.channel(yes("quiet"), yes("gradual"), minutes);
          m.notify(
              key.hashCode(),
              base(c, channel, f[3] + " in " + minutes + " min", time(f[1]) + "   " + f[4])
                  .addAction(0, "I'm going", action(c, "ack", key))
                  .build());
        }
      }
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
