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
    private String lastForegroundPackage="";
    private boolean lastWasGame=false;

    private final Runnable detector=new Runnable(){
        @Override public void run(){
            detectForegroundGame();
            handler.postDelayed(this,1500);
        }
    };

    @Override public void onCreate(){
        super.onCreate();createChannel();
        Notification n=new Notification.Builder(this,CHANNEL)
            .setContentTitle("BATTLE MODE auto-detection is active")
            .setContentText("Waiting for a supported game to open")
            .setSmallIcon(android.R.drawable.ic_menu_view).build();
        startForeground(41,n);
        if(Settings.canDrawOverlays(this)){
            handler.post(detector);
        }else{
            stopSelf();
        }
    }

    private void createChannel(){
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel c=new NotificationChannel(CHANNEL,"BATTLE MODE developer console",NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
    }

    private GradientDrawable bg(int color){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(22);
        d.setStroke(2,Color.rgb(0,205,255));return d;
    }

    private TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);t.setPadding(7,6,7,6);return t;
    }

    private Button button(String s,Runnable r){
        Button b=new Button(this);b.setText(s);b.setTextSize(10);
        b.setOnClickListener(v->r.run());return b;
    }

    private void addToggle(LinearLayout list,String title){
        Switch sw=new Switch(this);sw.setText(title);sw.setTextColor(Color.WHITE);
        sw.setTextSize(12);sw.setPadding(4,5,4,5);sw.setChecked(false);
        sw.setOnCheckedChangeListener((b,on)->{
            toggles.put(title,on);
            status.setText(on?"SETTING SELECTED — GAME INTEGRATION REQUIRED":"SETTING OFF — GAME INTEGRATION REQUIRED");
        });
        list.addView(sw);
    }

    private void showPanel(String gameName){
        if(panel!=null){detected.setText("GAME DETECTED: "+gameName);return;}
        wm=(WindowManager)getSystemService(WINDOW_SERVICE);
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(11,9,11,9);box.setBackground(bg(Color.rgb(7,13,27)));
        box.addView(text("BATTLE MODE  •  DEV PANEL",14,Color.WHITE,true));
        status=text("GAME FOUND — DEVELOPER SETTINGS",10,Color.rgb(0,220,255),true);box.addView(status);
        detected=text("GAME DETECTED: "+gameName,10,Color.LTGRAY,false);box.addView(detected);

        ScrollView scroll=new ScrollView(this);
        LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);
        list.addView(text("DEVELOPER TEST SETTINGS",11,Color.rgb(0,215,255),true));
        addToggle(list,"Aim training settings (integration required)");
        addToggle(list,"Recoil test settings (integration required)");
        addToggle(list,"Sensitivity profile");
        addToggle(list,"Tracking diagnostics");
        list.addView(text("These are local configuration previews. They do not change live multiplayer gameplay.",9,Color.rgb(255,196,90),false));
        scroll.addView(list);box.addView(scroll,new LinearLayout.LayoutParams(-1,230));

        counter=text("Local diagnostic events: 0",10,Color.LTGRAY,false);box.addView(counter);
        box.addView(button("SIMULATE AIM-TRAINING EVENT",()->alert("Aim-training diagnostic")));
        box.addView(button("SIMULATE RECOIL-TEST EVENT",()->alert("Recoil-test diagnostic")));
        box.addView(button("RESET DIAGNOSTICS",()->{
            alerts=0;counter.setText("Local diagnostic events: 0");
            status.setText("GAME FOUND — DEVELOPER SETTINGS");
        }));
        box.addView(button("HIDE PANEL",()->hidePanel()));
        panel=box;
        int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.WRAP_CONTENT,type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.TOP|Gravity.END;p.x=10;p.y=100;
        try{wm.addView(panel,p);}catch(Exception e){panel=null;stopSelf();}
    }

    private void hidePanel(){
        if(wm!=null&&panel!=null){
            try{wm.removeView(panel);}catch(Exception ignored){}
        }
        panel=null;status=null;detected=null;counter=null;
    }

    private void alert(String s){
        alerts++;
        if(counter!=null)counter.setText("Local diagnostic events: "+alerts+"\nLatest: "+s);
        if(status!=null)status.setText("STATUS: LOCAL SIMULATION ONLY");
    }

    private void detectForegroundGame(){
        try{
            UsageStatsManager us=(UsageStatsManager)getSystemService(USAGE_STATS_SERVICE);
            long end=System.currentTimeMillis();
            UsageEvents events=us.queryEvents(end-60000,end);
            UsageEvents.Event ev=new UsageEvents.Event();
            String foreground=null;long latest=0;
            while(events!=null&&events.hasNextEvent()){
                events.getNextEvent(ev);
                int type=ev.getEventType();
                long ts=ev.getTimeStamp();
                if(type==UsageEvents.Event.MOVE_TO_FOREGROUND ||
                   (Build.VERSION.SDK_INT>=29&&type==UsageEvents.Event.ACTIVITY_RESUMED)){
                    if(ts>=latest){latest=ts;foreground=ev.getPackageName();}
                }else if(type==UsageEvents.Event.MOVE_TO_BACKGROUND ||
                         (Build.VERSION.SDK_INT>=29&&type==UsageEvents.Event.ACTIVITY_PAUSED)){
                    if(ev.getPackageName().equals(foreground)&&ts>=latest){
                        latest=ts;foreground=null;
                    }
                }
            }
            if(foreground==null){
                lastForegroundPackage="";
                lastWasGame=false;
                hidePanel();
                return;
            }
            ApplicationInfo ai=getPackageManager().getApplicationInfo(foreground,0);
            boolean isGame=Build.VERSION.SDK_INT>=26&&ai.category==ApplicationInfo.CATEGORY_GAME;
            String name=getPackageManager().getApplicationLabel(ai).toString();
            if(isGame){
                lastForegroundPackage=foreground;
                lastWasGame=true;
                showPanel(name);
            }else{
                lastForegroundPackage=foreground;
                lastWasGame=false;
                hidePanel();
            }
        }catch(Exception e){
            if(panel!=null&&detected!=null)detected.setText("DETECTION ERROR — CHECK USAGE ACCESS");
        }
    }

    @Override public int onStartCommand(Intent i,int f,int id){return START_STICKY;}

    @Override public void onDestroy(){
        handler.removeCallbacks(detector);hidePanel();super.onDestroy();
    }

    @Override public IBinder onBind(Intent i){return null;}
}
