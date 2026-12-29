package in.arc.study;

import static in.arc.study.Data.*;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import com.google.android.gms.auth.GoogleAuthUtil;
import com.google.android.gms.auth.api.signin.*;
import com.google.android.gms.common.api.Scope;
import java.time.*;
import java.time.temporal.*;
import java.util.*;
import java.util.regex.*;
import org.json.*;

class Mail {
  static final String scope = "https://www.googleapis.com/auth/gmail.readonly";

  static GoogleSignInClient client(Context c) {
    return GoogleSignIn.getClient(
        c,
        new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(new Scope(scope))
            .build());
  }

  static JSONObject read(String path, String token) throws Exception {
    var con =
        (java.net.HttpURLConnection)
            new java.net.URL("https://gmail.googleapis.com/gmail/v1/users/me/" + path)
                .openConnection();
    con.setConnectTimeout(12000);
    con.setReadTimeout(12000);
    con.setInstanceFollowRedirects(false);
    con.setRequestProperty("Authorization", "Bearer " + token);
    try (var r = new java.io.BufferedReader(new java.io.InputStreamReader(con.getInputStream()))) {
      return new JSONObject(r.lines().collect(java.util.stream.Collectors.joining()));
    } finally {
      con.disconnect();
    }
  }

  static String clean(String s) {
    return s.replace('|', ' ').replaceAll("\\s+", " ").trim();
  }

  static String category(String s) {
    s = s.toLowerCase(Locale.ROOT);
    if (s.matches(".*(cancel|reschedul|venue change|postpon).*")) return "Schedule change";
    if (s.matches(
        "(?s).*\\b(quiz(?:zes)?|exam(?:ination)?s?|midsems?|compre(?:hensive)?s?|vivas?)\\b.*"))
      return "Exam";
    if (s.matches(".*(submit|deadline|due |assignment|registration|report|lab record).*"))
      return "Action";
    if (s.matches(".*(internship|opportunit|scholarship|workshop).*")) return "Opportunity";
    return "Other";
  }

  static String due(String s, LocalDate received) {
    Matcher m =
        Pattern.compile(
                "(?i)\\b(tomorrow|today|20\\d\\d-\\d\\d-\\d\\d)(?: at| by|,)?"
                    + " (\\d{1,2}):(\\d\\d)\\s*(am|pm)?\\b")
            .matcher(s);
    if (!m.find()) return Dates.named(s, received);
    try {
      LocalDate d =
          m.group(1).startsWith("20")
              ? LocalDate.parse(m.group(1))
              : received.plusDays(m.group(1).equalsIgnoreCase("today") ? 0 : 1);
      int h = Integer.parseInt(m.group(2));
      if (m.group(4) != null && (h < 1 || h > 12)) return "";
      if (m.group(4) != null) h = h % 12 + (m.group(4).equalsIgnoreCase("pm") ? 12 : 0);
      String result =
          d
              + " "
              + LocalTime.of(h, Integer.parseInt(m.group(3)))
                  .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
      return m.find() ? "" : result;
    } catch (Exception e) {
      return "";
    }
  }

  static synchronized void fetch(Context c) throws Exception {
    init(c);
    var account = GoogleSignIn.getLastSignedInAccount(c);
    String email = get("account");
    if (account == null || email.isEmpty() || !email.equals(account.getEmail()))
      throw new Exception();
    String token = GoogleAuthUtil.getToken(c, account.getAccount(), "oauth2:" + scope);
    JSONArray list =
        read("messages?maxResults=50&q=in%3Ainbox%20newer_than%3A7d", token)
            .optJSONArray("messages");
    for (String k : keys("mail/"))
      if (!k.startsWith("mail/local")
          && Inbox.timestamp(get(k)) < now() - num("retain", 30) * 86400000L) {
        put(k, "");
        put("attachment" + k, "");
      }
    int alerts = 0;
    for (int j = 0; list != null && j < list.length(); j++) {
      String id = list.getJSONObject(j).getString("id"), key = "mail/" + id;
      if (!get(key).isEmpty()) continue;
      JSONObject obj = read("messages/" + id + "?format=full", token);
      JSONArray headers = obj.getJSONObject("payload").getJSONArray("headers");
      String subject = "", from = "";
      for (int z = 0; z < headers.length(); z++) {
        JSONObject h = headers.getJSONObject(z);
        if (h.getString("name").equalsIgnoreCase("subject")) subject = clean(h.getString("value"));
        else if (h.getString("name").equalsIgnoreCase("from")) from = clean(h.getString("value"));
      }
      StringBuilder file = new StringBuilder();
      String snippet = Attachments.body(obj.getJSONObject("payload"), file);
      if (snippet.isEmpty()) snippet = clean(obj.optString("snippet"));
      if (subject.isEmpty()) subject = "Untitled notice";
      if (subject.length() > 400) subject = subject.substring(0, 400);
      if (snippet.length() > 4000) snippet = snippet.substring(0, 4000);
      String cat = category(subject + " " + snippet);
      if (!get("account").equals(email)) return;
      put("attachment" + key, file.toString());
      put(
          key,
          obj.getLong("internalDate") + "|" + cat + "|" + subject + "|" + from + "|" + snippet);
      if (!cat.equals("Other")) alerts++;
    }
    if (alerts > 0) Alerts.note(c, "Academic inbox", alerts + " new messages to review");
    put("sync", stamp(now()));
  }

  static String digest() {
    int all = 0, important = 0;
    StringBuilder s = new StringBuilder();
    long midnight = ms(today(), "00:00");
    for (String k : keys("mail/")) {
      String raw = get(k);
      if (raw.isEmpty() || Inbox.timestamp(raw) < midnight) continue;
      int category = raw.indexOf('|') + 1, subject = raw.indexOf('|', category) + 1;
      all++;
      if (!raw.startsWith("Other|", category) && important++ < 4)
        s.append("\n• ").append(raw, subject, raw.indexOf('|', subject));
    }
    return all + " emails today · " + important + " flagged" + s;
  }
}
