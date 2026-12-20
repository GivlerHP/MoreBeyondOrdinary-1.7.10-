package ru.givler.mbo.server;

import net.minecraft.server.MinecraftServer;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.AnvilChunkLoader;
import net.minecraft.world.gen.ChunkProviderServer;
import org.apache.logging.log4j.LogManager;

/** Pre-save dirty terrain during quiet integrated-server ticks. Vanilla's full save still runs. */
public final class AutosavePacer implements IProgressUpdate {
    private static final boolean DISABLED = Boolean.getBoolean("mbo.disableAutosavePacing");
    private static int selected;
    private static long elapsed;
    private final long deadline;
    private int count;

    AutosavePacer(long deadline) { this.deadline = deadline; }

    public static boolean allow(boolean needed, Object progress, Object candidate) {
        if (!needed || !(progress instanceof AutosavePacer)) return needed;
        AutosavePacer pass = (AutosavePacer) progress;
        if (pass.count >= 2 || !(candidate instanceof Chunk)) return false;
        Chunk chunk = (Chunk) candidate;
        // Entity chunks would be written a second time by needsSaving(true).
        if (!chunk.isModified || chunk.hasEntities || !chunk.isChunkLoaded || System.nanoTime() >= pass.deadline)
            return false;
        pass.count++;
        return true;
    }

    public static void tick(long tickStart) {
        if (DISABLED) return;
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || server.isDedicatedServer() || !server.isServerRunning()) return;
        int phase = server.getTickCounter() % 900;
        if (phase == 0) {
            if (selected != 0) LogManager.getLogger("MBO").info(
                    "Autosave prepass: {} terrain chunks, {} ms across ticks", selected, elapsed / 1_000_000L);
            selected = 0;
            elapsed = 0;
        }
        if (phase < 720 || server.worldServers == null || server.worldServers.length == 0) return;
        long start = System.nanoTime();
        if (start - tickStart > 25_000_000L) return;
        WorldServer world = server.worldServers[0];
        if (world == null || world.levelSaving) return;
        ChunkProviderServer provider = world.theChunkProviderServer;
        if (provider == null || provider.getClass() != ChunkProviderServer.class || !provider.canSave()
                || provider.currentChunkLoader == null || provider.currentChunkLoader.getClass() != AnvilChunkLoader.class)
            return;
        AutosavePacer pass = new AutosavePacer(start + 1_500_000L);
        provider.saveChunks(false, pass);
        selected += pass.count;
        elapsed += System.nanoTime() - start;
    }

    @Override public void displayProgressMessage(String message) {}
    @Override public void resetProgressAndMessage(String message) {}
    @Override public void resetProgresAndWorkingMessage(String message) {}
    @Override public void setLoadingProgress(int progress) {}
    @Override public void func_146586_a() {}
}
