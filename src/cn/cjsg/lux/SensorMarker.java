package cn.cjsg.lux;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/** A user-positioned guide, fixed to the phone even when the records scroll. */
final class SensorMarker extends View {
    private static final String KEY = "sensorX";
    private final SharedPreferences prefs;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrow = new Path();
    private final float d;
    private final int slop;
    private float position, downX, original;
    private boolean dragging;

    SensorMarker(Context context, SharedPreferences prefs, float initial) {
        super(context);
        this.prefs = prefs;
        position = prefs.getFloat(KEY, initial);
        d = getResources().getDisplayMetrics().density;
        slop = ViewConfiguration.get(context).getScaledTouchSlop();
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setTextSize(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, 12, getResources().getDisplayMetrics()));
        paint.setFakeBoldText(true);
        setContentDescription("环境光感应区示意，左右拖动红箭头可调整位置，点按查看说明");
    }

    @Override protected void onDraw(Canvas c) {
        float x = getWidth() * position;
        float y = getHeight() / 2f;
        paint.setColor(0xFFD82C2D);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3.5f*d);
        arrow.reset();
        arrow.moveTo(x, y+12*d);
        arrow.lineTo(x, y-15*d);
        arrow.moveTo(x-9*d, y-6*d);
        arrow.lineTo(x, y-15*d);
        arrow.lineTo(x+9*d, y-6*d);
        c.drawPath(arrow,paint);

        paint.setColor(0xFFAE2424);
        paint.setStyle(Paint.Style.FILL);
        String label = dragging ? "松手保存位置" : "感光区示意";
        boolean right = position < .5f;
        paint.setTextAlign(right ? Paint.Align.LEFT : Paint.Align.RIGHT);
        c.drawText(label, x+(right ? 18 : -18)*d, y-(paint.ascent()+paint.descent())/2, paint);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                original = position;
                dragging = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                if (Math.abs(e.getX()-downX) > slop) dragging = true;
                if (dragging) {
                    float pad = 14*d/getWidth();
                    position = Math.max(pad,Math.min(1-pad,original+(e.getX()-downX)/getWidth()));
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (dragging) prefs.edit().putFloat(KEY,position).apply();
                else performClick();
                dragging = false;
                invalidate();
                return true;
            case MotionEvent.ACTION_CANCEL:
                position = original;
                dragging = false;
                invalidate();
                return true;
            default:
                return true;
        }
    }

    @Override public boolean performClick() { return super.performClick(); }
}
