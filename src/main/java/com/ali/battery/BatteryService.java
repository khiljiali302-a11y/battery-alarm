package com.ali.battery;

import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;

public class BatteryService extends Service {
    private int target = 80;
    private MediaPlayer player;
    private boolean listening;

    private final BroadcastReceiver battery = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100
                    / i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            boolean plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
            if (plugged && level >= target) alarm();
            else if (!plugged && player != null) stopSelf();
        }
    };

    @Override
    public int onStartCommand(Intent intent, int flags, int id) {
        if (intent != null) target = intent.getIntExtra("level", 80);
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel("b", "Battery",
                        NotificationManager.IMPORTANCE_LOW));
        startForeground(1, new Notification.Builder(this, "b")
                .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
                .setContentTitle("Battery alarm at " + target + "%").build());
        if (listening) unregisterReceiver(battery);
        registerReceiver(battery, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        listening = true;
        return START_REDELIVER_INTENT;
    }

    private void alarm() {
        if (player != null) return;
        player = MediaPlayer.create(this,
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM));
        if (player == null) return;
        player.setLooping(true);
        player.start();
    }

    @Override
    public void onDestroy() {
        if (listening) unregisterReceiver(battery);
        if (player != null) player.release();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) { return null; }
}
