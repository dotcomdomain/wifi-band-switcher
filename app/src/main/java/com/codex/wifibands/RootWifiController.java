package com.codex.wifibands;
import android.content.Context;
import java.io.*;
final class RootWifiController {
  static final int AUTO = 0;
  static int active(String data) {
    if (data != null)
      for (String line : data.split("\n"))
        if (line.matches("band=[012]"))
          return line.charAt(5) - 48;
    return -1;
  }
  static int savedMode(Context c) {
    return c.getSharedPreferences("band_settings", 0).getInt("mode", 0);
  }
  static void saveMode(Context c, int m) {
    c.getSharedPreferences("band_settings", 0)
        .edit()
        .putInt("mode", m)
        .commit();
  }
  static synchronized String run(Context c, int mode) {
    String bin =
        "'" + c.getApplicationInfo().nativeLibraryDir + "/libradio.so'";
    String policy = "magiskpolicy --live 'allow hal_wifi_supplicant_default "
                    + "magisk unix_dgram_socket sendto' >/dev/null 2>&1; ";
    String command = mode < 0 ? bin + " || { " + policy + bin + "; }"
                              : policy + bin + " " + mode;
    try {
      Process p = new ProcessBuilder("su", "-c", command)
                      .redirectErrorStream(true)
                      .start();
      StringBuilder out = new StringBuilder();
      try (BufferedReader r =
               new BufferedReader(new InputStreamReader(p.getInputStream()))) {
        String line;
        while ((line = r.readLine()) != null)
          out.append(line).append('\n');
      }
      int code = p.waitFor();
      if (mode >= 0 && (code == 0 || code == 6)) {
        saveMode(c, mode);
        return code == 6 ? "Reconnect manually" : "";
      }
      if (mode < 0 && code == 0)
        return out.toString();
    } catch (Exception ignored) {
    }
    return null;
  }
}
