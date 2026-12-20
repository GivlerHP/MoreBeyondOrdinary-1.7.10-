package ru.givler.mbo.config;

import java.io.File;

/** All scene files are relative to Forge's mod configuration directory. */
public final class CutsceneConfig {
    private static File directory;
    private static boolean kmPlayer;

    private CutsceneConfig() {}

    public static void configure(File configDirectory) {
        directory = new File(configDirectory, "MoreBeyondOrdinary");
    }

    public static File file() { return new File(directory, "cutscenes.json"); }
    public static File sceneDir() { return new File(directory, "cutscenes"); }
    public static File videoDir() { return new File(directory, "videos"); }
    public static File routeDir() { return new File(directory, "routes"); }
    public static void loadClient(net.minecraftforge.common.config.Configuration config) {
        kmPlayer = config.get("cutscenes", "useKmPlayerFFmpeg", false,
                "Use KMPlayer 64X FFmpeg on Windows when no explicit FFmpeg path is set.").getBoolean(false);
    }

    public static boolean useKmPlayer() { return kmPlayer; }
}
