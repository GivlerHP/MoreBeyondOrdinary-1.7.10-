package ru.givler.mbo.client.model.fauna;

import cpw.mods.fml.relauncher.ReflectionHelper;
import net.minecraft.client.model.ModelHorse;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import ru.givler.mbo.client.model.TrapPoseModel;
import ru.givler.mbo.integration.minefantasy2.FaunaMineFantasy;

/** Keep vanilla tack and horse variants. Resolve private joints only when constructing the model. */
public final class ModelMBOHorse extends ModelHorse implements TrapPoseModel {
  private final ModelRenderer head = joint("head", "field_110709_a");
  private final ModelRenderer jaw = joint("mouthBottom", "field_110708_c");
  private final ModelRenderer muzzle = joint("mouthTop", "field_110707_b");
  private final ModelRenderer[] headParts = {
    head, joint("neck", "field_110716_h"), joint("mane", "field_110714_j"),
    joint("horseLeftEar", "field_110705_d"), joint("horseRightEar", "field_110706_e"),
    joint("muleLeftEar", "field_110703_f"), joint("muleRightEar", "field_110704_g"),
    joint("horseFaceRopes", "field_110717_i"), joint("horseLeftFaceMetal", "field_110700_P"),
    joint("horseRightFaceMetal", "field_110699_Q")
  };
  private final ModelRenderer[][] legs = {
    {joint("frontRightLeg", "field_110684_D"), joint("frontRightShin", "field_110685_E"),
        joint("frontRightHoof", "field_110686_F")},
    {joint("frontLeftLeg", "field_110688_A"), joint("frontLeftShin", "field_110689_B"),
        joint("frontLeftHoof", "field_110690_C")},
    {joint("backRightLeg", "field_110722_x"), joint("backRightShin", "field_110721_y"),
        joint("backRightHoof", "field_110720_z")},
    {joint("backLeftLeg", "field_110711_o"), joint("backLeftShin", "field_110719_v"),
        joint("backLeftHoof", "field_110718_w")}
  };

  private ModelRenderer joint(String name, String srg) {
    return ReflectionHelper.getPrivateValue(ModelHorse.class, this, name, srg);
  }

  @Override
  public void setLivingAnimations(EntityLivingBase horse, float walk, float amount, float partial) {
    int paw = FaunaMineFantasy.trappedPaw(horse);
    super.setLivingAnimations(horse, walk, paw == 0 ? amount : 0, partial);
    if (paw == 0) {
      feed((EntityHorse) horse, partial);
      return;
    }
    float pull = FaunaMineFantasy.struggle(horse, partial);
    for (int i = 0; i < legs.length; i++) {
      if (i + 1 == paw) continue;
      boolean front = i < 2;
      float angle = (front ? -.38F : .31F) * pull;
      if (front != (paw <= 2)) angle *= .35F;
      float sin = MathHelper.sin(angle), cos = MathHelper.cos(angle);
      ModelRenderer hip = legs[i][0];
      for (ModelRenderer joint : legs[i]) {
        float y = joint.rotationPointY - hip.rotationPointY;
        float z = joint.rotationPointZ - hip.rotationPointZ;
        joint.rotationPointY = hip.rotationPointY + y * cos - z * sin;
        joint.rotationPointZ = hip.rotationPointZ + y * sin + z * cos;
        joint.rotateAngleX += angle;
      }
    }
  }

  // MF2 marks only a confirmed bite on the client. Ordinary grazing uses the vanilla pose.
  private void feed(EntityHorse horse, float partial) {
    NBTTagCompound data = horse.getEntityData();
    if (!data.hasKey("MF2TroughTick") || horse.riddenByEntity != null || horse.isRearing()) return;
    float time = horse.ticksExisted - data.getInteger("MF2TroughTick") + partial;
    if (time < 0 || time >= 62) return;

    // ModelHorse has already folded the neck down to grass level. Replace that
    // contribution while keeping vanilla's interpolation on entering and leaving.
    float grass = horse.getGrassEatingAmount(partial);
    float pose = Math.max(grass, MathHelper.clamp_float(Math.min(time / 7F, (51F - time) / 8F), 0F, 1F));
    float chew = .5F - .5F * MathHelper.cos(time * .82F);
    float small = (1F - horse.getHorseSize()) * 2F;
    float dip = 1F - data.getFloat("MF2TroughFill");
    float pitch = 1.42F - .18F * small + .12F * dip + .055F * chew;
    float height = 5.65F + .7F * small + 1.05F * dip + .34F * chew;
    float x = head.rotateAngleX + (pitch - 2.18166F) * grass;
    float y = head.rotationPointY + (height - 11F) * grass;
    // The feeding cue and vanilla metadata may arrive on different ticks.
    if (pose > grass) {
      float blend = (pose - grass) / (1F - grass);
      x += (pitch - x) * blend;
      y += (height - y) * blend;
    }
    float yaw = head.rotateAngleY * (1F - pose);
    for (ModelRenderer part : headParts) {
      part.rotateAngleX = x;
      part.rotationPointY = y;
      part.rotationPointZ = -10F - (1F + small) * pose;
      part.rotateAngleY = yaw;
    }
    jaw.rotateAngleX += .22F * chew * pose;
    jaw.rotationPointZ += .6F * chew * pose;
    muzzle.rotateAngleX -= .055F * chew * pose;
  }
}
