package ru.givler.mbo.client.model.fauna;

import cpw.mods.fml.relauncher.ReflectionHelper;
import net.minecraft.client.model.ModelHorse;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import ru.givler.mbo.client.model.TrapPoseModel;
import ru.givler.mbo.integration.minefantasy2.FaunaMineFantasy;

/** Keep vanilla tack and horse variants. Resolve private joints only when constructing the model. */
public final class ModelMBOHorse extends ModelHorse implements TrapPoseModel {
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
    if (paw == 0) return;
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
}
