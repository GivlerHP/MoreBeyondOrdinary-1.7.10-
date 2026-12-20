package ru.givler.mbo.cutscene;

import ru.givler.mbo.config.CutsceneConfig;

import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import javax.imageio.ImageIO;

public final class CutsceneSmoke {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }
    private static byte[] bytes(String s) throws IOException { return s.getBytes("UTF-8"); }
    private static byte[] join(byte[]... parts) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] part : parts) out.write(part);
        return out.toByteArray();
    }
    private static byte[] chunk(String id, byte[]... parts) throws IOException {
        byte[] data = join(parts);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(bytes(id));
        new DataOutputStream(out).writeInt(Integer.reverseBytes(data.length));
        out.write(data);
        if ((data.length & 1) != 0) out.write(0);
        return out.toByteArray();
    }
    public static void main(String[] args) throws Exception {
        CameraCompat absent = new CameraCompat();
        ClassLoader forbidden = new ClassLoader(null) {
            public Class<?> loadClass(String name) { throw new AssertionError(name); }
        };
        check(!absent.busy(false, forbidden) && !absent.busy(false, forbidden));
        String cmdCam = System.getProperty("test.cmdcam");
        if (cmdCam != null) {
            try (java.net.URLClassLoader loader = new java.net.URLClassLoader(
                    new java.net.URL[]{new File(cmdCam).toURI().toURL()}, CutsceneSmoke.class.getClassLoader())) {
                check(CameraCompat.resolve(true, loader).getType().getName()
                        .equals("com.creativemd.cmdcam.movement.Path"));
            }
            System.out.println("CMDCam: absent without class lookup, installed JAR path field OK");
        }
        Path forge = Files.createTempDirectory("scene-test");
        CutsceneConfig.configure(forge.toFile());
        Path root = forge.resolve("MoreBeyondOrdinary");
        check(CutsceneConfig.file().toPath().equals(root.resolve("cutscenes.json")));
        check(CutsceneConfig.videoDir().toPath().equals(root.resolve("videos")));
        check(CutsceneConfig.routeDir().toPath().equals(root.resolve("routes")));
        Scene.reload();
        Scene demo = Scene.decode(Scene.all().get("ariamis").encode());
        Path folder = Files.createDirectory(root.resolve("cutscenes/test"));
        Path description = folder.resolve("scene.json");
        String definition = "{'id':'test','trigger':'FIRST_LOGIN','video':'test.mp4','music':'test.ogg','durationMs':93870}";
        Files.write(description, bytes(definition));
        Scene.reload();
        Scene local = Scene.decode(Scene.find(Scene.Trigger.FIRST_LOGIN, 0).encode());
        check(local.media(local.music).toPath().equals(folder.resolve("test.ogg")));
        check(local.videoFile().toPath().equals(root.resolve("videos/test.mp4")));
        Path localVideo = Files.createFile(folder.resolve("test.mp4"));
        check(local.videoFile().toPath().equals(localVideo));
        for (String invalid : new String[]{"../test.ogg", "/test.ogg", "a/b.ogg", "test.wav"}) {
            try { Scene.decode(definition.replace("test.ogg", invalid)); throw new AssertionError(); }
            catch (IllegalArgumentException expected) {}
        }
        Scene.decode("{'id':'slides','slides':[{'image':'intro.png'}]}");
        Files.delete(localVideo);
        Files.delete(description);
        Files.delete(folder);
        Scene.reload();
        testRoutes(root);
        check(demo.length() == 10000 && demo.trigger == Scene.Trigger.COMMAND);
        for (Scene.Slide slide : demo.slides) {
            try (InputStream input = CutsceneSmoke.class.getResourceAsStream("/assets/" + slide.image.replace(':','/'))) {
                check(Avi.image(input).getWidth() > 0);
            }
        }
        demo.trigger = Scene.Trigger.DIMENSION;
        demo.dimension = -1;
        Files.write(CutsceneConfig.file().toPath(), bytes("[" + demo.encode() + "]"));
        Scene.reload();
        check(Scene.find(Scene.Trigger.DIMENSION, -1) != null && Scene.find(Scene.Trigger.DIMENSION, 0) == null);
        Files.write(CutsceneConfig.file().toPath(), bytes("[" + demo.encode() + "," + demo.encode() + "]"));
        try { Scene.reload(); throw new AssertionError(); }
        catch (IllegalArgumentException expected) { check(Scene.all().size() == 1); }
        Scene area = Scene.decode("{\"id\":\"city\",\"trigger\":\"AREA\",\"bounds\":[-3,0,2,1,4,6],"
                + "\"video\":\"city.mp4\",\"durationMs\":1000}");
        check(area.contains(0, -3, 0, 2) && area.contains(0, 1.99, 4.99, 6.99));
        check(!area.contains(0, 2, 4, 6) && !area.contains(1, 0, 1, 3));
        if (args.length > 0) {
            java.util.concurrent.ArrayBlockingQueue<int[]> pool = new java.util.concurrent.ArrayBlockingQueue<>(1);
            try (Mp4 movie = new Mp4(new File(args[0]), 24)) {
                for (int i = 0; i < 24; i++) {
                    int[] pixels = movie.next(pool);
                    check(movie.width() == 96 && movie.height() == 54);
                    check(pixels.length == 96 * 54 && (pixels[0] >>> 16 & 255) > 240 && (pixels[0] & 255) < 8);
                    pool.add(pixels);
                }
                check(movie.next(pool) == null);
            }
            try (Mp4 movie = new Mp4(new File(args[0]), 30)) { check(movie.next(pool) != null); }
            System.out.println("MP4 H.264: color, 24 frames, EOF and early close OK");
        }
        for (String file : new String[]{"../movie.avi", "C:/temp.avi", "https://host/video.avi", "../x.mp4", "x.webm"}) {
            try {
                Scene.decode("{\"id\":\"test\",\"video\":\"" + file + "\",\"durationMs\":500}");
                throw new AssertionError();
            } catch (IllegalArgumentException expected) {}
        }
        ByteArrayOutputStream jpg = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(16, 8, BufferedImage.TYPE_INT_RGB), "jpg", jpg);
        byte[] frame = chunk("00dc", jpg.toByteArray());
        byte[] header = chunk("LIST", bytes("hdrl"), chunk("avih", new byte[]{64,-100,0,0}),
                chunk("LIST", bytes("strl"), chunk("strh", bytes("vidsMJPG"))));
        byte[] movie = chunk("RIFF", bytes("AVI "), header, chunk("JUNK", new byte[3]),
                chunk("LIST", bytes("movi"), frame, frame, frame), chunk("idx1"));
        Path path = root.resolve("test.avi");
        Files.write(path, movie);
        try (Avi avi = new Avi(path.toFile())) {
            check(avi.next(0).getWidth() == 16 && avi.nextMs() == 40);
            check(avi.next(94).getHeight() == 8 && avi.nextMs() == 120);
            check(avi.next(121) == null);
        }
        Files.write(path, java.util.Arrays.copyOf(movie, movie.length - 10));
        try (Avi ignored = new Avi(path.toFile())) { throw new AssertionError(); }
        catch (IOException expected) {}
        Files.delete(path);
        Files.delete(CutsceneConfig.file().toPath());
        Files.delete(CutsceneConfig.sceneDir().toPath());
        net.minecraftforge.common.config.Configuration settings = new net.minecraftforge.common.config.Configuration();
        CutsceneConfig.loadClient(settings);
        check(!CutsceneConfig.useKmPlayer());
        settings.get("cutscenes", "useKmPlayerFFmpeg", false).set(true);
        CutsceneConfig.loadClient(settings);
        check(CutsceneConfig.useKmPlayer());
        Files.delete(root);
        Files.delete(forge);
        CameraSpaceSmoke.run();
        if (Boolean.getBoolean("test.rpg")) RpgIntroSmoke.run();
        ru.givler.mbo.client.gui.SceneAudioSmoke.run();
        check(Cutscenes.complete(new String[]{"re"}, null).size() == 3);
        check(Cutscenes.complete(new String[]{"play","ari"}, null).contains("ariamis"));
        String[] names = {"Givler", "Steve"};
        check(Cutscenes.complete(new String[]{"play","ariamis","gi"}, names).equals(java.util.Collections.singletonList("Givler")));
        check(Cutscenes.complete(new String[]{"stop","@"}, names).contains("@a"));
        check(Cutscenes.complete(new String[]{"reset",""}, names).size() == 2);
        check(Cutscenes.complete(new String[]{"record","pr"}, null).contains("preview"));
        check(Cutscenes.complete(new String[]{"record","add","3"}, null).contains("3000"));
        check(Cutscenes.complete(new String[]{"record","start","tower","7"}, null).contains("70"));
        System.out.println("Cutscene Tab completion: actions, scenes, online players, selectors and recording OK");
        net.minecraft.nbt.NBTTagCompound data = new net.minecraft.nbt.NBTTagCompound();
        data.setBoolean("mbo.scene.test", true);
        data.setBoolean("mbo.scene.castle", true);
        Scene intro = Scene.decode("{\"id\":\"test\",\"trigger\":\"FIRST_LOGIN\",\"video\":\"test.mp4\",\"durationMs\":93870}");
        Cutscenes.resetIntro(data, intro);
        Cutscenes.resetIntro(data, intro);
        check(!data.hasKey("mbo.scene.test") && data.getBoolean("mbo.scene.castle"));
        System.out.println("FIRST_LOGIN reset: idempotent, other progress intact");
        System.out.println("Cutscene config, demo images, MJPEG timing and invalid input OK");
    }

    private static void testRoutes(Path root) throws Exception {
        String route = "{\"id\":\"tower\",\"durationMs\":4000,\"camera\":{\"points\":["
                + "{\"x\":0,\"y\":70,\"yaw\":170,\"fov\":60},"
                + "{\"x\":1,\"y\":70,\"yaw\":-170,\"fov\":80,\"ms\":2000},"
                + "{\"x\":4,\"y\":70,\"ms\":4000}]}}";
        Scene s = Scene.decode(route);
        CameraRoute.Point sample = new CameraRoute.Point();
        s.camera.sample(1000, sample);
        check(sample.x == .5 && sample.yaw == 180 && sample.fov == 70);
        s.camera.sample(9000, sample);
        check(sample.x == 4 && sample.near(28,70,0) && !sample.near(28.001,70,0));
        s.camera.distanceTiming = true;
        s.camera.ease = false;
        s = Scene.decode(s.encode());
        for (int i = 0; i <= 4000; i += 40) {
            s.camera.sample(i, sample);
            check(Math.abs(sample.x - i / 1000.0) < .00001);
        }
        for (String invalid : new String[]{route.replace("tower", "../escape"), route.replace("4000","31000"),
                route.replace("2000","0"), route.replace("60","1"), route.replace("70,", "999,"),
                route.replace("\"camera\":", "\"trigger\":\"STARTUP\",\"camera\":"),
                route.replace("\"camera\":", "\"skippable\":false,\"camera\":")}) {
            try { Scene.decode(invalid); throw new AssertionError(invalid); }
            catch (IllegalArgumentException expected) {}
        }
        Path path = root.resolve("routes/route-tower.json");
        byte[] config = Files.readAllBytes(CutsceneConfig.file().toPath());
        Scene.saveRoute(s);
        byte[] saved = Files.readAllBytes(path);
        Scene.reload();
        check(Scene.all().get("tower").length() == 4000 && Scene.all().containsKey("ariamis"));
        try { Scene.saveRoute(Scene.decode(route)); throw new AssertionError(); }
        catch (IllegalArgumentException expected) {}
        check(java.util.Arrays.equals(saved, Files.readAllBytes(path)));
        check(java.util.Arrays.equals(config, Files.readAllBytes(CutsceneConfig.file().toPath())));
        Files.write(path, bytes("{}"));
        try { Scene.reload(); throw new AssertionError(); }
        catch (IllegalArgumentException expected) { check(Scene.all().containsKey("tower")); }
        Files.delete(path);
        Files.delete(path.getParent());
        Scene.reload();
        System.out.println("Camera: range, timing, yaw, FOV, invalid routes, save, reload and overwrite protection OK");
    }
}
