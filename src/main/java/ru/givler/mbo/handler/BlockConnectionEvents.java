package ru.givler.mbo.handler;

import ru.givler.mbo.api.event.MboEvents;
import ru.givler.mbo.api.event.ConnectionEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockWall;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import ru.givler.mbo.block.BlockVerticalSlab;
import ru.givler.mbo.block.BlockWallCladding;
import ru.givler.mbo.block.BlockQuarterColumn;
import ru.givler.mbo.core.FenceConnectionHooks;
import ru.givler.mbo.data.world.FenceConnectionData;
import ru.givler.mbo.integration.minefantasy2.MineFantasyTools;
import ru.givler.mbo.network.packet.PacketFenceConnectionSnapshot;

public final class BlockConnectionEvents {
  @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = false)
  public void interact(PlayerInteractEvent event) {
    if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) return;
    Block block = event.world.getBlock(event.x, event.y, event.z);
    if (block instanceof BlockQuarterColumn) return;
    if (!(isFenceOrWall(block) || block instanceof BlockStairs || block instanceof BlockVerticalSlab || block instanceof BlockWallCladding)
        || !MineFantasyTools.isSaw(event.entityPlayer.getCurrentEquippedItem())) return;
    if (block instanceof BlockVerticalSlab || block instanceof BlockWallCladding) {
      int meta = event.world.getBlockMetadata(event.x, event.y, event.z);
      if (block instanceof BlockVerticalSlab && BlockVerticalSlab.isDouble(meta)) return;
      ItemStack saw = event.entityPlayer.getCurrentEquippedItem();
      if (!event.world.canMineBlock(event.entityPlayer, event.x, event.y, event.z)
          || !event.entityPlayer.canPlayerEdit(event.x, event.y, event.z, event.face, saw)) return;
      if (event.world.isRemote) {
        event.entityPlayer.swingItem();
        return;
      }
      event.setCanceled(true);
      boolean cladding = block instanceof BlockWallCladding;
      boolean changed = cladding
          ? ((BlockWallCladding) block).toggleConnections(event.world, event.x, event.y, event.z)
          : ((BlockVerticalSlab) block).toggleConnections(event.world, event.x, event.y, event.z);
      if (changed) {
        event.entityPlayer.swingItem();
        playSawFeedback(event, cladding ? !BlockWallCladding.connectionsDisabled(meta)
            : !BlockVerticalSlab.connectionsDisabled(meta));
      }
      return;
    }
    int side;
    if (block instanceof BlockStairs) {
      // The joint itself is hidden by the full face. Any click on this stair selects its back.
      side = FenceConnectionHooks.stairBack(event.world.getBlockMetadata(event.x, event.y, event.z)).ordinal();
    } else {
      MovingObjectPosition hit = event.entityPlayer.rayTrace(6D, 1F);
      float hitX = hit == null || hit.hitVec == null ? .5F : (float) (hit.hitVec.xCoord - event.x);
      float hitZ = hit == null || hit.hitVec == null ? .5F : (float) (hit.hitVec.zCoord - event.z);
      side = horizontalSide(event.face, hitX, hitZ);
    }
    ForgeDirection direction = ForgeDirection.getOrientation(side);
    int nx = event.x + direction.offsetX, nz = event.z + direction.offsetZ;
    Block neighbor = event.world.getBlock(nx, event.y, nz);
    boolean stairJoint = block instanceof BlockStairs || neighbor instanceof BlockStairs;
    if (stairJoint) {
      if (block instanceof BlockStairs) {
        if (!isFenceOrWall(neighbor)) return;
      } else if (FenceConnectionHooks.stairBack(event.world.getBlockMetadata(nx, event.y, nz))
          != direction.getOpposite()) return;
      ItemStack saw = event.entityPlayer.getCurrentEquippedItem();
      if (!event.world.canMineBlock(event.entityPlayer, event.x, event.y, event.z)
          || !event.world.canMineBlock(event.entityPlayer, nx, event.y, nz)
          || !event.entityPlayer.canPlayerEdit(event.x, event.y, event.z, event.face, saw)
          || !event.entityPlayer.canPlayerEdit(nx, event.y, nz, direction.getOpposite().ordinal(), saw)) return;
    }
    if (event.world.isRemote) {
      event.entityPlayer.swingItem();
      return;
    }
    event.setCanceled(true);
    FenceConnectionData data = FenceConnectionData.get(event.world);
    byte before = data.mask(event.x, event.y, event.z);
    int opposite = FenceConnectionData.opposite(side);
    boolean paired = isFenceOrWall(neighbor) || stairJoint;
    boolean disable = (before & FenceConnectionData.bit(side)) == 0
        && (!paired || (data.mask(nx, event.y, nz) & FenceConnectionData.bit(opposite)) == 0);
    if (MboEvents.post(new ConnectionEvent.SawUse(event.world, event.x, event.y, event.z,
        event.entityPlayer, event.entityPlayer.getCurrentEquippedItem(), side, disable))) return;
    event.entityPlayer.swingItem();
    data.set(event.world, event.x, event.y, event.z, side, disable);
    if (paired) data.set(event.world, nx, event.y, nz, opposite, disable);
    event.world.markBlockRangeForRenderUpdate(event.x - 1, event.y, event.z - 1, event.x + 1, event.y + 1, event.z + 1);
    playSawFeedback(event, disable);
  }

  private static void playSawFeedback(PlayerInteractEvent event, boolean disable) {
    event.world.playSoundEffect(event.x + .5D, event.y + .5D, event.z + .5D, "minefantasy2:block.sawcarpenter", 1F, disable ? .9F : 1.1F);
    ItemStack saw = event.entityPlayer.getCurrentEquippedItem();
    if (!event.entityPlayer.capabilities.isCreativeMode) saw.damageItem(1, event.entityPlayer);
  }

  @SubscribeEvent(priority = EventPriority.LOWEST) public void breakBlock(BlockEvent.BreakEvent event) {
    if (event.world.isRemote || !(isFenceOrWall(event.block) || event.block instanceof BlockStairs)) return;
    FenceConnectionData data = FenceConnectionData.get(event.world);
    int mask = data.mask(event.x, event.y, event.z);
    data.clear(event.world, event.x, event.y, event.z);
    for (int side = 2; side <= 5; side++) {
      if (event.block instanceof BlockStairs && (mask & FenceConnectionData.bit(side)) == 0) continue;
      int nx = event.x + (side == 4 ? -1 : side == 5 ? 1 : 0);
      int nz = event.z + (side == 2 ? -1 : side == 3 ? 1 : 0);
      data.set(event.world, nx, event.y, nz, FenceConnectionData.opposite(side), false);
    }
  }

  @SubscribeEvent public void login(PlayerEvent.PlayerLoggedInEvent event) {
    if (event.player instanceof EntityPlayerMP) PacketFenceConnectionSnapshot.send((EntityPlayerMP) event.player);
  }

  @SubscribeEvent public void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
    if (event.player instanceof EntityPlayerMP) PacketFenceConnectionSnapshot.send((EntityPlayerMP) event.player);
  }

  private static boolean isFenceOrWall(Block block) {
    return block instanceof BlockFence || block instanceof BlockWall;
  }

  private static int horizontalSide(int face, float hitX, float hitZ) {
    if (face >= 2 && face <= 5) return face;
    float north = hitZ, south = 1F - hitZ, west = hitX, east = 1F - hitX;
    float nearest = Math.min(Math.min(north, south), Math.min(west, east));
    return nearest == north ? 2 : nearest == south ? 3 : nearest == west ? 4 : 5;
  }

}
