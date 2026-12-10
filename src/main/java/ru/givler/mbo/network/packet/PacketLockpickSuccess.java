package ru.givler.mbo.network.packet;

import ru.givler.mbo.api.event.MboEvents;
import ru.givler.mbo.api.event.LockEvent;

import cpw.mods.fml.common.network.simpleimpl.*;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import ru.givler.mbo.lockable.*;
import ru.givler.mbo.network.EditorPacketAccess;

public class PacketLockpickSuccess implements IMessage {
  private int x, y, z;

  public PacketLockpickSuccess() {}

  public PacketLockpickSuccess(int x, int y, int z) {
    this.x = x;
    this.y = y;
    this.z = z;
  }

  @Override
  public void fromBytes(ByteBuf b) {
    x = b.readInt();
    y = b.readInt();
    z = b.readInt();
  }

  @Override
  public void toBytes(ByteBuf b) {
    b.writeInt(x);
    b.writeInt(y);
    b.writeInt(z);
  }

  public static class Handler implements IMessageHandler<PacketLockpickSuccess, IMessage> {
    @Override
    public IMessage onMessage(final PacketLockpickSuccess m, MessageContext ctx) {
      final EntityPlayerMP p = ctx.getServerHandler().playerEntity;EditorPacketAccess.schedule(ctx,new Runnable(){@Override public void run(){apply(m,p);}});return null;
    }
    private void apply(PacketLockpickSuccess m,EntityPlayerMP p){
      ILockableTile tile = LockableAccess.get(p.worldObj, m.x, m.y, m.z);
      if (!(p.openContainer instanceof ru.givler.mbo.container.ContainerLockpicking)
          || !((ru.givler.mbo.container.ContainerLockpicking) p.openContainer).matches(p, tile)
          || tile == null
          || !LockableAccess.hasLockpick(p)
          || !tile.getLockData().hasCompleted(p.getUniqueID())
          || p.getDistanceSq(m.x + .5, m.y + .5, m.z + .5) > 64) return;
      if (!tile.getLockData().isLocked()) return;
      tile.getLockData().clearAttempt(p.getUniqueID());
      if (MboEvents.post(new LockEvent.Pick(p.worldObj, m.x, m.y, m.z, p,
          tile.getLockData().getDifficulty().name()))) { p.closeScreen(); return; }
      tile.getLockData().unlock();
      p.closeScreen();
      tile.onUnlocked(p);
      tile.asTileEntity().markDirty();
      p.worldObj.playSoundEffect(m.x + .5, m.y + .5, m.z + .5, "mbo:lock_open", 1F, 1F);
      MboEvents.post(new LockEvent.Unlocked(p.worldObj, m.x, m.y, m.z, p));
    }
  }
}
