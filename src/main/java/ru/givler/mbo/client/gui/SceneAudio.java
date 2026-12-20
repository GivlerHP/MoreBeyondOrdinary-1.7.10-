package ru.givler.mbo.client.gui;

import cpw.mods.fml.relauncher.ReflectionHelper;
import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundManager;
import net.minecraftforge.client.event.sound.SoundEvent;
import paulscode.sound.SoundSystem;
import ru.givler.mbo.cutscene.Cutscenes;

/** Only the scene source is disposable. Preserve the paused world channels. */
final class SceneAudio {
    private SoundManager manager;
    private String channel;
    private ISound actual;
    private SoundSystem localEngine;
    private String localChannel;

    void playFile(SoundHandler handler, File file, float volume) {
        if (volume <= 0) return;
        try {
            if (!file.isFile()) throw new IOException("Missing cutscene music: " + file);
            SoundManager sounds = ReflectionHelper.getPrivateValue(SoundHandler.class, handler,
                    "sndManager", "field_147694_f");
            SoundSystem engine = ReflectionHelper.getPrivateValue(SoundManager.class, sounds,
                    "sndSystem", "field_148620_e");
            if (engine == null) throw new IOException("Sound engine is not ready");
            stream(engine, file, volume);
        } catch (IOException | RuntimeException | LinkageError unavailable) {
            stopFile();
            Cutscenes.LOG.warn("Cannot play local cutscene music " + file, unavailable);
        }
    }

    // The engine already applies master volume. Bypass the sound event registry
    // for local OGG files and own this channel until skip, exit or completion.
    void stream(SoundSystem engine, File file, float volume) throws IOException {
        localChannel = "mbo-scene-" + UUID.randomUUID();
        localEngine = engine;
        engine.newStreamingSource(true, localChannel, file.toURI().toURL(), file.getName(),
                false, 0, 0, 0, paulscode.sound.SoundSystemConfig.ATTENUATION_NONE, 0);
        engine.setVolume(localChannel, volume);
        engine.play(localChannel);
    }

    private void stopFile() {
        if (localEngine == null) return;
        try {
            localEngine.setVolume(localChannel, 0f);
            localEngine.stop(localChannel);
            localEngine.removeSource(localChannel);
        } catch (RuntimeException | LinkageError unavailable) {
            Cutscenes.LOG.warn("Cannot release cutscene stream", unavailable);
        } finally {
            localEngine = null;
            localChannel = null;
        }
    }

    void capture(SoundEvent.SoundSourceEvent event, ISound requested) {
        if (requested == null || event.sound == null || event.uuid == null) return;
        if (event.sound != requested && !event.sound.getPositionedSoundLocation()
                .equals(requested.getPositionedSoundLocation())) return;
        manager = event.manager;
        channel = event.uuid;
        actual = event.sound;
    }

    void close(SoundHandler handler, ISound requested) {
        stopFile();
        if (requested == null) {
            handler.resumeSounds();
            return;
        }
        handler.stopSound(actual != null ? actual : requested);
        if (manager != null) {
            try {
                SoundSystem engine = ReflectionHelper.getPrivateValue(SoundManager.class, manager,
                        "sndSystem", "field_148620_e");
                Map<String, ISound> playing = ReflectionHelper.getPrivateValue(SoundManager.class, manager,
                        "playingSounds", "field_148629_h");
                if (engine != null) {
                    release(engine, playing, channel);
                    Cutscenes.LOG.info("Released cutscene sound source {}", channel);
                    return;
                }
            } catch (RuntimeException | LinkageError unavailable) {
                Cutscenes.LOG.warn("Cannot access individual sound channels", unavailable);
            }
        }
        // No source event (missing/muted track or alternate sound engine).
        handler.resumeSounds();
        handler.stopSound(actual != null ? actual : requested);
    }

    static void release(SoundSystem engine, Map<String, ISound> playing, String channel) {
        // Vanilla keeps stopped channels in playingSounds until its next update.
        // resumeSounds() here would play the skipped stream again.
        engine.setVolume(channel, 0f);
        engine.stop(channel);
        engine.removeSource(channel);
        for (String id : playing.keySet()) {
            if (!id.equals(channel)) engine.play(id);
        }
    }
}
