package com.mostafa.compass;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.View;
import java.util.Locale;

public class MainActivity extends Activity implements SensorEventListener {
    final boolean ar = Locale.getDefault().getLanguage().equals("ar");
    SensorManager sm;
    Sensor acc, mag;
    final float[] ga = new float[3];
    final float[] gm = new float[3];
    boolean hasA, hasM;
    float heading;
    float shown;
    Dial dial;

    String t(String en, String a) { return ar ? a : en; }

    class Dial extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Dial(Context c) { super(c); setBackgroundColor(Color.parseColor("#101418")); }

        @Override
        protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density;
            int w = getWidth(), h = getHeight();
            float cx = w / 2f, cy = h / 2f;
            float rad = Math.min(w, h) * 0.38f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3 * d);
            p.setColor(0xFF607D8B);
            c.drawCircle(cx, cy, rad, p);
            c.save();
            c.rotate(-shown, cx, cy);
            String[] names = {"N", "E", "S", "W"};
            String[] namesAr = {"ش", "ق", "ج", "غ"};
            for (int i = 0; i < 36; i++) {
                float len = (i % 9 == 0) ? 18 * d : (i % 3 == 0 ? 12 * d : 7 * d);
                p.setStrokeWidth(2 * d);
                p.setColor(i == 0 ? 0xFFE53935 : 0xFFB0BEC5);
                c.drawLine(cx, cy - rad, cx, cy - rad + len, p);
                if (i % 9 == 0) {
                    p.setStyle(Paint.Style.FILL);
                    p.setTextSize(24 * d);
                    p.setTextAlign(Paint.Align.CENTER);
                    p.setColor(i == 0 ? 0xFFE53935 : Color.WHITE);
                    c.drawText(ar ? namesAr[i / 9] : names[i / 9], cx, cy - rad + 48 * d, p);
                    p.setStyle(Paint.Style.STROKE);
                }
                c.rotate(10, cx, cy);
            }
            c.restore();
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFFCA28);
            android.graphics.Path tri = new android.graphics.Path();
            tri.moveTo(cx, cy - rad - 22 * d);
            tri.lineTo(cx - 12 * d, cy - rad - 2 * d);
            tri.lineTo(cx + 12 * d, cy - rad - 2 * d);
            tri.close();
            c.drawPath(tri, p);
            p.setColor(Color.WHITE);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(40 * d);
            c.drawText((hasA && hasM) ? Math.round(heading) % 360 + "\u00B0 " + dirName(heading) : "--", cx, cy + 14 * d, p);
            p.setTextSize(14 * d);
            p.setColor(0xFF90A4AE);
            String msg = (hasA && hasM) ? t("Hold the phone flat. Keep away from magnets and metal.", "امسك الموبايل أفقي. ابعد عن المغناطيس والمعادن.")
                    : t("No magnetic sensor found on this device.", "الجهاز ده مفيهوش حساس مغناطيسي.");
            c.drawText(msg, cx, cy + rad + 50 * d, p);
        }
    }

    String dirName(float hd) {
        String[] en = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        String[] a = {"شمال", "شمال شرق", "شرق", "جنوب شرق", "جنوب", "جنوب غرب", "غرب", "شمال غرب"};
        int i = ((int) Math.floor((hd + 22.5f) / 45f)) % 8;
        return ar ? a[i] : en[i];
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTitle(t("Compass", "البوصلة"));
        sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        mag = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        dial = new Dial(this);
        setContentView(dial);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (acc != null) sm.registerListener(this, acc, SensorManager.SENSOR_DELAY_GAME);
        if (mag != null) sm.registerListener(this, mag, SensorManager.SENSOR_DELAY_GAME);
    }

    @Override
    protected void onPause() {
        super.onPause();
        sm.unregisterListener(this);
    }

    @Override
    public void onAccuracyChanged(Sensor s, int a) {}

    @Override
    public void onSensorChanged(SensorEvent e) {
        float k = 0.15f;
        if (e.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            for (int i = 0; i < 3; i++) ga[i] = hasA ? ga[i] + k * (e.values[i] - ga[i]) : e.values[i];
            hasA = true;
        } else if (e.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            for (int i = 0; i < 3; i++) gm[i] = hasM ? gm[i] + k * (e.values[i] - gm[i]) : e.values[i];
            hasM = true;
        }
        if (hasA && hasM) {
            float[] r = new float[9];
            float[] o = new float[3];
            if (SensorManager.getRotationMatrix(r, null, ga, gm)) {
                SensorManager.getOrientation(r, o);
                float az = (float) Math.toDegrees(o[0]);
                if (az < 0) az += 360;
                heading = az;
                float diff = az - shown;
                while (diff > 180) diff -= 360;
                while (diff < -180) diff += 360;
                shown = (shown + diff * 0.3f + 360) % 360;
                dial.invalidate();
            }
        }
    }
}
