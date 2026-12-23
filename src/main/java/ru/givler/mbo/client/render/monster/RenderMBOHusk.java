package ru.givler.mbo.client.render.monster;

import ru.givler.mbo.client.model.monster.ModelTrapBiped;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import ru.givler.mbo.client.model.monster.ModelMBOHusk;

public final class RenderMBOHusk extends RenderBiped {
  private static final ResourceLocation TEXTURE =
      new ResourceLocation("mbo:textures/entity/zombie/husk.png");

  public RenderMBOHusk() {
    super(new ModelMBOHusk(), .5F);
    field_82423_g = new ModelTrapBiped(1F, modelBipedMain);
    field_82425_h = new ModelTrapBiped(.5F, modelBipedMain);
  }

  @Override
  protected ResourceLocation getEntityTexture(Entity entity) {
    return TEXTURE;
  }
}
