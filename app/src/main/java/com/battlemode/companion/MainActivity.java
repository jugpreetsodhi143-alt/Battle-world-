package com.battlemode.companion;

import android.app.Activity;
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
    private TextView permissionStatus;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(8,12,22));
        getWindow().setNavigationBarColor(Color.rgb(8,12,22));
        LinearLayout root=new LinearLayout(this); root.setOrientation(1);
        root.setPadding(22,30,22,24); root.setBackgroundColor(Color.rgb(8,12,22));
        root.addView(label("BATTLE MODE",28,Color.WHITE,true));
        root.addView(label("LIVE ANTI-CHEAT MONITOR",13,Color.rgb(0,215,255),true));
        TextView note=label("Companion overlay for controlled anti-cheat research. It does not read BGMI memory, inspect live opponents, or verify cheating in a match.",14,Color.LTGRAY,false);
        note.setPadding(0,18,0,18); root.addView(note);
        root.addView(label("MONITOR MODULES",15,Color.WHITE,true));
        root.addView(label("• Aimbot-like aim-pattern test simulator\n• Suspicious tracking-pattern test simulator\n• Floating test-alert panel\n• Local test alert counter",14,Color.LTGRAY,false));
        permissionStatus=label("",13,Color.rgb(255,196,70),true); permissionStatus.setPadding(0,22,0,12); root.addView(permissionStatus);
        Button permission=new Button(this); permission.setText("ENABLE DISPLAY OVER OTHER APPS");
        permission.setOnClickListener(v -> { if(Build.VERSION.SDK_INT>=23 && !Settings.canDrawOverlays(this)){Intent i=new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:"+getPackageName()));startActivity(i);} else startMonitor(); });
        root.addView(permission);
        Button start=new Button(this); start.setText("START FLOATING MONITOR");
        start.setOnClickListener(v -> { if(Build.VERSION.SDK_INT>=23 && !Settings.canDrawOverlays(this)){Toast.makeText(this,"Please grant overlay permission first.",Toast.LENGTH_LONG).show();} else startMonitor(); });
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,60);p.topMargin=12;root.addView(start,p);
        Button game=new Button(this);game.setText("OPEN BGMI");
        game.setOnClickListener(v->{Intent launch=getPackageManager().getLaunchIntentForPackage("com.pubg.imobile");if(launch!=null)startActivity(launch);else Toast.makeText(this,"BGMI app not found. Open it manually.",Toast.LENGTH_LONG).show();});
        root.addView(game);
        root.addView(label("Important: overlay test buttons generate simulated signals only. They do not detect actual cheats or interact with BGMI.",12,Color.GRAY,false));
        setContentView(root);
        updatePermission();
    }
    @Override protected void onResume(){super.onResume();updatePermission();}
    private void updatePermission(){if(permissionStatus!=null)permissionStatus.setText(Build.VERSION.SDK_INT<23 || Settings.canDrawOverlays(this)?"OVERLAY PERMISSION: GRANTED":"OVERLAY PERMISSION: REQUIRED");}
    private void startMonitor(){Intent i=new Intent(this,MonitorOverlayService.class);if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);Toast.makeText(this,"Floating monitor started. You can now open BGMI.",Toast.LENGTH_LONG).show();}
    private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
}