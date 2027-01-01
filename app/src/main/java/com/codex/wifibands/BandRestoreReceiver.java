package com.codex.wifibands;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.wifi.WifiManager;

public final class BandRestoreReceiver extends BroadcastReceiver {
  @Override
  public void onReceive(final Context context, Intent intent) {
    final int mode = RootWifiController.savedMode(context);
    if (mode == RootWifiController.AUTO)
      return;

    String action = intent.getAction();
    final long delay;
    if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
      delay = 5_000L;
    } else if (WifiManager.WIFI_STATE_CHANGED_ACTION.equals(action)) {
      int state = intent.getIntExtra(WifiManager.EXTRA_WIFI_STATE,
                                     WifiManager.WIFI_STATE_UNKNOWN);
      if (state != WifiManager.WIFI_STATE_ENABLED)
        return;
      delay = 2_000L;
    } else {
      return;
    }

    final PendingResult pending = goAsync();
    new Thread(new Runnable() {
      @Override
      public void run() {
        try {
          Thread.sleep(delay);
          if (RootWifiController.savedMode(context) == mode &&
              context.getSystemService(WifiManager.class).isWifiEnabled())
            RootWifiController.run(context, mode);
        } catch (InterruptedException ignored) {
          Thread.currentThread().interrupt();
        } finally {
          pending.finish();
        }
      }
    }, "wifi-band-restore").start();
  }
}
