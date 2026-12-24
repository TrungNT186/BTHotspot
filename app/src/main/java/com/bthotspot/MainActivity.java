package com.bthotspot;

import android.Manifest;
import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
  LinearLayout box;

  @Override protected void onCreate(Bundle s) {
    super.onCreate(s);
    box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setPadding(40, 40, 40, 40);
    ScrollView sv = new ScrollView(this);
    sv.addView(box);
    setContentView(sv);
    List<String> need = new ArrayList<>();
    if (Build.VERSION.SDK_INT >= 31) need.add(Manifest.permission.BLUETOOTH_CONNECT);
    if (Build.VERSION.SDK_INT >= 33) need.add(Manifest.permission.POST_NOTIFICATIONS);
    if (!need.isEmpty()) requestPermissions(need.toArray(new String[0]), 1);
  }

  @Override protected void onResume() { super.onResume(); draw(); }

  void draw() {
    box.removeAllViews();
    SharedPreferences p = getSharedPreferences("cfg", 0);
    button("Thiết bị BẬT hotspot khi kết nối:\n" + p.getString("onName", "(chưa chọn)"), v -> pick("on"));
    button("Thiết bị TẮT hotspot khi ngắt:\n" + p.getString("offName", "(chưa chọn)"), v -> pick("off"));
    if (Build.VERSION.SDK_INT >= 23 && !Settings.System.canWrite(this))
      button("Cấp quyền sửa cài đặt hệ thống (bắt buộc)", v -> startActivity(
          new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName()))));
    button("Thử BẬT", v -> Hotspot.set(getApplicationContext(), true));
    button("Thử TẮT", v -> Hotspot.set(getApplicationContext(), false));
  }

  void button(String text, View.OnClickListener l) {
    Button b = new Button(this);
    b.setText(text);
    b.setAllCaps(false);
    b.setOnClickListener(l);
    box.addView(b);
  }

  void pick(String key) {
    try {
      BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
      final List<BluetoothDevice> list = new ArrayList<>(a.getBondedDevices());
      if (list.isEmpty()) {
        Toast.makeText(this, "Hãy bật Bluetooth và ghép đôi thiết bị trước", Toast.LENGTH_LONG).show();
        return;
      }
      String[] names = new String[list.size()];
      for (int n = 0; n < names.length; n++) names[n] = list.get(n).getName() + " (" + list.get(n).getAddress() + ")";
      new AlertDialog.Builder(this).setTitle("Chọn thiết bị").setItems(names, (d, n) -> {
        getSharedPreferences("cfg", 0).edit().putString(key, list.get(n).getAddress())
            .putString(key + "Name", names[n]).apply();
        draw();
      }).show();
    } catch (Exception e) {
      Toast.makeText(this, "Chưa có quyền hoặc máy không có Bluetooth", Toast.LENGTH_LONG).show();
    }
  }
}
