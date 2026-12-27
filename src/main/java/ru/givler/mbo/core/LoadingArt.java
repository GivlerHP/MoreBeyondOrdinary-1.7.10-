package ru.givler.mbo.core;

import java.util.Locale;
import java.util.function.IntFunction;
import net.minecraft.block.material.Material;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;
import ru.givler.mbo.integration.caveabyss.FaunaCaveAbyss;

/** Shared by the integrated server preload and the client's first received chunk. */
public enum LoadingArt {
    VALLEY, WINTER, SAKURA, TOWN, DESERT, MESA, OCEAN, RIVER, UNDERWATER, ABYSS,
    CAVE, MAGMA, FOREST, SWAMP, ALPINE, MEADOW, JUNGLE,
    MAGICAL, TAINT, MUSHROOM, FUNGI, ARCTIC,
    LAVENDER, BAMBOO, JADE, FLOWERS, MAPLE, MYSTIC, OMINOUS, REDWOOD,
    SAVANNA, VOLCANO, MANGROVE, OASIS, LAKES, BIRCH,
    DEADWOOD, SILK, SEASONAL, EUCALYPTUS, GUARDIAN, GOLEM,
    CAVE_DESERT, CAVE_MESA, CAVE_SNOWY, CAVE_VOLCANIC, CAVE_TAIGA, CAVE_LUSH,
    CAVE_SWAMP, CAVE_JUNGLE, CAVE_MAGICAL, CAVE_EERIE, CAVE_TAINT, CAVE_SPOOKY, CAVE_MUSHROOM,
    BAYOU, DEAD_SWAMP, HIGHLAND, PRAIRIE, FROST_FOREST, CRAG, HEATHLAND, SLUDGEPIT,
    DENSE_FOREST, TEMPERATE_RAINFOREST, ALPS, TUNDRA, FEN, MOOR, SHIELD, CHAPARRAL,
    LUSH_SWAMP, BOREAL_FOREST, EERIE, ELDRITCH_CRAB, ELDRITCH_ARMOR, CASTLE,
    ROOFED_FOREST, MEGA_TAIGA, BEACH, ICE_SPIKES,
    SUNFLOWER_PLAINS, STONE_BEACH, FROZEN_RIVER, FLOWER_FOREST, TAIGA,
    DEEP_OCEAN, CANYON, COLD_BEACH, SHRUBLAND, WETLAND, ALPS_FOREST;

    public static LoadingArt named(String id) {
        for (LoadingArt art : values()) if (art.name().equalsIgnoreCase(id)) return art;
        return null;
    }

    public static final int WIDTH = 320, HEIGHT = 180;
    public final ResourceLocation texture = new ResourceLocation("mbo",
            "textures/gui/world_loading/" + name().toLowerCase(Locale.ROOT) + ".png");

    public static LoadingArt at(World world, int x, double eyeY, int z) {
        if (isOuterLands(world)) return ELDRITCH_CRAB;
        if (world.provider.dimensionId == -1) return MAGMA;
        if (world.provider.dimensionId == 1) return VALLEY;
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        // Only inspect the already loaded column. CaveAbyss can extend it below zero.
        return inColumn(biome, MathHelper.floor_double(eyeY), y -> world.blockExists(x, y, z)
                ? world.getBlock(x, y, z).getMaterial() : null);
    }

    // The Outer Lands have a configurable dimension ID and a single biome.
    public static boolean isOuterLands(World world) {
        return world != null && world.provider != null && world.provider.getClass().getName()
                .equals("thaumcraft.common.lib.world.dim.WorldProviderOuter");
    }

    private static boolean isLabyrinth(BiomeGenBase biome) {
        return biome != null && ("Eldritch".equalsIgnoreCase(biome.biomeName)
                || "Eldritch Lands".equalsIgnoreCase(biome.biomeName));
    }

