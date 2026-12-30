package ru.givler.mbo.entity.boat;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;

public final class MBOBoatRiderView {
  private MBOBoatRiderView() {}

  public static void clampView(Entity rider) {
    if (rider.ridingEntity instanceof ru.givler.mbo.entity.EntityHangingAnchor) {
      ((ru.givler.mbo.entity.EntityHangingAnchor) rider.ridingEntity).clampView(rider);
      return;
    }
    if (!(rider.ridingEntity instanceof EntityMBOBoat)) return;
    EntityMBOBoat boat = (EntityMBOBoat) rider.ridingEntity;
    if (boat.riddenByEntity != rider) return;
    // Mouse input updates both yaw samples. Keep the previous limit attached
    // to the previous hull heading, even when the boat crosses the yaw seam.
    float previous = clampYaw(rider.prevRotationYaw, boat.prevRotationYaw);
    float yaw = clampYaw(rider.rotationYaw, boat.rotationYaw);
    rider.prevRotationYaw = yaw + MathHelper.wrapAngleTo180_float(previous - yaw);
    rider.rotationYaw = yaw;
    if (rider instanceof EntityLivingBase) {
      EntityLivingBase living = (EntityLivingBase) rider;
      living.rotationYawHead = yaw;
      living.renderYawOffset = boat.rotationYaw;
    }
  }

  private static float clampYaw(float yaw, float heading) {
    return heading + MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(yaw - heading), -90F, 90F);
  }
}
