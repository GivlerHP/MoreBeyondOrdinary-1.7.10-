package ru.givler.mbo.client.gui;

import java.lang.reflect.Field;
import java.util.*;
import net.minecraft.client.audio.ISound;
import paulscode.sound.SoundSystem;

public final class SceneAudioSmoke {
    // Do not start a sound library in the headless Gradle test.
    private static final class Channels extends SoundSystem {
        List<String> actions;
        String stream;
        @Override public void newStreamingSource(boolean priority, String id, java.net.URL url, String file,
                boolean loop, float x, float y, float z, int attenuation, float distance) {
            if (!priority || loop || !url.getProtocol().equals("file") || !file.equals("test.ogg")
                    || attenuation != paulscode.sound.SoundSystemConfig.ATTENUATION_NONE) throw new AssertionError();
            stream = id;
        }
        @Override public void setVolume(String id, float value) { actions.add("volume " + id + " " + value); }
        @Override public void stop(String id) { actions.add("stop " + id); }
        @Override public void removeSource(String id) { actions.add("release " + id); }
        @Override public void play(String id) { actions.add("play " + id); }
    }
    public static void run() throws Exception {
        Field field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        Channels channels = (Channels)((sun.misc.Unsafe)field.get(null)).allocateInstance(Channels.class);
        channels.actions = new ArrayList<>();
        Map<String,ISound> sources = new LinkedHashMap<>();
        sources.put("rain", null);
        sources.put("intro", null);
        sources.put("wind", null);
        SceneAudio.release(channels, sources, new String("intro"));
        if (!channels.actions.equals(Arrays.asList("volume intro 0.0", "stop intro", "release intro",
                "play rain", "play wind"))) throw new AssertionError(channels.actions);
        channels.actions.clear();
        SceneAudio local = new SceneAudio();
        local.stream(channels, new java.io.File("test.ogg"), 0.5f);
        String id = channels.stream;
        java.lang.reflect.Method stop = SceneAudio.class.getDeclaredMethod("stopFile");
        stop.setAccessible(true);
        stop.invoke(local);
        stop.invoke(local);
        if (!channels.actions.equals(Arrays.asList("volume " + id + " 0.5", "play " + id,
                "volume " + id + " 0.0", "stop " + id, "release " + id))) throw new AssertionError(channels.actions);
        System.out.println("PASS cutscene: stream muted, stopped and released, only background channels resumed");
    }
}
