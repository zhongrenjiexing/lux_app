package cn.cjsg.lux;

import android.content.Context;
import android.graphics.*;
import android.view.View;

final class Trend extends View {
    final float[] data = new float[151];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path line = new Path();
    private final float d;

    Trend(Context context) {
        super(context);
        d = getResources().getDisplayMetrics().density;
        java.util.Arrays.fill(data, Float.NaN);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth() - 10*d, h = getHeight() - 16*d;
        c.translate(5*d, 8*d);
        paint.setColor(0x36FFFFFF);
        paint.setStrokeWidth(d * .7f);
        for (int i=0;i<=3;i++) c.drawLine(0,h*i/3,w,h*i/3,paint);
        float min = Float.POSITIVE_INFINITY, max = -1;
        for (float v : data) if (!Float.isNaN(v)) {
            min = Math.min(min,v);
            max = Math.max(max,v);
        }
        if (max < 0) return;
        float mid = (min + max) / 2;
        float range = Math.max(Math.max(max-min, 10), mid * .15f) * 1.2f;
        line.reset();
        float x0 = -1, y = 0;
        for (int i=0;i<data.length;i++) {
            if (Float.isNaN(data[i])) continue;
            float x = i*w/(data.length-1);
            y = (.5f - (data[i]-mid)/range)*h;
            if (x0 < 0) {
                x0 = x;
                line.moveTo(x,y);
            } else line.lineTo(x,y);
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth(2*d);
        paint.setColor(0xFFFFDA78);
        c.drawPath(line,paint);
        line.lineTo(w,h);
        line.lineTo(x0,h);
        line.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0,0,0,h,0x65FFD878,0x04FFD878,Shader.TileMode.CLAMP));
        c.drawPath(line,paint);
        paint.setShader(null);
        paint.setColor(0xFFFFDA78);
        c.drawCircle(w,y,d*3.6f,paint);
    }
}
