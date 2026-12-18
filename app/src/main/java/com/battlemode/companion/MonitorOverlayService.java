package com.battlemode.companion;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class MonitorOverlayService extends Service {
    private WindowManager wm;
    private View panel;
    private TextView status, score;
    private int alerts = 0;
    private static final String CHANNEL = "battle_mode_monitor";

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
        Notification n = new Notification.Builder(this, CHANNEL)
            .setContentTitle("BATTLE MODE monitor active")
            .setContentText("Companion overlay is running")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build();
        startForeground(41, n);
        if (Settings.canDrawOverlays(this)) showPanel();
        else stopSelf();
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(CHANNEL, "BATTLE MODE monitor", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
    }

    private GradientDrawable bg(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(24); d.setStroke(2, Color.rgb(0,210,255));
        return d;
    }

    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setPadding(8, 7, 8, 7); return t;
    }

    private Button button(String s, Runnable action) {
        Button b = new Button(this); b.setText(s); b.setTextSize(10);
        b.setOnClickListener(v -> action.run()); return b;
    }

    private void showPanel() {
        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(12, 10, 12, 10); box.setBackground(bg(Color.rgb(8,15,28)));
        TextView title = text("BATTLE MODE  •  MONITOR", 13, Color.WHITE, true);
        box.addView(title);
        status = text("STATUS: SIMULATION READY", 11, Color.rgb(0,220,255), true); box.addView(status);
        score = text("Test alerts: 0\nNo BGMI gameplay data is being read.", 11, Color.LTGRAY, false); box.addView(score);
        box.addView(button("SIMULATE AIMBOT PATTERN", () -> addAlert("Aim-pattern simulation flagged")));
        box.addView(button("SIMULATE TRACKING ANOMALY", () -> addAlert("Tracking-pattern simulation flagged")));
        box.addView(button("RESET TEST", () -> { alerts=0; status.setText("STATUS: SIMULATION READY"); score.setText("Test alerts: 0\nNo BGMI gameplay data is being read."); }));
        box.addView(button("CLOSE PANEL", this::stopSelf));
        panel = box;
        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.END; p.x=12; p.y=140;
        box.setOnTouchListener(new View.OnTouchListener() {
            float sx, sy; int ox, oy;
            public boolean onTouch(View v, android.view.MotionEvent e) {
                if(e.getAction()==MotionEvent.ACTION_DOWN){sx=e.getRawX();sy=e.getRawY();ox=p.x;oy=p.y;return true;}
                if(e.getAction()==MotionEvent.ACTION_MOVE){p.x=ox+(int)(sx-e.getRawX());p.y=oy+(int)(e.getRawY()-sy);wm.updateViewLayout(panel,p);return true;}
                return false;
            }
        });
        try { wm.addView(panel,p); } catch(Exception e) { stopSelf(); }
    }

    private void addAlert(String label) {
        alerts++; status.setText("STATUS: TEST SIGNAL FLAGGED");
        score.setText("Test alerts: "+alerts+"\nLatest: "+label+"\nSimulation only — not a live BGMI detection.");
    }

    @Override public int onStartCommand(Intent i, int flags, int id) { return START_NOT_STICKY; }
    @Override public void onDestroy() { if(wm!=null && panel!=null) try{wm.removeView(panel);}catch(Exception ignored){} super.onDestroy(); }
    @Override public android.os.IBinder onBind(Intent i) { return null; }
}