    static LoadingArt inColumn(BiomeGenBase biome, int y, IntFunction<Material> column) {
        // Every maze corridor has a roof. It must not be mistaken for an overworld cave.
        if (isLabyrinth(biome)) return ELDRITCH_CRAB;
        Material eye = column.apply(y);
        if (eye == null) return y < 0 ? caveFor(biome) : forBiome(biome);
        if (eye == Material.lava) return MAGMA;
        boolean underground = y < 0 || hasRoof(y, column);
        if (eye == Material.water) {
            if (underground && FaunaCaveAbyss.isOcean(biome)) return GUARDIAN;
            if (y <= 14) return ABYSS;
            for (int dy = 1; dy <= 16; dy++) {
                if (column.apply(y + dy) != Material.water) return UNDERWATER;
            }
            return ABYSS;
        }
        if (underground) {
            for (int dy = 1; dy <= 8; dy++) {
                Material m = column.apply(y - dy);
                if (m == Material.lava) return MAGMA;
                if (m == null || m.isSolid()) break;
            }
            return caveFor(biome);
        }
        LoadingArt surface = forBiome(biome);
        if (column.apply(y - 1) != Material.water) return surface;
        // At the waterline keep landscapes that already show their own shoreline.
        switch (surface) {
            case OCEAN: case DEEP_OCEAN: case BEACH: case STONE_BEACH: case COLD_BEACH:
            case FROZEN_RIVER: case WETLAND: case CANYON:
            case SWAMP: case WINTER: case ARCTIC: case ICE_SPIKES:
            case MANGROVE: case OASIS: case LAKES: case VOLCANO: case MYSTIC:
            case BAYOU: case DEAD_SWAMP: case SLUDGEPIT: case FEN: case LUSH_SWAMP:
            case SHIELD: case BOREAL_FOREST: case TEMPERATE_RAINFOREST: case TUNDRA: case EERIE:
                return surface;
            default: return RIVER;
        }
    }

    private static boolean hasRoof(int y, IntFunction<Material> column) {
        int cover = 0;
        for (int dy = 1; dy <= 64; dy++) {
            Material m = column.apply(y + dy);
            if (m == null) break;
            if (m == Material.rock || m == Material.ground || m == Material.grass
                    || m == Material.clay || m == Material.sand || m == Material.packedIce) {
                if (++cover == 4) return true;
            } else cover = 0;
        }
        return false;
    }

    private static LoadingArt caveFor(BiomeGenBase biome) {
        if (FaunaCaveAbyss.isOcean(biome)) return GUARDIAN;
        return caveArt(FaunaCaveAbyss.caveTheme(biome));
    }

    static LoadingArt caveArt(String theme) {
        if ("NONE".equals(theme)) return CAVE;
        if ("MOUNTAIN".equals(theme)) return GOLEM;
        try {
            return valueOf("CAVE_" + theme);
        } catch (IllegalArgumentException unknownTheme) {
            return CAVE;
        }
    }

