package in.arc.study;

import static in.arc.study.Data.*;

import android.app.*;
import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import java.time.*;
import java.time.temporal.*;
import java.util.*;
import java.util.function.Consumer;

public class Main extends Activity {
  LinearLayout page, nav;
  ScrollView scroll;
  int tab, shift;
  boolean week;
  String query = "";
  Handler handler = new Handler(Looper.getMainLooper());
  static final int ink = 0xfff6f4fc,
      soft = 0xffb9b4c9,
      purple = 0xffbca4ff,
      bg = 0xff100f17,
      panel = 0xff201e2b;

  int dp(int x) {
    return Math.round(x * getResources().getDisplayMetrics().density);
  }

  LinearLayout box(boolean row) {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(row ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
    l.setGravity(Gravity.CENTER_VERTICAL);
    return l;
  }

  void paint(View v, int color, int r) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(dp(r));
    v.setBackground(d);
  }

  TextView label(LinearLayout l, String s, int n, int color) {
    TextView t = new TextView(this);
    t.setText(s);
    t.setTextColor(color);
    t.setTextSize(n);
    t.setPadding(dp(5), dp(7), dp(5), dp(7));
    t.setLineSpacing(dp(2), 1);
    if (n >= 18) t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
    l.addView(t);
    return t;
  }

  void weight(View v) {
    v.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
  }

  void btn(LinearLayout l, String s, Runnable r) {
    TextView t = label(l, s, 14, purple);
    t.setGravity(Gravity.CENTER);
    t.setMinHeight(dp(48));
    t.setOnClickListener(v -> r.run());
    if (l.getOrientation() == LinearLayout.HORIZONTAL) weight(t);
    else t.setWidth(getResources().getDisplayMetrics().widthPixels);
  }

  LinearLayout row(LinearLayout l) {
    LinearLayout a = box(true);
    l.addView(a);
    return a;
  }

  LinearLayout card(String title, String body) {
    LinearLayout c = box(false);
    paint(c, panel, 19);
    c.setPadding(dp(12), dp(9), dp(12), dp(9));
    var lp = new LinearLayout.LayoutParams(-1, -2);
    lp.bottomMargin = dp(12);
    page.addView(c, lp);
    label(c, title, 18, ink);
    if (!body.isEmpty()) label(c, body, 14, soft);
    return c;
  }

  void say(String s) {
    Toast.makeText(this, s, Toast.LENGTH_LONG).show();
  }

  void confirm(String msg, Runnable action) {
    new AlertDialog.Builder(this)
        .setMessage(msg)
        .setPositiveButton(
            "Confirm",
            (d, w) -> {
              action.run();
              refresh();
            })
        .setNegativeButton("Cancel", null)
        .show();
  }

  void form(String title, String[] names, String[] defaults, Consumer<String[]> save) {
    LinearLayout l = box(false);
    l.setPadding(dp(20), 0, dp(20), 0);
    ScrollView sv = new ScrollView(this);
    sv.addView(l);
    EditText[] es = new EditText[names.length];
    for (int i = 0; i < es.length; i++) {
      label(l, names[i], 14, purple);
      es[i] = new EditText(this);
      es[i].setText(defaults[i]);
      es[i].setTextSize(16);
      l.addView(es[i]);
    }
    AlertDialog d =
        new AlertDialog.Builder(this)
            .setTitle(title)
            .setView(sv)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .show();
    d.getButton(-1)
        .setOnClickListener(
            v -> {
              try {
                String[] a = new String[es.length];
                for (int j = 0; j < a.length; j++) a[j] = es[j].getText().toString().trim();
                save.accept(a);
                d.dismiss();
                refresh();
              } catch (Exception e) {
                say("Check the fields, dates and times. Use 24-hour HH:mm.");
              }
            });
  }

  int number(String s, int low, int high) {
    int n = Integer.parseInt(s);
    if (n < low || n > high) throw new IllegalArgumentException();
    return n;
  }

  void show(int i) {
    tab = i;
    render();
    scroll.scrollTo(0, 0);
  }

