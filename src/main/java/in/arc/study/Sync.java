package in.arc.study;

import static in.arc.study.Data.*;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.temporal.*;
import java.util.*;

public class Sync extends JobService {
  static void schedule(Context c) {
    c.getSystemService(JobScheduler.class)
        .schedule(
            new JobInfo.Builder(12, new ComponentName(c, Sync.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(30 * 60000)
                .setPersisted(true)
                .build());
  }

  public boolean onStartJob(JobParameters args) {
    new Thread(
            () -> {
              try {
                Mail.fetch(this);
              } catch (Exception e) {
                put("sync", "Refresh failed · reconnect Gmail");
              }
              jobFinished(args, false);
            })
        .start();
    return true;
  }

  public boolean onStopJob(JobParameters a) {
    return true;
  }
}
