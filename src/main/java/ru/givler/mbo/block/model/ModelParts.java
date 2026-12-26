package ru.givler.mbo.block.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Oriented model cubes ("parts") for exact selection and outlines. A part is origin xyz plus
 * edge vectors u, v, w (12 values); its points are o + a*u + b*v + c*w with a, b, c in 0..1.
 * Collision cannot use these (1.7.10 only collides axis-aligned boxes).
 */
public final class ModelParts {
    private ModelParts() {}

    /** Parts turned like {@code BlockDecorModel.rotateBounds} (around the cell centre) and lifted by dy. */
    public static double[][] rotate(double[][] parts, int facing, double dy) {
        double[][] out = new double[parts.length][];
        for (int i = 0; i < parts.length; i++) {
            double[] p = parts[i], r = new double[12];
            for (int k = 0; k < 4; k++) {
                double x = p[k * 3], y = p[k * 3 + 1], z = p[k * 3 + 2];
                if (k == 0) { x -= .5; z -= .5; y += dy; }
                double rx, rz;
                switch (facing & 3) {
                    case 1: rx = -z; rz = x; break;
                    case 2: rx = -x; rz = -z; break;
                    case 3: rx = z; rz = -x; break;
                    default: rx = x; rz = z; break;
                }
                if (k == 0) { rx += .5; rz += .5; }
                r[k * 3] = rx; r[k * 3 + 1] = y; r[k * 3 + 2] = rz;
            }
            out[i] = r;
        }
        return out;
    }

    private static int planeAxis(double[] p) {
        for (int i=3; i<12; i+=3)
            if (p[i]==0 && p[i+1]==0 && p[i+2]==0) return i/3-1;
        return -1;
    }

    /** A flat rectangle uses a unit normal for its missing basis vector.
     * Its interval along this axis stays [0,0], so this adds no geometry. */
    public static double[][] inverses(double[][] parts) {
        double[][] out = new double[parts.length][];
        for (int i = 0; i < parts.length; i++) {
            double[] p = parts[i];
            int flat=planeAxis(p);
            if (flat>=0) {
                int a=3+3*((flat+1)%3), b=3+3*((flat+2)%3);
                double[] n=unit(new double[]{p[a+1]*p[b+2]-p[a+2]*p[b+1],
                        p[a+2]*p[b]-p[a]*p[b+2], p[a]*p[b+1]-p[a+1]*p[b]});
                p=p.clone();
                System.arraycopy(n,0,p,3+3*flat,3);
            }
            double ux = p[3], uy = p[4], uz = p[5], vx = p[6], vy = p[7], vz = p[8], wx = p[9], wy = p[10], wz = p[11];
            double det = ux * (vy * wz - vz * wy) - vx * (uy * wz - uz * wy) + wx * (uy * vz - uz * vy);
            if (Math.abs(det) < 1e-12) continue;
            // Rows map a world offset to (a, b, c).
            out[i] = new double[] {
                (vy * wz - vz * wy) / det, (vz * wx - vx * wz) / det, (vx * wy - vy * wx) / det,
                (uz * wy - uy * wz) / det, (ux * wz - uz * wx) / det, (uy * wx - ux * wy) / det,
                (uy * vz - uz * vy) / det, (uz * vx - ux * vz) / det, (ux * vy - uy * vx) / det};
        }
        return out;
    }

    private static boolean inside(double[] p, double[] inv, double x, double y, double z) {
        if (inv == null) return false;
        int flat=planeAxis(p);
        x -= p[0]; y -= p[1]; z -= p[2];
        for (int r = 0; r < 3; r++) {
            double l = inv[r * 3] * x + inv[r * 3 + 1] * y + inv[r * 3 + 2] * z;
            if (r==flat ? Math.abs(l)>1e-8 : l < 0 || l > 1) return false;
        }
        return true;
    }

    /**
     * Nearest hit of the segment start→end (relative to the parts' block) with any part.
     * @return {t, hitX, hitY, hitZ, side} or null
     */
    public static double[] rayTrace(double[][] parts, double[][] inv,
                                    double sx, double sy, double sz, double ex, double ey, double ez) {
        double best = Double.MAX_VALUE;
        double[] result = null;
        double dx = ex - sx, dy = ey - sy, dz = ez - sz;
        for (int i = 0; i < parts.length; i++) {
            double[] m = inv[i];
            if (m == null) continue;
            double[] p = parts[i];
            int flat=planeAxis(p);
            double ox = sx - p[0], oy = sy - p[1], oz = sz - p[2];
            double tMin = 0, tMax = 1;
            int axis = -1;
            boolean low = false;
            for (int r = 0; r < 3 && tMin <= tMax; r++) {
                double o = m[r * 3] * ox + m[r * 3 + 1] * oy + m[r * 3 + 2] * oz;
                double d = m[r * 3] * dx + m[r * 3 + 1] * dy + m[r * 3 + 2] * dz;
                if (Math.abs(d) < 1e-12) {
                    if (r==flat || o < -1e-9 || o > 1+1e-9) tMax = -1;
                    continue;
                }
                double t0 = -o / d, t1 = r==flat ? t0 : (1 - o) / d;
                if (r==flat && Math.abs(t0)<1e-9) t0=t1=0;
                boolean entersLow = d > 0;
                if (!entersLow) { double t = t0; t0 = t1; t1 = t; }
                // Vanilla advances the ray to the next block boundary before calling us.
                // An entry at t=0 still has a face (not necessarily UP).
                if (t0 > tMin || (axis < 0 && t0 >= -1e-9)) {
                    tMin = Math.max(0, t0);
                    axis = r;
                    low = entersLow;
                }
                if (t1 < tMax) tMax = t1;
            }
            if (tMin > tMax || tMin >= best) continue;
            best = tMin;
            int side;
            if (axis < 0) side = 1;
            else {
                // Outward normal of the entered face: ∓ the inverse row (the face's plane normal).
                double s = low ? -1 : 1;
                side = side(s * m[axis * 3], s * m[axis * 3 + 1], s * m[axis * 3 + 2]);
            }
            result = new double[] {tMin, sx + dx * tMin, sy + dy * tMin, sz + dz * tMin, side};
        }
        return result;
    }

