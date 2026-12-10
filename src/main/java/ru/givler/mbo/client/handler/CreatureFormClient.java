package ru.givler.mbo.client.handler;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderLivingEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.network.PacketManager;
import ru.givler.mbo.network.packet.PacketSelectCreatureForm;

public final class CreatureFormClient {
  public static final CreatureFormClient INSTANCE = new CreatureFormClient();
  private final Map<UUID, String> forms = new HashMap<>();
  private final Set<UUID> flyingPlayers = new HashSet<>();
  private final Map<UUID, EntityLivingBase> models = new HashMap<>();
  private final KeyBinding restore = new KeyBinding("mbo.creatureForm.restore", Keyboard.KEY_P,
      "key.categories.gameplay");
  private volatile boolean reset;
  private float partial;

  public void registerKey() {
    ClientRegistry.registerKeyBinding(restore);
  }

  public void state(UUID owner, String form, boolean flying) {
    clearDisconnectedSession();
    String previous = form.isEmpty() ? forms.remove(owner) : forms.put(owner, form);
    if (!form.equals(previous)) models.remove(owner);
    if (flying) flyingPlayers.add(owner);
    else flyingPlayers.remove(owner);
  }

  public boolean hasOwnForm() {
    clearDisconnectedSession();
    EntityPlayer player = Minecraft.getMinecraft().thePlayer;
    return player != null && forms.containsKey(player.getUniqueID());
  }

  public static void select(String form) {
    PacketManager.INSTANCE.sendToServer(new PacketSelectCreatureForm(form));
  }

  @SubscribeEvent
  public void disconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
    reset = true;
  }

  private void clearDisconnectedSession() {
    if (!reset) return;
    reset = false;
    forms.clear();
    flyingPlayers.clear();
    models.clear();
  }

  @SubscribeEvent
  public void keyInput(InputEvent.KeyInputEvent event) {
    if (restore.isPressed() && hasOwnForm()) select("");
  }

  @SubscribeEvent
  public void renderTick(TickEvent.RenderTickEvent event) {
    if (event.phase == TickEvent.Phase.START) partial = event.renderTickTime;
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public void render(RenderLivingEvent.Pre event) {
    if (!(event.entity instanceof EntityPlayer)) return;
    clearDisconnectedSession();
    EntityPlayer player = (EntityPlayer) event.entity;
    UUID id = player.getUniqueID();
    String form = forms.get(id);
    if (form == null) return;
    EntityLivingBase model = models.get(id);
    if (model == null || model.worldObj != player.worldObj) {
      if (models.containsKey(id) && model == null) return;
      try {
        model = (EntityLivingBase) EntityList.createEntityByName(form, player.worldObj);
      } catch (RuntimeException | LinkageError e) {
        model = null;
      }
      models.put(id, model);
    }

    RenderManager renderer = RenderManager.instance;
    if (model == null || renderer.getEntityRenderObject(model) == null) return;

    float yaw = player.prevRotationYaw
        + net.minecraft.util.MathHelper.wrapAngleTo180_float(player.rotationYaw - player.prevRotationYaw) * partial;
    String boss = BossStatus.bossName;
    int bossTime = BossStatus.statusBarTime;
    float bossHealth = BossStatus.healthScale;
    boolean bossColor = BossStatus.hasColorModifier;
    GL11.glPushMatrix();
    try {
      boolean flying = player == Minecraft.getMinecraft().thePlayer
          ? player.capabilities.isFlying : flyingPlayers.contains(id);
      copyPose(player, model, flying);
      renderer.renderEntityWithPosYaw(model, event.x, event.y, event.z, yaw, partial);
      event.setCanceled(true);
    } catch (RuntimeException | LinkageError e) {
      models.put(id, null);
      org.apache.logging.log4j.LogManager.getLogger("MBO.CreatureForms")
          .warn("Could not render creature form " + form, e);
    } finally {
      BossStatus.bossName = boss;
      BossStatus.statusBarTime = bossTime;
      BossStatus.healthScale = bossHealth;
      BossStatus.hasColorModifier = bossColor;
      GL11.glPopMatrix();
    }
  }

  private static void copyPose(EntityPlayer player, EntityLivingBase model, boolean flying) {
    model.setPosition(player.posX, player.posY, player.posZ);
    model.lastTickPosX = model.prevPosX = player.lastTickPosX;
    model.lastTickPosY = model.prevPosY = player.lastTickPosY;
    model.lastTickPosZ = model.prevPosZ = player.lastTickPosZ;
    model.motionX = player.motionX;
    model.motionY = player.motionY;
    model.motionZ = player.motionZ;
    model.onGround = player.onGround;
    model.rotationYaw = player.rotationYaw;
    model.prevRotationYaw = player.prevRotationYaw;
    model.rotationPitch = player.rotationPitch;
    model.prevRotationPitch = player.prevRotationPitch;
    model.renderYawOffset = player.renderYawOffset;
    model.prevRenderYawOffset = player.prevRenderYawOffset;
    model.rotationYawHead = player.rotationYawHead;
    model.prevRotationYawHead = player.prevRotationYawHead;
    model.limbSwing = player.limbSwing;
    model.limbSwingAmount = player.limbSwingAmount;
    model.prevLimbSwingAmount = player.prevLimbSwingAmount;
    model.swingProgress = player.swingProgress;
    model.prevSwingProgress = player.prevSwingProgress;
    model.isSwingInProgress = player.isSwingInProgress;
    model.swingProgressInt = player.swingProgressInt;
    model.setSneaking(player.isSneaking());
    model.setSprinting(player.isSprinting());
    model.hurtTime = player.hurtTime;
    model.deathTime = player.deathTime;
    if (Loader.isModLoaded("minefantasy2")) MineFantasyPose.update(player, model, flying);
    model.ticksExisted = player.ticksExisted;
    if (model instanceof EntityBat) ((EntityBat) model).setIsBatHanging(false);
    if (model instanceof EntityDragon) {
      EntityDragon dragon = (EntityDragon) model;
      dragon.prevAnimTime = (player.ticksExisted - 1) * 0.1F;
      dragon.animTime = player.ticksExisted * 0.1F;
    }
  }

  private static final class MineFantasyPose {
    static void update(EntityPlayer player, EntityLivingBase model, boolean flying) {
      if (!(model instanceof minefantasy.mf2.entity.mob.EntityDragon)) return;
      minefantasy.mf2.entity.mob.EntityDragon dragon = (minefantasy.mf2.entity.mob.EntityDragon) model;
      dragon.setTerrestrial(!flying);
      if (model.ticksExisted == player.ticksExisted) return;
      double dx = player.posX - player.lastTickPosX;
      double dy = player.posY - player.lastTickPosY;
      double dz = player.posZ - player.lastTickPosZ;
      double speed = Math.hypot(dx, dz);
      minefantasy.mf2.entity.mob.DragonFlightPose.Mode mode =
          minefantasy.mf2.entity.mob.DragonFlightPose.Mode.GROUND;
      if (flying) {
        mode = speed < 0.035D ? minefantasy.mf2.entity.mob.DragonFlightPose.Mode.HOVER
            : minefantasy.mf2.entity.mob.DragonFlightPose.Mode.CRUISE;
      }
      float turn = net.minecraft.util.MathHelper.wrapAngleTo180_float(
          player.rotationYaw - player.prevRotationYaw);
      dragon.flightPose.tick(mode, !flying, turn, speed, dy);
    }
  }
}
