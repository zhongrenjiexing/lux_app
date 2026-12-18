package cn.cjsg.lux;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.hardware.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class MainActivity extends Activity implements SensorEventListener {
    static final int INK=0xFF143F32, SUB=0xFF566D62, DARK=0xFF104C3B,
        PALE=0xFFBFE1CE, GOLD=0xFFFFDA78, WHITE=0xFFFFFFFF;
    static final int WRAP=-2, FILL=-1;
    private SensorManager manager;
    private Sensor sensor;
    private final LightSeries series = new LightSeries();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private long measuring=-1, resumed;
    private long longestDelay, sumDelay;
    private int frames;
    private boolean listening;
    private float limit, displayed=Float.NaN;
    private TextView reading, status, low, mean, high, measure, note;
    private Trend trend;
    private LinearLayout records;
    private final SimpleDateFormat clock = new SimpleDateFormat("MM/dd  HH:mm:ss",Locale.US);

    int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    GradientDrawable round(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(radius));
        shape.setColor(color);
        return shape;
    }
    LinearLayout layout(LinearLayout parent, boolean horizontal, int margin) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(horizontal ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        if (parent != null) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(FILL,WRAP);
            p.topMargin=dp(margin);
            parent.addView(box,p);
        }
        return box;
    }
    TextView text(LinearLayout parent, String label, int size, int color, boolean bold, float weight) {
        TextView v = new TextView(this);
        v.setText(label);
        v.setTextColor(color);
        v.setTextSize(size);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setIncludeFontPadding(false);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        parent.addView(v,new LinearLayout.LayoutParams(weight>0 ? 0:WRAP,WRAP,weight));
        return v;
    }
    void action(TextView v, int color, int radius, View.OnClickListener click) {
        v.setGravity(Gravity.CENTER);
        v.setOnClickListener(click);
        v.setFocusable(true);
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22000000),round(color,radius),null));
    }
    TextView stat(LinearLayout row, String label) {
        LinearLayout box=layout(null,false,0);
        row.addView(box,new LinearLayout.LayoutParams(0,WRAP,1));
        text(box,label,12,PALE,false,0);
        TextView value=text(box,"—",20,WHITE,true,0);
        value.setPadding(0,dp(5),0,0);
        return value;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        manager=(SensorManager)getSystemService(SENSOR_SERVICE);
        sensor=manager.getDefaultSensor(Sensor.TYPE_LIGHT);
        limit=sensor==null ? Float.MAX_VALUE : sensor.getMaximumRange();
        LinearLayout root=layout(null,false,0);
        // P50 Pro: user found the lowest reading 60% of the way from center camera to right edge.
        SensorMarker marker=new SensorMarker(this,getPreferences(0),.80f);
        marker.setOnClickListener(v->showSensorHelp());
        root.addView(marker,FILL,dp(44));
        ScrollView scroll = new ScrollView(this);
        root.addView(scroll,new LinearLayout.LayoutParams(FILL,0,1));
        LinearLayout page=layout(null,false,0);
        page.setPadding(dp(18),dp(4),dp(18),dp(24));
        scroll.addView(page);
        setContentView(root);
        LinearLayout header=layout(page,true,0);
        ImageView icon=new ImageView(this);
        icon.setImageResource(R.drawable.leaf);
        header.addView(icon,dp(36),dp(36));
        text(header,"叶光照度计",21,INK,true,1).setPadding(dp(10),0,0,0);
        TextView help=text(header,"测量说明",13,INK,true,0);
        help.setPadding(dp(13),dp(11),dp(13),dp(11));
        action(help,0xFFE1EAE0,24,v->showHelp());

        LinearLayout panel=layout(page,false,16);
        panel.setBackground(round(DARK,26));
        panel.setPadding(dp(21),dp(20),dp(21),dp(21));
        LinearLayout label=layout(panel,true,0);
        text(label,"当前照度",15,WHITE,true,1);
        status=text(label,"等待传感器",13,PALE,false,0);
        LinearLayout num=layout(panel,true,6);
        num.setGravity(Gravity.BOTTOM);
        reading=text(num,"—",64,WHITE,true,0);
        reading.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        reading.setLetterSpacing(-.035f);
        reading.setSingleLine();
        text(num," lx",24,GOLD,false,0).setPadding(dp(3),0,0,dp(9));
        LinearLayout caption=layout(panel,true,16);
        text(caption,"近 30 秒",12,PALE,false,1);
        text(caption,"现在",12,PALE,false,0);
        trend=new Trend(this);
        panel.addView(trend,FILL,dp(82));
        LinearLayout stats=layout(panel,true,12);
        low=stat(stats,"最低"); mean=stat(stats,"平均"); high=stat(stats,"最高");

        LinearLayout controls=layout(page,false,16);
        measure=text(controls,"测量 5 秒平均值",17,INK,true,0);
        measure.setLayoutParams(new LinearLayout.LayoutParams(FILL,dp(56)));
        action(measure,GOLD,18,v->{
            if (measuring>=0) measuring=-1;
            else if (series.last()!=null) measuring=SystemClock.elapsedRealtime();
            update();
        });
        note=text(controls,"",13,SUB,false,0);
        note.setGravity(Gravity.CENTER);
        note.setLayoutParams(new LinearLayout.LayoutParams(FILL,WRAP));
        note.setPadding(0,dp(10),0,dp(3));

        LinearLayout title=layout(page,true,20);
        text(title,"测量记录",18,INK,true,1);
        text(title,"最近 10 次 · 本机保存",12,SUB,false,0);
        records=layout(page,false,12);
        records.setBackground(round(WHITE,20));
        records.setPadding(dp(16),dp(4),dp(16),dp(4));
        showHistory();
        if (sensor!=null) {
            TextView foot=text(page,sensor.getVendor()+"   ·   环境光传感器   ·   标称上限 "+fmt(limit)+" lx",12,SUB,false,0);
            foot.setPadding(dp(2),dp(16),0,0);
        }
    }

    private void showSensorHelp() {
        new AlertDialog.Builder(this).setTitle("找到环境光传感器")
            .setMessage("照度来自独立的环境光传感器。应用不调用前置或后置摄像头。红箭头只标记大致的横向位置。\n\n保持手机和灯光不动，用一小片不透光的纸沿屏幕上沿逐段遮挡，每处停约 2 秒，观察照度。反复遮挡时降幅最大的位置最接近感光区。\n\n左右拖动红箭头对准该位置，松手后自动保存。测量时请移开纸片，避免挡光。")
            .setPositiveButton("知道了",null).show();
    }

    private void showHelp() {
        new AlertDialog.Builder(this).setTitle("怎样测量叶面照度")
            .setMessage("1. 将手机平放到最高叶片附近，屏幕朝上。让手机和叶片受到相同的光，避免手和身体挡光。\n\n2. 等数值稳定，点击测量并保持静止 5 秒。分别测花盆中心和四周，比较照明是否均匀。\n\n3. 大数字是传感器最新读数。曲线自动缩放，统计覆盖最近 30 秒，刚打开时只算已有时间。测量记录为单次 5 秒的时间加权平均。\n\n手机未做标准仪器校准，适合比较相对亮度。lx 是照度，不能单独判断植物每天收到的光量。"+(sensor==null?"":"\n\n"+sensor.getName()+"\n标称分辨率 "+fmt(sensor.getResolution())+" lx"))
            .setPositiveButton("知道了",null).show();
    }
    private static String fmt(float v) { return String.format(Locale.US,"%,.0f",v); }
    private void showHistory() {
        records.removeAllViews();
        String rows=getPreferences(0).getString("rows","");
        if (rows.isEmpty()) {
            TextView empty=text(records,"完成一次测量后，平均值和范围会显示在这里。",13,SUB,false,0);
            empty.setPadding(0,dp(18),0,dp(18));
            return;
        }
        for (String entry : rows.split("\n")) {
            String[] fields=entry.split("\\|");
            LinearLayout row=layout(records,true,0);
            row.setPadding(0,dp(12),0,dp(12));
            LinearLayout left=layout(null,false,0);
            row.addView(left,new LinearLayout.LayoutParams(0,WRAP,1));
            text(left,fields[0],14,INK,true,0);
            text(left,fields[1],12,SUB,false,0).setPadding(0,dp(4),0,0);
            text(row,fields[2],18,INK,true,0);
        }
    }
    private void save(LightSeries.Stats s) {
        String range=fmt(s.low)+" – "+fmt(s.high)+" lx";
        String avg=s.high>=limit ? "达到量程上限" : String.format(Locale.US,"%,.1f lx",s.mean);
        StringBuilder out=new StringBuilder(clock.format(new Date())+"|"+range+"|"+avg);
        String[] old=getPreferences(0).getString("rows","").split("\n");
        for (int i=0;i<Math.min(old.length,9);i++) if (!old[i].isEmpty()) out.append('\n').append(old[i]);
        getPreferences(0).edit().putString("rows",out.toString()).apply();
        showHistory();
    }

    private final Runnable refresh=this::refreshUI;
    private void refreshUI() {
        update();
        ui.postDelayed(refresh,100);
    }
    @Override protected void onResume() {
        super.onResume();
        resumed=SystemClock.elapsedRealtime();
        displayed=Float.NaN;
        longestDelay=sumDelay=frames=0;
        listening=sensor!=null && manager.registerListener(this,sensor,100000);
        refresh.run();
    }
    @Override protected void onPause() {
        ui.removeCallbacks(refresh);
        manager.unregisterListener(this);
        series.clear();
        measuring=-1;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        super.onPause();
    }
    @Override public void onAccuracyChanged(Sensor s,int accuracy) { }
    @Override public void onSensorChanged(SensorEvent event) {
        long eventTime=event.timestamp/1000000L;
        series.add(Math.min(eventTime,SystemClock.elapsedRealtime()),event.values[0]);

        if (series.last()==null) return;
        float value=series.last().lux;
        if (value!=displayed) {
            reading.setText(fmt(value));
            displayed=value;
            reading.postOnAnimation(()->{
                long delay=SystemClock.elapsedRealtime()-eventTime;
                longestDelay=Math.max(longestDelay,delay);
                sumDelay+=delay;
                if (++frames==20) {
                    android.util.Log.i("LeafTiming","20 display updates, sensor-to-frame mean "
                        +sumDelay/frames+" ms, max "+longestDelay+" ms");
                    frames=0;
                    longestDelay=sumDelay=0;
                }
            });
        }

    }
    private void update() {
        long now=SystemClock.elapsedRealtime();
        boolean available=series.last()!=null;
        measure.setEnabled(available);
        measure.setAlpha(available?1f:.55f);
        measure.setText("测量 5 秒平均值");
        if (!available) {
            status.setText(!listening?"传感器不可用":now-resumed>5000?"暂无读数":"等待读数");
            reading.setText("—");
            low.setText("—"); mean.setText("—"); high.setText("—");
            note.setText("请保持屏幕朝上，等待环境光传感器响应");
            java.util.Arrays.fill(trend.data,Float.NaN);
            trend.invalidate();
            return;
        }
        float value=series.last().lux;
        boolean clipped=value>=limit;
        status.setText(clipped?"达到标称上限":(now-series.last().at>3000?"上次读数":"●  实时"));
        status.setTextColor(clipped?GOLD:PALE);
        series.samples(now-30000,200,trend.data);
        trend.invalidate();
        LightSeries.Stats stats=series.stats(Math.max(series.start(),now-30000),now);
        if (stats!=null) {
            low.setText(fmt(stats.low)); mean.setText(fmt((float)stats.mean)); high.setText(fmt(stats.high));
        }
        if (measuring>=0 && now-measuring>=5000) {
            LightSeries.Stats result=series.stats(measuring,measuring+5000);
            if (result!=null) save(result);
            measuring=-1;
        }
        if (measuring>=0) {
            measure.setText(String.format(Locale.US,"还剩 %.1f 秒  ·  点击取消",(5000-(now-measuring))/1000.0));
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            note.setText("请保持手机静止，不要遮挡光线");
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            note.setText(clipped?"照度可能超出量程，请谨慎参考":"屏幕朝上，放在叶顶高度，避免手部遮光");
        }
    }
}