    private static int side(double nx, double ny, double nz) {
        double ax = Math.abs(nx), ay = Math.abs(ny), az = Math.abs(nz);
        if (ay >= ax && ay >= az) return ny < 0 ? 0 : 1;
        if (az >= ax) return nz < 0 ? 2 : 3;
        return nx < 0 ? 4 : 5;
    }

    private static final int SEGMENTS = 8;
    private static final double EPS = 0.003;

    /**
     * Silhouette edges of the union of the parts, as line segments (6 floats each). Edges inside
     * the shape or along a flat surface continuing into a neighbouring part are left out.
     */
    public static float[] outline(double[][] parts) {
        return outline(parts, null);
    }

    static float[] outline(double[][] parts, List<Integer> owners) {
        double[][] inv = inverses(parts);
        List<double[]> lines = new ArrayList<double[]>();
        double[] seg = null;
        for (int i = 0; i < parts.length; i++) {
            double[] p = parts[i];
            if (inv[i] == null) continue;
            int flat=planeAxis(p);
            for (int axis = 0; axis < 3; axis++) {
                if (axis==flat) continue;
                int a1 = (axis + 1) % 3, a2 = (axis + 2) % 3;
                double[] e = vec(p, axis), d1 = unit(vec(p, a1)), d2 = unit(vec(p, a2));
                for (int s1 = 0; s1 < 2; s1++) for (int s2 = 0; s2 < 2; s2++) {
                    // A plane has four perimeter edges, not two coincident sets.
                    if ((flat==a1 && s1!=0) || (flat==a2 && s2!=0)) continue;
                    double bx = p[0] + s1 * p[3 + a1 * 3] + s2 * p[3 + a2 * 3];
                    double by = p[1] + s1 * p[4 + a1 * 3] + s2 * p[4 + a2 * 3];
                    double bz = p[2] + s1 * p[5 + a1 * 3] + s2 * p[5 + a2 * 3];
                    // Outward directions of the two faces meeting at this edge.
                    double f1 = s1 == 0 ? -1 : 1, f2 = s2 == 0 ? -1 : 1;
                    seg = null;
                    for (int k = 0; k < SEGMENTS; k++) {
                        double t0 = (double) k / SEGMENTS, t1 = (k + 1.0) / SEGMENTS, tm = (t0 + t1) / 2;
                        double mx = bx + e[0] * tm, my = by + e[1] * tm, mz = bz + e[2] * tm;
                        boolean visible = flat<0 ? visible(parts, inv, mx, my, mz, d1, d2, f1, f2)
                                : exposed(parts, inv, i, mx, my, mz, flat==a1 ? d2 : d1, flat==a1 ? f2 : f1);
                        if (visible) {
                            if (seg == null) {
                                seg = new double[] {bx + e[0] * t0, by + e[1] * t0, bz + e[2] * t0, 0, 0, 0};
                                lines.add(seg);
                                if (owners != null) owners.add(i);
                            }
                            seg[3] = bx + e[0] * t1; seg[4] = by + e[1] * t1; seg[5] = bz + e[2] * t1;
                        } else seg = null;
                    }
                }
            }
        }
        float[] out = new float[lines.size() * 6];
        for (int i = 0; i < lines.size(); i++) for (int k = 0; k < 6; k++) out[i * 6 + k] = (float) lines.get(i)[k];
        return out;
    }

    // Suppress shared edges where the alpha mask was split into adjacent rectangles.
    private static boolean exposed(double[][] parts,double[][] inv,int owner,double x,double y,double z,
                                   double[] dir,double sign) {
        x+=EPS*sign*dir[0]; y+=EPS*sign*dir[1]; z+=EPS*sign*dir[2];
        for (int i=0;i<parts.length;i++)
            if (i!=owner && inside(parts[i],inv[i],x,y,z)) return false;
        return true;
    }

    private static boolean visible(double[][] parts, double[][] inv, double mx, double my, double mz,
                                   double[] d1, double[] d2, double f1, double f2) {
        boolean[] in = new boolean[4];
        int count = 0;
        for (int q = 0; q < 4; q++) {
            double a = (q & 1) == 0 ? -EPS : EPS, b = (q & 2) == 0 ? -EPS : EPS;
            a *= f1; b *= f2; // q = 0 is the quadrant inside this part
            double x = mx + d1[0] * a + d2[0] * b, y = my + d1[1] * a + d2[1] * b, z = mz + d1[2] * a + d2[2] * b;
            for (int j = 0; j < parts.length && !in[q]; j++) in[q] = inside(parts[j], inv[j], x, y, z);
            if (in[q]) count++;
        }
        if (count == 1 || count == 3) return true;
        // Two inside: a flat continuation when they share a side, a crease when diagonal.
        return count == 2 && in[0] == in[3];
    }

    private static double[] vec(double[] p, int axis) {
        return new double[] {p[3 + axis * 3], p[4 + axis * 3], p[5 + axis * 3]};
    }

    private static double[] unit(double[] v) {
        double l = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        return l < 1e-12 ? v : new double[] {v[0] / l, v[1] / l, v[2] / l};
    }
}
