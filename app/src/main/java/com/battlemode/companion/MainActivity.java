package com.battlemode.companion;

import android.app.Activity;
import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Activity {
    private TextView overlayStatus, usageStatus;
    private int cyan = Color.rgb(0,215,255);
    private LinearLayout root;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(7,12,24));
        getWindow().setNavigationBarColor(Color.rgb(7,12,24));
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(22,28,22,24);
        root.setBackgroundColor(Color.rgb(7,12,24));

        TextView title = label("BATTLE MODE",28,Color.WHITE,true);
        root.addView(title);
        root.addView(label("DEVELOPER TEST CONSOLE",13,cyan,true));
        TextView intro = label("A standalone control panel for testing your own game. Controls are prepared for future game-code integration; they do not modify another game's gameplay.",14,Color.LTGRAY,false);
        intro.setPadding(0,16,0,18); root.addView(intro);

        root.addView(label("DEVICE PERMISSIONS",15,Color.WHITE,true));
        overlayStatus = label("",12,Color.LTGRAY,false); root.addView(overlayStatus);
        Button overlay = button("GRANT FLOATING PANEL PERMISSION");
        overlay.setOnClickListener(v -> {
            if(Build.VERSION.SDK_INT>=23 && !Settings.canDrawOverlays(this)) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:"+getPackageName())));
            } else Toast.makeText(this,"Floating panel permission is already granted.",Toast.LENGTH_SHORT).show();
        });
        root.addView(overlay);

        usageStatus = label("",12,Color.LTGRAY,false); usageStatus.setPadding(0,12,0,0); root.addView(usageStatus);
        Button usage = button("ENABLE AUTOMATIC GAME DETECTION");
        usage.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
        root.addView(usage);

        Button start = button("START BATTLE MODE PANEL");
        start.setOnClickListener(v -> {
            if(Build.VERSION.SDK_INT>=23 && !Settings.canDrawOverlays(this)) {
                Toast.makeText(this,"Grant floating panel permission first.",Toast.LENGTH_LONG).show(); return;
            }
            Intent i = new Intent(this,MonitorOverlayService.class);
            if(Build.VERSION.SDK_INT>=26) startForegroundService(i); else startService(i);
            Toast.makeText(this,"BATTLE MODE panel started.",Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1,58); sp.topMargin=18; root.addView(start,sp);

        root.addView(label("AVAILABLE CONTROL MODULES",15,Color.WHITE,true));
        root.addView(label("Aim assist • Enemy radar • Enemy distance • God mode • Unlimited health • Unlimited ammo • Speed boost • Super jump • Damage tuning",13,Color.LTGRAY,false));
        TextView warning = label("Each gameplay module is currently a UI toggle only. Actual effects require integration into your own game's source code. Automatic detection uses Android Usage Access and may not identify every game.",12,Color.rgb(255,196,90),false);
        warning.setPadding(0,18,0,0); root.addView(warning);

        ScrollView scroll = new ScrollView(this); scroll.addView(root); setContentView(scroll);
        refreshPermissions();
    }

    @Override protected void onResume(){super.onResume();refreshPermissions();}
    private void refreshPermissions(){
        if(overlayStatus!=null) overlayStatus.setText("Floating panel: "+(Build.VERSION.SDK_INT<23 || Settings.canDrawOverlays(this)?"GRANTED":"NOT GRANTED"));
        if(usageStatus!=null) usageStatus.setText("Automatic game detection: "+(hasUsageAccess()?"GRANTED":"NEEDS USAGE ACCESS"));
    }
    private boolean hasUsageAccess(){
        try {
            AppOpsManager a=(AppOpsManager)getSystemService(Context.APP_OPS_SERVICE);
            int mode=a.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,android.os.Process.myUid(),getPackageName());
            return mode==AppOpsManager.MODE_ALLOWED;
        } catch(Exception e){ return false; }
    }
    private TextView label(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        t.setPadding(0,8,0,8);return t;
    }
    private Button button(String s){Button b=new Button(this);b.setText(s);return b;}
}