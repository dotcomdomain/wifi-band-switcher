package com.codex.wifibands;
import static com.codex.wifibands.RootWifiController.*;

import android.app.job.*;
import android.content.*;
import android.net.*;
import android.net.wifi.WifiManager;

public final class BandRestoreReceiver extends BroadcastReceiver {
  public void onReceive(Context c, Intent i) {
    boolean boot = Intent.ACTION_BOOT_COMPLETED.equals(i.getAction());
    if (!boot &&
        (!WifiManager.WIFI_STATE_CHANGED_ACTION.equals(i.getAction()) ||
         i.getIntExtra(WifiManager.EXTRA_WIFI_STATE, -1) !=
             WifiManager.WIFI_STATE_ENABLED))
      return;
    if (savedMode(c) == AUTO)
      return;
    schedule(c, boot && !c.getSystemService(WifiManager.class).isWifiEnabled(),
             0);
  }
  static void schedule(Context c, boolean waitForWifi, int attempt) {
    android.os.PersistableBundle extras = new android.os.PersistableBundle();
    extras.putInt("attempt", attempt);
    JobInfo.Builder b =
        new JobInfo.Builder(31, new ComponentName(c, RestoreJob.class))
            .setExtras(extras)
            .setMinimumLatency(1500L << attempt);
    if (waitForWifi && android.os.Build.VERSION.SDK_INT >= 28)
      b.setRequiredNetwork(
          new NetworkRequest.Builder()
              .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
              .build());
    else
      b.setOverrideDeadline(5000L << attempt);
    c.getSystemService(JobScheduler.class).schedule(b.build());
  }
}
