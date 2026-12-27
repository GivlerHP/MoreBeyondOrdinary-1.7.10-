package ru.givler.mbo.client.gui;

import java.util.Random;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.lwjgl.opengl.GL11;
import static ru.givler.mbo.core.LoadingArt.HEIGHT;
import static ru.givler.mbo.core.LoadingArt.WIDTH;

/** Parallax fog at the same resolution and filtering as the background art. */
final class LoadingMist {
    static final long REVEAL_NANOS = 1_100_000_000L;
    private static final int[] COLORS = {
            0x0b1521, 0x112031, 0x182c3e, 0x20394c, 0x2c485b, 0x38596a,
            0x476b7b, 0x597e8a, 0x6f949d, 0x88aab0, 0x9dbebf, 0xb6d2cd,
            0xccdfd3, 0xe5ebd7, 0xfff5da
    };
    private final float[] cloud = new float[256*256];
    private final float[] radius = new float[WIDTH*HEIGHT];
    private final float[] scale = new float[3], weight = new float[3];
    private final Bank[] banks = {new Bank(), new Bank(), new Bank()};
    private DynamicTexture texture;

    LoadingMist() {
        // Build a seamless noise tile once. No random sampling or allocations per frame.
        Random random = new Random(0xA71A);
        float[] grid = new float[256*256];
        for (int i = 0; i < grid.length; i++) grid[i] = random.nextFloat() * 2 - 1;
        for (int y = 0; y < 256; y++) {
            for (int x = 0; x < 256; x++) {
                float a = .72f;
                for (int step = 64; step >= 2; step >>= 1) {
                    int u = x & -step, v = y & -step;
                    int right = (u + step) & 255, bottom = (v + step) & 255;
                    float dx = smooth((x-u)/(float)step), dy = smooth((y-v)/(float)step);
                    float upper = mix(grid[v*256+u], grid[v*256+right], dx);
                    float lower = mix(grid[bottom*256+u], grid[bottom*256+right], dx);
                    cloud[256*y+x] += a * mix(upper, lower, dy);
                    a *= .56f;
                }
            }
        }
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                float dx = (x-160)/160f, dy = (y-78)/96f;
                radius[y*WIDTH+x] = (float)Math.sqrt(dx*dx+dy*dy);
            }
        }
    }

    private static float mix(float a, float b, float amount) { return a + (b-a)*amount; }
    private static float smooth(float v) { return v*v*(3-2*v); }

    // Horizontal sample positions repeat on every scanline. Vertical ones repeat across a row.
    private final class Bank {
        private final int[] left = new int[WIDTH];
        private final float[] fraction = new float[WIDTH];
        private int top, bottom;
        private float dy;

        void columns(float zoom, float drift, int offset) {
            for (int x = 0; x < WIDTH; x++) {
                float u = (x-160)*zoom + drift + offset;
                int cell = (int)Math.floor(u);
                left[x] = cell & 255;
                fraction[x] = u - cell;
            }
        }

        void row(float v) {
            int cell = (int)Math.floor(v);
            top = (cell&255)<<8;
            bottom = ((cell+1)&255)<<8;
            dy = v-cell;
        }

        float sample(int x) {
            int l = left[x], r = (l+1)&255;
            float dx = fraction[x];
            return mix(mix(cloud[top+l], cloud[top+r], dx),
                    mix(cloud[bottom+l], cloud[bottom+r], dx), dy);
        }
    }

    void paint(int[] pixels, double seconds, float reveal) {
        // Each bank grows towards the camera, then recycles while its weight is zero.
        for (int i = 0; i < 3; i++) {
            double age = (seconds * .135 + i/3.0) % 1;
            scale[i] = (float)(1.9 * Math.exp(-1.65*age));
            weight[i] = (float)((1 - Math.cos(2*Math.PI*age)) / 3);
        }
        float wind = (float)(seconds * 7 % 256);
        Bank a = banks[0], b = banks[1], c = banks[2];
        a.columns(scale[0], wind, 0);
        b.columns(scale[1], -wind, 70);
        c.columns(scale[2], wind, 137);
        float opening = reveal * 2.6f - .6f;
        for (int y = 0, p = 0; y < HEIGHT; y++) {
            float dy = (y-78)*1.55f;
            a.row(dy*scale[0]+61);
            b.row(dy*scale[1]+151);
            c.row(dy*scale[2]+238);
            for (int x = 0; x < WIDTH; x++, p++) {
                float n = weight[0]*a.sample(x) + weight[1]*b.sample(x) + weight[2]*c.sample(x);
                float distance = radius[p] + .40f*n;
                int shade = (int)(13.5f - 9*distance - .012f*dy);
                int alpha = 255;
                if (reveal > 0) {
                    float density = (distance - opening) * 1.85f;
                    alpha = (int)(255 * smooth(Math.max(0, Math.min(1, density))));
                }
                pixels[p] = (alpha << 24) | COLORS[Math.max(0, Math.min(COLORS.length-1, shade))];
            }
        }
        // Flecks of light follow the same vanishing point as the mist.
        for (int i = 0; i < 65; i++) {
            double t = (seconds*(.14 + .017*(i%5)) + i*.41421) % 1;
            double r = .07 + t*t*1.55;
            int x = 160 + (int)(170*r*Math.cos(i*2.4)), y = 78 + (int)(96*r*Math.sin(i*2.4));
            if (x<0 || x>=WIDTH || y<0 || y>=HEIGHT) continue;
            int p = y*WIDTH+x;
            int highlight = (int)(6*Math.sin(Math.PI*t));
            if (highlight > 1) pixels[p] = (pixels[p]&0xff000000) | COLORS[8+highlight];
        }
    }

    void draw(double seconds, float reveal, float opacity) {
        if (texture == null) texture = new DynamicTexture(WIDTH, HEIGHT);
        paint(texture.getTextureData(), seconds, reveal);
        texture.updateDynamicTexture();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture.getGlTextureId());
        GL11.glColor4f(1, 1, 1, opacity);
        Gui.func_152125_a(0, 0, 0, 0, 16, 9, WIDTH, HEIGHT, 16, 9);
    }
}
