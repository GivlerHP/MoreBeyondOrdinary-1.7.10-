package ru.givler.mbo.integration.bukkit;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import ru.givler.mbo.core.LoadingArt;

public final class WorldGuardEntrySmoke {
    public static final class Region {
        private final String id;
        private final int priority;
        Region(String id, int priority) { this.id = id; this.priority = priority; }
        public String getId() { return id; }
        public int getPriority() { return priority; }
    }

    public static void verify() throws Exception {
        Path dir = Files.createTempDirectory("mbo-regions");
        Path config = dir.resolve("MoreBeyondOrdinary/loading_regions.cfg");
        try {
            WorldGuardEntry.load(dir.toFile());
            Region keep = new Region("Keep", -2);
            Region garden = new Region("garden", -2);
            expect("world", null, keep);
            Files.write(config, Arrays.asList("\uFEFFkeep = forest", "WORLD/KEEP = castle.png # castle",
                    "garden = SAKURA", "missing = ../other", "broken", "harbor = ocean"), StandardCharsets.UTF_8);
            WorldGuardEntry.load(dir.toFile());
            expect("world", null, new Region("missing", 99));
            expect("world", LoadingArt.CASTLE, keep, garden, new Region("unmapped", 100));
            expect("world", LoadingArt.CASTLE, garden, keep);
            expect("world", LoadingArt.OCEAN, keep, new Region("harbor", 1));
            expect("world2", LoadingArt.FOREST, keep);
            expect("world2", LoadingArt.SAKURA, keep, garden);
            expect("world2", LoadingArt.SAKURA, garden, keep);
            expect("world", null);
            if (WorldGuardEntry.at(null) != null) throw new AssertionError("Unexpected region on pure Forge");
            System.out.println("PASS loading regions, priorities, world scopes and fallback");
        } finally {
            Files.deleteIfExists(config);
            Files.deleteIfExists(config.getParent());
            Files.deleteIfExists(dir);
        }
    }

    private static void expect(String world, LoadingArt expected, Region... regions) throws Exception {
        LoadingArt actual = WorldGuardEntry.select(world, Arrays.asList(regions));
        if (actual != expected) throw new AssertionError(world + ": expected " + expected + ", got " + actual);
    }
}
