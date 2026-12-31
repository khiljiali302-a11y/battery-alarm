package com.ali.battery;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.*;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(50, 100, 50, 50);
        page.setBackgroundColor(Color.rgb(15, 23, 42));
        add(page, "🔋 Alarm at 80%", () -> start(80));
        add(page, "⚡ Alarm at 100%", () -> start(100));
        add(page, "⛔ Stop", () -> stopService(new Intent(this, BatteryService.class)));
        setContentView(page);
    }

    private void start(int level) {
        Intent i = new Intent(this, BatteryService.class).putExtra("level", level);
        startForegroundService(i);
        Toast.makeText(this, "Alarm set: " + level + "%", Toast.LENGTH_SHORT).show();
    }

    private void add(LinearLayout page, String title, Runnable action) {
        Button b = new Button(this);
        b.setText(title);
        b.setTextSize(20);
        b.setOnClickListener(v -> action.run());
        page.addView(b, new LinearLayout.LayoutParams(-1, 220));
    }
}
