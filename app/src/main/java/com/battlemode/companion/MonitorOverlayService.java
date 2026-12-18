package com.battlemode.companion;

import android.app.*;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.*;
import android.content.pm.ApplicationInfo;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MonitorOverlayService extends Service {
    private WindowManager wm;
    private View panel;
    private TextView status, detected, counter;
    private int alerts=0;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private static final String CHANNEL="battle_mode_console";
    private final Map<String,Boolean> toggles=new LinkedHashMap<>();
    private final Runnable detector=new Runnable(){@Override public void run(){detectForegroundGame();handler.postDelayed(this,2500);}};

    @Override public void onCreate(){
        super.onCreate();createChannel();
        Notification n=new Notification.Builder(this,CHANNEL)
            .setContentTitle("BATTLE MODE is running")
            .setContentText("Developer test panel active")
            .setSmallIcon(android.R.drawable.ic_menu_view).build();
        startForeground(41,n);
        if(Settings.canDrawOverlays(this)){showPanel();handler.post(detector);}else stopSelf();
    }
    private void createChannel(){
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel c=new NotificationChannel(CHANNEL,"BATTLE MODE developer console",NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
    }
    private GradientDrawable bg(int color){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(22);d.setStroke(2,Color.rgb(0,205,255));return d;
    }
    private TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);t.setPadding(7,6,7,6);return t;
    }
    private Button button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setTextSize(10);b.setOnClickListener(v->r.run());return b;}
    private void addToggle(LinearLayout list,String title){
        Switch sw=new Switch(this);sw.setText(title);sw.setTextColor(Color.WHITE);sw.setTextSize(12);
        sw.setPadding(4,5,4,5);sw.setChecked(false);
        sw.setOnCheckedChangeListener((b,on)->{
            toggles.put(title,on);
            status.setText(on?"MODULE SELECTED — GAME INTEGRATION REQUIRED":"MODULE OFF — GAME INTEGRATION REQUIRED");
        });
        list.addView(sw);
    }
    private void showPanel(){
        wm=(WindowManager)getSystemService(WINDOW_SERVICE);
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(11,9,11,9);box.setBackground(bg(Color.rgb(7,13,27)));
        TextView title=text("BATTLE MODE  •  DEV PANEL",14,Color.WHITE,true);box.addView(title);
        status=text("STATUS: READY — NO GAME HOOKED",10,Color.rgb(0,220,255),true);box.addView(status);
        detected=text("GAME: waiting for detection…",10,Color.LTGRAY,false);box.addView(detected);
        ScrollView scroll=new ScrollView(this);LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);
        list.addView(text("GAMEPLAY TEST CONTROLS",11,Color.rgb(0,215,255),true));
        addToggle(list,"Aim assist (own-game integration)");
        addToggle(list,"Enemy radar / location (own-game integration)");
        addToggle(list,"Enemy distance and direction");
        addToggle(list,"God mode");
        addToggle(list,"Unlimited health");
        addToggle(list,"Unlimited ammunition");
        addToggle(list,"Speed boost");
        addToggle(list,"Super jump");
        addToggle(list,"Damage tuning");
        list.addView(text("Toggles are configuration previews only; they do not alter gameplay yet.",9,Color.rgb(255,196,90),false));
        scroll.addView(list);box.addView(scroll,new LinearLayout.LayoutParams(-1,300));
        counter=text("Local test alerts: 0",10,Color.LTGRAY,false);box.addView(counter);
        box.addView(button("SIMULATE AIM-PATTERN ALERT",()->alert("Aim-pattern test signal")));
        box.addView(button("SIMULATE TRACKING ALERT",()->alert("Tracking test signal")));
        box.addView(button("RESET TEST ALERTS",()->{alerts=0;counter.setText("Local test alerts: 0");status.setText("STATUS: READY — SIMULATION ONLY");}));
        box.addView(button("CLOSE PANEL",this::stopSelf));
        panel=box;
        int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.WRAP_CONTENT,type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.TOP|Gravity.END;p.x=10;p.y=100;
        try{wm.addView(panel,p);}catch(Exception e){stopSelf();}
    }
    private void alert(String s){alerts++;counter.setText("Local test alerts: "+alerts+"\nLatest: "+s);status.setText("STATUS: SIMULATED SIGNAL");}
    private void detectForegroundGame(){
        try{
            UsageStatsManager us=(UsageStatsManager)getSystemService(USAGE_STATS_SERVICE);
            long end=System.currentTimeMillis();
            UsageEvents events=us.queryEvents(end-15000,end);
            UsageEvents.Event ev=new UsageEvents.Event();String foreground=null;long latest=0;
            while(events!=null&&events.hasNextEvent()){
                events.getNextEvent(ev);
                int type=ev.getEventType();
                if((type==UsageEvents.Event.MOVE_TO_FOREGROUND || (Build.VERSION.SDK_INT>=29 && type==UsageEvents.Event.ACTIVITY_RESUMED)) && ev.getTimeStamp()>latest){
                    latest=ev.getTimeStamp();foreground=ev.getPackageName();
                }
            }
            if(foreground==null){detected.setText("GAME: no recent foreground app event");return;}
            ApplicationInfo ai=getPackageManager().getApplicationInfo(foreground,0);
            boolean isGame=Build.VERSION.SDK_INT>=26 && ai.category==ApplicationInfo.CATEGORY_GAME;
            String name=getPackageManager().getApplicationLabel(ai).toString();
            detected.setText(isGame?"GAME DETECTED: "+name:"FOREGROUND: "+name+" (not tagged as a game)");
            if(isGame)status.setText("GAME FOUND — DEV MODULES NEED GAME SDK");
        }catch(Exception e){detected.setText("GAME DETECTION: grant Usage Access in Android settings");}
    }
    @Override public int onStartCommand(Intent i,int f,int id){return START_NOT_STICKY;}
    @Override public void onDestroy(){handler.removeCallbacks(detector);if(wm!=null&&panel!=null)try{wm.removeView(panel);}catch(Exception ignored){}super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}