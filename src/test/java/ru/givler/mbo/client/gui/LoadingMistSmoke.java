package ru.givler.mbo.client.gui;

import java.util.Arrays;
import ru.givler.mbo.core.LoadingArt;

public final class LoadingMistSmoke {
    public static void verify() {
        LoadingMist mist = new LoadingMist();
        int[] pixels = new int[LoadingArt.WIDTH*LoadingArt.HEIGHT];
        mist.paint(pixels, 0, 0);
        int[] initial = pixels.clone();
        mist.paint(pixels, 1, 0);
        if (Arrays.equals(pixels, initial)) throw new AssertionError("Mist is stationary");
        for (int c : pixels) if ((c >>> 24) != 255) throw new AssertionError("Visible previous screen");
        mist.paint(pixels, 1, .5f);
        if ((pixels[78*LoadingArt.WIDTH+160] >>> 24) >= (pixels[0] >>> 24))
            throw new AssertionError("Center should clear first");
        mist.paint(pixels, 1, 1);
        for (int c : pixels) if ((c >>> 24) != 0) throw new AssertionError("Residual mist");
        effect(LoadingArt.SAKURA, LoadingAtmosphere.PETALS);
        effect(LoadingArt.CASTLE, LoadingAtmosphere.LEAVES);
        effect(LoadingArt.ROOFED_FOREST, LoadingAtmosphere.FIREFLIES);
        effect(LoadingArt.MEGA_TAIGA, LoadingAtmosphere.POLLEN);
        effect(LoadingArt.LAVENDER, LoadingAtmosphere.POLLEN);
        effect(LoadingArt.BEACH, LoadingAtmosphere.GLINTS);
        effect(LoadingArt.STONE_BEACH, LoadingAtmosphere.SURF);
        effect(LoadingArt.DEEP_OCEAN, LoadingAtmosphere.SEA_LIGHT);
        effect(LoadingArt.COLD_BEACH, LoadingAtmosphere.SNOW);
        effect(LoadingArt.WETLAND, LoadingAtmosphere.FIREFLIES);
        effect(LoadingArt.CANYON, LoadingAtmosphere.DUST);
        effect(LoadingArt.SHRUBLAND, LoadingAtmosphere.POLLEN);
        effect(LoadingArt.ALPS_FOREST, LoadingAtmosphere.SPRAY);
        effect(LoadingArt.SUNFLOWER_PLAINS, LoadingAtmosphere.POLLEN);
        effect(LoadingArt.TAIGA, LoadingAtmosphere.POLLEN);
        effect(LoadingArt.FLOWER_FOREST, LoadingAtmosphere.POLLEN);
        effect(LoadingArt.FROZEN_RIVER, LoadingAtmosphere.SNOW);
        effect(LoadingArt.ICE_SPIKES, LoadingAtmosphere.SNOW);
        effect(LoadingArt.WINTER, LoadingAtmosphere.SNOW);
        effect(LoadingArt.FROST_FOREST, LoadingAtmosphere.SNOW);
        effect(LoadingArt.ELDRITCH_CRAB, LoadingAtmosphere.CRAB);
        effect(LoadingArt.ELDRITCH_ARMOR, LoadingAtmosphere.ARMOR);
        System.out.println("PASS mist motion, opaque start, radial reveal, clear end and biome effects");
    }

    private static void effect(LoadingArt art, LoadingAtmosphere expected) {
        if (LoadingAtmosphere.forArt(art) != expected) throw new AssertionError(art);
    }
}
