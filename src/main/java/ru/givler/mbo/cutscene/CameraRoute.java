package ru.givler.mbo.cutscene;

/** Authored world coordinates. Timing is either explicit or proportional to segment length. */
public final class CameraRoute {
    public static final int RANGE = 24;
    public static final class Point {
        public double x, y, z;
        public float yaw, pitch, fov = 70;
        public int ms;
        public String caption = "";
        public double distanceSquared(double px, double py, double pz) {
            double dx = x-px, dy = y-py, dz = z-pz;
            return dx*dx + dy*dy + dz*dz;
        }
        public boolean near(double px, double py, double pz) {
            return distanceSquared(px, py, pz) <= RANGE * RANGE;
        }
    }
    public Point[] points;
    public boolean distanceTiming, ease = true;
    private transient double[] timeline;

    public void prepare(int duration) {
        require(duration >= 1000 && duration <= 30000 && points != null
                && points.length >= 2 && points.length <= 64);
        timeline = new double[points.length];
        for (int i = 0; i < points.length; i++) {
            Point p = points[i];
            require(p != null && Math.abs(p.x) <= 29999980 && Math.abs(p.z) <= 29999980
                    && p.y >= 1 && p.y <= 255 && Math.abs(p.yaw) <= 360 && Math.abs(p.pitch) <= 90
                    && p.fov >= 55 && p.fov <= 100 && p.caption != null && p.caption.length() <= 180);
            if (i == 0) {
                require(p.ms == 0);
                continue;
            }
            Point last = points[i-1];
            if (distanceTiming) {
                double length = Math.sqrt(last.distanceSquared(p.x, p.y, p.z));
                require(length > 0);
                timeline[i] = timeline[i-1] + length;
            } else {
                require(p.ms > last.ms && p.ms <= duration);
                timeline[i] = p.ms;
            }
        }
        int end = points.length-1;
        if (distanceTiming) {
            for (int i = 1; i < end; i++) timeline[i] *= duration / timeline[end];
            timeline[end] = duration;
        } else require(points[end].ms == duration);
    }
    private static void require(boolean valid) {
        if (!valid) throw new IllegalArgumentException("Invalid camera route or timing");
    }
    public void sample(long elapsed, Point result) {
        int last = timeline.length - 1;
        double time = Math.max(0, Math.min(elapsed, timeline[last]));
        if (distanceTiming && ease) time = smooth(time / timeline[last]) * timeline[last];
        int i = 0;
        while (i+1 < last && timeline[i+1] <= time) i++;
        Point a = points[i], b = points[i+1];
        double t = (time - timeline[i]) / (timeline[i+1] - timeline[i]);
        if (ease && !distanceTiming) t = smooth(t);
        result.x = a.x + (b.x-a.x)*t;
        result.y = a.y + (b.y-a.y)*t;
        result.z = a.z + (b.z-a.z)*t;
        float turn = (b.yaw-a.yaw) % 360;
        if (turn > 180) turn -= 360;
        if (turn < -180) turn += 360;
        result.yaw = (float)(a.yaw + turn*t);
        result.pitch = (float)(a.pitch + (b.pitch-a.pitch)*t);
        result.fov = (float)(a.fov + (b.fov-a.fov)*t);
        result.caption = a.caption;
    }
    private static double smooth(double t) { return t*t*(3-2*t); }
}
