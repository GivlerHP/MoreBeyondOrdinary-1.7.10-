package ru.givler.mbo.network.packet;

import ru.givler.mbo.api.content.MboBlocks;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import cpw.mods.fml.common.network.ByteBufUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import ru.givler.mbo.movingplatform.EntityMovingPlatform;
import ru.givler.mbo.movingplatform.PlatformAccess;
import ru.givler.mbo.network.EditorPacketAccess;
import ru.givler.mbo.tileentity.TileEntityPlatformStation;

public class PacketPlatformAction implements IMessage {
  public static final int SAVE = 0,
      REBUILD = 1,
      RESET = 2,
      GO_A = 3,
      GO_B = 4,
      GET_STATION = 5,
      DELETE = 7,
      STOP = 8;
  private int entityId, action, direction, distance, returnMode;
  private double seconds, delaySeconds;
  private String platformId = "";
  private String movementSound = "";
  private boolean clipAboveSelection;

  public PacketPlatformAction() {}

  public PacketPlatformAction(
      int entityId,
      int action,
      int direction,
      int distance,
      double seconds,
      int returnMode,
      double delaySeconds,
      String platformId, String movementSound, boolean clipAboveSelection) {
    this.entityId = entityId;
    this.action = action;
    this.direction = direction;
    this.distance = distance;
    this.seconds = seconds;
    this.returnMode = returnMode;
    this.delaySeconds = delaySeconds;
    this.platformId = platformId == null ? "" : platformId;
    this.movementSound = movementSound == null ? "" : movementSound;
    this.clipAboveSelection = clipAboveSelection;
  }

  @Override
  public void fromBytes(ByteBuf b) {
    entityId = b.readInt();
    action = b.readInt();
    direction = b.readInt();
    distance = b.readInt();
    seconds = b.readDouble();
    returnMode = b.readInt();
    delaySeconds = b.readDouble();
    platformId = ByteBufUtils.readUTF8String(b);
    movementSound = ByteBufUtils.readUTF8String(b);
    clipAboveSelection = b.isReadable() && b.readBoolean();
  }

  @Override
  public void toBytes(ByteBuf b) {
    b.writeInt(entityId);
    b.writeInt(action);
    b.writeInt(direction);
    b.writeInt(distance);
    b.writeDouble(seconds);
    b.writeInt(returnMode);
    b.writeDouble(delaySeconds);
    ByteBufUtils.writeUTF8String(b, platformId);
    ByteBufUtils.writeUTF8String(b, movementSound);
    b.writeBoolean(clipAboveSelection);
  }

  public static class Handler implements IMessageHandler<PacketPlatformAction, IMessage> {
    @Override
    public IMessage onMessage(final PacketPlatformAction m, MessageContext ctx) {
      final EntityPlayerMP player = ctx.getServerHandler().playerEntity;
      EditorPacketAccess.schedule(ctx,new Runnable(){@Override public void run(){apply(m,player);}});return null;
    }
    private void apply(PacketPlatformAction m,EntityPlayerMP player){
      if (!PlatformAccess.canEdit(player)) return;
      Entity e = player.worldObj.getEntityByID(m.entityId);
      if (!(e instanceof EntityMovingPlatform)) return;
      EntityMovingPlatform p = (EntityMovingPlatform) e;
      if (m.action == SAVE) {
        boolean completingRebuild = p.isRebuildPending();
        if (completingRebuild) {
          if (p.isMoving() && !p.stopAndReturn(player)) return;
          if (!p.rebuild(player)) return;
        }
        if (!applyConfiguration(m, player, p)) return;
        if (completingRebuild) p.finishRebuild();
        ru.givler.mbo.network.PacketManager.INSTANCE.sendToDimension(
            new PacketPlatformSync(p), player.dimension);
        player.addChatMessage(
            new net.minecraft.util.ChatComponentTranslation("mbo.platform.saved"));
      } else if (m.action == REBUILD) {
        // Enter edit mode. The next Save rebuilds the snapshot after the player
        // has changed the materialized blocks.
        if (p.requestRebuild(player)) {
          ru.givler.mbo.network.PacketManager.INSTANCE.sendToDimension(
              new PacketPlatformSync(p), player.dimension);
        }
      } else if (m.action == RESET) p.reset(player);
      else if (m.action == GO_A) p.start(false, player);
      else if (m.action == GO_B) p.start(true, player);
      else if (m.action == GET_STATION) {
        net.minecraft.item.ItemStack stack =
            new net.minecraft.item.ItemStack(MboBlocks.platformStation);
        stack.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
        net.minecraft.nbt.NBTTagCompound tag = stack.getTagCompound();
        tag.setString("PlatformId", p.getPlatformId().toString());
        tag.setInteger("Mode", TileEntityPlatformStation.SEND_A);
        tag.setInteger("Dimension", player.dimension);
        tag.setInteger("AX", p.getEndpointAX());
        tag.setInteger("AY", p.getEndpointAY());
        tag.setInteger("AZ", p.getEndpointAZ());
        tag.setInteger("BX", p.getEndpointBX());
        tag.setInteger("BY", p.getEndpointBY());
        tag.setInteger("BZ", p.getEndpointBZ());
        if (!player.inventory.addItemStackToInventory(stack))
          player.dropPlayerItemWithRandomChoice(stack, false);
      } else if (m.action == STOP) p.stopAndReturn(player);
      else if (m.action == DELETE) {
        java.util.UUID id = p.getPlatformId();
        if (p.dismantle(player))
          ru.givler.mbo.network.PacketManager.INSTANCE.sendToDimension(
              new PacketPlatformRemove(id), player.dimension);
      }
    }

    private boolean applyConfiguration(
        PacketPlatformAction m, EntityPlayerMP player, EntityMovingPlatform platform) {
      java.util.UUID requestedId;
      try { requestedId = java.util.UUID.fromString(m.platformId); }
      catch (IllegalArgumentException invalid) { return false; }
      for (Object loaded : player.worldObj.loadedEntityList)
        if (loaded instanceof EntityMovingPlatform
            && loaded != platform
            && requestedId.equals(((EntityMovingPlatform) loaded).getPlatformId())) return false;
      if (platform.isMoving() && !platform.stopAndReturn(player)) return false;
      if (!platform.setClipAboveSelection(m.clipAboveSelection)) {
        player.addChatMessage(new net.minecraft.util.ChatComponentTranslation("mbo.platform.error.blocked"));
        return false;
      }
      platform.setPlatformId(requestedId);
      platform.configure(m.direction, m.distance, m.seconds, m.returnMode, m.delaySeconds);
      platform.setMovementSound(m.movementSound.length() > 128 ? m.movementSound.substring(0, 128) : m.movementSound);
      platform.confirmConfiguration();
      return true;
    }
  }
}
