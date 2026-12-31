package ru.givler.mbo.block.fauna;

import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

public final class ClutchShapeSmoke {
    private ClutchShapeSmoke() {}

    public static void check(BlockClutch block) {
        for (int flag : new int[]{0,8}) for (int stage=0; stage<=4; stage++) {
            int meta = flag | stage;
            float[] lines = block.outline(meta);
            if ((lines != null && lines.length > 0) != (stage > 0 || block.nest))
                throw new AssertionError("Clutch outline " + meta);
            int eggs = 0;
            // Half-pixel sampling catches the off-centre pair and the gaps between eggs.
            for (int i=0; i<32; i++) for (int j=0; j<32; j++) {
                double x = (i+.5)/2, z = (j+.5)/2;
                MovingObjectPosition hit = block.trace(meta,-3,64,7,
                        Vec3.createVectorHelper(-3+x/16,65,7+z/16),
                        Vec3.createVectorHelper(-3+x/16,63,7+z/16));
                double height = hit == null ? 0 : (hit.hitVec.yCoord-64)*16;
                if (hit != null && hit.sideHit != 1) throw new AssertionError("Wrong top face");
                double radius = Math.max(Math.abs(x-8),Math.abs(z-8));
                double straw = !block.nest || radius>7 ? 0 : radius>5 ? 3 : 1;
                boolean egg = height == (block.nest ? 5 : 4);
                if (egg) eggs++;
                else if (height != straw) throw new AssertionError("Wrong nest surface");
                if (stage==2 && egg != ((x>4.5 && x<7.5 && z>6 && z<9)
                        || (x>8.5 && x<11.5 && z>7 && z<10)))
                    throw new AssertionError("Pair orientation");
                if (stage==4 && radius<.5 && egg) throw new AssertionError("Gap between eggs");
            }
            if (eggs != 36*stage) throw new AssertionError("Egg area " + meta + ": " + eggs);
        }
        System.out.println("PASS clutch geometry nest=" + block.nest);
    }
}
