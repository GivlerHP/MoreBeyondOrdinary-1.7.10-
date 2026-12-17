package ru.givler.mbo.core;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.EmptyChunk;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraftforge.common.DimensionManager;

/** Runs on the integrated server before the local client can begin login. */
public final class WorldEntryPreparation {
    private static final long EXTRA_LOAD_LIMIT = 25_000_000_000L;
    private static volatile int viewRadius;
    private static volatile int loaded;
    private static volatile int total;
    private static volatile int dimension;

    public static int dimension() { return dimension; }

    private WorldEntryPreparation() {}

    public static void begin(int renderDistance) {
        viewRadius = Math.max(2, Math.min(32, renderDistance));
        loaded = 0;
        total = 0;
    }

    public static int loaded() { return loaded; }
    public static int total() { return total; }
    static int viewRadius() { return viewRadius; }

    public static boolean prepare(boolean started, IntegratedServer server) {
        if (!started || !server.isServerRunning()) return started;
        LocalEntryPause.begin(server);
        WorldServer overworld = server.worldServerForDimension(0);
        NBTTagCompound saved = overworld.getWorldInfo().getPlayerNBTTagCompound();
        WorldServer world = overworld;
        ChunkCoordinates spawn = overworld.getSpawnPoint();
        int x = spawn.posX >> 4;
        int z = spawn.posZ >> 4;
        if (saved != null) {
            int dimension = saved.getInteger("Dimension");
            NBTTagList position = saved.getTagList("Pos", 6);
            WorldServer destination = position.tagCount() >= 3 && DimensionManager.isDimensionRegistered(dimension)
                    ? server.worldServerForDimension(dimension) : null;
            if (destination != null) {
                world = destination;
                x = MathHelper.floor_double(position.func_150309_d(0)) >> 4;
                z = MathHelper.floor_double(position.func_150309_d(2)) >> 4;
            }
        }

        int radius = viewRadius;
        dimension = world.provider.dimensionId;
        total = (2 * radius + 1) * (2 * radius + 1);
        org.apache.logging.log4j.LogManager.getLogger("MBO").info("Preparing {} server chunks before local login", total);
        long startedAt = System.nanoTime();
        ChunkProviderServer chunks = world.theChunkProviderServer;
        if (!load(chunks, x, z)) {
            throw new IllegalStateException("Could not prepare the spawn chunk in dimension " + world.provider.dimensionId);
        }
        for (int ring = 1; ring <= radius; ring++) {
            for (int offset = -ring; offset < ring; offset++) {
                if (!server.isServerRunning() || System.nanoTime() - startedAt >= EXTRA_LOAD_LIMIT) return started;
                load(chunks, x + offset, z - ring);
                load(chunks, x + ring, z + offset);
                load(chunks, x - offset, z + ring);
                load(chunks, x - ring, z - offset);
            }
        }
        return started;
    }

    private static boolean load(ChunkProviderServer chunks, int x, int z) {
        net.minecraft.world.chunk.Chunk chunk = chunks.loadChunk(x, z);
        if (chunk == null || chunk instanceof EmptyChunk) return false;
        loaded++;
        return true;
    }
}
