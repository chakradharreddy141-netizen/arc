package in.arc.study;

import static in.arc.study.Data.*;

import android.accessibilityservice.AccessibilityService;
import android.app.*;
import android.app.usage.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.*;
import java.time.*;
import java.time.temporal.*;
import java.util.*;

public class Guard extends AccessibilityService {
  static boolean live;
  Handler h = new Handler(Looper.getMainLooper());
  String current = "";
  View cover;
  long seen;

  static Map<String, Long> usage(Context c) {
    long start = ms(today(), "00:00");
    Map<String, Long> out = new HashMap<>(), opened = new HashMap<>();
    UsageEvents events = c.getSystemService(UsageStatsManager.class).queryEvents(start, now());
    UsageEvents.Event e = new UsageEvents.Event();
    while (events != null && events.hasNextEvent()) {
      events.getNextEvent(e);
      String pkg = e.getPackageName();
      int type = e.getEventType();
      if (type == 1) opened.putIfAbsent(pkg, e.getTimeStamp());
      if (type == 2 && opened.containsKey(pkg))
        out.merge(pkg, e.getTimeStamp() - opened.remove(pkg), Long::sum);
      if (type == 15 || type == 26) {
        for (String app : opened.keySet())
          out.merge(app, e.getTimeStamp() - opened.get(app), Long::sum);
        opened.clear();
      }
    }
    for (String app : opened.keySet()) out.merge(app, now() - opened.get(app), Long::sum);
    return out;
  }

  static boolean safe(Context c, String app) {
    if (app.equals(c.getPackageName())
        || app.equals("android")
        || app.equals("com.android.systemui")
        || app.equals("com.android.settings")
        || app.equals("com.android.phone")
        || app.equals("com.android.server.telecom")
        || app.equals(
            c.getSystemService(android.telecom.TelecomManager.class).getDefaultDialerPackage()))
      return true;
    for (Intent i :
        new Intent[] {
          new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
          new Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS)
        })
      for (var r : c.getPackageManager().queryIntentActivities(i, 0))
        if (app.equals(r.activityInfo.packageName)) return true;
    return false;
  }

  public void onServiceConnected() {
    init(this);
    live = true;
    h.post(tick);
  }

  public void onDestroy() {
    live = false;
    h.removeCallbacksAndMessages(null);
    clear();
    super.onDestroy();
  }

  public void onInterrupt() {
    clear();
  }

  public void onAccessibilityEvent(AccessibilityEvent e) {
    if (e.getPackageName() == null || cover != null) return;
    String app = e.getPackageName().toString();
    if (app.equals("com.android.systemui")) return;
    current = app;
    check();
  }

  Runnable tick =
      new Runnable() {
        public void run() {
          check();
          h.postDelayed(this, 2500);
        }
      };

  void check() {
    if (num("until", 0) > 0 && now() >= num("until", 0)) {
      finishStudy();
      Alerts.note(this, "Session complete", weekly());
      Widget.refresh(this);
    }
    if (cover != null
        || current.isEmpty()
        || !getSystemService(PowerManager.class).isInteractive()
        || getSystemService(KeyguardManager.class).isKeyguardLocked()) return;
    String app = current;
    if (safe(this, app)) {
      current = "";
      return;
    }
    String key = "expire/" + today() + app;
    long limit = num("limit/" + app, 0);
    boolean over = false;
    if (limit > 0 && !yes("free/" + today() + app)) {
      if (num(key, 0) == 0 && usage(this).getOrDefault(app, 0L) >= limit * 60000) {
        long grace = num("grace/" + app, 5);
        put(key, now() + grace * 60000);
        Alerts.note(this, "Daily limit reached", app + " · Block starts in " + grace + " min");
      }
      over = num(key, 0) > 0 && now() >= num(key, 0);
    }
    int mode = Rules.restriction(over, num("until", 0) > now(), yes("allow/" + app));
    if (mode == 0) return;
    current = "";
    performGlobalAction(GLOBAL_ACTION_HOME);
    add("attempts" + today(), 1);
    LinearLayout v = new LinearLayout(this);
    v.setOrientation(1);
    v.setGravity(Gravity.CENTER);
    v.setBackgroundColor(0xff100f17);
    TextView t = new TextView(this);
    t.setTextSize(22);
    t.setGravity(Gravity.CENTER);
    t.setTextColor(0xffdccaff);
    t.setText(
        "Arc   /   Focus\n\n"
            + ((mode & 1) > 0 ? "Daily limit reached\nResets at midnight\n" : "")
            + ((mode & 2) > 0 ? "Study until " + stamp(num("until", 0)) : ""));
    v.addView(t);
    Button x = new Button(this);
    x.setText("Go home");
    v.addView(x);
    x.setOnClickListener(
        z -> {
          performGlobalAction(GLOBAL_ACTION_HOME);
          clear();
        });
    cover = v;
    getSystemService(WindowManager.class)
        .addView(
            v,
            new WindowManager.LayoutParams(
                -1,
                -1,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                android.graphics.PixelFormat.OPAQUE));
    h.postDelayed(
        () -> {
          if (cover == v) clear();
        },
        4500);
  }

  void clear() {
    if (cover != null) getSystemService(WindowManager.class).removeView(cover);
    cover = null;
  }
}
