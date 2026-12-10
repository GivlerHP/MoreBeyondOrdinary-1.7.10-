package ru.givler.mbo.client.render;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.IWorldAccess;

/**
 * Reports single-block changes to {@link SmoothOpeningRenderer}. Only
 * markBlockForUpdate is used: it fires for real block/metadata changes (server
 * packets and local sets), while chunk loads and lighting only send range
 * render updates.
 */
final class OpeningChangeWatcher implements IWorldAccess {
  @Override public void markBlockForUpdate(int x, int y, int z) { SmoothOpeningRenderer.blockChanged(x, y, z); }
  @Override public void markBlockForRenderUpdate(int x, int y, int z) {}
  @Override public void markBlockRangeForRenderUpdate(int x, int y, int z, int x2, int y2, int z2) {}
  @Override public void playSound(String name, double x, double y, double z, float volume, float pitch) {}
  @Override public void playSoundToNearExcept(EntityPlayer player, String name, double x, double y, double z, float volume, float pitch) {}
  @Override public void spawnParticle(String name, double x, double y, double z, double vx, double vy, double vz) {}
  @Override public void onEntityCreate(Entity entity) {}
  @Override public void onEntityDestroy(Entity entity) {}
  @Override public void playRecord(String name, int x, int y, int z) {}
  @Override public void broadcastSound(int id, int x, int y, int z, int data) {}
  @Override public void playAuxSFX(EntityPlayer player, int id, int x, int y, int z, int data) {}
  @Override public void destroyBlockPartially(int id, int x, int y, int z, int progress) {}
  @Override public void onStaticEntitiesChanged() {}
}
