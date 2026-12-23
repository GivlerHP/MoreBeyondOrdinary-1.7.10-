package ru.givler.mbo.client.model.monster;

import net.minecraft.client.model.ModelIronGolem;
import net.minecraft.entity.Entity;
import ru.givler.mbo.client.model.TrapPoseModel;
import ru.givler.mbo.integration.minefantasy2.FaunaMineFantasy;

public final class ModelStoneGolem extends ModelIronGolem implements TrapPoseModel {
  @Override
  public void setRotationAngles(
      float walk, float amount, float age, float yaw, float pitch, float scale, Entity entity) {
    super.setRotationAngles(walk, amount, age, yaw, pitch, scale, entity);
    int paw = FaunaMineFantasy.trappedPaw(entity);
    if (paw == 0) return;
    float pull = FaunaMineFantasy.struggle(entity, age - entity.ticksExisted);
    ironGolemRightLeg.rotateAngleX = paw == 1 ? 0 : .36F * pull;
    ironGolemLeftLeg.rotateAngleX = paw == 2 ? 0 : .36F * pull;
    ironGolemRightArm.rotateAngleX -= (paw == 1 ? 1.2F : .65F) * pull;
    ironGolemLeftArm.rotateAngleX -= (paw == 2 ? 1.2F : .65F) * pull;
  }
}
