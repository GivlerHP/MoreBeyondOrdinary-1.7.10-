package ru.givler.mbo.core;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import javax.imageio.ImageIO;
import net.minecraft.block.material.Material;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

public final class LoadingArtSmoke {
    private static void checkStartup(int expected, String channel, byte[] bytes) {
        int kind = WorldEntryStaging.dhStartupMessage(new C17PacketCustomPayload(channel, bytes));
        if (kind != expected) throw new AssertionError("Unexpected entry message " + kind);
    }

    public static void main(String[] args) throws Exception {
        checkStartup(3, "channelDH", new byte[]{0, 3, 1});
        checkStartup(4, "channelDH", new byte[]{0, 4, 1});
        checkStartup(0, "channelDH", new byte[]{0, 7, 1});
        checkStartup(0, "channelDH", new byte[]{1, 4, 1});
        checkStartup(0, "channelDH", new byte[]{0, 4});
        checkStartup(0, "other", new byte[]{0, 3, 1});
        byte[] oversized = new byte[4097];
        oversized[1] = 4;
        checkStartup(0, "channelDH", oversized);
        ru.givler.mbo.client.gui.LoadingMistSmoke.verify();
        ru.givler.mbo.integration.bukkit.WorldGuardEntrySmoke.verify();
        check(WorldEntryStaging.readArt(new byte[]{WorldEntryStaging.REGION_ART}), null);
        check(WorldEntryStaging.readArt(new byte[]{WorldEntryStaging.REGION_ART, '?'}), null);
        check(WorldEntryStaging.readArt(new byte[]{4, 8}), null);
        expect(null, LoadingArt.VALLEY);
        expect(BiomeGenBase.forest, LoadingArt.FOREST);
        expect(BiomeGenBase.roofedForest, LoadingArt.ROOFED_FOREST);
        expect(BiomeGenBase.getBiome(BiomeGenBase.roofedForest.biomeID + 128), LoadingArt.ROOFED_FOREST);
        expect(BiomeGenBase.taiga, LoadingArt.TAIGA);
        expect(BiomeGenBase.taigaHills, LoadingArt.TAIGA);
        expect(BiomeGenBase.getBiome(BiomeGenBase.taiga.biomeID + 128), LoadingArt.TAIGA);
        expect(BiomeGenBase.getBiome(BiomeGenBase.plains.biomeID + 128), LoadingArt.SUNFLOWER_PLAINS);
        expect(BiomeGenBase.getBiome(BiomeGenBase.forest.biomeID + 128), LoadingArt.FLOWER_FOREST);
        expect(BiomeGenBase.stoneBeach, LoadingArt.STONE_BEACH);
        expect(BiomeGenBase.frozenRiver, LoadingArt.FROZEN_RIVER);
        expect(BiomeGenBase.megaTaiga, LoadingArt.MEGA_TAIGA);
        expect(BiomeGenBase.megaTaigaHills, LoadingArt.MEGA_TAIGA);
        expect(BiomeGenBase.getBiome(BiomeGenBase.megaTaiga.biomeID + 128), LoadingArt.MEGA_TAIGA);
        expect(BiomeGenBase.getBiome(BiomeGenBase.megaTaigaHills.biomeID + 128), LoadingArt.MEGA_TAIGA);
        expect(BiomeGenBase.getBiome(BiomeGenBase.icePlains.biomeID + 128), LoadingArt.ICE_SPIKES);
        expect(BiomeGenBase.beach, LoadingArt.BEACH);
        expect(BiomeGenBase.coldBeach, LoadingArt.COLD_BEACH);
        expect(BiomeGenBase.birchForest, LoadingArt.BIRCH);
        expect(BiomeGenBase.birchForestHills, LoadingArt.BIRCH);
        expect(BiomeGenBase.savanna, LoadingArt.SAVANNA);
        expect(BiomeGenBase.savannaPlateau, LoadingArt.SAVANNA);
        expect(BiomeGenBase.desert, LoadingArt.DESERT);
        expect(BiomeGenBase.mesa, LoadingArt.MESA);
        expect(BiomeGenBase.river, LoadingArt.RIVER);
        expect(BiomeGenBase.deepOcean, LoadingArt.DEEP_OCEAN);
        expect(BiomeGenBase.swampland, LoadingArt.SWAMP);
        expect(BiomeGenBase.plains, LoadingArt.MEADOW);
        expect(BiomeGenBase.extremeHills, LoadingArt.ALPINE);
        expect(BiomeGenBase.jungle, LoadingArt.JUNGLE);
        java.util.function.IntFunction<Material> sea = y -> y < 63 ? Material.water : Material.air;
        check(LoadingArt.inColumn(BiomeGenBase.ocean, 63, sea), LoadingArt.OCEAN);
        check(LoadingArt.inColumn(BiomeGenBase.deepOcean, 63, sea), LoadingArt.DEEP_OCEAN);
        check(LoadingArt.inColumn(BiomeGenBase.deepOcean, 62, sea), LoadingArt.UNDERWATER);
        check(LoadingArt.inColumn(BiomeGenBase.deepOcean, 46, sea), LoadingArt.ABYSS);
        check(LoadingArt.inColumn(BiomeGenBase.deepOcean, -12, sea), LoadingArt.GUARDIAN);
        check(LoadingArt.inColumn(BiomeGenBase.coldBeach, 63, sea), LoadingArt.COLD_BEACH);
        check(LoadingArt.inColumn(BiomeGenBase.coldBeach, 62, sea), LoadingArt.UNDERWATER);
        check(LoadingArt.inColumn(BiomeGenBase.beach, 63, sea), LoadingArt.BEACH);
        check(LoadingArt.inColumn(BiomeGenBase.beach, 62, sea), LoadingArt.UNDERWATER);
        check(LoadingArt.inColumn(BiomeGenBase.stoneBeach, 63, sea), LoadingArt.STONE_BEACH);
        check(LoadingArt.inColumn(BiomeGenBase.frozenRiver, 63, sea), LoadingArt.FROZEN_RIVER);
        check(LoadingArt.inColumn(BiomeGenBase.frozenRiver, 62, sea), LoadingArt.UNDERWATER);
        check(LoadingArt.inColumn(BiomeGenBase.stoneBeach, 62, sea), LoadingArt.UNDERWATER);
        check(LoadingArt.inColumn(BiomeGenBase.plains, 63, sea), LoadingArt.RIVER);
        check(LoadingArt.inColumn(BiomeGenBase.ocean, 62, sea), LoadingArt.UNDERWATER);
        check(LoadingArt.inColumn(BiomeGenBase.ocean, 46, sea), LoadingArt.ABYSS);
        check(LoadingArt.inColumn(BiomeGenBase.ocean, 10, sea), LoadingArt.ABYSS);
        check(LoadingArt.inColumn(BiomeGenBase.ocean, -10, sea), LoadingArt.GUARDIAN);
        check(LoadingArt.inColumn(BiomeGenBase.deepOcean, 10, y -> y > 20 ? Material.rock : Material.water),
                LoadingArt.GUARDIAN);
        check(LoadingArt.inColumn(BiomeGenBase.river, 10, y -> y > 20 ? Material.rock : Material.water),
                LoadingArt.ABYSS);
        check(LoadingArt.inColumn(null, -10, y -> null), LoadingArt.CAVE);
        check(LoadingArt.caveArt("MOUNTAIN"), LoadingArt.GOLEM);
        check(LoadingArt.caveArt("NONE"), LoadingArt.CAVE);
        check(LoadingArt.caveArt("UNKNOWN"), LoadingArt.CAVE);
        for (String theme : "DESERT MESA SNOWY TAIGA LUSH SWAMP MAGICAL SPOOKY VOLCANIC JUNGLE MUSHROOM TAINT EERIE".split(" "))
            check(LoadingArt.caveArt(theme), LoadingArt.valueOf("CAVE_" + theme));
        check(LoadingArt.inColumn(BiomeGenBase.desert, 30, y -> y > 35 ? Material.rock : Material.air),
                LoadingArt.CAVE);
        check(LoadingArt.inColumn(BiomeGenBase.forest, 70, y -> y == 75 ? Material.rock : Material.air),
                LoadingArt.FOREST);
        check(LoadingArt.inColumn(BiomeGenBase.forest, 70, y -> y > 72 ? Material.leaves : Material.air),
                LoadingArt.FOREST);
        check(LoadingArt.inColumn(BiomeGenBase.ocean, 14, y -> y > 20 ? Material.rock
                : y <= 11 ? Material.lava : Material.air), LoadingArt.MAGMA);
        expect(BiomeGenBase.coldTaiga, LoadingArt.WINTER);
        expect(BiomeGenBase.icePlains, LoadingArt.ARCTIC);
        expect(BiomeGenBase.iceMountains, LoadingArt.ARCTIC);
        expect(BiomeGenBase.frozenOcean, LoadingArt.ARCTIC);
        expect(BiomeGenBase.mushroomIsland, LoadingArt.MUSHROOM);
        expect(BiomeGenBase.mushroomIslandShore, LoadingArt.MUSHROOM);
        check(LoadingArt.inColumn(BiomeGenBase.frozenOcean, 63, sea), LoadingArt.ARCTIC);
        check(LoadingArt.inColumn(BiomeGenBase.frozenOcean, 62, sea), LoadingArt.UNDERWATER);
        BiomeGenBase shore = new BiomeGenBase(243) {};
        BiomeDictionary.registerBiomeType(shore, BiomeDictionary.Type.WATER, BiomeDictionary.Type.SWAMP);
        expectShore(shore, "Oasis", LoadingArt.OASIS, sea);
        expectShore(shore, "Wetland", LoadingArt.WETLAND, sea);
        expectShore(shore, "Canyon", LoadingArt.CANYON, sea);
        expectShore(shore, "Canyon Ravine", LoadingArt.CANYON, sea);
        expectShore(shore, "Land of Lakes", LoadingArt.LAKES, sea);
        expectShore(shore, "Land of Lakes Marsh", LoadingArt.LAKES, sea);
        expectShore(shore, "Mangrove", LoadingArt.MANGROVE, sea);
        expectShore(shore, "Bayou", LoadingArt.BAYOU, sea);
        expectShore(shore, "Dead Swamp", LoadingArt.DEAD_SWAMP, sea);
        expectShore(shore, "Sludgepit", LoadingArt.SLUDGEPIT, sea);
        expectShore(shore, "Temperate Rainforest", LoadingArt.TEMPERATE_RAINFOREST, sea);
        expectShore(shore, "Tundra", LoadingArt.TUNDRA, sea);
        expectShore(shore, "Fen", LoadingArt.FEN, sea);
        expectShore(shore, "Shield", LoadingArt.SHIELD, sea);
        expectShore(shore, "Lush Swamp", LoadingArt.LUSH_SWAMP, sea);
        expectShore(shore, "Boreal Forest", LoadingArt.BOREAL_FOREST, sea);
        expectShore(shore, "Volcano", LoadingArt.VOLCANO, sea);
        check(LoadingArt.inColumn(shore, 62, y -> Material.lava), LoadingArt.MAGMA);
        check(LoadingArt.inColumn(shore, 30, y -> y > 35 ? Material.rock : Material.air), LoadingArt.CAVE);
        BiomeGenBase magical = new BiomeGenBase(241) {};
        BiomeDictionary.registerBiomeType(magical, BiomeDictionary.Type.MAGICAL, BiomeDictionary.Type.FOREST);
        magical.biomeName = "Magical Forest";
        expect(magical, LoadingArt.MAGICAL);
        check(LoadingArt.inColumn(magical, 30, y -> y > 35 ? Material.rock : Material.air), LoadingArt.CAVE);
        magical.biomeName = "Tainted Land";
        expect(magical, LoadingArt.TAINT);
        magical.biomeName = "Fungi Forest";
        expect(magical, LoadingArt.FUNGI);
        expectShore(magical, "Eerie", LoadingArt.EERIE, sea);
        check(LoadingArt.caveArt("EERIE"), LoadingArt.CAVE_EERIE);
        magical.biomeName = "Eldritch";
        expect(magical, LoadingArt.ELDRITCH_CRAB);
        check(LoadingArt.inColumn(magical, 30, y -> y > 35 ? Material.rock : Material.air),
                LoadingArt.ELDRITCH_CRAB);
        BiomeGenBase field = new BiomeGenBase(242) {};
        BiomeDictionary.registerBiomeType(field, BiomeDictionary.Type.PLAINS);
        field.biomeName = "Lavender Fields";
        expect(field, LoadingArt.LAVENDER);
        check(LoadingArt.inColumn(field, 63, y -> Material.air), LoadingArt.LAVENDER);
        check(LoadingArt.inColumn(field, 62, sea), LoadingArt.UNDERWATER);
        field.biomeName = "Лавандовые поля";
        expect(field, LoadingArt.LAVENDER);
        field.biomeName = "Flower Field";
        expect(field, LoadingArt.FLOWERS);
        field.biomeName = "Meadow";
        expect(field, LoadingArt.MEADOW);
        magical.biomeName = "Mystic Grove";
        expect(magical, LoadingArt.MYSTIC);
        magical.biomeName = "Bamboo Forest";
        expect(magical, LoadingArt.BAMBOO);
        magical.biomeName = "Jade Cliffs";
        expect(magical, LoadingArt.JADE);
        magical.biomeName = "Maple Woods";
        expect(magical, LoadingArt.MAPLE);
        magical.biomeName = "Ominous Woods";
        expect(magical, LoadingArt.OMINOUS);
        magical.biomeName = "Redwood Forest";
        expect(magical, LoadingArt.REDWOOD);
        magical.biomeName = "Dead Forest";
        expect(magical, LoadingArt.DEADWOOD);
        magical.biomeName = "Silkglades";
        expect(magical, LoadingArt.SILK);
        magical.biomeName = "Seasonal Forest";
        expect(magical, LoadingArt.SEASONAL);
        magical.biomeName = "Seasonal Forest Clearing";
        expect(magical, LoadingArt.SEASONAL);
        magical.biomeName = "Eucalyptus Forest";
        expect(magical, LoadingArt.EUCALYPTUS);
        BiomeGenBase modded = new BiomeGenBase(240) {};
        modded.temperature = .5f;
        modded.biomeName = "Arctic";
        expect(modded, LoadingArt.ARCTIC);
        modded.biomeName = "Glacier";
        expect(modded, LoadingArt.ARCTIC);
        modded.biomeName = "Ice Plains Spikes";
        expect(modded, LoadingArt.ICE_SPIKES);
        modded.biomeName = "Ледяные пики";
        expect(modded, LoadingArt.ICE_SPIKES);
        modded.biomeName = "Тёмный лес";
        expect(modded, LoadingArt.ROOFED_FOREST);
        modded.biomeName = "Мега-тайга";
        expect(modded, LoadingArt.MEGA_TAIGA);
        modded.biomeName = "Пляж";
        expect(modded, LoadingArt.BEACH);
        modded.biomeName = "Highland";
        expect(modded, LoadingArt.HIGHLAND);
        modded.biomeName = "Prairie";
        expect(modded, LoadingArt.PRAIRIE);
        modded.biomeName = "Frost Forest";
        expect(modded, LoadingArt.FROST_FOREST);
        modded.biomeName = "Crag";
        expect(modded, LoadingArt.CRAG);
        modded.biomeName = "Heathland";
        expect(modded, LoadingArt.HEATHLAND);
        modded.biomeName = "Dense Forest";
        expect(modded, LoadingArt.DENSE_FOREST);
        modded.biomeName = "Shrubland";
        expect(modded, LoadingArt.SHRUBLAND);
        modded.biomeName = "Alps Forest";
        expect(modded, LoadingArt.ALPS_FOREST);
        modded.biomeName = "Alps";
        expect(modded, LoadingArt.ALPS);
        modded.biomeName = "Moor";
        expect(modded, LoadingArt.MOOR);
        modded.biomeName = "Chaparral";
        expect(modded, LoadingArt.CHAPARRAL);
        modded.biomeName = " Тундра ";
        expect(modded, LoadingArt.TUNDRA);
        modded.biomeName = "Rainforest";
        expect(modded, LoadingArt.JUNGLE);
        modded.biomeName = "Snowy Coniferous Forest";
        expect(modded, LoadingArt.WINTER);
        modded.biomeName = "Cherry Blossom Grove";
        expect(modded, LoadingArt.SAKURA);
        modded.biomeName = "Sakura Forest";
        expect(modded, LoadingArt.SAKURA);
        modded.biomeName = "Modded Taiga";
        BiomeDictionary.registerBiomeType(modded, BiomeDictionary.Type.SNOWY);
        expect(modded, LoadingArt.WINTER);
        for (LoadingArt art : LoadingArt.values()) {
            check(WorldEntryStaging.readArt(WorldEntryStaging.artPacket(art)), art);
            String path = "/assets/" + art.texture.getResourceDomain() + "/" + art.texture.getResourcePath();
            try (InputStream in = LoadingArtSmoke.class.getResourceAsStream(path)) {
                if (in == null) throw new AssertionError("Missing " + path);
                BufferedImage image = ImageIO.read(in);
                if (image == null || image.getWidth() != LoadingArt.WIDTH || image.getHeight() != LoadingArt.HEIGHT)
                    throw new AssertionError("Expected 320x180 PNG at " + path);
                int[] pixels = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
                long colors = java.util.Arrays.stream(pixels).distinct().count();
                if (colors > 16 || colors < 8) throw new AssertionError("Unexpected palette for " + art);
                System.out.println(art + " 320x180 " + colors + " colors");
            }
        }
        System.out.println("Loading art: biome selection and widescreen textures passed");
    }

    private static void expectShore(BiomeGenBase biome, String name, LoadingArt art,
            java.util.function.IntFunction<Material> sea) {
        biome.biomeName = name;
        expect(biome, art);
        check(LoadingArt.inColumn(biome, 63, sea), art);
        check(LoadingArt.inColumn(biome, 62, sea), LoadingArt.UNDERWATER);
        check(LoadingArt.inColumn(biome, 46, sea), LoadingArt.ABYSS);
    }

    private static void check(LoadingArt actual, LoadingArt expected) {
        if (actual != expected) throw new AssertionError("Expected " + expected + ", got " + actual);
    }

    private static void expect(BiomeGenBase biome, LoadingArt art) {
        if (LoadingArt.forBiome(biome) != art)
            throw new AssertionError("Expected " + art + " for " + (biome == null ? "unknown" : biome.biomeName));
    }
}
