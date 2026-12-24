package com.bthotspot;

import android.bluetooth.BluetoothDevice;
import android.content.*;

public class BtReceiver extends BroadcastReceiver {
  @Override public void onReceive(Context c, Intent i) {
    BluetoothDevice d = i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
    if (d == null) return;
    SharedPreferences p = c.getSharedPreferences("cfg", 0);
    String a = i.getAction();
    if (BluetoothDevice.ACTION_ACL_CONNECTED.equals(a) && d.getAddress().equals(p.getString("on", "")))
      Hotspot.set(c.getApplicationContext(), true);
    else if (BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(a) && d.getAddress().equals(p.getString("off", "")))
      Hotspot.set(c.getApplicationContext(), false);
  }
}
