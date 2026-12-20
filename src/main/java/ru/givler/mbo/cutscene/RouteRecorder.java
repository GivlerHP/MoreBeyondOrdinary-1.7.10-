package ru.givler.mbo.cutscene;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.command.CommandException;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MathHelper;

final class RouteRecorder {
    static final String USAGE = "/cutscene record start <id> [fov] | add <ms> [fov] | undo | preview | save | cancel";
    private static final Map<EntityPlayerMP, RouteRecorder> drafts = new WeakHashMap<>();
    private final String id;
    private final int dimension;
    private final List<CameraRoute.Point> points = new ArrayList<>();

    private RouteRecorder(String id, int dimension) {
        this.id = id;
        this.dimension = dimension;
    }
    static void discard(Object player) { drafts.remove(player); }
    static void reset() { drafts.clear(); }
    private static int number(String value, int min, int max) {
        try {
            int n = Integer.parseInt(value);
            if (n >= min && n <= max) return n;
        } catch (NumberFormatException ignored) {}
        throw new CommandException("Expected integer in range " + min + ".." + max);
    }
    private void capture(EntityPlayerMP player, int ms, int fov) {
        if (points.size() >= 64 || ms > 30000) throw new CommandException("Limit: 64 points, 30 seconds");
        CameraRoute.Point point = new CameraRoute.Point();
        point.ms = ms;
        point.x = player.posX;
        point.y = player.boundingBox.minY + (player.isSneaking() ? 1.5 : 1.62);
        point.z = player.posZ;
        point.yaw = MathHelper.wrapAngleTo180_float(player.rotationYaw);
        point.pitch = player.rotationPitch;
        point.fov = fov;
        if (point.y < 1 || point.y > 255) throw new CommandException("Camera Y outside 1..255");
        points.add(point);
    }
    private int elapsed() { return points.get(points.size()-1).ms; }
    private Scene snapshot() {
        if (points.size() < 2 || elapsed() < 1000) throw new CommandException("Need two points and at least 1000 ms");
        Scene scene = new Scene();
        scene.id = id;
        scene.dimension = dimension;
        scene.durationMs = elapsed();
        scene.camera = new CameraRoute();
        scene.camera.points = points.toArray(new CameraRoute.Point[0]);
        return Scene.decode(scene.encode());
    }

    static void command(EntityPlayerMP player, String[] a) {
        if (a.length < 2) throw new WrongUsageException(USAGE);
        RouteRecorder r = drafts.get(player);
        String action = a[1];
        if ("start".equals(action) && (a.length == 3 || a.length == 4)) {
            if (r != null) throw new CommandException("Save or cancel the current draft first");
            if (!a[2].matches("[a-z0-9_-]{1,48}") || Scene.all().containsKey(a[2]))
                throw new CommandException("Invalid or existing scene id");
            r = new RouteRecorder(a[2], player.dimension);
            r.capture(player, 0, a.length == 4 ? number(a[3], 55, 100) : 70);
            drafts.put(player, r);
        } else if (r == null) throw new WrongUsageException(USAGE);
        else if ("cancel".equals(action) && a.length == 2) {
            discard(player);
            player.addChatMessage(new ChatComponentText("Draft cancelled"));
            return;
        } else if (player.dimension != r.dimension) throw new CommandException("Return to the original dimension");
        else if ("add".equals(action) && (a.length == 3 || a.length == 4)) {
            r.capture(player, r.elapsed() + number(a[2], 100, 30000),
                    a.length == 4 ? number(a[3], 55, 100) : 70);
        } else if ("undo".equals(action) && a.length == 2 && r.points.size() > 1) {
            r.points.remove(r.points.size()-1);
        } else if ("preview".equals(action) && a.length == 2) {
            if (!Cutscenes.play(player, r.snapshot()))
                throw new CommandException("Check combat, player state and visibility within 24 blocks");
            return;
        } else if ("save".equals(action) && a.length == 2) {
            try { Scene.saveRoute(r.snapshot()); }
            catch (IOException | IllegalArgumentException e) {
                throw new CommandException("Could not save route: " + e.getMessage());
            }
            discard(player);
            player.addChatMessage(new ChatComponentText("Saved /cutscene play " + r.id));
            return;
        } else throw new WrongUsageException(USAGE);
        player.addChatMessage(new ChatComponentText(r.id + " | " + r.points.size() + " points | " + r.elapsed() + " ms"));
    }
}
