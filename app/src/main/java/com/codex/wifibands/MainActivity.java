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
  String[] hints = {"Let WiFi choose the band", "Faster at close range",
                    "Longer range through walls"};
  String[] themes = {"System", "Light", "Dark"};
  boolean busy, visible;
  int generation, live = -1, frequency;
  boolean reading, again;
  ImageView refreshIcon;
  String error = "";
  void group(View v, int pos, boolean on, int fill, int outer) {
    GradientDrawable g = shape(fill, 0);
    float a = d(on || pos == 0 ? outer : 4), b = d(on || pos == 2 ? outer : 4);
    g.setCornerRadii(outer == 24 ? new float[] {a, a, b, b, b, b, a, a}
                                 : new float[] {a, a, a, a, b, b, b, b});
    v.setBackground(new RippleDrawable(
        android.content.res.ColorStateList.valueOf(0x33447766), g, null));
    v.setSelected(on);
  }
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
    header.addView(txt("WiFi Band", 32, ink, true),
                   new LinearLayout.LayoutParams(0, -2, 1));
    refreshIcon = new ImageView(this);
    refreshIcon.setImageResource(R.drawable.refresh);
    refreshIcon.setScaleType(ImageView.ScaleType.CENTER);
    refreshIcon.setColorFilter(green);
    refreshIcon.setContentDescription("Refresh connection and active band");
    button(refreshIcon, tint, 28);
    refreshIcon.setOnClickListener(v -> {
      if (!busy && !reading) {
        v.setRotation(0);
        v.animate().rotation(360).setDuration(420).start();
        error = "";
        refresh();
      }
    });
    header.addView(refreshIcon, d(48), d(48));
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
        if (getWidth() < d(290) ||
            getResources().getConfiguration().fontScale > 1.25f)
          return;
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
    label = txt("CHECKING WIFI", 12, lime, true);
    label.setLetterSpacing(.1f);
    add(info, label, 0);
    title = txt("—", 42, Color.WHITE, true);
    add(info, title, 12);
    detail = txt("", 15, 0xffd2e9de, false);
    add(info, detail, 12);
    hero.addView(info);
    add(root, hero, 20);
    add(root, txt("Active mode", 22, ink, true), 22);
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
      add(root, row, i == 0 ? 12 : 2);
    }
    notice = txt("", 14, muted, true);
    notice.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    notice.setPadding(d(14), d(12), d(14), d(12));
    add(root, notice, 10);
    add(root, txt("Appearance", 20, ink, true), 22);
    LinearLayout options = box(false);
    for (int i = 0; i < 3; i++) {
      final int k = i;
      boolean on = theme() == i;
      TextView t =
          txt((on ? "✓  " : "") + themes[i], 14, on ? forest : ink, true);
      t.setGravity(17);
      group(t, i, on, on ? lime : card, 24);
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
        p.leftMargin = d(2);
      options.addView(t, p);
    }
    add(root, options, 12);
    setContentView(scroll);
    render();
  }
  void render() {
    int mode = live;
    int saved = savedMode(this);
    boolean mismatch = mode >= 0 && saved != mode;
    boolean conflict = frequency > 0 && ((mode == 1 && frequency < 4900) ||
                                         (mode == 2 && frequency >= 4900));
    boolean warn = mismatch || conflict || !error.isEmpty();
    notice.setBackground(shape(warn ? 0xffffe1ad : card, 16));
    notice.setTextColor(warn ? 0xff482900 : muted);
    String message = "Saved for startup: " + names[saved];
    if (!error.isEmpty())
      message = error + "  " + message;
    else if (mode < 0)
      message = (wifi.isWifiEnabled() ? "Mode unverified. " : "WiFi is off. ") +
                message;
    else if (mismatch)
      message += ". Tap it to restore.";
    else if (conflict)
      message = "Connection differs from active mode. Refresh or reconnect.";
    notice.setText(message);
    for (int i = 0; i < 3; i++) {
      boolean on = i == mode;
      group(rows[i], i, on, on ? tint : card, 28);
      rows[i].setContentDescription(names[i] + ", " + hints[i] +
                                    (on ? ", active" : "") +
                                    (saved == i ? ", saved" : ""));
      if (on && !marks[i].isSelected() && visible && rows[i].isLaidOut()) {
        marks[i].setScaleX(.65f);
        marks[i].setScaleY(.65f);
        marks[i]
            .animate()
            .scaleX(1)
            .scaleY(1)
            .setInterpolator(
                new android.view.animation.OvershootInterpolator(1.5f))
            .setDuration(280)
            .start();
      }
      marks[i].setSelected(on);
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
      notice.setText("Turn WiFi on to change bands.");
      return;
    }
    busy = true;
    generation++;
    error = "";
    live = -1;
    render();
    notice.setText("Applying " + names[mode] + "…");
    new Thread(() -> {
      String result = run(this, mode);
      runOnUiThread(() -> {
        busy = false;
        if (isDestroyed())
          return;
        error = result == null     ? "Change unconfirmed. Check root access."
                : result.isEmpty() ? ""
                                   : "Reconnect WiFi manually.";
        if (result != null)
          show("RECONNECTING", "—", "Checking connection…");
        refresh();
        if (visible && result != null) {
          label.removeCallbacks(update);
          label.postDelayed(update, 1800);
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
    if (reading) {
      again = true;
      return;
    }
    int id = ++generation;
    if (!wifi.isWifiEnabled()) {
      live = -1;
      frequency = 0;
      error = "";
      render();
      show("OFFLINE", "WiFi off", "Turn on WiFi in Settings.");
      return;
    }
    reading = true;
    new Thread(() -> {
      String data = run(this, -1);
      runOnUiThread(() -> {
        reading = false;
        if (id == generation && visible && !busy) {
          live = active(data);
          frequency = 0;
          String ssid = "", state = "";
          int f = 0;
          if (data != null)
            for (String line : data.split("\n")) {
              if (line.startsWith("ssid="))
                ssid = line.substring(5);
              if (line.startsWith("wpa_state="))
                state = line.substring(10);
              if (line.startsWith("freq="))
                try {
                  f = Integer.parseInt(line.substring(5));
                } catch (NumberFormatException ignored) {
                }
            }
          if (state.isEmpty()) {
            WifiInfo w = wifi.getConnectionInfo();
            if (w != null &&
                w.getSupplicantState() == SupplicantState.COMPLETED) {
              f = w.getFrequency();
              state = "COMPLETED";
            }
          }
          if (!wifi.isWifiEnabled()) {
            live = -1;
            show("OFFLINE", "WiFi off", "Turn on WiFi in Settings.");
          } else if (f > 0 && state.equals("COMPLETED")) {
            frequency = f;
            connected(f, ssid);
          } else if (state.isEmpty())
            show("UNAVAILABLE", "—", "Check root access and refresh.");
          else
            show("DISCONNECTED", "Offline", "Waiting for a WiFi network.");
          render();
        }
        if (again) {
          again = false;
          refresh();
        }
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
    live = -1;
    frequency = 0;
    render();
    show("CHECKING WIFI", "—", "Reading active mode…");
    IntentFilter filter =
        new IntentFilter(WifiManager.NETWORK_STATE_CHANGED_ACTION);
    filter.addAction(WifiManager.WIFI_STATE_CHANGED_ACTION);
    filter.addAction(getPackageName() + ".RESTORED");
    if (Build.VERSION.SDK_INT >= 33)
      registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
    else
      registerReceiver(receiver, filter);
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
