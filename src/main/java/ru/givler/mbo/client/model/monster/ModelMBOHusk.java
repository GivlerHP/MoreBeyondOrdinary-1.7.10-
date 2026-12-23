package ru.givler.mbo.client.model.monster;

import net.minecraft.client.model.ModelRenderer;
import ru.givler.mbo.client.model.TrapPoseModel;
import net.minecraft.client.model.ModelZombie;
import net.minecraft.entity.Entity;

/** Excalibur husk atlas uses mirrored base limbs; the lower left-limb regions are transparent. */
public final class ModelMBOHusk extends ModelZombie implements TrapPoseModel {
  public ModelMBOHusk() {
    super(0F, false);
    bipedBody.addChild(grown(16, 32, -4, 0, -2, 8, 12, 4, .25F));
    bipedRightArm.addChild(grown(40, 32, -3, -2, -2, 4, 12, 4, .25F));
    bipedLeftArm.addChild(grown(48, 48, -1, -2, -2, 4, 12, 4, .25F));
    bipedRightLeg.addChild(grown(0, 32, -2, 0, -2, 4, 12, 4, .25F));
    bipedLeftLeg.addChild(grown(0, 48, -2, 0, -2, 4, 12, 4, .25F));
  }

  @Override
  public void setRotationAngles(
      float walk, float amount, float age, float yaw, float pitch, float scale, Entity entity) {
    super.setRotationAngles(walk, amount, age, yaw, pitch, scale, entity);
    ModelTrapBiped.struggle(this, entity, age);
  }

  private ModelRenderer grown(
      int u, int v, float x, float y, float z, int w, int h, int d, float grow) {
    ModelRenderer part = new ModelRenderer(this, u, v);
    part.addBox(x, y, z, w, h, d, grow);
    return part;
  }
}
