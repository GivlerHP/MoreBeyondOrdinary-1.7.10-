package ru.givler.mbo.cutscene;

import ru.givler.mbo.config.CutsceneConfig;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.*;
import cpw.mods.fml.common.gameevent.PlayerEvent.*;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.*;
import cpw.mods.fml.common.network.simpleimpl.*;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;
import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.command.*;
import net.minecraft.entity.player.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerUseItemEvent;
import net.minecraftforge.event.world.BlockEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class Cutscenes extends CommandBase {
    public static final Logger LOG = LogManager.getLogger("MBO-Cutscenes");
    private static final SimpleNetworkWrapper NET = NetworkRegistry.INSTANCE.newSimpleChannel("mbo_scene");
    private static final Map<EntityPlayerMP, Session> ACTIVE = new ConcurrentHashMap<>();
    private static long sequence;
    private static final Map<EntityPlayerMP, Set<String>> inside = new WeakHashMap<>();
    private static final Map<EntityPlayerMP, Long> combat = new WeakHashMap<>();
    public interface Receiver { void receive(net.minecraft.network.INetHandler sender, long token, String json); }
    public static Receiver client;

    public static void init(File dir) {
        CutsceneConfig.configure(dir);
        try { Scene.reload(); }
        catch (Exception e) { LOG.error("Cannot load " + CutsceneConfig.file(), e); }
        NET.registerMessage(Show.class, Cue.class, 0, Side.CLIENT);
        NET.registerMessage(End.class, Done.class, 1, Side.SERVER);
        Cutscenes events = new Cutscenes();
        FMLCommonHandler.instance().bus().register(events);
        MinecraftForge.EVENT_BUS.register(events);
    }
    public static void reset() { ACTIVE.clear(); inside.clear(); combat.clear(); RouteRecorder.reset(); }

    public static class Cue implements IMessage {
        long token;
        String json;
        public Cue() {}
        Cue(long token, String json) { this.token = token; this.json = json; }
        public void fromBytes(ByteBuf b) { token = b.readLong(); json = ByteBufUtils.readUTF8String(b); }
        public void toBytes(ByteBuf b) { b.writeLong(token); ByteBufUtils.writeUTF8String(b, json); }
    }
    public static class Show implements IMessageHandler<Cue, IMessage> {
        public IMessage onMessage(Cue msg, MessageContext ctx) {
            client.receive(ctx.netHandler, msg.token, msg.json);
            return null;
        }
    }
    public static class Done implements IMessage {
        long token;
        boolean watched;
        public void fromBytes(ByteBuf b) { token = b.readLong(); watched = b.readBoolean(); }
        public void toBytes(ByteBuf b) { b.writeLong(token); b.writeBoolean(watched); }
    }
    public static void finish(long token, boolean watched) {
        Done msg = new Done();
        msg.token = token;
        msg.watched = watched;
        NET.sendToServer(msg);
    }
    public static class End implements IMessageHandler<Done, IMessage> {
        public IMessage onMessage(Done msg, MessageContext ctx) {
            Session s = ACTIVE.get(ctx.getServerHandler().playerEntity);
            if (s != null && msg.token == s.token) s.done = msg.watched;
            return null;
        }
    }
    private static final class Session {
        final long token = ++sequence;
        final Scene scene;
        final long deadline;
        volatile Boolean done;
        final int dimension;
        final double x, y, z;
        Session(Scene scene, EntityPlayerMP player) {
            this.scene = scene;
            dimension = player.dimension;
            x = player.posX;
            y = player.posY;
            z = player.posZ;
            deadline = System.nanoTime() + (scene.length() + 15000L) * 1000000L;
        }
        boolean moved(EntityPlayerMP player) {
            return scene.camera != null && (player.dimension != dimension || player.getDistanceSq(x,y,z) > 1
                    || player.isRiding() || player.isBurning() || player.isInWater());
        }
    }
    static boolean play(EntityPlayerMP p, Scene scene) {
        if (scene == null || !p.isEntityAlive()) return false;
        if (scene.camera != null) {
            Long last = combat.get(p);
            if (p.dimension != scene.dimension || p.isRiding() || p.isPlayerSleeping() || p.isBurning()
                    || p.isInWater() || p.hurtTime > 0 || p.isUsingItem()
                    || last != null && System.nanoTime() - last < 10000000000L) return false;
            for (CameraRoute.Point point : scene.camera.points)
                if (!CameraSpace.visible(p, point)) return false;
        }
        Session s = new Session(scene, p);
        ACTIVE.put(p, s);
        NET.sendTo(new Cue(s.token, scene.encode()), p);
        return true;
    }
    private static void stop(EntityPlayerMP p) {
        Session s = ACTIVE.remove(p);
        if (s != null) NET.sendTo(new Cue(s.token, ""), p);
    }
    private static NBTTagCompound persisted(EntityPlayer p) {
        NBTTagCompound data = p.getEntityData();
        if (!data.hasKey(EntityPlayer.PERSISTED_NBT_TAG))
            data.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        return data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }
    private static String flag(Scene s) { return "mbo.scene." + s.id; }
    static void resetIntro(NBTTagCompound data, Scene first) {
        if (first.trigger != Scene.Trigger.FIRST_LOGIN) throw new IllegalArgumentException("Expected FIRST_LOGIN");
        data.removeTag(flag(first));
    }
    @SubscribeEvent public void login(PlayerLoggedInEvent e) {
        Scene first = Scene.find(Scene.Trigger.FIRST_LOGIN, 0);
        play((EntityPlayerMP)e.player, first != null && !persisted(e.player).getBoolean(flag(first))
                ? first : Scene.find(Scene.Trigger.LOGIN, 0));
    }
    @SubscribeEvent public void change(PlayerChangedDimensionEvent e) {
        EntityPlayerMP p = (EntityPlayerMP)e.player;
        inside.remove(p);
        stop(p);
        play(p, Scene.find(Scene.Trigger.DIMENSION, e.toDim));
    }
    @SubscribeEvent public void logout(PlayerLoggedOutEvent e) {
        RouteRecorder.discard(e.player);
        ACTIVE.remove(e.player);
        inside.remove(e.player);
        combat.remove(e.player);
    }
    @SubscribeEvent public void area(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof EntityPlayerMP)
                || e.player.ticksExisted % 5 != 0 || !e.player.isEntityAlive()) return;
        EntityPlayerMP p = (EntityPlayerMP)e.player;
        if (p.playerNetServerHandler == null || p instanceof net.minecraftforge.common.util.FakePlayer
                || ACTIVE.containsKey(p)) return;
        Set<String> seen = inside.get(p);
        for (Scene s : Scene.all().values()) {
            if (s.trigger != Scene.Trigger.AREA) continue;
            if (!s.contains(p.dimension, p.posX, p.posY, p.posZ)) {
                if (seen != null) seen.remove(s.id);
                continue;
            }
            if (seen == null) inside.put(p, seen = new HashSet<>());
            if (seen.add(s.id) && !persisted(p).getBoolean(flag(s))) {
                play(p, s);
                return;
            }
        }
    }
    @SubscribeEvent public void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        for (Map.Entry<EntityPlayerMP, Session> entry : ACTIVE.entrySet()) {
            EntityPlayerMP p = entry.getKey();
            Session s = entry.getValue();
            if (s.done != null) {
                ACTIVE.remove(p);
                if (s.done && (s.scene.trigger == Scene.Trigger.FIRST_LOGIN || s.scene.trigger == Scene.Trigger.AREA))
                    persisted(p).setBoolean(flag(s.scene), true);
            } else if (System.nanoTime() - s.deadline >= 0 || !p.isEntityAlive() || s.moved(p)) stop(p);
        }
    }
    private static boolean viewing(Object player) {
        return player instanceof EntityPlayerMP && ACTIVE.containsKey(player);
    }
    private static boolean shielded(Object player) {
        if (!(player instanceof EntityPlayerMP)) return false;
        Session s = ACTIVE.get(player);
        if (s == null) return false;
        if (s.scene.camera == null) return true;
        // Never consume an incoming hit for a camera shot, even while the GUI is pending.
        stop((EntityPlayerMP)player);
        return false;
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public void attack(LivingAttackEvent e) {
        if (e.source.getEntity() != e.entityLiving && viewing(e.source.getEntity())) {
            e.setCanceled(true);
            return;
        }
        if (e.entityLiving instanceof EntityPlayerMP) combat.put((EntityPlayerMP)e.entityLiving, System.nanoTime());
        if (e.source.getEntity() instanceof EntityPlayerMP) combat.put((EntityPlayerMP)e.source.getEntity(), System.nanoTime());
        if (shielded(e.entityLiving)) e.setCanceled(true);
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public void hurt(LivingHurtEvent e) {
        if (shielded(e.entityLiving)) e.setCanceled(true);
    }
    @SubscribeEvent public void interact(PlayerInteractEvent e) {
        if (viewing(e.entityPlayer)) e.setCanceled(true);
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public void use(PlayerUseItemEvent.Start e) {
        if (viewing(e.entityPlayer)) e.setCanceled(true);
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public void hit(AttackEntityEvent e) {
        if (viewing(e.entityPlayer)) e.setCanceled(true);
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public void entity(EntityInteractEvent e) {
        if (viewing(e.entityPlayer)) e.setCanceled(true);
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public void mine(BlockEvent.BreakEvent e) {
        if (viewing(e.getPlayer())) e.setCanceled(true);
    }

    public String getCommandName() { return "cutscene"; }
    public String getCommandUsage(ICommandSender sender) { return "/cutscene play <id> [player|@a] | stop [player|@a] | reset [player] | list | reload | record"; }
    public int getRequiredPermissionLevel() { return 2; }
    @Override public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        boolean players = args.length == 3 && "play".equals(args[0])
                || args.length == 2 && ("stop".equals(args[0]) || "reset".equals(args[0]));
        return complete(args, players ? net.minecraft.server.MinecraftServer.getServer().getAllUsernames() : null);
    }

    static List complete(String[] a, String[] players) {
        if (a.length == 0) return Collections.emptyList();
        if (a.length == 1)
            return getListOfStringsMatchingLastWord(a, "play", "stop", "reset", "list", "reload", "record");
        if (a.length == 2 && "play".equals(a[0]))
            return getListOfStringsMatchingLastWord(a, Scene.all().keySet().toArray(new String[0]));
        if (players != null) {
            List<String> options = new ArrayList<>(Arrays.asList(players));
            if (!"reset".equals(a[0])) options.add("@a");
            return getListOfStringsMatchingLastWord(a, options.toArray(new String[0]));
        }
        if ("record".equals(a[0])) {
            if (a.length == 2)
                return getListOfStringsMatchingLastWord(a, "start", "add", "undo", "preview", "save", "cancel");
            if (a.length == 3 && "start".equals(a[1])) {
                int i = 1;
                while (Scene.all().containsKey("scene_" + i)) i++;
                return getListOfStringsMatchingLastWord(a, "scene_" + i);
            }
            if (a.length == 3 && "add".equals(a[1]))
                return getListOfStringsMatchingLastWord(a, "1000", "2000", "3000", "5000", "10000");
            if (a.length == 4 && ("start".equals(a[1]) || "add".equals(a[1])))
                return getListOfStringsMatchingLastWord(a, "55", "60", "65", "70", "75", "80", "90", "100");
        }
        return Collections.emptyList();
    }
    public void processCommand(ICommandSender sender, String[] a) {
        if ((a.length == 1 || a.length == 2) && "reset".equals(a[0])) {
            Scene first = Scene.find(Scene.Trigger.FIRST_LOGIN, 0);
            if (first == null) throw new CommandException("No FIRST_LOGIN scene configured");
            EntityPlayerMP player = a.length == 2 ? getPlayer(sender, a[1]) : getCommandSenderAsPlayer(sender);
            Session current = ACTIVE.get(player);
            // Ignore a delayed completion packet for the scene being reset.
            if (current != null && first.id.equals(current.scene.id)) stop(player);
            resetIntro(persisted(player), first);
            sender.addChatMessage(new ChatComponentText("FIRST_LOGIN: " + first.id + " -> "
                    + player.getCommandSenderName() + " (next login)"));
            return;
        }
        if (a.length > 0 && "record".equals(a[0])) {
            RouteRecorder.command(getCommandSenderAsPlayer(sender), a);
            return;
        }
        if (a.length == 1 && ("reload".equals(a[0]) || "list".equals(a[0]))) {
            if ("reload".equals(a[0])) {
                try { Scene.reload(); }
                catch (Exception ex) {
                    LOG.error("Reload failed", ex);
                    throw new CommandException("Invalid cutscenes.json: " + ex.getMessage());
                }
            }
            sender.addChatMessage(new ChatComponentText("Cutscenes: " + Scene.all().keySet()));
        } else if (a.length >= 2 && a.length <= 3 && "play".equals(a[0])) {
            Scene s = Scene.all().get(a[1]);
            if (s == null) throw new CommandException("Unknown cutscene");
            if (a.length == 3 && "@a".equals(a[2])) broadcast(s);
            else if (!play(a.length == 3 ? getPlayer(sender, a[2]) : getCommandSenderAsPlayer(sender), s))
                throw new CommandException("Scene unavailable: check player state, combat, dimension, range and visibility");
        } else if (a.length >= 1 && a.length <= 2 && "stop".equals(a[0])) {
            if (a.length == 2 && "@a".equals(a[1])) broadcast(null);
            else stop(a.length == 2 ? getPlayer(sender, a[1]) : getCommandSenderAsPlayer(sender));
        } else throw new WrongUsageException(getCommandUsage(sender));
    }
    private static void broadcast(Scene scene) {
        for (Object player : net.minecraft.server.MinecraftServer.getServer().getConfigurationManager().playerEntityList) {
            if (scene == null) stop((EntityPlayerMP)player);
            else play((EntityPlayerMP)player, scene);
        }
    }
}
