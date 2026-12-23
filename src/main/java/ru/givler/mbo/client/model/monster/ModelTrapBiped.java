package ru.givler.mbo.client.model.monster;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import ru.givler.mbo.client.model.TrapPoseModel;
import ru.givler.mbo.integration.minefantasy2.FaunaMineFantasy;

/** Biped for the decoy and standard armour layers. Copy the final pose after the base pass. */
public final class ModelTrapBiped extends ModelBiped implements TrapPoseModel {
  private final ModelBiped wearer;

  public ModelTrapBiped(float size, ModelBiped wearer) {
    super(size);
    this.wearer = wearer;
  }

  @Override
  public void setRotationAngles(
      float walk, float amount, float age, float yaw, float pitch, float scale, Entity entity) {
    super.setRotationAngles(walk, amount, age, yaw, pitch, scale, entity);
    if (wearer == null) {
      struggle(this, entity, age);
    } else if (FaunaMineFantasy.trappedPaw(entity) != 0) {
      angles(bipedRightLeg, wearer.bipedRightLeg);
      angles(bipedLeftLeg, wearer.bipedLeftLeg);
      angles(bipedRightArm, wearer.bipedRightArm);
      angles(bipedLeftArm, wearer.bipedLeftArm);
    }
  }

  private static void angles(ModelRenderer layer, ModelRenderer part) {
    layer.rotateAngleX = part.rotateAngleX;
    layer.rotateAngleY = part.rotateAngleY;
    layer.rotateAngleZ = part.rotateAngleZ;
  }

  public static void struggle(ModelBiped model, Entity entity, float age) {
    int paw = FaunaMineFantasy.trappedPaw(entity);
    if (paw == 0) return;
    float pull = FaunaMineFantasy.struggle(entity, age - entity.ticksExisted);
    // Brace with the free foot, leaving the other shin vertical through the pull.
    model.bipedRightLeg.rotateAngleX = paw == 1 ? 0 : -.46F * pull;
    model.bipedLeftLeg.rotateAngleX = paw == 2 ? 0 : -.46F * pull;
    model.bipedRightArm.rotateAngleZ += .54F * pull;
    model.bipedLeftArm.rotateAngleZ -= .54F * pull;
    model.bipedRightArm.rotateAngleX -= (paw == 1 ? .58F : .18F) * pull;
    model.bipedLeftArm.rotateAngleX -= (paw == 2 ? .58F : .18F) * pull;
  }
}
