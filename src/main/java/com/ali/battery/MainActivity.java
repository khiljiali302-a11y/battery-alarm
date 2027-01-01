package com.ali.battery;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.view.animation.OvershootInterpolator;
import android.widget.*;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(16, 20, 40);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Dial dial;
    private TextView info;
    private boolean picking;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (getActionBar() != null) getActionBar().hide();
        getWindow().setStatusBarColor(BG);
        requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
    }

    @Override
    protected void onResume() {
        super.onResume();
        home();
    }

    @Override
    protected void onPause() {
        handler.removeCallbacksAndMessages(null);
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        if (picking) home();
        else super.onBackPressed();
    }

    private int level() {
        return getSharedPreferences("set", 0).getInt("level", 80);
    }

    private GradientDrawable back() {
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{BG, Color.rgb(20, 50, 65), BG, Color.rgb(48, 22, 70)});
    }

    private void home() {
        picking = false;
        handler.removeCallbacksAndMessages(null);
        FrameLayout page = new FrameLayout(this);
        page.setBackground(back());

        TextView dots = text("⋮", 38);
        dots.setPadding(60, 30, 60, 30);
        dots.setOnClickListener(v -> picker());
        page.addView(dots, new FrameLayout.LayoutParams(-2, -2,
                Gravity.TOP | Gravity.START));

        dial = new Dial(this);
        int size = (int) (300 * getResources().getDisplayMetrics().density);
        page.addView(dial, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        dial.setOnClickListener(v -> toggle());

        info = text("🔋 Alarm at " + level() + "%", 20);
        info.setPadding(0, 0, 0, 180);
        page.addView(info, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        setContentView(page);
        watch();
    }

    private void watch() {
        dial.setActive(isRunning());
        handler.postDelayed(this::watch, 1000);
    }

    private void toggle() {
        Intent i = new Intent(this, BatteryService.class);
        boolean on = !dial.active;
        if (on) startForegroundService(i.putExtra("level", level()));
        else stopService(i);
        dial.setActive(on);
        dial.pressed = SystemClock.uptimeMillis();
        dial.animate().scaleX(0.88f).scaleY(0.88f).setDuration(120)
                .withEndAction(() -> dial.animate().scaleX(1).scaleY(1)
                        .setInterpolator(new OvershootInterpolator(4))
                        .setDuration(450));
    }

    @SuppressWarnings("deprecation")
    private boolean isRunning() {
        ActivityManager am = getSystemService(ActivityManager.class);
        for (ActivityManager.RunningServiceInfo s : am.getRunningServices(100))
            if (s.service.getClassName().equals(BatteryService.class.getName()))
                return true;
        return false;
    }

    private void picker() {
        picking = true;
        handler.removeCallbacksAndMessages(null);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(24, 30, 24, 30);
        TextView title = text("Percentage chunein", 24);
        title.setPadding(0, 20, 0, 30);
        page.addView(title);

        LinearLayout row = null;
        for (int n = 50; n <= 100; n++) {
            if ((n - 50) % 5 == 0) {
                row = new LinearLayout(this);
                page.addView(row);
            }
            final int value = n;
            boolean chosen = n == level();
            TextView b = text(chosen ? "✓\n" + n + "%" : n + "%", chosen ? 18 : 16);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(chosen ? Color.rgb(16, 185, 129) : Color.rgb(36, 48, 75));
            g.setStroke(chosen ? 9 : 3,
                    chosen ? Color.WHITE : Color.rgb(70, 130, 160));
            b.setBackground(g);
            b.setOnClickListener(v -> {
                getSharedPreferences("set", 0).edit().putInt("level", value).apply();
                stopService(new Intent(this, BatteryService.class));
                home();
            });
            int cell = (getResources().getDisplayMetrics().widthPixels - 48) / 5;
            LinearLayout.LayoutParams p =
                    new LinearLayout.LayoutParams(cell - 14, cell - 14);
            p.setMargins(7, 7, 7, 7);
            row.addView(b, p);
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setBackground(back());
        scroll.addView(page);
        setContentView(scroll);
    }

    private TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    static class Dial extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean active;
        long pressed;

        Dial(Context c) { super(c); }

        void setActive(boolean on) {
            active = on;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float x = getWidth() / 2f, y = getHeight() / 2f, r = x;
            long now = SystemClock.uptimeMillis();
            int a = active ? Color.rgb(255, 90, 130) : Color.rgb(90, 220, 255);
            int b = active ? Color.rgb(255, 170, 80) : Color.rgb(100, 255, 180);

            float wave = (now - pressed) / 700f;
            if (wave < 1) ring(c, x, y, r * (0.6f + 0.4f * wave), 10, a,
                    (int) (220 * (1 - wave)));
            float beat = active ? (float) Math.sin(now / 200.0) * 0.02f : 0;
            ring(c, x, y, r * (0.82f + beat), 4, a, 100);

            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.argb(60, 200, 220, 255));
            c.drawCircle(x, y, r * 0.73f, p);
            p.setColor(Color.rgb(35, 48, 74));
            c.drawCircle(x, y, r * 0.53f, p);
            p.setColor(Color.argb(30, 255, 255, 255));
            c.drawOval(x - r * 0.4f, y - r * 0.49f,
                    x + r * 0.4f, y - r * 0.05f, p);

            for (int i = 0; i < 60; i++) {
                double t = i * Math.PI / 30;
                p.setColor(Color.argb(120, 255, 255, 255));
                c.drawCircle(x + (float) Math.cos(t) * r * 0.58f,
                        y + (float) Math.sin(t) * r * 0.58f, 3, p);
            }

            c.save();
            c.rotate((now / (active ? 6 : 30)) % 360, x, y);
            p.setShader(new SweepGradient(x, y, new int[]{a, b, a}, null));
            p.setStyle(Paint.Style.STROKE);
            p.setColor(Color.WHITE);
            p.setStrokeWidth(r * 0.09f);
            p.setAlpha(60);
            c.drawCircle(x, y, r * 0.65f, p);
            p.setStrokeWidth(r * 0.03f);
            p.setAlpha(255);
            c.drawArc(x - r * 0.65f, y - r * 0.65f, x + r * 0.65f, y + r * 0.65f,
                    0, 320, false, p);
            p.setShader(null);
            c.restore();

            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE);
            p.setTextSize(r * 0.34f);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setShadowLayer(30, 0, 0, a);
            c.drawText(active ? "OFF" : "ON", x, y - (p.ascent() + p.descent()) / 2, p);
            p.clearShadowLayer();
            postInvalidateOnAnimation();
        }

        private void ring(Canvas c, float x, float y, float radius,
                          float width, int color, int alpha) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(width);
            p.setColor(color);
            p.setAlpha(alpha);
            c.drawCircle(x, y, radius, p);
        }
    }
}