    static LoadingArt forBiome(BiomeGenBase biome) {
        if (biome == null) return VALLEY;
        if (isLabyrinth(biome)) return ELDRITCH_CRAB;
        // RTG uses vanilla biomes and their +128 variants, even with localized display names.
        if (biome == BiomeGenBase.deepOcean) return DEEP_OCEAN;
        if (biome == BiomeGenBase.coldBeach) return COLD_BEACH;
        if (biome == BiomeGenBase.stoneBeach) return STONE_BEACH;
        if (biome == BiomeGenBase.frozenRiver) return FROZEN_RIVER;
        if (biome.biomeID == BiomeGenBase.plains.biomeID + 128) return SUNFLOWER_PLAINS;
        if (biome.biomeID == BiomeGenBase.forest.biomeID + 128) return FLOWER_FOREST;
        if (biome == BiomeGenBase.taiga || biome == BiomeGenBase.taigaHills
                || biome.biomeID == BiomeGenBase.taiga.biomeID + 128) return TAIGA;
        String name = biome.biomeName == null ? "" : biome.biomeName.trim().toLowerCase(Locale.ROOT);
        // RTG stores the underlying biome in the chunk. Match its name before shared Forge tags.
        switch (name) {
            case "deep ocean": case "глубокий океан": return DEEP_OCEAN;
            case "cold beach": case "холодный пляж": case "холодный берег": return COLD_BEACH;
            case "canyon": case "canyon ravine": case "каньон": return CANYON;
            case "shrubland": case "кустарниковые заросли": case "кустарники": return SHRUBLAND;
            case "wetland": case "заболоченная местность": case "заболоченные земли": return WETLAND;
            case "alps forest": case "альпийский лес": return ALPS_FOREST;
            case "sunflower plains": case "подсолнечные равнины": case "подсолнечная равнина":
            case "равнины подсолнухов": return SUNFLOWER_PLAINS;
            case "stone beach": case "каменистый берег": case "каменный пляж": return STONE_BEACH;
            case "frozenriver": case "frozen river": case "замёрзшая река":
            case "замерзшая река": return FROZEN_RIVER;
            case "flower forest": case "цветочный лес": return FLOWER_FOREST;
            case "taiga": case "taigahills": case "taiga hills": case "taiga m":
            case "тайга": case "холмистая тайга": return TAIGA;
            case "roofed forest": case "roofed forest m": case "dark forest":
            case "тёмный лес": case "темный лес": case "крытый лес": return ROOFED_FOREST;
            case "mega taiga": case "mega taiga hills": case "mega spruce taiga":
            case "mega spruce taiga hills": case "redwood taiga hills m":
            case "мега тайга": case "мега-тайга": case "мегатайга": return MEGA_TAIGA;
            case "beach": case "пляж": return BEACH;
            case "ice plains spikes": case "ice spikes":
            case "ледяные пики": case "ледяные шипы": return ICE_SPIKES;
            case "bayou":
            case "заболоченный лес": return BAYOU;
            case "dead swamp":
            case "мёртвое болото": return DEAD_SWAMP;
            case "highland":
            case "нагорье": return HIGHLAND;
            case "prairie":
            case "прерия": return PRAIRIE;
            case "frost forest":
            case "морозный лес": return FROST_FOREST;
            case "crag":
            case "скалистые пики": return CRAG;
            case "heathland":
            case "вересковая пустошь": return HEATHLAND;
            case "sludgepit":
            case "грязевая топь": return SLUDGEPIT;
            case "dense forest":
            case "дремучий лес": return DENSE_FOREST;
            case "temperate rainforest":
            case "дождевой лес умеренного пояса": return TEMPERATE_RAINFOREST;
            case "alps":
            case "альпы": return ALPS;
            case "tundra":
            case "тундра": return TUNDRA;
            case "fen":
            case "камышовое болото": return FEN;
            case "moor":
            case "торфяники": return MOOR;
            case "shield":
            case "гранитный щит": return SHIELD;
            case "chaparral":
            case "чапараль": return CHAPARRAL;
            case "lush swamp":
            case "пышное болото": return LUSH_SWAMP;
            case "boreal forest":
            case "бореальный лес": return BOREAL_FOREST;
            case "eerie":
            case "зловещие земли": return EERIE;
            case "dead forest":
            case "мёртвый лес":
            case "мертвый лес": return DEADWOOD;
            case "silkglades":
            case "паучья роща": return SILK;
            case "seasonal forest":
            case "seasonal forest clearing":
            case "сезонный лес": return SEASONAL;
            case "eucalyptus forest":
            case "эвкалиптовый лес": return EUCALYPTUS;
            case "lavender fields":
            case "lavender field":
            case "лавандовые поля": return LAVENDER;
            case "bamboo forest":
            case "бамбуковый лес": return BAMBOO;
            case "jade cliffs":
            case "нефритовые скалы": return JADE;
            case "flower field":
            case "flower fields":
            case "цветочное поле": return FLOWERS;
            case "maple woods":
            case "кленовый лес":
            case "клёновый лес": return MAPLE;
            case "mystic grove":
            case "мистическая роща": return MYSTIC;
            case "ominous woods":
            case "зловещий лес": return OMINOUS;
            case "redwood forest":
            case "лес секвой": return REDWOOD;
            case "oasis":
            case "оазис": return OASIS;
            case "mangrove":
            case "mangrove swamp":
            case "мангровый лес": return MANGROVE;
            case "land of lakes":
            case "land of lakes marsh":
            case "край озёр":
            case "край озер": return LAKES;
        }
        if (name.contains("volcano") || name.equals("вулкан")) return VOLCANO;
        if (name.startsWith("birch forest") || name.startsWith("берёзовый лес")
                || name.startsWith("березовый лес")) return BIRCH;
        if (name.startsWith("savanna") || name.startsWith("саванна")) return SAVANNA;
        // Both Thaumcraft biomes share MAGICAL with Eerie and the Eldritch Lands.
        // Their registry names stay the same when the pack changes the numeric IDs.
        if (name.equals("tainted land") || name.equals("tainted lands") || name.contains("заражённ")
                || name.contains("зараженн")) return TAINT;
        if (name.equals("magical forest") || name.equals("магический лес")
                || name.equals("волшебный лес")) return MAGICAL;
        if (name.contains("fungi forest") || name.contains("mushroom forest")
                || name.contains("грибной лес")) return FUNGI;
        if (name.contains("mushroom") || name.contains("грибн")
                || BiomeDictionary.isBiomeOfType(biome, Type.MUSHROOM)) return MUSHROOM;
        if (name.contains("cherry blossom") || name.contains("cherry grove") || name.contains("sakura")
                || name.contains("сакур")) return SAKURA;
        // Serene Seasons overrides getEnableSnow() even for rainy biomes.
        if (name.equals("arctic") || name.contains("glacier") || name.contains("tundra")
                || name.startsWith("ice plains") || name.equals("арктика")
                || name.contains("ледник") || name.contains("тундра")) return ARCTIC;
        if (biome.temperature < .15f || BiomeDictionary.isBiomeOfType(biome, Type.SNOWY)
                || name.contains("snow") || name.contains("winter") || name.contains("frost forest")
                || name.contains("зимний лес") || name.contains("снежн")) {
            boolean wooded = name.contains("forest") || name.contains("woods") || name.contains("taiga")
                    || name.contains("лес") || name.contains("тайг")
                    || BiomeDictionary.isBiomeOfType(biome, Type.FOREST)
                    || BiomeDictionary.isBiomeOfType(biome, Type.CONIFEROUS);
            return wooded ? WINTER : ARCTIC;
        }
        if (name.contains("ocean") || name.equals("kelp forest") || name.equals("coral reef")
                || BiomeDictionary.isBiomeOfType(biome, Type.OCEAN)
                || BiomeDictionary.isBiomeOfType(biome, Type.BEACH)) return OCEAN;
        if (name.contains("canyon") || name.contains("badlands") || name.contains("mesa")
                || BiomeDictionary.isBiomeOfType(biome, Type.MESA)) return MESA;
        if (name.contains("desert") || name.equals("dry river") || name.equals("outback")) return DESERT;
        if (name.contains("river")
                || BiomeDictionary.isBiomeOfType(biome, Type.RIVER)) return RIVER;
        if (name.contains("swamp") || name.contains("marsh") || name.equals("bog")
                || BiomeDictionary.isBiomeOfType(biome, Type.SWAMP)) return SWAMP;
        if (name.contains("jungle") || name.contains("rainforest") || name.equals("tropics")
                || BiomeDictionary.isBiomeOfType(biome, Type.JUNGLE)) return JUNGLE;
        if (BiomeDictionary.isBiomeOfType(biome, Type.SANDY)) return DESERT;
        if (name.contains("mountain") || name.contains("extreme hills")
                || BiomeDictionary.isBiomeOfType(biome, Type.MOUNTAIN)) return ALPINE;
        if (name.contains("forest") || name.contains("woods") || name.contains("taiga")
                || name.equals("woodland") || BiomeDictionary.isBiomeOfType(biome, Type.FOREST)) return FOREST;
        if (BiomeDictionary.isBiomeOfType(biome, Type.SAVANNA)) return SAVANNA;
        if (name.contains("plains") || name.contains("meadow") || name.equals("prairie")
                || name.equals("steppe") || name.equals("grassland")
                || BiomeDictionary.isBiomeOfType(biome, Type.PLAINS)) return MEADOW;
        return VALLEY;
    }
}
