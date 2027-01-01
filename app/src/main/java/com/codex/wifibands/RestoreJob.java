package com.codex.wifibands;
import static com.codex.wifibands.RootWifiController.*;

import android.app.job.*;
import android.net.wifi.WifiManager;

public class RestoreJob extends JobService {
  volatile JobParameters current;
  public boolean onStartJob(JobParameters p) {
    current = p;
    new Thread(() -> {
      boolean retry = false;
      synchronized (RootWifiController.class) {
        int mode = savedMode(this);
        if (current == p && mode != AUTO) {
          if (!getSystemService(WifiManager.class).isWifiEnabled())
            retry = true;
          else if (active(run(this, -1)) != mode && current == p)
            retry = run(this, mode) == null;
        }
      }
      boolean failed = retry;
      new android.os.Handler(getMainLooper()).post(() -> {
        if (current != p)
          return;
        current = null;
        jobFinished(p, false);
        int n = p.getExtras().getInt("attempt");
        if (failed && n < 3 && savedMode(this) != AUTO)
          BandRestoreReceiver.schedule(
              this, !getSystemService(WifiManager.class).isWifiEnabled(),
              n + 1);
        sendBroadcast(
            new android.content.Intent(getPackageName() + ".RESTORED")
                .setPackage(getPackageName()));
      });
    }, "restore-band").start();
    return true;
  }
  public boolean onStopJob(JobParameters p) {
    current = null;
    return true;
  }
}
