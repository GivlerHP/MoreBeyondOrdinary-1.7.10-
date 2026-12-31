package ru.givler.mbo.client.render.fauna;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;
import ru.givler.mbo.client.model.fauna.ModelMBOPolarBear;
import ru.givler.mbo.entity.fauna.EntityMBOPolarBear;

public final class RenderMBOPolarBear extends RenderLiving {
  private final ModelMBOPolarBear adult = new ModelMBOPolarBear(false),
      cub = new ModelMBOPolarBear(true),
      forestCub = new ModelMBOPolarBear(true,true);

  public RenderMBOPolarBear() {
    super(new ModelMBOPolarBear(false), .7F);
  }

  @Override
  public void doRender(
      EntityLiving entity, double x, double y, double z, float yaw, float partial) {
    mainModel = !entity.isChild() ? adult : entity.getClass()==EntityMBOPolarBear.class ? cub : forestCub;
    super.doRender(entity, x, y, z, yaw, partial);
  }

  @Override
  protected ResourceLocation getEntityTexture(Entity entity) {
    if (entity instanceof ru.givler.mbo.entity.fauna.EntityMBOBrownBear)
      return BreedRenderers.skin("polarbear3");
    if (entity instanceof ru.givler.mbo.entity.fauna.EntityMBOBlackBear)
      return BreedRenderers.skin("polarbear2");
    return new ResourceLocation(
        "mbo",
        "textures/entity/bear/polarbear"
            + (((EntityMBOPolarBear) entity).isChild() ? "_baby" : "")
            + ".png");
  }
}