  void refresh() {
    Alerts.plan(this);
    render();
  }

  public void onCreate(Bundle b) {
    super.onCreate(b);
    init(this);
    if (get("begin").isEmpty()) {
      put("begin", today());
      put("end", today().plusDays(120));
    }
    LinearLayout root = box(false);
    root.setBackgroundColor(bg);
    root.setOnApplyWindowInsetsListener(
        (v, i) -> {
          v.setPadding(0, i.getSystemWindowInsetTop(), 0, i.getSystemWindowInsetBottom());
          return i;
        });
    LinearLayout top = row(root);
    top.setPadding(dp(16), dp(8), dp(12), dp(5));
    ImageView logo = new ImageView(this);
    logo.setImageResource(R.drawable.arc);
    top.addView(logo, dp(42), dp(42));
    weight(label(top, "Arc", 23, ink));
    btn(top, "Settings", () -> show(3));
    scroll = new ScrollView(this);
    page = box(false);
    page.setPadding(dp(18), 0, dp(18), dp(20));
    scroll.addView(page);
    root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    nav = row(root);
    nav.setPadding(0, dp(9), 0, dp(9));
    setContentView(root);
    if (Build.VERSION.SDK_INT >= 33 && get("asked").isEmpty()) {
      put("asked", true);
      requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 1);
    }
  }

  public void onResume() {
    super.onResume();
    refresh();
  }

  void render() {
    page.removeAllViews();
    nav.removeAllViews();
    String[] titles = {"Assistant", "Schedule", "Focus", "Settings"};
    for (int i = 0; i < 3; i++) {
      int j = i;
      btn(nav, titles[i], () -> show(j));
      TextView t = (TextView) nav.getChildAt(i);
      if (i == tab) {
        paint(t, 0xff302647, 24);
        t.setTextColor(purple);
      } else t.setTextColor(soft);
    }
    label(page, titles[tab], 30, ink);
    if (tab != 3 && !Guard.live && (num("until", 0) > now() || !keys("limit/").isEmpty()))
      btn(page, "Blocking inactive · check accessibility", () -> show(3));
    if (tab == 0) assistant();
    else if (tab == 1) schedule();
    else if (tab == 2) focus();
    else settings();
  }

  void task(String key, String title, String due) {
    String[] old = fields(key);
    form(
        "Reminder",
        new String[] {"Task or exam", "Due · YYYY-MM-DD HH:mm", "Minutes before · comma separated"},
        new String[] {title, due, old.length > 2 ? old[2] : "1440,180,30,0"},
        a -> {
          long t =
              LocalDateTime.parse(a[1].replace(' ', 'T'))
                  .atZone(ZoneId.systemDefault())
                  .toInstant()
                  .toEpochMilli();
          if (a[0].contains("|") || a[0].length() > 500 || t <= now() || a[0].isEmpty())
            throw new IllegalArgumentException();
          for (String n : a[2].split(",", -1)) number(n, 0, 525600);
          put("done" + key, false);
          put("later" + key, 0);
          put(key, t + "|" + a[0] + "|" + a[2]);
        });
  }

  String editable(long t) {
    return Instant.ofEpochMilli(t)
        .atZone(ZoneId.systemDefault())
        .toLocalDateTime()
        .withNano(0)
        .withSecond(0)
        .toString()
        .replace('T', ' ');
  }

  boolean matches(String text) {
    return text.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT));
  }

  void assistant() {
    for (String k : classes(today())) {
      String[] f = fields(k);
      if (ms(today(), f[2]) <= now() && get("att/" + k + "/" + today()).isEmpty())
        btn(page, "Record attendance · " + f[3], () -> mark(k, today()));
    }
    if (tasks().size() > 1) {
      long prev = 0;
      for (String key : tasks()) {
        long due = Long.parseLong(fields(key)[0]);
        if (due > now() && prev > now() && due - prev <= 3600000) {
          label(page, "Two deadlines within an hour · " + stamp(due), 14, purple);
          break;
        }
        prev = due;
      }
    }
    var ai = row(page);
    btn(ai, "Ask Gemini", () -> Gemini.ask(this, ""));
    btn(
        ai,
        "Summarize today",
        () ->
            Gemini.chat(
                this,
                "Summarize today. Prioritize exams, changes, deadlines and conflicts. Group"
                    + " duplicates.",
                "",
                true));
    var hero = card("Up next", brief());
    paint(hero, 0xff30264a, 20);
    btn(hero, "Ask Arc", this::ask);
    var r = row(hero);
    btn(r, "+ Task or exam", () -> task("task/" + id(), "", today().plusDays(1) + " 18:00"));
    btn(
        r,
        "Search",
        () ->
            form(
                "Search tasks and inbox",
                new String[] {"Keyword or sender"},
                new String[] {query},
                a -> query = a[0]));
    if (!query.isEmpty())
      btn(
          page,
          "Clear search · " + query,
          () -> {
            query = "";
            render();
          });
    for (String k : tasks()) {
      String[] f = fields(k);
      if (!matches(f[1])) continue;
      long t = Long.parseLong(f[0]);
      var c =
          card(
              f[1],
              stamp(t)
                  + "   ·   "
                  + (t < now() ? "Overdue" : Duration.ofMillis(t - now()).toHours() + "h left"));
      var rr = row(c);
      btn(
          rr,
          "Done",
          () -> {
            put("done" + k, true);
            add("completed" + today(), 1);
            refresh();
          });
      btn(rr, "Edit", () -> task(k, f[1], editable(t)));
      btn(rr, "Study", () -> show(2));
      if (f[1].toLowerCase(Locale.ROOT).matches(".*(quiz|exam|midsem|compre).*") && t > now())
        label(
            c,
            Rules.countdown(
                java.time.temporal.ChronoUnit.DAYS.between(
                    today(), Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).toLocalDate())),
            14,
            purple);
      if (k.startsWith("task/mail/") && !get(k.substring(5)).isEmpty())
        btn(c, "Original notice", () -> Extras.notice(this, k.substring(5)));
    }
    var mail =
        card(
            "Academic inbox",
            get("account").isEmpty()
                ? "Connect Google or paste a notice to review it locally."
                : get("account") + "\n" + get("sync") + "\n" + Mail.digest());
    var mr = row(mail);
    btn(
        mr,
        get("account").isEmpty() ? "Connect Google" : "Sync now",
        () -> {
          if (get("account").isEmpty())
            startActivityForResult(Mail.client(this).getSignInIntent(), 22);
          else sync();
        });
    btn(
        mr,
        "Paste notice",
        () ->
            form(
                "Academic notice",
                new String[] {"Subject", "Message"},
                new String[] {"", ""},
                a ->
                    put(
                        "mail/local" + id(),
                        now()
                            + "|"
                            + Mail.category(Mail.clean(a[0] + " " + a[1]))
                            + "|"
                            + Mail.clean(a[0])
                            + "|Manual|"
                            + Mail.clean(a[1]))));
    List<String> mails = keys("mail/");
    if (!mails.isEmpty())
      btn(
          page,
          "Restore hidden messages",
          () -> {
            for (String k : mails) put("hide" + k, false);
            render();
          });
    mails.sort(Comparator.comparingLong(k -> -Long.parseLong(fields(k)[0])));
    for (String k : mails) {
      if (!matches(get(k)) || yes("hide" + k)) continue;
      String[] f = fields(k);
      var c =
          card(
              f[2],
              f[1]
                  + "  ·  "
                  + stamp(Long.parseLong(f[0]))
                  + "\n"
                  + f[3]
                  + "\n"
                  + (f[4].length() > 280 ? f[4].substring(0, 280) + "…" : f[4]));
      if (f[4].length() > 280) btn(c, "Read full saved text", () -> Extras.notice(this, k));
      String due =
          Mail.due(
              f[2] + " " + f[4],
              Instant.ofEpochMilli(Long.parseLong(f[0]))
                  .atZone(ZoneId.systemDefault())
                  .toLocalDate());
      String tk = "task/" + k;
      Extras.actions(this, c, k, f, due);
      if (!due.isEmpty()) label(c, "Possible deadline · " + due, 14, purple);
      var cr = row(c);
      btn(
          cr,
          get(tk).isEmpty() ? "Remind me" : "Review task",
          () -> {
            if (get(tk).isEmpty()
                && !due.isEmpty()
                && due.equals(Mail.due(f[2] + " " + f[4], today()))
                && ms(LocalDate.parse(due.substring(0, 10)), due.substring(11)) > now()) {
              put(
                  tk,
                  ms(LocalDate.parse(due.substring(0, 10)), due.substring(11))
                      + "|"
                      + f[2]
                      + "|1440,180,30,0");
              refresh();
            } else
              task(tk, f[2], get(tk).isEmpty() ? due : editable(Long.parseLong(fields(tk)[0])));
          });
      if (!k.startsWith("mail/local"))
        btn(
            cr,
            "Source",
            () ->
                launch(
                    new Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://mail.google.com/mail/u/0/#all/" + k.substring(5)))));
      btn(
          cr,
          "Hide",
          () -> {
            put("hide" + k, true);
            render();
          });
    }
    card("Weekly review", weekly());
  }

  void sync() {
    say("Refreshing academic inbox");
    new Thread(
            () -> {
              try {
                Mail.fetch(this);
              } catch (Exception e) {
                put("sync", "Refresh failed · check OAuth setup and connection");
              }
              runOnUiThread(this::render);
            })
        .start();
  }

  public void onActivityResult(int code, int result, Intent i) {
    super.onActivityResult(code, result, i);
    if (code == 22) {
      try {
        var account =
            GoogleSignIn.getSignedInAccountFromIntent(i)
                .getResult(com.google.android.gms.common.api.ApiException.class);
        put("account", account.getEmail());
        Sync.schedule(this);
        sync();
      } catch (Exception e) {
        say("Sign-in unavailable. Check Google Play Services and OAuth registration.");
      }
    }
    if (code == 23 && result == RESULT_OK && i != null) Import.read(this, i.getData());
  }

  void launch(Intent i) {
    try {
      startActivity(i);
    } catch (Exception e) {
      say("Unavailable on this device");
    }
  }

  void course(String k, String initial) {
    form(
        "Class",
        new String[] {
          "Mon–Sun or YYYY-MM-DD",
          "Start",
          "End",
          "Course / section",
          "Room",
          "Every week 0 · Odd 1 · Even 2"
        },
        initial.split("\\|", -1),
        a -> {
          if (a[3].contains("|") || a[4].contains("|")) throw new IllegalArgumentException();
          String value = Import.validate(String.join("|", a));
          put(k, value);
        });
  }

  void mark(String k, LocalDate day) {
    new AlertDialog.Builder(this)
        .setTitle("Attendance")
        .setItems(
            new String[] {"Present", "Absent", "Clear"},
            (d, i) -> {
              put("att/" + k + "/" + day, i == 2 ? "" : i == 0 ? "P" : "A");
              render();
            })
        .show();
  }

  void schedule() {
    if (!getSystemService(NotificationManager.class).areNotificationsEnabled()
        || Build.VERSION.SDK_INT >= 34
            && !getSystemService(NotificationManager.class).canUseFullScreenIntent())
      btn(page, "Check alarm display permissions", () -> show(3));
    String alarm = num("nextWake", 0) == 0 ? "No alarm in next 31 days" : stamp(num("nextWake", 0));
    var top =
        card(
            "Wake-up",
            (!Alerts.exact(this) ? "Exact alarm access required · open Settings" : alarm)
                + "\n"
                + num("offset", 120)
                + " min before your first class");
    var r = row(top);
    btn(
        r,
        yes("sleep" + today().plusDays(1)) ? "Restore tomorrow" : "Skip tomorrow",
        () -> toggle("sleep" + today().plusDays(1)));
    btn(r, "Import file", () -> launchImport());
    var controls = row(page);
    btn(
        controls,
        "‹",
        () -> {
          shift -= week ? 7 : 1;
          render();
        });
    btn(
        controls,
        "Today",
        () -> {
          shift = 0;
          week = false;
          render();
        });
    btn(
        controls,
        week ? "Day" : "Week",
        () -> {
          week = !week;
          render();
        });
    btn(
        controls,
        "›",
        () -> {
          shift += week ? 7 : 1;
          render();
        });
    LocalDate first = today().plusDays(shift);
    if (week) first = first.with(DayOfWeek.MONDAY);
    for (int i = 0; i < (week ? 7 : 1); i++) {
      LocalDate d = first.plusDays(i);
      var head = row(page);
      weight(label(head, d.getDayOfWeek().name().substring(0, 3) + "   " + d, 16, purple));
      btn(head, yes("off" + d) ? "Restore" : "Holiday", () -> toggle("off" + d));
      var list = classes(d);
      if (list.isEmpty()) label(page, yes("off" + d) ? "Holiday" : "No classes", 14, soft);
      long prev = 0;
      for (String k : list) {
        String[] f = fields(k);
        long start = ms(d, f[1]), end = ms(d, f[2]);
        if (prev > start) label(page, "Overlapping classes", 14, 0xffffb597);
        if (prev > 0 && start - prev >= 1800000)
          btn(page, "Free · " + (start - prev) / 60000 + " min   /   Study", () -> show(2));
        prev = end;
        String att = get("att/" + k + "/" + d);
        var c =
            card(
                f[1] + " – " + f[2] + "    " + f[3],
                f[4]
                    + (start <= now() && end > now() ? "   ·   Now" : "")
                    + (att.isEmpty() ? "" : "   ·   " + (att.equals("P") ? "Present" : "Absent")));
        var rr = row(c);
        btn(c, "Course alerts & options", () -> Extras.options(this, k));
        btn(rr, "Attendance", () -> mark(k, d));
        btn(rr, "Edit", () -> course(k, get(k)));
        btn(rr, "Cancel once", () -> toggle("skip" + d + k));
      }
      for (String k : keys(term()))
        if (yes("skip" + d + k)) btn(page, "Restore " + fields(k)[3], () -> toggle("skip" + d + k));
      btn(page, "+ Add class", () -> course(term() + id(), d + "|09:00|10:00|||0"));
    }
    label(page, "Attendance · " + num("target", 75) + "% goal", 20, ink);
    Map<String, int[]> totals = new TreeMap<>();
    for (String k : keys(term())) {
      String name = fields(k)[3];
      int[] a = totals.computeIfAbsent(name, n -> new int[2]);
      for (String entry : keys("att/" + k + "/")) {
        a[1]++;
        if (get(entry).equals("P")) a[0]++;
      }
    }
    totals.forEach(
        (name, a) -> {
          int n = Rules.attendance(a[0], a[1], (int) num("target", 75));
          card(
              name,
              a[0]
                  + " / "
                  + a[1]
                  + (a[1] == 0
                      ? " recorded"
                      : " · "
                          + 100 * a[0] / a[1]
                          + "%  ·  "
                          + (n == Integer.MIN_VALUE
                              ? "100% unreachable"
                              : n >= 0 ? "Can miss " + n : "Attend next " + (-n))));
        });
    btn(page, "Semester & reminders", () -> show(3));
  }

  void launchImport() {
    startActivityForResult(
        new Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("*/*")
            .putExtra(
                Intent.EXTRA_MIME_TYPES, new String[] {"image/*", "application/pdf", "text/*"}),
        23);
  }

  void toggle(String key) {
    put(key, !yes(key));
    refresh();
  }

  void focus() {
    if (num("until", 0) > 0 && num("until", 0) <= now()) finishStudy();
    btn(
        page,
        get("routine").isEmpty()
            ? "Schedule daily study"
            : "Daily study · " + get("routine") + " · " + num("duration", 60) + " min",
        () ->
            form(
                "Daily study",
                new String[] {"HH:mm · clear to disable", "Minutes"},
                new String[] {get("routine"), "" + num("duration", 60)},
                v -> {
                  if (!v[0].isEmpty()) LocalTime.parse(v[0]);
                  int n = number(v[1], 1, 720);
                  put("routine", v[0]);
                  put("duration", n);
                }));

    boolean active = num("until", 0) > now();
    var c =
        card(
            active ? "Study until " + stamp(num("until", 0)) : "Study session",
            "Only allowed apps will open. Daily limits always apply.");
    if (active) {
      TextView countdown = label(c, "", 26, purple);
      Runnable timer =
          new Runnable() {
            public void run() {
              if (!countdown.isAttachedToWindow()) return;
              long secs = (num("until", 0) - now() + 999) / 1000;
              if (secs <= 0) {
                render();
                return;
              }
              countdown.setText(String.format(Locale.ROOT, "%02d:%02d", secs / 60, secs % 60));
              countdown.postDelayed(this, 1000);
            }
          };
      countdown.post(timer);
      btn(c, "End session", () -> confirm("End this session early?", Data::finishStudy));
      btn(
          c,
          "Extend 15 minutes",
          () -> {
            put("until", num("until", 0) + 900000);
            refresh();
          });
    } else {
      var r = row(c);
      for (int n : new int[] {25, 45, 60, 90}) btn(r, n + "m", () -> start(n));
      btn(
          c,
          "Custom duration",
          () ->
              form(
                  "Start studying",
                  new String[] {"Minutes"},
                  new String[] {"60"},
                  a -> start(number(a[0], 1, 1440))));
    }
    var h =
        card(
            "Protection",
            (Guard.live
                    ? "Accessibility active"
                    : "Accessibility disabled · apps will not be blocked")
                + "\n"
                + (access() ? "Usage access active" : "Usage access needed for daily limits"));
    btn(h, "Permissions", () -> show(3));
    var usage = Guard.usage(this);
    long total = usage.values().stream().mapToLong(Long::longValue).sum() / 60000;
    label(page, "Daily limits   ·   " + total + "m observed", 18, ink);
    btn(page, "+ Select apps & study whitelist", this::choose);
    for (String key : keys("name/")) {
      String app = key.substring(5);
      long limit = num("limit/" + app, 0), used = usage.getOrDefault(app, 0L) / 60000;
      if (limit == 0 && !yes("allow/" + app)) continue;
      String free = "free/" + today() + app;
      long expiry = num("expire/" + today() + app, 0);
      var item =
          card(
              get(key),
              used
                  + " min"
                  + (limit > 0 ? " / " + limit + " min" : "")
                  + "  ·  "
                  + (yes("allow/" + app) ? "Allowed in study" : "Restricted in study")
                  + (yes(free)
                      ? "\nOverride active"
                      : expiry > 0
                          ? (expiry <= now() ? "\nBlocked" : "\nGrace until " + stamp(expiry))
                          : ""));
      var r = row(item);
      btn(r, "Edit", () -> editApp(app, get(key)));
      if (expiry > 0)
        btn(
            r,
            yes(free) ? "Restore limit" : "Remove today",
            () ->
                confirm("Change today's block for " + get(key) + "?", () -> put(free, !yes(free))));
    }
    card("Last 7 days", weekly());
  }

  boolean access() {
    return getSystemService(AppOpsManager.class)
            .checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), getPackageName())
        == 0;
  }

  void start(int minutes) {
    if (!Guard.live) {
      say("Enable focus protection in Settings first");
      return;
    }
    put("started", now());
    put("until", now() + minutes * 60000L);
    refresh();
  }

  void choose() {
    Map<String, String> apps = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    var pm = getPackageManager();
    for (var r :
        pm.queryIntentActivities(
            new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
      String app = r.activityInfo.packageName;
      if (!Guard.safe(this, app)) apps.put(r.loadLabel(pm) + "\n" + app, app);
    }
    String[] names = apps.keySet().toArray(new String[0]);
    new AlertDialog.Builder(this)
        .setTitle("Choose application")
        .setItems(names, (d, i) -> editApp(apps.get(names[i]), names[i].split("\n")[0]))
        .show();
  }

  void editApp(String app, String name) {
    form(
        name,
        new String[] {
          "Daily minutes · 0 for no limit", "Grace minutes", "Allowed in study · 1 yes / 0 no"
        },
        new String[] {
          "" + num("limit/" + app, 0), "" + num("grace/" + app, 5), yes("allow/" + app) ? "1" : "0"
        },
        a -> {
          int limit = number(a[0], 0, 1440),
              grace = number(a[1], 0, 120),
              allow = number(a[2], 0, 1);
          put("name/" + app, name);
          if (limit != num("limit/" + app, 0)) put("expire/" + today() + app, "");
          put("limit/" + app, limit);
          put("grace/" + app, grace);
          put("allow/" + app, allow == 1);
        });
  }

  void ask() {
    form(
        "Ask Arc · on device",
        new String[] {"Try next class, tomorrow, wake, deadlines, study or a course name"},
        new String[] {""},
        a -> {
          String q = a[0].toLowerCase(Locale.ROOT);
          StringBuilder answer = new StringBuilder();
          if (q.contains("wake") || q.contains("alarm"))
            answer.append(
                num("nextWake", 0) > 0 && Alerts.exact(this)
                    ? stamp(num("nextWake", 0))
                    : "No confirmed alarm");
          else if (q.contains("study") || q.contains("review")) answer.append(weekly());
          else if (q.contains("next class")) answer.append(next());
          else if (q.contains("today") || q.contains("tomorrow")) {
            LocalDate d = today().plusDays(q.contains("tomorrow") ? 1 : 0);
            for (String k : classes(d)) {
              String[] f = fields(k);
              answer.append(f[1] + "  " + f[3] + " · " + f[4] + "\n");
            }
            if (d.equals(today())) answer.append(Mail.digest());
          } else {
            for (String k : tasks()) {
              String[] f = fields(k);
              if (q.contains("deadline")
                  || q.contains("task")
                  || f[1].toLowerCase(Locale.ROOT).contains(q))
                answer.append(f[1] + " · " + stamp(Long.parseLong(f[0])) + "\n");
            }
            for (String k : keys("mail/"))
              if (get(k).toLowerCase(Locale.ROOT).contains(q)) {
                String[] f = fields(k);
                answer.append(f[2] + " · " + f[3] + "\n" + f[4] + "\n\n");
              }
          }
          new AlertDialog.Builder(this)
              .setTitle("Arc")
              .setMessage(answer.length() == 0 ? "No matching local records." : answer.toString())
              .setPositiveButton("Close", null)
              .show();
        });
  }

  void settings() {
    var cloud =
        card(
            "Gemini",
            get("credential").isEmpty()
                ? "Optional · currently local only"
                : "Key stored on device · " + Gemini.model());
    btn(cloud, "Configure Gemini", () -> Gemini.setup(this));
    btn(cloud, "Browse archived semesters", () -> Extras.history(this));
    btn(
        cloud,
        yes("gradual") ? "Use fixed priority" : "Increase priority as class approaches",
        () -> toggle("gradual"));
    var c =
        card(
            "Device access",
            "Arc needs notifications and exact alarms for wake-ups. Focus protection uses"
                + " foreground app names only.");
    btn(
        c,
        "Notification sounds & priority",
        () ->
            launch(
                new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())));
    if (Build.VERSION.SDK_INT >= 31)
      btn(
          c,
          Alerts.exact(this) ? "Exact alarms enabled" : "Enable exact alarms",
          () ->
              launch(
                  new Intent(
                      Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                      Uri.parse("package:" + getPackageName()))));
    if (Build.VERSION.SDK_INT >= 34)
      btn(
          c,
          "Full-screen alarm access",
          () ->
              launch(
                  new Intent(
                      Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                      Uri.parse("package:" + getPackageName()))));
    btn(c, "Usage access", () -> launch(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
    btn(
        c,
        "Accessibility · Arc focus protection",
        () -> launch(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
    var a =
        card(
            "Automation",
            "First class excluded · "
                + num("lead", 20)
                + " min lead · every "
                + num("interval", 5)
                + " min");
    btn(
        a,
        "Edit timing",
        () ->
            form(
                "Timing",
                new String[] {
                  "Wake lead in minutes",
                  "Class lead in minutes",
                  "Repeat every (min)",
                  "Morning digest",
                  "Evening digest"
                },
                new String[] {
                  "" + num("offset", 120),
                  "" + num("lead", 20),
                  "" + num("interval", 5),
                  get("am").isEmpty() ? "07:00" : get("am"),
                  get("pm").isEmpty() ? "21:00" : get("pm")
                },
                x -> {
                  int o = number(x[0], 0, 720), l = number(x[1], 1, 180), s = number(x[2], 1, 180);
                  LocalTime.parse(x[3]);
                  LocalTime.parse(x[4]);
                  put("offset", o);
                  put("lead", l);
                  put("interval", s);
                  put("am", x[3]);
                  put("pm", x[4]);
                }));
    btn(a, yes("muteWake") ? "Enable wake-up" : "Disable wake-up", () -> toggle("muteWake"));
    btn(
        a,
        yes("muteClass") ? "Enable class alerts" : "Disable class alerts",
        () -> toggle("muteClass"));
    btn(a, yes("quiet") ? "Use high priority" : "Use quiet class alerts", () -> toggle("quiet"));
    btn(
        a,
        "Test alarm in 15 seconds",
        () -> {
          put("alarmTest", now() + 15000);
          refresh();
        });
    var s = card("Semester", date("begin", 0) + "  –  " + date("end", 120));
    btn(
        s,
        "Dates and attendance goal",
        () ->
            form(
                "Semester",
                new String[] {"Start · YYYY-MM-DD", "End · YYYY-MM-DD", "Attendance %"},
                new String[] {"" + date("begin", 0), "" + date("end", 120), "" + num("target", 75)},
                x -> {
                  if (LocalDate.parse(x[1]).isBefore(LocalDate.parse(x[0])))
                    throw new IllegalArgumentException();
                  put("target", number(x[2], 1, 100));
                  put("begin", x[0]);
                  put("end", x[1]);
                }));
    btn(
        s,
        "Add holidays",
        () ->
            form(
                "Holiday calendar",
                new String[] {"Dates · YYYY-MM-DD separated by commas"},
                new String[] {""},
                x -> {
                  String[] dates = x[0].split(",");
                  for (String d : dates) LocalDate.parse(d.trim());
                  for (String d : dates) put("off" + d.trim(), true);
                }));
    btn(
        s,
        "Start fresh semester",
        () ->
            confirm(
                "Archive the current classes and attendance locally? Tasks and focus rules remain.",
                () -> {
                  put("archive/" + id(), get("term") + "|" + get("begin") + "|" + get("end"));
                  put("term", id());
                  put("begin", today());
                  put("end", today().plusDays(120));
                }));
    btn(
        page,
        "Inbox retention",
        () ->
            form(
                "Local mail cache",
                new String[] {"Days to retain synced email (7–365)"},
                new String[] {"" + num("retain", 30)},
                value -> put("retain", number(value[0], 7, 365))));
    if (!get("account").isEmpty())
      btn(
          page,
          "Disconnect and clear synced inbox",
          () ->
              confirm(
                  "Remove locally stored email previews? Saved tasks remain.",
                  () -> {
                    put("account", "");
                    getSystemService(android.app.job.JobScheduler.class).cancel(12);
                    Mail.client(this).signOut();
                    for (String k : keys("mail/"))
                      if (!k.startsWith("mail/local")) {
                        put(k, "");
                        put("attachment" + k, "");
                      }
                  }));
    btn(
        page,
        "Wake-up snooze",
        () ->
            form(
                "Snooze",
                new String[] {"Minutes", "Maximum repeats"},
                new String[] {"" + num("snoozeLength", 5), "" + num("maxSnooze", 3)},
                v -> {
                  int length = number(v[0], 1, 60), count = number(v[1], 0, 20);
                  put("snoozeLength", length);
                  put("maxSnooze", count);
                }));
    btn(page, "Back to Assistant", () -> show(0));
  }
}
