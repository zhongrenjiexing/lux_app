package cn.cjsg.lux;
import java.util.Arrays;

public class SeriesTest {
    public static void main(String[] args) {
        LightSeries s = new LightSeries();
        s.add(0,100);
        s.add(1000,600);
        s.add(1150,600);
        s.add(2000,600);
        s.add(5000,200);
        LightSeries.Stats stats=s.stats(0,5000);
        assert stats.mean==500 && stats.low==100 && stats.high==600;
        assert s.stats(200,1200).mean==200;
        assert s.stats(5100,10100).mean==200;
        s.add(6000,Float.NaN);
        s.add(6100,-1);
        assert s.last().lux==200;
        float[] samples=new float[7];
        s.samples(-1000,1000,samples);
        assert Arrays.equals(samples,new float[]{Float.NaN,100,600,600,600,600,200});
        s.add(50000,700);
        assert s.stats(20000,50000).mean==200;
        assert s.last().lux==700;
        s.clear();
        assert s.last()==null;
        System.out.println("LightSeries OK");
    }
}
