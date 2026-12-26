package ru.givler.mbo.block.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds decor hitboxes straight from the geo models, so a model edit updates its hitbox.
 * Boxes are in metadata-0 block coordinates (placement cell 0..1), without the block's model
 * offset. Runs on both sides: the geo files ship in the jar, and no client or Gecko classes
 * are used, so servers get the same collision.
 *
 * <ul>
 *   <li>Axis-aligned cubes become one box each.</li>
 *   <li>Cubes that end up rotated are sampled on a 1/16 grid, so the shape follows the slope
 *       instead of filling the rotated cube's enclosing box (as LastDawn's DecorFaceShapes).</li>
 *   <li>Contained boxes are dropped; above {@link #MAX_BOXES} the shape is merged greedily on
 *       a grid, coarsening it until it fits.</li>
 * </ul>
 *
 * The cube transform matches MBO's baked render geometry (ChunkDecorRenderer.position):
 * Gecko mirrors X and applies Rz*Ry*Rx around the mirrored pivot; metadata 0 faces SOUTH.
 */
public final class ModelHitboxes {
    private static final int GRID = 16;
    private static final int MAX_BOXES = 48;
    private static final float[][] NONE = new float[0][];
    private static final double[][] NO_PARTS = new double[0][];

    /** Collision boxes (axis-aligned, merged) and the model's visible cubes as oriented parts. */
    static final class Shape {
        final float[][] boxes;
        /** Each part: origin xyz, then edge vectors u, v, w (12 values); points are o+a*u+b*v+c*w, a,b,c in 0..1. */
        final double[][] parts;
        Shape(float[][] b, double[][] p) { boxes = b; parts = p; }
    }

    private static final Shape EMPTY = new Shape(NONE, NO_PARTS);
    private static final Map<String, Shape> CACHE = new HashMap<String, Shape>();

    private ModelHitboxes() {}

    private static synchronized Shape shapeOf(String localName,String texture) {
        String key=localName+"|"+texture;
        Shape shape = CACHE.get(key);
        if (shape == null) {
            shape = load(localName,texture);
            CACHE.put(key, shape);
        }
        return shape;
    }

    /** @return the collision boxes for a geo model (local name), or null. Callers get a copy. */
    public static float[][] get(String localName) { return get(localName,localName); }

    public static float[][] get(String localName,String texture) {
        float[][] boxes = shapeOf(localName,texture).boxes;
        if (boxes.length == 0) return null;
        float[][] copy = new float[boxes.length][];
        for (int i = 0; i < boxes.length; i++) copy[i] = boxes[i].clone();
        return copy;
    }

    /** @return the visible cubes as oriented parts (see {@link Shape#parts}), or null. Callers get a copy. */
    public static double[][] parts(String localName) { return parts(localName,localName); }

    public static double[][] parts(String localName,String texture) {
        double[][] parts = shapeOf(localName,texture).parts;
        if (parts.length == 0) return null;
        double[][] copy = new double[parts.length][];
        for (int i = 0; i < parts.length; i++) copy[i] = parts[i].clone();
        return copy;
    }

    private static Shape load(String name,String textureName) {
        String path = "/assets/mbo/geo/" + name + ".geo.json";
        try (InputStream in = ModelHitboxes.class.getResourceAsStream(path)) {
            if (in == null) return EMPTY;
            JsonObject root = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray geometry = root.getAsJsonArray("minecraft:geometry");
            if (geometry == null || geometry.size() == 0) return EMPTY;
            JsonObject geo = geometry.get(0).getAsJsonObject();
            JsonArray bones = geo.getAsJsonArray("bones");
            if (bones == null) return EMPTY;
            Texture texture = Texture.load(textureName, geo.getAsJsonObject("description"));
            return shape(bones, "hourglass".equals(name) ? 1 : 0, texture);
        } catch (Exception e) {
            System.err.println("[MBO] Could not build hitboxes for " + path + ": " + e);
            return EMPTY;
        }
    }

    /**
     * Decor texture alpha, to skip cubes that render nothing (fully transparent UV areas, such as
     * overlay or helper cubes). Read with ImageIO from the jar, so it also works on servers.
     */
    static final class Texture {
        final java.awt.image.BufferedImage image;
        final double scale;
        final boolean throughCutout;
        Texture(java.awt.image.BufferedImage i, double s, boolean cutout) {
            image = i;
            scale = s;
            throughCutout = cutout;
        }

        static Texture load(String name, JsonObject description) {
            if (description == null || !description.has("texture_width")) return null;
            try (InputStream in = ModelHitboxes.class.getResourceAsStream("/assets/mbo/" + ru.givler.mbo.client.model.decormodels.DecorResourcePaths.texture(name,""))) {
                if (in == null) return null;
                java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(in);
                if (image == null) return null;
                // Animated textures stack frames vertically: the width gives the pixel scale.
                return new Texture(image, image.getWidth() / description.get("texture_width").getAsDouble(),
                    "rope_around_the_neck".equals(ru.givler.mbo.client.model.decormodels.DecorResourcePaths.localName(name)));
            } catch (Exception e) {
                return null;
            }
        }

        /** True if any pixel of the UV rectangle (texture units) is not fully transparent. */
        boolean opaque(double u, double v, double w, double h) {
            if (w < 0) { u += w; w = -w; }
            if (h < 0) { v += h; h = -h; }
            int x0 = (int) Math.floor(u * scale), y0 = (int) Math.floor(v * scale);
            int x1 = Math.max(x0 + 1, (int) Math.ceil((u + w) * scale)), y1 = Math.max(y0 + 1, (int) Math.ceil((v + h) * scale));
            x0 = Math.max(0, x0); y0 = Math.max(0, y0);
            x1 = Math.min(image.getWidth(), x1); y1 = Math.min(image.getHeight(), y1);
            for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++)
                if ((image.getRGB(x, y) >>> 24) != 0) return true;
            return false;
        }

        /**
         * For a flat (zero-thickness) cube, its opaque texels merged into rectangles, as model-space
         * {lo, hi} pairs (before the X mirror); null keeps the whole cube. Face orientation follows
         * GeckoLib's quad baking (column 0 at the face's min-x / max-z side, row 0 at the top).
         */
        List<double[][]> flatRects(JsonObject cube, double[] origin, double[] size, double inflate) {
            int flat = size[0] == 0 ? 0 : size[2] == 0 ? 2 : size[1] == 0 ? 1 : -1;
            JsonElement uvEl = cube.get("uv");
            // The loop has depth but the opening is painted on both broad faces.
            // Extrude their mask along Z, leaving the knot and end cap volumetric.
            if (flat < 0 && throughCutout && size[2] < size[0] && size[2] < size[1]) flat = 2;
            if (flat < 0 || uvEl == null) return null;
            // a = axis along texture columns, b = along rows; flipA/flipB: fraction runs backwards.
            int a, b; boolean flipA, flipB;
            double[] rect;
            String[] faces = flat == 0 ? new String[] {"east", "west"} : flat == 2 ? new String[] {"north", "south"} : new String[] {"up", "down"};
            if (uvEl.isJsonArray()) {
                double u = uvEl.getAsJsonArray().get(0).getAsDouble(), v = uvEl.getAsJsonArray().get(1).getAsDouble();
                double w = Math.floor(size[0]), h = Math.floor(size[1]), d = Math.floor(size[2]);
                rect = flat == 0 ? new double[] {u, v + d, d, h} : flat == 2 ? new double[] {u + d, v + d, w, h} : new double[] {u + d, v, w, d};
                a = flat == 0 ? 2 : 0; b = flat == 1 ? 2 : 1;
                flipA = flat == 0; flipB = true;
                // Box UV reserves both faces even when a dimension is zero.
                // Some models paint only the second face (e.g. bow and rulers).
                if (!opaque(rect[0],rect[1],rect[2],rect[3])) {
                    rect[0] += flat==0 ? d : w;
                    if (flat==1) flipB=false;
                    else flipA=!flipA;
                }
            } else {
                JsonObject all = uvEl.getAsJsonObject();
                int which = -1;
                for (int side=0;side<2;side++) {
                    if (!all.has(faces[side])) continue;
                    JsonObject face=all.getAsJsonObject(faces[side]);
                    JsonArray xy=face.getAsJsonArray("uv"), span=face.getAsJsonArray("uv_size");
                    if (xy==null || span==null || opaque(xy.get(0).getAsDouble(),xy.get(1).getAsDouble(),
                            span.get(0).getAsDouble(),span.get(1).getAsDouble())) {
                        which=side;
                        break;
                    }
                }
                if (which < 0) return null;
                JsonObject f = all.getAsJsonObject(faces[which]);
                JsonArray at = f.getAsJsonArray("uv"), sz = f.getAsJsonArray("uv_size");
                if (at == null || sz == null) return null;
                rect = new double[] {at.get(0).getAsDouble(), at.get(1).getAsDouble(), sz.get(0).getAsDouble(), sz.get(1).getAsDouble()};
                a = flat == 0 ? 2 : 0; b = flat == 1 ? 2 : 1;
                boolean primary = which == 0;
                flipA = flat == 0 ? primary : flat == 2 && !primary;
                flipB = flat != 1 || primary;
            }
            if (rect[2] == 0 || rect[3] == 0) return null;
            int cols = (int) Math.round(Math.abs(rect[2]) * scale), rows = (int) Math.round(Math.abs(rect[3]) * scale);
            if (cols <= 0 || rows <= 0 || cols * rows > 65536) return null;
            boolean[][] mask = new boolean[rows][cols];
            int opaque = 0;
            for (int j = 0; j < rows; j++) for (int i = 0; i < cols; i++) {
                double tu = (i + .5) / cols, tv = (j + .5) / rows;
                int x = (int) Math.floor((rect[0] + rect[2] * tu) * scale), y = (int) Math.floor((rect[1] + rect[3] * tv) * scale);
                if (x < 0 || y < 0 || x >= image.getWidth() || y >= image.getHeight()) continue;
                if ((image.getRGB(x, y) >>> 24) != 0) { mask[j][i] = true; opaque++; }
            }
            if (opaque == cols * rows) return null;
            // Greedy rectangles over the texel mask.
            List<int[]> rects = new ArrayList<int[]>();
            boolean[][] used = new boolean[rows][cols];
            for (int j = 0; j < rows; j++) for (int i = 0; i < cols; i++) {
                if (!mask[j][i] || used[j][i]) continue;
                int i1 = i;
                while (i1 + 1 < cols && mask[j][i1 + 1] && !used[j][i1 + 1]) i1++;
                int j1 = j;
                outer:
                while (j1 + 1 < rows) {
                    for (int k = i; k <= i1; k++) if (!mask[j1 + 1][k] || used[j1 + 1][k]) break outer;
                    j1++;
                }
                for (int y = j; y <= j1; y++) for (int x = i; x <= i1; x++) used[y][x] = true;
                rects.add(new int[] {i, j, i1 + 1, j1 + 1});
            }
            if (rects.size() > 64) {
                int[] bb = {cols, rows, 0, 0};
                for (int[] r : rects) { bb[0] = Math.min(bb[0], r[0]); bb[1] = Math.min(bb[1], r[1]); bb[2] = Math.max(bb[2], r[2]); bb[3] = Math.max(bb[3], r[3]); }
                rects.clear(); rects.add(bb);
            }
            List<double[][]> out = new ArrayList<double[][]>();
            for (int[] r : rects) {
                double a0 = (double) r[0] / cols, a1 = (double) r[2] / cols, b0 = (double) r[1] / rows, b1 = (double) r[3] / rows;
                if (flipA) { double t = 1 - a1; a1 = 1 - a0; a0 = t; }
                if (flipB) { double t = 1 - b1; b1 = 1 - b0; b0 = t; }
                double[] lo = new double[3], hi = new double[3];
                lo[flat] = origin[flat] - inflate; hi[flat] = origin[flat] + size[flat] + inflate;
                lo[a] = origin[a] + size[a] * a0 - (a0 == 0 ? inflate : 0); hi[a] = origin[a] + size[a] * a1 + (a1 == 1 ? inflate : 0);
                lo[b] = origin[b] + size[b] * b0 - (b0 == 0 ? inflate : 0); hi[b] = origin[b] + size[b] * b1 + (b1 == 1 ? inflate : 0);
                out.add(new double[][] {lo, hi});
            }
            return out;
        }

        boolean visible(JsonObject cube, double[] size) {
            JsonElement uv = cube.get("uv");
            if (uv == null) return true;
            if (uv.isJsonArray()) {
                double u = uv.getAsJsonArray().get(0).getAsDouble(), v = uv.getAsJsonArray().get(1).getAsDouble();
                double w = Math.abs(size[0]), h = Math.abs(size[1]), d = Math.abs(size[2]);
                return opaque(u + d, v, w, d) || opaque(u + d + w, v, w, d)
                    || opaque(u, v + d, d, h) || opaque(u + d, v + d, w, h)
                    || opaque(u + d + w, v + d, d, h) || opaque(u + 2 * d + w, v + d, w, h);
            }
            for (Map.Entry<String, JsonElement> face : uv.getAsJsonObject().entrySet()) {
                JsonObject f = face.getValue().getAsJsonObject();
                JsonArray at = f.getAsJsonArray("uv"), sz = f.getAsJsonArray("uv_size");
                if (at == null || sz == null) return true;
                if (opaque(at.get(0).getAsDouble(), at.get(1).getAsDouble(), sz.get(0).getAsDouble(), sz.get(1).getAsDouble()))
                    return true;
            }
            return false;
        }
    }

    // ---- model -> boxes ----

    private static final class Part {
        final double[] pivot, rotation;
        Part(JsonObject o) { pivot = vec(o, "pivot"); rotation = vec(o, "rotation"); }
    }

    static Shape shape(JsonArray bones, double recenter, Texture texture) {
        Map<String, JsonObject> byName = new HashMap<String, JsonObject>();
        for (JsonElement e : bones) byName.put(e.getAsJsonObject().get("name").getAsString(), e.getAsJsonObject());
        List<double[]> boxes = new ArrayList<double[]>();
        List<double[]> parts = new ArrayList<double[]>();
        for (JsonElement e : bones) {
            JsonObject bone = e.getAsJsonObject();
            if (bone.has("neverRender") && bone.get("neverRender").getAsBoolean()) continue;
            JsonArray cubes = bone.getAsJsonArray("cubes");
            if (cubes == null) continue;
            List<Part> chain = new ArrayList<Part>();
            for (JsonObject b = bone; b != null; b = b.has("parent") ? byName.get(b.get("parent").getAsString()) : null)
                chain.add(new Part(b));
            for (JsonElement c : cubes) {
                JsonObject cube = c.getAsJsonObject();
                if (texture != null && !texture.visible(cube, vec(cube, "size"))) continue;
                cubeBoxes(cube, chain, recenter, boxes, parts, texture);
            }
        }
        List<double[]> valid = new ArrayList<double[]>();
        for (double[] b : boxes) {
            if (-.002 <= b[1] && b[1] < 0) b[1] = 0; // floor decals stay out of the supporting block
            if (b[0] < b[3] && b[1] < b[4] && b[2] < b[5]) valid.add(b);
        }
        if (valid.isEmpty()) return new Shape(NONE, parts.toArray(new double[parts.size()][]));
        List<double[]> result = dropContained(valid);
        for (int grid : new int[] {GRID, 8, 4, 2}) {
            if (result.size() <= MAX_BOXES) break;
            result = greedy(voxelize(valid, grid), grid);
        }
        return new Shape(finish(result), parts.toArray(new double[parts.size()][]));
    }

    private static void cubeBoxes(JsonObject cube, List<Part> chain, double recenter, List<double[]> out,
                                  List<double[]> parts, Texture texture) {
        double[] origin = vec(cube, "origin"), size = vec(cube, "size");
        double inflate = cube.has("inflate") ? cube.get("inflate").getAsDouble() : 0;
        List<double[][]> pieces = texture == null ? null : texture.flatRects(cube, origin, size, inflate);
        if (pieces == null) {
            double[] lo = new double[3], hi = new double[3];
            for (int i = 0; i < 3; i++) {
                lo[i] = origin[i] - inflate;
                hi[i] = origin[i] + size[i] + inflate;
            }
            pieces = new ArrayList<double[][]>();
            pieces.add(new double[][] {lo, hi});
        }
        Part self = new Part(cube);
        for (double[][] piece : pieces) {
            double[] lo = piece[0].clone(), hi = piece[1].clone();
            double tmp = lo[0]; lo[0] = -hi[0]; hi[0] = -tmp; // Gecko X mirror
            // Zero-thickness cubes (needles, decals, bars) select but do not collide.
            pieceBoxes(lo, hi, self, chain, recenter, size[0] == 0 || size[1] == 0 || size[2] == 0 ? null : out, parts);
        }
    }

    private static void pieceBoxes(double[] lo, double[] hi, Part self, List<Part> chain, double recenter,
                                   List<double[]> out, List<double[]> parts) {
        double[][] corners = new double[8][];
        for (int c = 0; c < 8; c++)
            corners[c] = transform(new double[] {(c & 1) == 0 ? lo[0] : hi[0], (c & 2) == 0 ? lo[1] : hi[1],
                (c & 4) == 0 ? lo[2] : hi[2]}, self, chain, recenter);
        double[] c0 = corners[0], cx = corners[1], cy = corners[2], cz = corners[4];
        parts.add(new double[] {c0[0], c0[1], c0[2], cx[0] - c0[0], cx[1] - c0[1], cx[2] - c0[2],
            cy[0] - c0[0], cy[1] - c0[1], cy[2] - c0[2], cz[0] - c0[0], cz[1] - c0[1], cz[2] - c0[2]});
        double[] mn = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
        double[] mx = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        if (out == null) return;
        for (double[] p : corners) for (int i = 0; i < 3; i++) { mn[i] = Math.min(mn[i], p[i]); mx[i] = Math.max(mx[i], p[i]); }
        if (axisAligned(self, chain)) {
            out.add(new double[] {mn[0], mn[1], mn[2], mx[0], mx[1], mx[2]});
            return;
        }
        // Rotated: sample on the grid, mapping each sample back through the inverse transform.
        double[] o = transform(new double[3], self, chain, recenter);
        double[][] axes = new double[3][];
        for (int k = 0; k < 3; k++) {
            double[] unit = new double[3]; unit[k] = 1;
            double[] p = transform(unit, self, chain, recenter);
            axes[k] = new double[] {p[0] - o[0], p[1] - o[1], p[2] - o[2]};
        }
        double[][] inv = invert(axes);
        if (inv == null) { out.add(new double[] {mn[0], mn[1], mn[2], mx[0], mx[1], mx[2]}); return; }
        double pad = 8.0 / GRID * 0.75; // thin parts still get a sample across their thickness
        int x0 = (int) Math.floor(mn[0] * GRID), y0 = (int) Math.floor(mn[1] * GRID), z0 = (int) Math.floor(mn[2] * GRID);
        int x1 = (int) Math.ceil(mx[0] * GRID), y1 = (int) Math.ceil(mx[1] * GRID), z1 = (int) Math.ceil(mx[2] * GRID);
        for (int ix = x0; ix < x1; ix++) for (int iy = y0; iy < y1; iy++) for (int iz = z0; iz < z1; iz++) {
            double wx = (ix + .5) / GRID - o[0], wy = (iy + .5) / GRID - o[1], wz = (iz + .5) / GRID - o[2];
            boolean inside = true;
            for (int r = 0; r < 3 && inside; r++) {
                double l = inv[r][0] * wx + inv[r][1] * wy + inv[r][2] * wz;
                inside = Math.min(lo[r], hi[r]) - pad <= l && l <= Math.max(lo[r], hi[r]) + pad;
            }
            if (inside) out.add(new double[] {(double) ix / GRID, (double) iy / GRID, (double) iz / GRID,
                (ix + 1.0) / GRID, (iy + 1.0) / GRID, (iz + 1.0) / GRID});
        }
    }

    private static double[] transform(double[] point, Part cube, List<Part> chain, double recenter) {
        double[] p = rotate(point, cube);
        for (Part bone : chain) p = rotate(p, bone);
        // Model pixels (mirrored X) -> metadata-0 block space.
        return new double[] {.5 - p[0] / 16 + recenter, p[1] / 16, .5 - p[2] / 16 + recenter};
    }

    private static double[] rotate(double[] point, Part part) {
        double px = -part.pivot[0], py = part.pivot[1], pz = part.pivot[2];
        double x = point[0] - px, y = point[1] - py, z = point[2] - pz;
        double[] angles = {-part.rotation[0], -part.rotation[1], part.rotation[2]};
        for (int axis = 0; axis < 3; axis++) {
            if (angles[axis] == 0) continue;
            double c = Math.cos(Math.toRadians(angles[axis])), s = Math.sin(Math.toRadians(angles[axis]));
            double a, b;
            if (axis == 0) { a = c * y - s * z; b = s * y + c * z; y = a; z = b; }
            else if (axis == 1) { a = c * x + s * z; b = -s * x + c * z; x = a; z = b; }
            else { a = c * x - s * y; b = s * x + c * y; x = a; y = b; }
        }
        return new double[] {x + px, y + py, z + pz};
    }

    private static boolean axisAligned(Part cube, List<Part> chain) {
        if (!rightAngles(cube.rotation)) return false;
        for (Part p : chain) if (!rightAngles(p.rotation)) return false;
        return true;
    }

    private static boolean rightAngles(double[] r) {
        for (double a : r) if (Math.abs(a % 90) > 1e-6) return false;
        return true;
    }

    /** Inverse of the matrix whose columns are axes[0..2]; null if singular. */
    private static double[][] invert(double[][] axes) {
        double a = axes[0][0], b = axes[1][0], c = axes[2][0];
        double d = axes[0][1], e = axes[1][1], f = axes[2][1];
        double g = axes[0][2], h = axes[1][2], i = axes[2][2];
        double det = a * (e * i - f * h) - b * (d * i - f * g) + c * (d * h - e * g);
        if (Math.abs(det) < 1e-12) return null;
        return new double[][] {
            {(e * i - f * h) / det, (c * h - b * i) / det, (b * f - c * e) / det},
            {(f * g - d * i) / det, (a * i - c * g) / det, (c * d - a * f) / det},
            {(d * h - e * g) / det, (b * g - a * h) / det, (a * e - b * d) / det}};
    }

    private static List<double[]> dropContained(List<double[]> boxes) {
        Set<String> seen = new HashSet<String>();
        List<double[]> unique = new ArrayList<double[]>();
        for (double[] b : boxes) {
            double[] r = new double[6];
            for (int k = 0; k < 6; k++) r[k] = Math.round(b[k] * 1e6) / 1e6;
            if (seen.add(Arrays.toString(r))) unique.add(r);
        }
        List<double[]> result = new ArrayList<double[]>();
        for (double[] b : unique) {
            boolean contained = false;
            for (double[] o : unique) {
                if (o == b) continue;
                if (o[0] <= b[0] && o[1] <= b[1] && o[2] <= b[2] && o[3] >= b[3] && o[4] >= b[4] && o[5] >= b[5]) {
                    contained = true;
                    break;
                }
            }
            if (!contained) result.add(b);
        }
        return result;
    }

    private static long key(int x, int y, int z) {
        return ((long) (x + 1024) << 42) | ((long) (y + 1024) << 21) | (z + 1024);
    }

    private static Set<Long> voxelize(List<double[]> boxes, int grid) {
        Set<Long> cells = new HashSet<Long>();
        for (double[] b : boxes) {
            int[] lo = new int[3], hi = new int[3];
            for (int i = 0; i < 3; i++) {
                lo[i] = (int) Math.floor(b[i] * grid + 1e-6);
                hi[i] = Math.max(lo[i] + 1, (int) Math.ceil(b[i + 3] * grid - 1e-6));
            }
            for (int x = lo[0]; x < hi[0]; x++) for (int y = lo[1]; y < hi[1]; y++) for (int z = lo[2]; z < hi[2]; z++)
                cells.add(key(x, y, z));
        }
        return cells;
    }

    /** Merges grid cells into boxes: runs along X, then extended along Z, then Y. */
    private static List<double[]> greedy(Set<Long> cells, int grid) {
        List<int[]> order = new ArrayList<int[]>();
        for (long k : cells)
            order.add(new int[] {(int) ((k >>> 42) & 0x1FFFFF) - 1024, (int) ((k >>> 21) & 0x1FFFFF) - 1024, (int) (k & 0x1FFFFF) - 1024});
        java.util.Collections.sort(order, new java.util.Comparator<int[]>() {
            @Override public int compare(int[] a, int[] b) {
                return a[1] != b[1] ? Integer.compare(a[1], b[1]) : a[2] != b[2] ? Integer.compare(a[2], b[2]) : Integer.compare(a[0], b[0]);
            }
        });
        Set<Long> left = new HashSet<Long>(cells);
        List<double[]> out = new ArrayList<double[]>();
        for (int[] s : order) {
            if (!left.contains(key(s[0], s[1], s[2]))) continue;
            int x0 = s[0], y0 = s[1], z0 = s[2], x1 = x0, y1 = y0, z1 = z0;
            while (left.contains(key(x1 + 1, y0, z0))) x1++;
            outerZ:
            while (true) {
                for (int x = x0; x <= x1; x++) if (!left.contains(key(x, y0, z1 + 1))) break outerZ;
                z1++;
            }
            outerY:
            while (true) {
                for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++)
                    if (!left.contains(key(x, y1 + 1, z))) break outerY;
                y1++;
            }
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) left.remove(key(x, y, z));
            out.add(new double[] {(double) x0 / grid, (double) y0 / grid, (double) z0 / grid,
                (x1 + 1.0) / grid, (y1 + 1.0) / grid, (z1 + 1.0) / grid});
        }
        return out;
    }

    /** Snaps values within 1/256 of a block edge onto it, so slivers do not claim a neighbouring cell. */
    private static float[][] finish(List<double[]> boxes) {
        List<float[]> result = new ArrayList<float[]>();
        for (double[] b : boxes) {
            float[] f = new float[6];
            for (int k = 0; k < 6; k++) {
                double r = Math.rint(b[k]);
                f[k] = (float) (Math.abs(b[k] - r) < 1.0 / 256 ? r : b[k]);
            }
            if (f[0] < f[3] && f[1] < f[4] && f[2] < f[5]) result.add(f);
        }
        return result.toArray(new float[result.size()][]);
    }

    private static double[] vec(JsonObject o, String key) {
        JsonArray a = o.getAsJsonArray(key);
        return a == null ? new double[3] : new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()};
    }
}
