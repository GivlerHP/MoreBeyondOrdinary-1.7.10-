package ru.givler.mbo.integration.biomesoplenty;

import cpw.mods.fml.common.Loader;

public final class BiomesOPlentyCompat {
    private BiomesOPlentyCompat() {}

    private static boolean isLoaded() { return Loader.isModLoaded("BiomesOPlenty"); }

    public static void preInit() {
        if (isLoaded()) BiomesOPlentyRegistry.init();
    }

    public static void init() {
        if (isLoaded()) BiomesOPlentyRegistry.moveToModTab();
    }

    public static void setFenceRenderType(int renderId) {
        if (isLoaded()) BiomesOPlentyRegistry.setFenceRenderType(renderId);
    }
}
