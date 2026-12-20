package ru.givler.mbo.cutscene;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.IChunkProvider;

final class CameraSpaceSmoke {
    static class Viewer extends EntityPlayerMP {
        Viewer() { super(null, null, null, null); }
        @Override public boolean isSneaking() { return false; }
    }
    static class Level extends WorldServer {
        IChunkProvider providerStub;
        boolean loaded;
        int wall;
        Level() { super(null, null, "test", 0, null, null); }
        @Override public IChunkProvider getChunkProvider() { return providerStub; }
        @Override public int getBlockMetadata(int x, int y, int z) { return 0; }
        @Override public net.minecraft.block.Block getBlock(int x, int y, int z) {
            if (!loaded) throw new AssertionError("Queried unloaded terrain");
            return x == wall ? Blocks.stone : Blocks.air;
        }
    }
    static void run() throws Exception {
        Field field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        sun.misc.Unsafe unsafe = (sun.misc.Unsafe)field.get(null);
        // This smoke test runs in a standalone JavaExec process, outside LaunchWrapper.
        Field side = cpw.mods.fml.relauncher.FMLRelaunchLog.class.getDeclaredField("side");
        side.setAccessible(true);
        side.set(null, cpw.mods.fml.relauncher.Side.SERVER);
        Class<?> fml = cpw.mods.fml.common.Loader.class;
        Field instance = fml.getDeclaredField("instance");
        instance.setAccessible(true);
        instance.set(null, unsafe.allocateInstance(fml));
        Field mods = fml.getDeclaredField("namedMods");
        mods.setAccessible(true);
        mods.set(instance.get(null), new java.util.HashMap<>());
        net.minecraft.init.Bootstrap.func_151354_b();
        Level level = (Level) unsafe.allocateInstance(Level.class);
        level.providerStub = (IChunkProvider)Proxy.newProxyInstance(Level.class.getClassLoader(),
                new Class[]{IChunkProvider.class}, (proxy, method, args) -> {
                    if (!method.getName().equals("chunkExists")) throw new AssertionError(method);
                    return level.loaded;
                });
        Viewer player = (Viewer)unsafe.allocateInstance(Viewer.class);
        player.worldObj = level;
        player.posX = player.posZ = .5;
        Field box = Entity.class.getDeclaredField("boundingBox");
        box.setAccessible(true);
        box.set(player, AxisAlignedBB.getBoundingBox(.2,64,.2,.8,65.8,.8));
        CameraRoute.Point point = new CameraRoute.Point();
        point.x = 5.5;
        point.y = 65.62;
        point.z = .5;
        if (CameraSpace.visible(player, point)) throw new AssertionError("unloaded");
        level.loaded = true;
        level.wall = 7;
        if (!CameraSpace.visible(player, point)) throw new AssertionError("open air");
        level.wall = 3;
        if (CameraSpace.visible(player, point)) throw new AssertionError("wall");
        point.x = 2.95;
        if (CameraSpace.visible(player, point)) throw new AssertionError("near plane");
        point.x = 2.5;
        if (!CameraSpace.visible(player, point)) throw new AssertionError("safe clearance");
        System.out.println("Camera visibility: unloaded terrain, open air, solid wall and near plane OK");
    }
}
