package ru.givler.mbo.core;

import cpw.mods.fml.common.Loader;
import java.nio.ByteBuffer;
import java.util.Map;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;

/** Apply the current season before the client builds the entry terrain. */
public final class EntrySeasonSync {
    public static final byte MESSAGE = 8;
    private static final String HANDLER = "sereneseasons.handler.season.SeasonHandler";

    private EntrySeasonSync() {}

    static byte[] snapshot(World world) {
        if (!Loader.isModLoaded("sereneseasons")) return null;
        try {
            Object data = Class.forName(HANDLER).getMethod("getSeasonSavedData", World.class).invoke(null, world);
            int ticks = data.getClass().getField("seasonCycleTicks").getInt(data);
            return ByteBuffer.allocate(9).put(MESSAGE).putInt(world.provider.dimensionId).putInt(ticks).array();
        } catch (ReflectiveOperationException | LinkageError error) {
            LogManager.getLogger("MBO").warn("Could not read season for world entry", error);
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    public static void apply(World world, byte[] packet) {
        if (!Loader.isModLoaded("sereneseasons")) return;
        ByteBuffer data = ByteBuffer.wrap(packet, 1, 8);
        int dimension = data.getInt(), ticks = data.getInt();
        if (dimension != world.provider.dimensionId || ticks < 0) return;
        try {
            Map<Integer, Integer> seasons = (Map<Integer, Integer>) Class.forName(HANDLER)
                    .getField("clientSeasonCycleTicks").get(null);
            seasons.put(dimension, ticks);
            if (Loader.isModLoaded("particlerain")) {
                // Use the authenticated entry snapshot, before the ordinary post-login sync.
                try {
                    Object message = Class.forName("sereneseasons.network.message.MessageSyncSeasonCycle")
                            .getConstructor(int.class, int.class).newInstance(dimension, ticks);
                    Class.forName("com.garden.weather.client.events.WeatherHooks")
                            .getMethod("onSeasonSync", Object.class).invoke(null, message);
                } catch (ReflectiveOperationException | LinkageError incompatible) {
                    LogManager.getLogger("MBO").debug("Weather will wait for normal season sync", incompatible);
                }
            }
            // Newer SereneSeasons can seed its renderer baseline before the first bulk chunk.
            try {
                Class.forName(HANDLER).getMethod("beginEntrySeason", int.class).invoke(null, ticks);
            } catch (NoSuchMethodException olderVersion) {
                // The tick map above is sufficient for older clients.
            }
        } catch (ReflectiveOperationException | LinkageError error) {
            LogManager.getLogger("MBO").warn("Could not apply season for world entry", error);
        }
    }
}
