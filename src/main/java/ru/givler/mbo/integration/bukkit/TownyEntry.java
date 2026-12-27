package ru.givler.mbo.integration.bukkit;

import net.minecraft.entity.player.EntityPlayerMP;
import org.apache.logging.log4j.LogManager;

/** Same territory lookup as TownyGui. During staging the player isn't in Bukkit's online list yet. */
public final class TownyEntry {
    private TownyEntry() {}

    public static boolean inTown(EntityPlayerMP player) {
        try {
            Object manager = Class.forName("org.bukkit.Bukkit").getMethod("getPluginManager").invoke(null);
            Object plugin = Class.forName("org.bukkit.plugin.PluginManager").getMethod("getPlugin", String.class)
                    .invoke(manager, "Towny");
            if (plugin == null || !Boolean.TRUE.equals(plugin.getClass().getMethod("isEnabled").invoke(plugin)))
                return false;
            Object entity = player.getClass().getMethod("getBukkitEntity").invoke(player);
            Object location = Class.forName("org.bukkit.entity.Entity").getMethod("getLocation").invoke(entity);
            Class<?> universe = Class.forName("com.palmergames.bukkit.towny.object.TownyUniverse", true,
                    plugin.getClass().getClassLoader());
            Object block = universe.getMethod("getTownBlock", Class.forName("org.bukkit.Location")).invoke(null, location);
            return block != null && Boolean.TRUE.equals(block.getClass().getMethod("hasTown").invoke(block));
        } catch (ClassNotFoundException absent) {
            return false;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException incompatible) {
            LogManager.getLogger("MBO").debug("Towny entry lookup unavailable", incompatible);
            return false;
        }
    }
}
