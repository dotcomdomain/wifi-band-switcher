package com.codex.wifibands;
import static com.codex.wifibands.RootWifiController.*;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.wifi.*;
import android.os.*;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {
  int bg, ink, muted, card, green, tint;
  final int lime = 0xffd6ff87, forest = 0xff103c33;
  TextView title, detail, label, notice;
  LinearLayout[] rows = new LinearLayout[3];
  TextView[] marks = new TextView[3];
  String[] names = {"Automatic", "5 GHz only", "2.4 GHz only"};
  String[] hints = {"Let Wi-Fi choose the band", "Faster at close range",
                    "Longer range through walls"};
  String[] themes = {"System", "Light", "Dark"};
  boolean busy, visible;
  int generation;
  WifiManager wifi;
  int d(int n) {
    return Math.round(n * getResources().getDisplayMetrics().density);
  }
  GradientDrawable shape(int color, int r) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(color);
    g.setCornerRadius(d(r));
    return g;
  }
  LinearLayout box(boolean vertical) {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(vertical ? 1 : 0);
    l.setGravity(Gravity.CENTER_VERTICAL);
    return l;
  }
  void add(LinearLayout parent, View v, int gap) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.topMargin = d(gap);
    parent.addView(v, p);
  }
  TextView txt(String s, int size, int color, boolean bold) {
    TextView t = new TextView(this);
    t.setText(s);
    t.setTextSize(size);
    t.setTextColor(color);
    t.setTypeface(
        Typeface.create(bold ? "sans-serif-medium" : "sans-serif", 0));
    t.setIncludeFontPadding(false);
    t.setGravity(Gravity.CENTER_VERTICAL);
    return t;
  }
  void button(View v, int color, int r) {
    v.setBackground(new RippleDrawable(
        android.content.res.ColorStateList.valueOf(0x25447766), shape(color, r),
        null));
  }
  int theme() {
    return getSharedPreferences("appearance", 0).getInt("theme", 0);
  }
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    boolean dark =
        theme() == 2 ||
        theme() == 0 && (getResources().getConfiguration().uiMode & 48) == 32;
    bg = dark ? 0xff101715 : 0xfff1f5ef;
    ink = dark ? 0xffeef7ef : 0xff142d26;
    muted = dark ? 0xffb3c5bc : 0xff52675e;
    card = dark ? 0xff1e2925 : Color.WHITE;
    green = dark ? lime : 0xff146549;
    tint = dark ? 0xff28493a : 0xffd6f2dd;
    getWindow().setStatusBarColor(bg);
    getWindow().setNavigationBarColor(bg);
    getWindow().getDecorView().setSystemUiVisibility(dark ? 0 : 8208);
    wifi = getApplicationContext().getSystemService(WifiManager.class);
    ScrollView scroll = new ScrollView(this);
    scroll.setBackgroundColor(bg);
    LinearLayout root = box(true);
    root.setPadding(d(20), d(24), d(20), d(24));
    scroll.addView(root);
    LinearLayout header = box(false);
    header.addView(txt("Wi-Fi Band", 30, ink, true),
                   new LinearLayout.LayoutParams(0, -2, 1));
    TextView refresh = txt("↻", 29, green, true);
    refresh.setGravity(17);
    refresh.setContentDescription("Refresh connection");
    button(refresh, tint, 28);
    refresh.setOnClickListener(v -> refresh());
    header.addView(refresh, d(48), d(48));
    add(root, header, 0);
    FrameLayout hero = new FrameLayout(this);
    hero.setBackground(shape(forest, 32));
    hero.setClipToOutline(true);
    hero.addView(new View(this) {
      Paint p = new Paint(1);
      protected void onDraw(Canvas c) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(d(8));
        float x = getWidth() - d(33), y = d(91);
        for (int i = 1; i <= 5; i++) {
          int r = d(22 * i);
          p.setColor(i <= 3 ? lime : 0xff296052);
          c.drawArc(x - r, y - r, x + r, y + r, 194, 81, false, p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(lime);
        c.drawCircle(x, y, d(6), p);
      }
    }, -1, -1);
    LinearLayout info = box(true);
    info.setPadding(d(22), d(24), d(22), d(22));
    label = txt("CHECKING WI-FI", 12, lime, true);
    label.setLetterSpacing(.1f);
    add(info, label, 0);
    title = txt("—", 42, Color.WHITE, true);
    add(info, title, 12);
    detail = txt("", 15, 0xffd2e9de, false);
    add(info, detail, 12);
    hero.addView(info);
    add(root, hero, 20);
    add(root, txt("Band preference", 21, ink, true), 26);
    for (int i = 0; i < 3; i++) {
      final int m = i;
      LinearLayout row = rows[i] = box(false);
      row.setPadding(d(18), d(15), d(18), d(15));
      LinearLayout copy = box(true);
      add(copy, txt(names[i], 18, ink, true), 0);
      add(copy, txt(hints[i], 14, muted, false), 3);
      row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
      TextView mark = marks[i] = txt("", 18, forest, true);
      mark.setGravity(17);
      row.addView(mark, d(28), d(28));
      row.setOnClickListener(v -> select(m));
      add(root, row, i == 0 ? 14 : 5);
    }
    notice = txt("Changing bands briefly reconnects Wi-Fi.", 14, muted, false);
    add(root, notice, 14);
    add(root, txt("Appearance", 19, ink, true), 26);
    LinearLayout options = box(false);
    for (int i = 0; i < 3; i++) {
      final int k = i;
      boolean on = theme() == i;
      TextView t = txt(themes[i], 15, on ? forest : ink, true);
      t.setGravity(17);
      button(t, on ? lime : card, 24);
      t.setSelected(on);
      t.setOnClickListener(v -> {
        if (!busy && theme() != k) {
          getSharedPreferences("appearance", 0)
              .edit()
              .putInt("theme", k)
              .apply();
          recreate();
        }
      });
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, d(48), 1);
      if (i > 0)
        p.leftMargin = d(5);
      options.addView(t, p);
    }
    add(root, options, 12);
    setContentView(scroll);
    render();
  }
  void render() {
    int mode = savedMode(this);
    for (int i = 0; i < 3; i++) {
      boolean on = i == mode;
      button(rows[i], on ? tint : card, 20);
      rows[i].setSelected(on);
      GradientDrawable dot = shape(on ? lime : 0, 20);
      if (!on)
        dot.setStroke(d(2), muted);
      marks[i].setBackground(dot);
      marks[i].setText(on ? "✓" : "");
    }
  }
  void select(int mode) {
    if (busy)
      return;
    if (!wifi.isWifiEnabled()) {
      notice.setText("Turn Wi-Fi on to change bands.");
      return;
    }
    busy = true;
    generation++;
    notice.setText("Applying " + names[mode] + "…");
    new Thread(() -> {
      String result = run(this, mode);
      runOnUiThread(() -> {
        busy = false;
        if (isDestroyed())
          return;
        render();
        notice.setText(
            result == null     ? "Couldn’t switch. Check Wi-Fi and root access."
            : result.isEmpty() ? "Changing bands briefly reconnects Wi-Fi."
                               : "Band saved. Reconnect Wi-Fi manually.");
        if (result != null) {
          show("RECONNECTING", "—", "Checking the new connection…");
          label.postDelayed(this::refresh, 900);
        }
      });
    }).start();
  }
  void show(String l, String t, String s) {
    label.setText(l);
    title.setText(t);
    detail.setText(s);
  }
  void refresh() {
    if (!visible || busy)
      return;
    int id = ++generation;
    if (!wifi.isWifiEnabled()) {
      show("OFFLINE", "Wi-Fi off", "Turn on Wi-Fi in Settings.");
      return;
    }
    WifiInfo w = wifi.getConnectionInfo();
    int f = w.getFrequency();
    if (f > 0 && w.getSupplicantState() == SupplicantState.COMPLETED)
      connected(f, "");
    new Thread(() -> {
      String data = run(this, -1);
      runOnUiThread(() -> {
        if (id != generation || !visible)
          return;
        if (data == null) {
          if (f <= 0)
            show("UNAVAILABLE", "—", "Check root access and refresh.");
          return;
        }
        String ssid = "";
        int freq = 0;
        for (String line : data.split("\n")) {
          if (line.startsWith("ssid="))
            ssid = line.substring(5);
          if (line.startsWith("freq="))
            try {
              freq = Integer.parseInt(line.substring(5));
            } catch (Exception ignored) {
            }
        }
        if (freq > 0 && data.contains("wpa_state=COMPLETED"))
          connected(freq, ssid);
        else
          show("DISCONNECTED", "Offline", "Waiting for a Wi-Fi network.");
      });
    }).start();
  }
  void connected(int f, String s) {
    show("CONNECTED", f >= 4900 ? "5 GHz" : "2.4 GHz",
         (s.isEmpty() ? "" : s + "  ·  ") + f + " MHz");
  }
  final BroadcastReceiver receiver = new BroadcastReceiver() {
    public void onReceive(Context c, Intent i) {
      if (!isInitialStickyBroadcast()) {
        label.removeCallbacks(update);
        label.postDelayed(update, 300);
      }
    }
  };
  final Runnable update = this::refresh;
  protected void onStart() {
    super.onStart();
    visible = true;
    render();
    registerReceiver(
        receiver, new IntentFilter(WifiManager.NETWORK_STATE_CHANGED_ACTION));
    refresh();
  }
  protected void onStop() {
    visible = false;
    generation++;
    label.removeCallbacks(update);
    unregisterReceiver(receiver);
    super.onStop();
  }
}
