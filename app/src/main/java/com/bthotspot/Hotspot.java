package com.bthotspot;

import android.app.*;
import android.content.*;
import android.net.ConnectivityManager;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiManager;
import android.os.*;
import android.provider.Settings;
import com.android.dx.stock.ProxyBuilder;
import java.lang.reflect.*;

class Hotspot {
  static void set(Context c, boolean on) {
    try {
      if (Build.VERSION.SDK_INT >= 36) modern(c, on);
      else if (Build.VERSION.SDK_INT >= 26) oreo(c, on);
      else legacy(c, on);
    } catch (Throwable e) { notifyManual(c, on); }
  }

  // Android 5 - 7
  static void legacy(Context c, boolean on) throws Exception {
    WifiManager w = (WifiManager) c.getSystemService(Context.WIFI_SERVICE);
    if (on) w.setWifiEnabled(false);
    Method m = WifiManager.class.getMethod("setWifiApEnabled", WifiConfiguration.class, boolean.class);
    if (!(Boolean) m.invoke(w, null, on)) throw new Exception();
  }

  // Android 8 - 15
  static void oreo(final Context c, final boolean on) throws Exception {
    ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
    if (!on) {
      ConnectivityManager.class.getDeclaredMethod("stopTethering", int.class).invoke(cm, 0);
      return;
    }
    Class<?> cb = Class.forName("android.net.ConnectivityManager$OnStartTetheringCallback");
    Object proxy = ProxyBuilder.forClass(cb).dexCache(c.getCodeCacheDir()).handler(new InvocationHandler() {
      public Object invoke(Object o, Method m, Object[] args) throws Throwable {
        if (m.getName().equals("onTetheringFailed")) notifyManual(c, true);
        return ProxyBuilder.callSuper(o, m, args);
      }
    }).build();
    ConnectivityManager.class.getDeclaredMethod("startTethering", int.class, boolean.class, cb, Handler.class)
        .invoke(cm, 0, false, proxy, new Handler(Looper.getMainLooper()));
  }

  // Android 16+: thử API công khai, nhiều máy sẽ từ chối
  static void modern(final Context c, final boolean on) throws Exception {
    Class<?> tm = Class.forName("android.net.TetheringManager");
    Class<?> req = Class.forName("android.net.TetheringManager$TetheringRequest");
    Class<?> builder = Class.forName("android.net.TetheringManager$TetheringRequest$Builder");
    Class<?> cb = Class.forName("android.net.TetheringManager$" + (on ? "Start" : "Stop") + "TetheringCallback");
    Object b = builder.getConstructor(int.class).newInstance(0);
    Object r = builder.getMethod("build").invoke(b);
    Object proxy = Proxy.newProxyInstance(cb.getClassLoader(), new Class<?>[]{cb}, new InvocationHandler() {
      public Object invoke(Object o, Method m, Object[] args) throws Throwable {
        if (m.getDeclaringClass() == Object.class) return m.invoke(this, args);
        if (m.getName().contains("Failed")) notifyManual(c, on);
        return null;
      }
    });
    tm.getMethod(on ? "startTethering" : "stopTethering", req, java.util.concurrent.Executor.class, cb)
        .invoke(c.getSystemService("tethering"), r, c.getMainExecutor(), proxy);
  }

  static void notifyManual(Context c, boolean on) {
    Intent i = new Intent().setClassName("com.android.settings", "com.android.settings.TetherSettings");
    if (i.resolveActivity(c.getPackageManager()) == null) i = new Intent(Settings.ACTION_WIRELESS_SETTINGS);
    PendingIntent pi = PendingIntent.getActivity(c, 0, i,
        Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
    NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    Notification.Builder b;
    if (Build.VERSION.SDK_INT >= 26) {
      nm.createNotificationChannel(new NotificationChannel("h", "Hotspot", NotificationManager.IMPORTANCE_HIGH));
      b = new Notification.Builder(c, "h");
    } else b = new Notification.Builder(c);
    nm.notify(1, b.setSmallIcon(android.R.drawable.stat_sys_warning)
        .setContentTitle("Hãy " + (on ? "BẬT" : "TẮT") + " điểm phát sóng bằng tay")
        .setContentText("Chạm để mở cài đặt").setContentIntent(pi).setAutoCancel(true).build());
  }
}
