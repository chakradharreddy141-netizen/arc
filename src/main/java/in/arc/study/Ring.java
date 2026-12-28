package in.arc.study;

import static in.arc.study.Data.*;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.temporal.*;
import java.util.*;

public class Ring extends Activity {
  public void onCreate(Bundle b) {
    super.onCreate(b);
    Intent i = getIntent();
    String key = i.getStringExtra("key");
    LinearLayout v = new LinearLayout(this);
    v.setOrientation(1);
    v.setGravity(Gravity.CENTER);
    v.setBackgroundColor(0xff100f17);
    setContentView(v);
    TextView t = new TextView(this);
    t.setText(i.getStringExtra("title") + "\n" + i.getStringExtra("text"));
    t.setTextSize(28);
    v.addView(t);
    for (String a : new String[] {"Dismiss", "Snooze"}) {
      Button x = new Button(this);
      x.setText(a);
      x.setOnClickListener(
          z -> {
            try {
              Alerts.action(this, a.toLowerCase(Locale.ROOT), key).send();
            } catch (Exception ignored) {
            }
            finish();
          });
      v.addView(x);
    }
    new Handler(getMainLooper()).postDelayed(this::finish, 300000);
  }
}
