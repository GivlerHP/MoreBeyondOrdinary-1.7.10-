package ru.givler.mbo.cutscene;

import ru.givler.mbo.config.CutsceneConfig;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

public final class Scene {
    public enum Trigger { COMMAND, STARTUP, LOGIN, FIRST_LOGIN, DIMENSION, AREA }
    public int fps = 30;
    public int[] bounds;
    public boolean contains(int dim, double x, double y, double z) {
        return trigger == Trigger.AREA && dimension == dim
                && x >= bounds[0] && y >= bounds[1] && z >= bounds[2]
                && x < bounds[3]+1L && y < bounds[4]+1L && z < bounds[5]+1L;
    }
    public static final class Slide {
        public String image, caption = "";
        public int ms = 5000;
        public Slide() {}
        Slide(String file, String text) {
            image = "mbo:textures/gui/world_loading/" + file + ".png";
            caption = text;
        }
    }

    public String id, music = "", video = "";
    public Trigger trigger = Trigger.COMMAND;
    public int dimension, durationMs, fadeMs = 450, holdMs = 1500;
    public boolean cover = false, skippable = true;
    public Slide[] slides = {};
    public CameraRoute camera;
    public int length() {
        if (camera != null || !video.isEmpty()) return durationMs;
        int total = 0;
        for (Slide slide : slides) total += slide.ms;
        return total;
    }

    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile Map<String, Scene> scenes = Collections.emptyMap();
    public static Scene find(Trigger trigger, int dimension) {
        for (Scene s : scenes.values())
            if (s.trigger == trigger && (trigger != Trigger.DIMENSION || s.dimension == dimension)) return s;
        return null;
    }
    static Map<String, Scene> all() { return scenes; }
    static synchronized void saveRoute(Scene s) throws IOException {
        s.validate();
        s.check(s.camera != null && s.trigger == Trigger.COMMAND && !scenes.containsKey(s.id));
        Files.createDirectories(CutsceneConfig.routeDir().toPath());
        File out = new File(CutsceneConfig.routeDir(), "route-" + s.id + ".json");
        Files.write(out.toPath(), s.encode().getBytes(StandardCharsets.UTF_8),
                java.nio.file.StandardOpenOption.CREATE_NEW);
        Map<String, Scene> next = new LinkedHashMap<>(scenes);
        next.put(s.id, s);
        scenes = Collections.unmodifiableMap(next);
    }
    private static void register(Map<String, Scene> next, Set<String> triggers, Scene s) {
        s.validate();
        s.check(next.put(s.id, s) == null);
        if (s.trigger != Trigger.COMMAND && s.trigger != Trigger.AREA)
            s.check(triggers.add(s.trigger.name() + (s.trigger == Trigger.DIMENSION ? s.dimension : 0)));
    }
    static synchronized void reload() throws IOException {
        File config = CutsceneConfig.file();
        Files.createDirectories(CutsceneConfig.sceneDir().toPath());
        if (!config.exists()) {
            Scene demo = new Scene();
            demo.id = "ariamis";
            demo.music = "minecraft:records.far";
            demo.slides = new Slide[]{new Slide("mistlands", "ARIAMIS"), new Slide("background_02", "")};
            demo.cover = true;
            Files.write(config.toPath(), JSON.toJson(new Scene[]{demo}).getBytes(StandardCharsets.UTF_8));
        }
        Map<String, Scene> next = new LinkedHashMap<>();
        Set<String> triggers = new HashSet<>();
        try (Reader reader = Files.newBufferedReader(config.toPath(), StandardCharsets.UTF_8)) {
            for (Scene s : JSON.fromJson(reader, Scene[].class)) register(next, triggers, s);
        }
        File[] folders = CutsceneConfig.sceneDir().listFiles(File::isDirectory);
        if (folders == null) throw new IOException("Cannot list " + CutsceneConfig.sceneDir());
        Arrays.sort(folders);
        for (File folder : folders) {
            File description = new File(folder, "scene.json");
            if (!description.isFile()) continue;
            try (Reader reader = Files.newBufferedReader(description.toPath(), StandardCharsets.UTF_8)) {
                Scene s = JSON.fromJson(reader, Scene.class);
                if (s == null || !folder.getName().equals(s.id))
                    throw new IOException("Scene id must match folder: " + description);
                register(next, triggers, s);
            }
        }
        if (CutsceneConfig.routeDir().exists()) {
            File[] files = CutsceneConfig.routeDir().listFiles();
            if (files == null) throw new IOException("Cannot list " + CutsceneConfig.routeDir());
            Arrays.sort(files);
            for (File file : files) {
                if (!file.getName().matches("route-[a-z0-9_-]{1,48}\\.json")) continue;
                try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
                    Scene s = JSON.fromJson(reader, Scene.class);
                    s.check(s.camera != null && file.getName().equals("route-" + s.id + ".json"));
                    register(next, triggers, s);
                }
            }
        }
        scenes = Collections.unmodifiableMap(next);
    }

    String encode() { return JSON.toJson(this); }
    public static Scene decode(String json) {
        Scene s = JSON.fromJson(json, Scene.class);
        s.validate();
        return s;
    }
    // Network scenes carry filenames only. Never resolve absolute paths or nested paths.
    public File media(String name) {
        check(id.matches("[a-z0-9_-]{1,48}") && local(name, "avi|mp4|ogg|png|jpg|jpeg"));
        return new File(new File(CutsceneConfig.sceneDir(), id), name);
    }
    public File videoFile() {
        File local = media(video);
        return local.isFile() ? local : new File(CutsceneConfig.videoDir(), video);
    }
    private static boolean local(String name, String extensions) {
        return name.matches("[a-zA-Z0-9_-]{1,80}[.](" + extensions + ")");
    }
    private static boolean resource(String s) {
        return s.length() <= 240 && s.matches("[a-z0-9_-]+:[a-zA-Z0-9_./-]+") && !s.contains("..");
    }
    private void check(boolean ok) {
        if (!ok) throw new IllegalArgumentException("Invalid or duplicate cutscene setting in " + id);
    }
    private void validate() {
        check(id.matches("[a-z0-9_-]{1,48}") && trigger != null);
        if (trigger == Trigger.AREA) {
            check(bounds != null && bounds.length == 6);
            for (int i = 0; i < 3; i++) check(bounds[i] <= bounds[i+3]);
        }
        check(music.isEmpty() || resource(music) || local(music, "ogg"));
        check(fadeMs >= 0 && fadeMs <= 5000 && holdMs >= 250 && holdMs <= 10000);
        if (camera != null) {
            check(trigger != Trigger.STARTUP && video.isEmpty() && slides.length == 0 && skippable);
            camera.prepare(durationMs);
        } else if (!video.isEmpty()) {
            check(video.matches("[a-zA-Z0-9_-]{1,80}\\.(avi|mp4)") && slides.length == 0);
            check(fps >= 1 && fps <= 60);
        } else {
            check(slides.length > 0 && slides.length <= 100);
            for (Slide slide : slides)
                check((resource(slide.image) || local(slide.image, "png|jpg|jpeg")) && slide.caption.length() <= 256 && slide.ms >= 250 && slide.ms <= 600000);
        }
        check(length() >= 250 && length() <= 600000 && encode().getBytes(StandardCharsets.UTF_8).length <= 28000);
    }
}
