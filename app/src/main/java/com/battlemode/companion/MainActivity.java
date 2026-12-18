package com.battlemode.companion;

import android.app.Activity;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

public class MainActivity extends Activity {
    private AimLabView aimView;
    private TextView strengthLabel;
    private int strength = 5;
    private String selectedZone = "HEAD";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(8, 12, 22));
        getWindow().setNavigationBarColor(Color.rgb(8, 12, 22));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(20, 24, 20, 18);
        root.setBackgroundColor(Color.rgb(8, 12, 22));

        root.addView(label("BATTLE MODE", 27, Color.WHITE, true));
        root.addView(label("AIM ASSIST • DEVELOPER TEST LAB", 12, Color.rgb(0, 210, 255), true));
        TextView notice = label("Standalone simulation only — does not control BGMI or any other game.", 13, Color.LTGRAY, false);
        notice.setPadding(0, 12, 0, 12);
        root.addView(notice);

        aimView = new AimLabView(this);
        LinearLayout.LayoutParams canvasParams = new LinearLayout.LayoutParams(-1, 0, 1f);
        canvasParams.topMargin = 10; canvasParams.bottomMargin = 12;
        root.addView(aimView, canvasParams);

        root.addView(label("SELECT TARGET ZONE", 13, Color.WHITE, true));
        LinearLayout zones = new LinearLayout(this);
        zones.setOrientation(LinearLayout.HORIZONTAL);
        String[] choices = {"HEAD", "NECK", "BODY", "FOOT"};
        for (final String zone : choices) {
            Button b = new Button(this);
            b.setText(zone); b.setTextSize(10); b.setAllCaps(false);
            b.setOnClickListener(v -> selectZone(zone));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, 54, 1f);
            p.setMargins(2, 5, 2, 5); zones.addView(b, p);
        }
        root.addView(zones);

        strengthLabel = label("AIM STRENGTH: 5 / 10", 14, Color.WHITE, true);
        strengthLabel.setPadding(0, 10, 0, 0); root.addView(strengthLabel);
        SeekBar slider = new SeekBar(this);
        slider.setMax(9); slider.setProgress(4);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean user) {
                strength = value + 1;
                strengthLabel.setText("AIM STRENGTH: " + strength + " / 10");
                aimView.setStrength(strength);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        root.addView(slider);

        Button demo = new Button(this);
        demo.setText("RUN AIM ASSIST DEMO"); demo.setTextSize(15);
        demo.setOnClickListener(v -> aimView.runDemo(selectedZone, strength));
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(-1, 58);
        dp.topMargin = 12; root.addView(demo, dp);

        TextView footer = label("For testing aim logic in a game you own or control.", 11, Color.GRAY, false);
        footer.setGravity(Gravity.CENTER); footer.setPadding(0, 12, 0, 0); root.addView(footer);
        setContentView(root);
        selectZone("HEAD");
    }

    private void selectZone(String zone) {
        selectedZone = zone;
        aimView.setSelectedZone(zone);
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private static class AimLabView extends View {
        private final Paint p = new Paint(3);
        private String zone = "HEAD";
        private float crossX = 0.22f, crossY = 0.78f;
        private int strength = 5;
        private ValueAnimator animator;

        AimLabView(Context context) { super(context); }
        void setSelectedZone(String z) { zone = z; invalidate(); }
        void setStrength(int s) { strength = s; }

        void runDemo(String z, int power) {
            zone = z; strength = power;
            if (animator != null) animator.cancel();
            final float[] target = zonePoint(z);
            final float startX = crossX, startY = crossY;
            float factor = 0.25f + (power / 10f) * 0.75f;
            final float endX = startX + (target[0] - startX) * factor;
            final float endY = startY + (target[1] - startY) * factor;
            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(350 + (11 - power) * 65L);
            animator.setInterpolator(new DecelerateInterpolator());
            animator.addUpdateListener(a -> {
                float f = (float) a.getAnimatedValue();
                crossX = startX + (endX - startX) * f;
                crossY = startY + (endY - startY) * f;
                invalidate();
            });
            animator.start();
        }

        private float[] zonePoint(String z) {
            if ("HEAD".equals(z)) return new float[]{0.50f, 0.25f};
            if ("NECK".equals(z)) return new float[]{0.50f, 0.36f};
            if ("BODY".equals(z)) return new float[]{0.50f, 0.53f};
            return new float[]{0.50f, 0.82f};
        }

        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w = getWidth(), h = getHeight();
            p.setColor(Color.rgb(15, 24, 40)); p.setStyle(Paint.Style.FILL);
            c.drawRoundRect(0, 0, w, h, 22, 22, p);
            p.setColor(Color.rgb(34, 51, 72)); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1);
            for (int i = 1; i < 5; i++) c.drawLine(w*i/5f, 0, w*i/5f, h, p);
            for (int i = 1; i < 6; i++) c.drawLine(0, h*i/6f, w, h*i/6f, p);
            float cx = w*0.50f, top = h*0.16f;
            p.setStyle(Paint.Style.FILL); p.setColor(Color.rgb(90, 110, 135));
            c.drawCircle(cx, top+h*0.10f, w*0.075f, p);
            c.drawRoundRect(cx-w*0.11f, top+h*0.18f, cx+w*0.11f, top+h*0.57f, 24, 24, p);
            c.drawRoundRect(cx-w*0.10f, top+h*0.55f, cx-w*0.015f, top+h*0.79f, 12, 12, p);
            c.drawRoundRect(cx+w*0.015f, top+h*0.55f, cx+w*0.10f, top+h*0.79f, 12, 12, p);
            float[] q = zonePoint(zone); float zx=q[0]*w, zy=q[1]*h;
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); p.setColor(Color.rgb(0,220,255));
            c.drawCircle(zx, zy, 18, p);
            p.setStyle(Paint.Style.FILL); p.setTextSize(12); p.setTypeface(Typeface.DEFAULT_BOLD);
            c.drawText("SELECTED: " + zone, 18, 28, p);
            float ax=crossX*w, ay=crossY*h;
            p.setColor(Color.rgb(255,196,70)); p.setStrokeWidth(3); p.setStyle(Paint.Style.STROKE);
            c.drawCircle(ax, ay, 17, p);
            c.drawLine(ax-25,ay,ax-7,ay,p); c.drawLine(ax+7,ay,ax+25,ay,p);
            c.drawLine(ax,ay-25,ax,ay-7,p); c.drawLine(ax,ay+7,ax,ay+25,p);
            p.setStyle(Paint.Style.FILL); p.setTextSize(11);
            c.drawText("SIMULATED CROSSHAIR", 18, h-18, p);
        }
    }
}
