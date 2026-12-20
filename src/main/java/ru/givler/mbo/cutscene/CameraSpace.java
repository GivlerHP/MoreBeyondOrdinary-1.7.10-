package ru.givler.mbo.cutscene;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.chunk.EmptyChunk;
import net.minecraft.world.chunk.IChunkProvider;

public final class CameraSpace {
    private CameraSpace() {}

    public static boolean visible(EntityPlayer player, CameraRoute.Point point) {
        double x = player.posX, y = player.boundingBox.minY + (player.isSneaking() ? 1.5 : 1.62), z = player.posZ;
        if (!point.near(x, y, z)) return false;
        World world = player.worldObj;
        IChunkProvider chunks = world.getChunkProvider();
        int x0 = MathHelper.floor_double(Math.min(x, point.x) - .2) >> 4;
        int x1 = MathHelper.floor_double(Math.max(x, point.x) + .2) >> 4;
        int z0 = MathHelper.floor_double(Math.min(z, point.z) - .2) >> 4;
        int z1 = MathHelper.floor_double(Math.max(z, point.z) + .2) >> 4;
        for (int cx = x0; cx <= x1; cx++) for (int cz = z0; cz <= z1; cz++) {
            if (!chunks.chunkExists(cx, cz) || world.isRemote && chunks.provideChunk(cx, cz) instanceof EmptyChunk)
                return false;
        }
        return clear(world, x, y, z, point) && hasClearance(world, point);
    }
    // The near clipping plane can see through a wall even when the center ray misses it.
    // Query only blocks around the lens, without asking for surrounding entities or chunks.
    private static boolean hasClearance(World world, CameraRoute.Point p) {
        AxisAlignedBB lens = AxisAlignedBB.getBoundingBox(p.x-.18, p.y-.18, p.z-.18,
                p.x+.18, p.y+.18, p.z+.18);
        for (int x = MathHelper.floor_double(lens.minX); x <= lens.maxX; x++)
            for (int z = MathHelper.floor_double(lens.minZ); z <= lens.maxZ; z++)
                for (int y = MathHelper.floor_double(lens.minY)-1; y <= lens.maxY; y++) {
                    net.minecraft.block.Block block = world.getBlock(x, y, z);
                    if (block.getMaterial().isLiquid() && y + 1 > lens.minY) return false;
                    AxisAlignedBB box = block.getCollisionBoundingBoxFromPool(world, x, y, z);
                    if (box != null && box.intersectsWith(lens)) return false;
                }
        return true;
    }
    public static boolean clear(World world, double x, double y, double z, CameraRoute.Point point) {
        return world.rayTraceBlocks(Vec3.createVectorHelper(x, y, z),
                Vec3.createVectorHelper(point.x, point.y, point.z)) == null;
    }
}
