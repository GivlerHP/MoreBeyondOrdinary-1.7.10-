package ru.givler.mbo.integration.bukkit;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.entity.player.EntityPlayerMP;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.givler.mbo.core.LoadingArt;

/** WorldGuard 5.9 on Bukkit hybrids. No Bukkit or WorldGuard dependency on pure Forge. */
public final class WorldGuardEntry {
    private static final Logger LOG = LogManager.getLogger("MBO");
    private static final Map<String, LoadingArt> rules = new HashMap<>();
    private static boolean warned;

    private WorldGuardEntry() {}

    public static void load(File configDirectory) {
        Path file = configDirectory.toPath().resolve("MoreBeyondOrdinary/loading_regions.cfg");
        rules.clear();
        warned = false;
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(file.getParent());
                StringBuilder template = new StringBuilder(
                        "# Фоны при входе в приваты WorldGuard. UTF-8. После правки перезапустите сервер.\n"
                      + "# Уберите # перед нужным правилом и замените your_region на ID привата.\n"
                      + "# world/your_region = castle\n"
                      + "# your_region = sakura\n"
                      + "# Без имени мира правило действует во всех мирах. Регистр не важен.\n"
                      + "# При пересечении важнее приоритет WorldGuard, затем точный мир, затем ID по алфавиту.\n"
                      + "# Если совпадений нет, остаётся выбор по Towny и биому.\n"
                      + "# Доступные фоны\n");
                int i = 0;
                for (LoadingArt art : LoadingArt.values()) {
                    template.append(i++ % 7 == 0 ? "\n# " : ", ").append(art.name().toLowerCase(Locale.ROOT));
                }
                Files.write(file, template.append('\n').toString().getBytes(StandardCharsets.UTF_8),
                        StandardOpenOption.CREATE_NEW);
            }
            int number = 0;
            for (String raw : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                number++;
                String line = raw.replace("\uFEFF", "").split("#", 2)[0].trim();
                if (line.isEmpty()) continue;
                int eq = line.indexOf('=');
                String key = eq < 0 ? "" : line.substring(0, eq).trim().toLowerCase(Locale.ROOT);
                String id = line.substring(eq + 1).trim().toLowerCase(Locale.ROOT);
                LoadingArt art = LoadingArt.named(id.endsWith(".png") ? id.substring(0, id.length() - 4) : id);
                if (art == null || key.isEmpty() || key.startsWith("/") || key.endsWith("/")) {
                    LOG.warn("Ignoring invalid loading region rule in {} at line {}", file, number);
                    continue;
                }
                if (rules.put(key, art) != null) LOG.warn("Replaced duplicate loading region rule for {}", key);
            }
            LOG.info("Loaded {} WorldGuard loading backgrounds from {}", rules.size(), file);
        } catch (IOException failure) {
            LOG.warn("Cannot read loading region rules from " + file, failure);
        }
    }

    public static LoadingArt at(EntityPlayerMP player) {
        if (rules.isEmpty()) return null;
        try {
            Object plugins = Class.forName("org.bukkit.Bukkit").getMethod("getPluginManager").invoke(null);
            Object wg = Class.forName("org.bukkit.plugin.PluginManager").getMethod("getPlugin", String.class)
                    .invoke(plugins, "WorldGuard");
            if (wg == null || !Boolean.TRUE.equals(wg.getClass().getMethod("isEnabled").invoke(wg))) return null;
            // At this point the player is not yet registered in Bukkit's online player list.
            Object entity = player.getClass().getMethod("getBukkitEntity").invoke(player);
            Object location = Class.forName("org.bukkit.entity.Entity").getMethod("getLocation").invoke(entity);
            Class<?> locationType = Class.forName("org.bukkit.Location");
            Class<?> worldType = Class.forName("org.bukkit.World");
            Object world = locationType.getMethod("getWorld").invoke(location);
            if (world == null) return null;
            Object manager = wg.getClass().getMethod("getRegionManager", worldType).invoke(wg, world);
            if (manager == null) return null;
            Object regions = manager.getClass().getMethod("getApplicableRegions", locationType).invoke(manager, location);
            return select((String) worldType.getMethod("getName").invoke(world), (Iterable<?>) regions);
        } catch (ClassNotFoundException absent) {
            return null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            if (!warned) {
                warned = true;
                LOG.warn("WorldGuard entry lookup unavailable, using normal loading background", failure);
            }
            return null;
        }
    }

    static LoadingArt select(String world, Iterable<?> regions) throws ReflectiveOperationException {
        String prefix = world.toLowerCase(Locale.ROOT) + "/";
        LoadingArt best = null;
        int priority = Integer.MIN_VALUE;
        boolean specific = false;
        String winner = "";
        for (Object region : regions) {
            String id = ((String) region.getClass().getMethod("getId").invoke(region)).toLowerCase(Locale.ROOT);
            LoadingArt art = rules.get(prefix + id);
            boolean exact = art != null;
            if (!exact) art = rules.get(id);
            if (art == null) continue;
            int weight = (Integer) region.getClass().getMethod("getPriority").invoke(region);
            if (best == null || weight > priority || (weight == priority
                    && (exact != specific ? exact : id.compareTo(winner) < 0))) {
                best = art;
                priority = weight;
                specific = exact;
                winner = id;
            }
        }
        return best;
    }
}
