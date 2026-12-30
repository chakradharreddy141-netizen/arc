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
  ViewGroup scroll;
  final LinearLayout[] pages = new LinearLayout[4];
  ListView timetable;
  final ViewGroup[] panes = new ViewGroup[4];
  int tab, shift, previous;
  boolean week;
  String query = "";
  int section = 0, mailOffset;
  String lastSearch = "";

  final LinearLayout[] tabs = new LinearLayout[3];
  final long[] built = new long[3];
  final SharedPreferences.OnSharedPreferenceChangeListener invalidate =
      (prefs, key) -> {
        this.revision++;
        Arrays.fill(tabs, null);
      };
  TextView preferences;
  final java.util.concurrent.ExecutorService mailWorker =
      java.util.concurrent.Executors.newSingleThreadExecutor();
  java.util.concurrent.Future<?> loading;
  int request;
  boolean reading;
  long revision;
  boolean guardAtBuild;

  @Override
  public void onDestroy() {
    request++;
    mailWorker.shutdownNow();
    p.unregisterOnSharedPreferenceChangeListener(invalidate);
    super.onDestroy();
  }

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
    if (Build.VERSION.SDK_INT >= 29)
      t.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_SIMPLE);
    t.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);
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
    t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
    boolean primary =
        s.startsWith("+ ")
            || s.startsWith("Add ")
            || s.equals("Save")
            || s.equals("Connect Google")
            || s.equals("Import timetable")
            || s.equals("Remind me");
    if (l != nav) {
      GradientDrawable shape = new GradientDrawable();
      shape.setCornerRadius(dp(14));
      shape.setColor(primary ? 0xffc4aeff : 0x16c2b1ff);
      t.setBackground(
          new android.graphics.drawable.RippleDrawable(
              android.content.res.ColorStateList.valueOf(0x55ffffff), shape, null));
      if (primary) t.setTextColor(0xff231933);
    }
    t.setOnClickListener(v -> r.run());
    if (l.getOrientation() == LinearLayout.HORIZONTAL) weight(t);
    else t.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
    var lp = (LinearLayout.LayoutParams) t.getLayoutParams();
    lp.setMargins(dp(3), dp(4), dp(3), dp(4));
  }

  LinearLayout row(LinearLayout l) {
    LinearLayout a = box(true);
    l.addView(a);
    return a;
  }

  LinearLayout card(String title, String body) {
    return card(page, title, body);
  }

  LinearLayout card(LinearLayout parent, String title, String body) {
    LinearLayout c = box(false);
    paint(c, panel, 19);

    c.setPadding(dp(12), dp(9), dp(12), dp(9));
    var lp = new LinearLayout.LayoutParams(-1, -2);
    lp.bottomMargin = dp(12);
    parent.addView(c, lp);
    label(c, title, 18, ink);
    if (!body.isEmpty()) label(c, body, 14, soft);
    return c;
  }

  void feature(LinearLayout box, int type) {
    int[] colors =
        type == 0
            ? new int[] {0xff392961, 0xff27223e}
            : type == 1 ? new int[] {0xff173e45, 0xff1a2938} : new int[] {0xff253660, 0xff20233c};
    GradientDrawable shape = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
    shape.setCornerRadius(dp(24));
    box.setBackground(shape);
    box.setPadding(dp(15), dp(14), dp(15), dp(13));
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
    Forms.open(this, title, names, defaults, save);
  }

  int number(String s, int low, int high) {
    int n = Integer.parseInt(s);
    if (n < low || n > high) throw new IllegalArgumentException();
    return n;
  }

  // Keep display lists available when a tab leaves the viewport. The host
  // clips the translated pane and Android hit testing follows its transform.
  static void present(ViewGroup pane, boolean active) {
    if (!active) pane.clearFocus();
    pane.setImportantForAccessibility(
        active
            ? View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
            : View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
    pane.setDescendantFocusability(
        active ? ViewGroup.FOCUS_AFTER_DESCENDANTS : ViewGroup.FOCUS_BLOCK_DESCENDANTS);
    pane.setFocusable(active);
    pane.setTranslationX(active ? 0 : pane.getWidth());
  }

  void topOfPage() {
    if (scroll == timetable) {
      if (timetable.getFirstVisiblePosition() != 0
          || timetable.getChildCount() > 0 && timetable.getChildAt(0).getTop() != 0)
        timetable.setSelection(0);
    } else scroll.scrollTo(0, 0);
  }

  void show(int i) {
    if (i == 3 && tab != 3) previous = tab;
    section = 0;
    tab = i;
    returningToTop = true;
    drawTab(true);
    returningToTop = false;
    topOfPage();
  }

  void refresh() {
    Alerts.plan(this);
    render();
  }

  public void onCreate(Bundle b) {
    super.onCreate(b);
    init(this);
    p.registerOnSharedPreferenceChangeListener(invalidate);
    if (get("begin").isEmpty()) {
      put("begin", today());
      put("end", today().plusDays(120));
    }
    LinearLayout root = box(false);
    getWindow().setBackgroundDrawable(null);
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
    label(top, "Arc", 23, ink);
    weight(label(top, "", 12, soft));
    btn(top, "Settings", () -> show(tab == 3 ? previous : 3));
    preferences = (TextView) top.getChildAt(3);
    preferences.setLayoutParams(new LinearLayout.LayoutParams(dp(96), -2));
    FrameLayout host = new FrameLayout(this);
    root.addView(host, new LinearLayout.LayoutParams(-1, 0, 1));
    for (int i = 0; i < panes.length; i++) {
      LinearLayout content = box(false);
      pages[i] = content;
      content.setPadding(dp(18), 0, dp(18), i == 1 ? 0 : dp(20));
      ViewGroup pane;
      if (i == 1) {
        timetable = new ListView(this);
        timetable.setDivider(null);
        timetable.setSelector(new android.graphics.drawable.ColorDrawable(0));
        timetable.setItemsCanFocus(true);
        timetable.setSmoothScrollbarEnabled(false);
        pane = timetable;
      } else {
        ScrollView single = new ScrollView(this);
        single.addView(content);
        pane = single;
      }
      pane.setVerticalFadingEdgeEnabled(false);
      present(pane, false);
      pane.addOnLayoutChangeListener(
          (v, l, t, r, bottom, ol, ot, or, ob) -> {
            if (v != scroll) v.setTranslationX(r - l);
          });
      host.addView(pane);
      panes[i] = pane;
    }
    nav = row(root);
    nav.setBackgroundColor(0xff191822);
    nav.setPadding(dp(8), dp(4), dp(8), dp(4));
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
    if (isDestroyed() || isFinishing()) return;
    Arrays.fill(tabs, null);
    drawTab(false);
  }

  void drawTab(boolean navigate) {
    request++;
    if (loading != null) loading.cancel(true);
    reading = false;
    long minute = now() / 60000;
    if (!lastSearch.equals(query)) {
      tabs[0] = null;
      mailOffset = 0;
      lastSearch = query;
    }
    if (guardAtBuild != Guard.live) {
      Arrays.fill(tabs, null);
      guardAtBuild = Guard.live;
    }

    boolean reuse =
        navigate
            && tab < 3
            && tabs[tab] != null
            && built[tab] == minute
            && (tab != 2 || now() < focusDeadline);
    ViewGroup target = panes[tab];
    if (scroll != target) {
      if (scroll != null) present(scroll, false);
      scroll = target;
      present(scroll, true);
      page = pages[tab];
    }
    if (!reuse) page.removeAllViews();
    String menu = tab == 3 ? "Close" : "Settings";
    if (!menu.contentEquals(preferences.getText())) preferences.setText(menu);
    String[] titles = {"Assistant", "Schedule", "Focus", "Settings"};
    for (int i = 0; i < 3; i++) {
      int j = i;
      if (nav.getChildCount() <= i) {
        btn(nav, titles[i], () -> show(j));
        TextView t = (TextView) nav.getChildAt(i);
        t.setCompoundDrawablesWithIntrinsicBounds(
            0, new int[] {R.drawable.inbox, R.drawable.calendar, R.drawable.focus}[i], 0, 0);
        t.setCompoundDrawablePadding(dp(3));
        t.setPadding(0, dp(6), 0, dp(6));
        t.setTextSize(13);
        GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(dp(24));
        pill.setColor(
            new android.content.res.ColorStateList(
                new int[][] {{android.R.attr.state_selected}, {}},
                new int[] {0xff302647, 0x00000000}));
        t.setBackground(pill);
        t.setTextColor(
            new android.content.res.ColorStateList(
                new int[][] {{android.R.attr.state_selected}, {}}, new int[] {purple, soft}));
      }
      nav.getChildAt(i).setSelected(i == tab);
    }
    if (reuse) {
      if (tab == 2 && ticker != null) ticker.run();
      return;
    }
    indexed(this::content);
    if (tab < 3 && !reading) {
      tabs[tab] = page;
      built[tab] = minute;
    }
  }

  void content() {
    if (tab != 3)
      label(
          page,
          today()
              .format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.US))
              .toUpperCase(Locale.US),
          12,
          0xff93dccc);
    label(page, new String[] {"Your day", "Schedule", "Focus", "Settings"}[tab], 30, ink);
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
    List<String> missing = new ArrayList<>();
    LocalDate date = today();
    for (String k : classes(date)) {
      String[] f = fields(k);
      if (ms(today(), f[2]) <= now() && get("att/" + k + "/" + today()).isEmpty()) missing.add(k);
    }
    if (!missing.isEmpty())
      btn(
          page,
          "Record attendance · " + missing.size() + " left",
          () -> {
            String[] labels = new String[missing.size()];
            for (int n = 0; n < labels.length; n++) {
              String[] f = fields(missing.get(n));
              labels[n] = time(f[1]) + "   " + f[3];
            }
            new AlertDialog.Builder(this)
                .setTitle("Which class?")
                .setItems(labels, (dlg, n) -> mark(missing.get(n), date))
                .show();
          });
    List<String> pending = tasks();
    if (pending.size() > 1) {
      long prev = 0;
      for (String key : pending) {
        long due = Long.parseLong(fields(key)[0]);
        if (due > now() && prev > now() && due - prev <= 3600000) {
          label(page, "Two deadlines within an hour · " + stamp(due), 14, purple);
          break;
        }
        prev = due;
      }
    }
    var hero =
        card(
            "Up next",
            pending.isEmpty() && keys(term()).isEmpty()
                ? "Add a deadline or import your timetable to see what’s coming up."
                : brief());
    feature(hero, 0);
    if (!get("credential").isEmpty()) {
      var ai = row(hero);
      btn(ai, "Ask Gemini", () -> Gemini.ask(this, ""));
      btn(
          ai,
          "Summarize today",
          () -> Gemini.chat(this, "Summarize today with deadlines and changes.", "", true));
    } else btn(hero, "Ask Arc about my day", this::ask);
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
    for (String k : pending) {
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
                : get("account") + "\n" + get("sync"));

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
    inboxTop = mail;
    loadMessages(mail, false);
  }

  void loadMessages(LinearLayout mail, boolean paging) {
    tabs[0] = null;
    long version = revision;
    String search = query;
    int offset = mailOffset, token = request;
    boolean connected = !get("account").isEmpty();
    int y = returningToTop ? 0 : scroll.getScrollY();

    if (!paging) label(page, "Loading messages…", 14, soft);
    reading = true;
    loading =
        mailWorker.submit(
            () -> {
              List<String> mails = keys("mail/");
              Inbox inbox = new Inbox(mails, Data::get, k -> yes("hide" + k), search, offset);
              String digest = connected ? Mail.digest() : "";
              List<Notice> notices = new ArrayList<>();
              for (String k : inbox.page()) {
                if (Thread.currentThread().isInterrupted()) return;
                String raw = get(k);
                if (!raw.isEmpty()) notices.add(new Notice(k, raw));
              }
              handler.post(
                  () -> {
                    if (token != request || isDestroyed() || tab != 0) return;
                    reading = false;
                    int start = page.indexOfChild(mail) + 1;
                    page.removeViews(start, page.getChildCount() - start);
                    if (connected && !paging) label(mail, digest, 14, soft);
                    displayInbox(mails, inbox, notices);
                    if (version == revision) tabs[0] = page;
                    built[0] = now() / 60000;
                    if (paging || y > 0)
                      scroll.post(
                          () -> {
                            if (token == request) scroll.scrollTo(0, paging ? mail.getTop() : y);
                          });
                  });
            });
  }

  boolean returningToTop;
  LinearLayout inboxTop;

  static final class Notice {
    final String key, sender, body, due;
    final String[] parts;

    Notice(String key, String raw) {
      this.key = key;
      parts = raw.split("\\|", -1);
      sender = Preview.sender(parts[3]);
      body = Preview.body(parts[4]);
      due =
          Mail.due(
              parts[2] + " " + parts[4],
              Instant.ofEpochMilli(Long.parseLong(parts[0]))
                  .atZone(ZoneId.systemDefault())
                  .toLocalDate());
    }
  }

  void displayInbox(List<String> mails, Inbox inbox, List<Notice> notices) {
    boolean hasTasks = !tasks().isEmpty();
    if (notices.isEmpty() && !query.isEmpty()) label(page, "No matching messages", 14, soft);
    mailOffset = inbox.offset;
    if (inbox.hidden)
      btn(
          page,
          "Restore hidden messages",
          () -> {
            var editor = p.edit();
            for (String k : mails) editor.remove("hide" + k);
            editor.apply();
            render();
          });
    if (inbox.messages.size() > Inbox.SIZE) mailControls(inbox);
    for (Notice notice : notices) {
      String k = notice.key;
      String[] f = notice.parts;
      String sender = notice.sender;
      var c = card(f[2], "");
      label(
          c,
          (sender.isEmpty() ? "" : sender + " · ") + stamp(Long.parseLong(f[0])),
          13,
          0xff92d8c8);
      label(c, notice.body, 15, soft);
      c.setOnClickListener(v -> Extras.notice(this, k));
      String due = notice.due;
      String tk = "task/" + k;
      Extras.actions(this, c, k, f, due, hasTasks);
      if (!due.isEmpty())
        label(
            c,
            "Check deadline · "
                + stamp(ms(LocalDate.parse(due.substring(0, 10)), due.substring(11))),
            14,
            purple);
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
    if (inbox.messages.size() > Inbox.SIZE) mailControls(inbox);
    card("Weekly review", weekly());
  }

  void mailControls(Inbox inbox) {
    var controls = row(page);
    if (inbox.offset > 0) btn(controls, "Newer", () -> browse(inbox.offset - Inbox.SIZE));
    TextView count =
        label(
            controls,
            (inbox.offset + 1)
                + "–"
                + (inbox.offset + inbox.page().size())
                + " of "
                + inbox.messages.size(),
            13,
            soft);
    count.setGravity(Gravity.CENTER);
    weight(count);
    if (inbox.older()) btn(controls, "Older", () -> browse(inbox.offset + Inbox.SIZE));
  }

  void browse(int offset) {
    mailOffset = offset;
    if (loading != null) loading.cancel(true);
    request++;
    loadMessages(inboxTop, true);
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

  static String[] courseLabels() {
    return new String[] {
      "Mon–Sun or YYYY-MM-DD",
      "Start",
      "End",
      "Course / section",
      "Room",
      "Every week 0 · Odd 1 · Even 2"
    };
  }

  void course(String k, String initial) {
    form(
        "Class",
        courseLabels(),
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
              drawTab(false);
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
    feature(top, 1);
    var r = row(top);
    btn(
        r,
        yes("sleep" + today().plusDays(1)) ? "Restore tomorrow" : "Skip tomorrow",
        () -> toggle("sleep" + today().plusDays(1)));
    btn(r, "Import timetable", () -> launchImport());
    var controls = row(page);
    btn(
        controls,
        "‹",
        () -> {
          shift -= week ? 7 : 1;
          drawTab(false);
        });
    btn(
        controls,
        "Today",
        () -> {
          shift = 0;
          week = false;
          drawTab(false);
        });
    btn(
        controls,
        week ? "Day" : "Week",
        () -> {
          week = !week;
          drawTab(false);
        });
    btn(
        controls,
        "›",
        () -> {
          shift += week ? 7 : 1;
          drawTab(false);
        });
    // These controls replace their own views immediately. Use a pressed
    // color instead of starting a ripple that outlives its target.
    for (int i = 0; i < controls.getChildCount(); i++) {
      GradientDrawable button = new GradientDrawable();
      button.setCornerRadius(dp(14));
      button.setColor(
          new android.content.res.ColorStateList(
              new int[][] {{android.R.attr.state_pressed}, {}},
              new int[] {0x55c2b1ff, 0x16c2b1ff}));
      controls.getChildAt(i).setBackground(button);
    }
    label(page, "Tap a class to edit it or mark attendance.", 13, soft);
    LocalDate first = today().plusDays(shift);
    if (week) first = first.with(DayOfWeek.MONDAY);
    List<String> courses = keys(term());
    // The adapter retains only the header, at most seven days and the summary.
    LocalDate start = first;
    int days = week ? 7 : 1;
    LinearLayout[] sections = new LinearLayout[days + 2];
    sections[0] = page;
    int old = timetable.getFirstVisiblePosition();
    int y = timetable.getChildCount() > 0 ? timetable.getChildAt(0).getTop() : 0;
    timetable.setAdapter(
        new BaseAdapter() {
          public int getCount() {
            return sections.length;
          }

          public Object getItem(int position) {
            return position;
          }

          public long getItemId(int position) {
            return position;
          }

          public boolean areAllItemsEnabled() {
            return false;
          }

          public boolean isEnabled(int position) {
            return false;
          }

          public int getItemViewType(int position) {
            return IGNORE_ITEM_VIEW_TYPE;
          }

          public View getView(int position, View convertView, ViewGroup parent) {
            if (sections[position] == null) {
              LinearLayout group = box(false);
              group.setPadding(dp(18), 0, dp(18), position > days ? dp(20) : 0);
              if (position > days) attendance(group, courses);
              else renderDay(group, start.plusDays(position - 1), courses);
              sections[position] = group;
            }
            return sections[position];
          }
        });
    if (!returningToTop && old < sections.length) timetable.setSelectionFromTop(old, y);
  }

  void renderDay(LinearLayout page, LocalDate d, List<String> courses) {
    var head = row(page);
    weight(label(head, day(d), 16, purple));
    btn(head, yes("off" + d) ? "Restore" : "Holiday", () -> toggle("off" + d));
    var list = classes(d, courses);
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
      int accent =
          new int[] {0xff91dbca, 0xffc5adff, 0xfff8bf87, 0xff98c7ff}
              [Math.floorMod(f[3].hashCode(), 4)];
      String status =
          (start <= now() && end > now() ? "   •   Now" : "")
              + (att.isEmpty() ? "" : "   •   " + (att.equals("P") ? "Present" : "Absent"));
      LinearLayout item = box(false);
      paint(item, panel, 17);

      item.setPadding(dp(12), dp(6), dp(12), dp(8));
      var lp = new LinearLayout.LayoutParams(-1, -2);
      lp.bottomMargin = dp(9);
      page.addView(item, lp);
      label(item, time(f[1]) + "  –  " + time(f[2]) + status, 14, accent)
          .setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
      label(item, f[3] + (week && !f[4].isEmpty() ? "   ·   " + f[4] : ""), week ? 15 : 18, ink);
      if (!week && !f[4].isEmpty()) label(item, f[4], 14, soft);
      Runnable options =
          () ->
              new AlertDialog.Builder(this)
                  .setTitle(f[3])
                  .setItems(
                      new String[] {
                        "Mark attendance",
                        "Edit class",
                        "Skip this class on " + day(d),
                        "Reminders & remove class"
                      },
                      (dialog, which) -> {
                        switch (which) {
                          case 0:
                            mark(k, d);
                            break;
                          case 1:
                            course(k, get(k));
                            break;
                          case 2:
                            toggle("skip" + d + k);
                            break;
                          case 3:
                            Extras.options(this, k);
                        }
                      })
                  .show();
      item.setOnClickListener(v -> options.run());
    }
    for (String k : courses)
      if (yes("skip" + d + k)) btn(page, "Restore " + fields(k)[3], () -> toggle("skip" + d + k));
    btn(
        page,
        "+ Add class",
        () ->
            course(
                term() + id(),
                d.getDayOfWeek().getDisplayName(java.time.format.TextStyle.SHORT, Locale.US)
                    + "|09:00|10:00|||0"));
  }

  void attendance(LinearLayout page, List<String> courses) {
    label(page, "Attendance · " + num("target", 75) + "% goal", 20, ink);
    Map<String, int[]> totals = new TreeMap<>();
    Map<String, int[]> counters = new HashMap<>();
    for (String k : courses) {
      String name = fields(k)[3];
      int[] a = totals.computeIfAbsent(name, n -> new int[2]);
      counters.put("att/" + k, a);
    }
    for (String entry : keys("att/" + term())) {
      int[] a = counters.get(entry.substring(0, entry.lastIndexOf('/')));
      if (a == null) continue;
      a[1]++;
      if (get(entry).equals("P")) a[0]++;
    }
    totals.forEach(
        (name, a) -> {
          int n = Rules.attendance(a[0], a[1], (int) num("target", 75));
          card(
              page,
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

  long focusDeadline;
  Runnable ticker;

  void focus() {
    ticker = null;
    focusDeadline = now() + 30000;
    if (num("until", 0) > 0 && num("until", 0) <= now()) finishStudy();
    btn(
        page,
        get("routine").isEmpty()
            ? "Schedule daily study"
            : "Daily study · " + time(get("routine")) + " · " + num("duration", 60) + " min",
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
    feature(c, 2);
    if (active) {
      TextView countdown = label(c, "", 26, purple);
      focusDeadline = Math.min(focusDeadline, num("until", 0));
      ticker =
          new Runnable() {
            public void run() {
              countdown.removeCallbacks(this);
              if (tab != 2 || ticker != this || !countdown.isAttachedToWindow()) return;
              long secs = (num("until", 0) - now() + 999) / 1000;
              if (secs <= 0) {
                render();
                return;
              }
              countdown.setText(String.format(Locale.ROOT, "%02d:%02d", secs / 60, secs % 60));
              countdown.postDelayed(this, 1000);
            }
          };
      countdown.post(ticker);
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
                    : "Blocking is off. Allow Arc to stop distracting apps.")
                + "\n"
                + (access()
                    ? "Usage access active"
                    : "Allow usage access to measure daily limits."));
    btn(
        h,
        "Set up app blocking",
        () -> {
          previous = tab;
          tab = 3;
          settingsSection(3);
        });
    Map<String, Long> usage = access() ? Guard.usage(this) : Collections.emptyMap();
    long total = usage.values().stream().mapToLong(Long::longValue).sum() / 60000;
    label(page, "Daily limits   ·   " + total + "m today", 18, ink);
    btn(page, "+ Choose apps & set limits", this::choose);
    for (String key : keys("name/")) {
      String app = key.substring(5);
      long limit = num("limit/" + app, 0), used = usage.getOrDefault(app, 0L) / 60000;
      if (limit == 0 && !yes("allow/" + app)) continue;
      String free = "free/" + today() + app;
      long expiry = num("expire/" + today() + app, 0);
      if (expiry > now()) focusDeadline = Math.min(focusDeadline, expiry);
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
          "Daily minutes · 0 for no limit",
          "Extra minutes after warning",
          "Allowed in study · 1 yes / 0 no"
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
              answer.append(time(f[1]) + "  " + f[3] + " · " + f[4] + "\n");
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
                answer.append(
                    f[2] + " · " + Preview.sender(f[3]) + "\n" + Preview.body(f[4]) + "\n\n");
              }
          }
          new AlertDialog.Builder(this)
              .setTitle("Arc")
              .setMessage(answer.length() == 0 ? "No matching local records." : answer.toString())
              .setPositiveButton("Close", null)
              .show();
        });
  }

  void settingsSection(int i) {
    section = i;
    render();
    topOfPage();
  }

  @Override
  public void onBackPressed() {
    if (tab == 3 && section != 0) settingsSection(0);
    else if (tab == 3) show(previous);
    else if (tab != 0) show(0);
    else super.onBackPressed();
  }

  void settings() {
    String[] topics = {
      "", "Clock & reminders", "Semester & attendance", "Study protection", "Inbox & Gemini"
    };
    if (section == 0) {
      String[] hints = {
        "",
        "Choose AM/PM or 24-hour time. Set alarms, class alerts and daily summaries.",
        "Set term dates, skip holidays and view past courses.",
        "Let Arc measure app time and block distractions while you study.",
        "Manage your saved mail and optional AI features."
      };
      for (int i = 1; i <= 4; i++) {
        int index = i;
        var item = card(topics[i], hints[i]);
        ((TextView) item.getChildAt(0)).setText(topics[i] + "    ›");
        ((TextView) item.getChildAt(0)).setTextColor(purple);
        item.setOnClickListener(v -> settingsSection(index));
      }
      return;
    }
    btn(page, "‹  All settings", () -> settingsSection(0));
    label(page, topics[section], 22, ink);
    if (section == 1) {
      var clock =
          card("Time format", yes("24h") ? "24-hour clock · 14:30" : "12-hour clock · 2:30 PM");
      btn(clock, yes("24h") ? "Use AM / PM" : "Use 24-hour time", () -> toggle("24h"));
      var c =
          card(
              "Alarm permissions",
              "Allow notifications so you can hear reminders. Allow alarms to wake you on time,"
                  + " even when the screen is locked.");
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
      var a =
          card(
              "Before class",
              "The first class sets your wake-up alarm. Later classes get a reminder "
                  + num("lead", 20)
                  + " minutes before, repeated every "
                  + num("interval", 5)
                  + " min");
      btn(
          a,
          "Change reminders & daily summaries",
          () ->
              form(
                  "Timing",
                  new String[] {
                    "Wake me up this many minutes before class",
                    "First reminder · minutes before class",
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
                    int o = number(x[0], 0, 720),
                        l = number(x[1], 1, 180),
                        s = number(x[2], 1, 180);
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
      btn(
          a,
          yes("gradual")
              ? "Use the same priority each time"
              : "Make alerts stronger as class approaches",
          () -> toggle("gradual"));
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
      return;
    }
    if (section == 2) {
      var s = card("Semester", day(date("begin", 0)) + " – " + day(date("end", 120)));
      btn(s, "View past semesters", () -> Extras.history(this));
      btn(
          s,
          "Dates and attendance goal",
          () ->
              form(
                  "Semester",
                  new String[] {"Start · YYYY-MM-DD", "End · YYYY-MM-DD", "Attendance %"},
                  new String[] {
                    "" + date("begin", 0), "" + date("end", 120), "" + num("target", 75)
                  },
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
                  "Archive the current classes and attendance locally? Tasks and focus rules"
                      + " remain.",
                  () -> {
                    put("archive/" + id(), get("term") + "|" + get("begin") + "|" + get("end"));
                    put("term", id());
                    put("begin", today());
                    put("end", today().plusDays(120));
                  }));
      return;
    }
    if (section == 3) {
      var usage =
          card(
              "Track app time",
              "Turn on Usage access for Arc so it knows when you hit a daily limit.");
      btn(
          usage,
          access() ? "Usage access is on" : "Allow usage access",
          () -> launch(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
      var block =
          card(
              "Block distractions",
              "Open Accessibility, choose Arc focus protection and switch it on. Arc checks which"
                  + " app is open without reading your screen.");
      btn(
          block,
          Guard.live ? "Protection is on" : "Open Accessibility",
          () -> launch(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
      return;
    }
    var cloud =
        card(
            "Gemini · optional",
            get("credential").isEmpty()
                ? "Your inbox and timetable work without a key. Add one for AI summaries and"
                    + " follow-up questions."
                : "Your key is saved on this phone. Review each message before sending.");
    btn(cloud, "Set up Gemini", () -> Gemini.setup(this));
    btn(
        page,
        "How long to keep mail on this phone",
        () ->
            form(
                "Saved messages",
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
    btn(page, "Back to Assistant", () -> show(0));
  }
}
