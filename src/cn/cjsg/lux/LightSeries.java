package cn.cjsg.lux;

import java.util.ArrayDeque;

// Elapsed realtime in milliseconds. TYPE_LIGHT may report changes only,
// so integrate the last known level over time instead of counting events.
final class LightSeries {
    static final class Point {
        final long at;
        final float lux;
        Point(long t, float v) { at = t; lux = v; }
    }

    static final class Stats {
        double mean;
        float low = Float.POSITIVE_INFINITY;
        float high = Float.NEGATIVE_INFINITY;
        void include(float value, long dt) {
            if (dt <= 0) return;
            mean += value * (double) dt;
            low = Math.min(low, value);
            high = Math.max(high, value);
        }
    }

    private final ArrayDeque<Point> points = new ArrayDeque<>();

    void add(long t, float value) {
        if (!Float.isFinite(value) || value < 0 || (!points.isEmpty() && t < last().at)) return;
        if (!points.isEmpty() && last().at == t) points.removeLast();
        points.add(new Point(t, value));
        while (points.size() > 1 && points.getFirst().at < t - 35000) {
            Point p = points.removeFirst();
            if (points.getFirst().at > t - 35000) {
                points.addFirst(p);
                break;
            }
        }
    }

    Point last() { return points.peekLast(); }
    long start() { return points.getFirst().at; }
    void clear() { points.clear(); }

    Stats stats(long from, long until) {
        if (points.isEmpty() || from < start() || until <= from) return null;
        Stats s = new Stats();
        long t = from;
        float value = points.getFirst().lux;
        for (Point p : points) {
            if (p.at >= until) break;
            if (p.at > t) {
                s.include(value, p.at - t);
                t = p.at;
            }
            value = p.lux;
        }
        s.include(value, until - t);
        s.mean /= until - from;
        return s;
    }

    void samples(long from, int step, float[] dest) {
        int i = 0;
        float lastValue = Float.NaN;
        for (Point p : points) {
            while (i < dest.length && from + i * step < p.at) dest[i++] = lastValue;
            if (i == dest.length) return;
            lastValue = p.lux;
        }
        while (i < dest.length) dest[i++] = lastValue;
    }
}
