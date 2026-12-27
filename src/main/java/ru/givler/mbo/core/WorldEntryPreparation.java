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
    private static volatile LoadingArt entryArt;
    private static volatile boolean nodeTexture;

    public static int dimension() { return dimension; }
    public static LoadingArt entryArt() { return entryArt; }
    public static boolean needsNodeTexture() { return nodeTexture; }

    private WorldEntryPreparation() {}

    public static void begin(int renderDistance) {
        entryArt = null;
        nodeTexture = false;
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
        int blockX = spawn.posX;
        double eyeY = spawn.posY + 1.62F;
        int blockZ = spawn.posZ;
        if (saved != null) {
            int dimension = saved.getInteger("Dimension");
            NBTTagList position = saved.getTagList("Pos", 6);
            WorldServer destination = position.tagCount() >= 3 && DimensionManager.isDimensionRegistered(dimension)
                    ? server.worldServerForDimension(dimension) : null;
            if (destination != null) {
                world = destination;
                blockX = MathHelper.floor_double(position.func_150309_d(0));
                eyeY = position.func_150309_d(1) + 1.62F;
                blockZ = MathHelper.floor_double(position.func_150309_d(2));
            }
        }

        int x = blockX >> 4, z = blockZ >> 4;
        int radius = viewRadius;
        dimension = world.provider.dimensionId;
        total = (2 * radius + 1) * (2 * radius + 1);
        org.apache.logging.log4j.LogManager.getLogger("MBO").info("Preparing {} server chunks before local login", total);
        long startedAt = System.nanoTime();
        ChunkProviderServer chunks = world.theChunkProviderServer;
        if (!load(chunks, x, z)) {
            throw new IllegalStateException("Could not prepare the spawn chunk in dimension " + world.provider.dimensionId);
        }
        entryArt = LoadingArt.at(world, blockX, eyeY, blockZ);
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
        // Publish only a hint. Never give the client thread access to the server's tiles.
        if (!nodeTexture) {
            for (Object tile : chunk.chunkTileEntityMap.values()) {
                if (tile == null) continue;
                String name = tile.getClass().getName();
                if ("thaumcraft.common.tiles.TileNode".equals(name)
                        || "thaumcraft.common.tiles.TileJarNode".equals(name)) {
                    nodeTexture = true;
                    break;
                }
            }
        }
        loaded++;
        return true;
    }
}
