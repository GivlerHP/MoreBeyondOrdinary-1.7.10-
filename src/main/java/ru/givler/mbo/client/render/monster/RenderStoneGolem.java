package ru.givler.mbo.client.render.monster;

import cpw.mods.fml.client.registry.RenderingRegistry;
import ru.givler.mbo.client.model.monster.ModelStoneGolem;
import net.minecraft.client.renderer.entity.RenderIronGolem;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import ru.givler.mbo.MoreBeyondOrdinary;
import ru.givler.mbo.entity.monster.EntityStoneGolem;

public class RenderStoneGolem extends RenderIronGolem {
  private static final ResourceLocation texture =
      new ResourceLocation(MoreBeyondOrdinary.MODID + ":" + "textures/entity/stone_golem.png");

  public RenderStoneGolem() {
    super();
    this.mainModel = new ModelStoneGolem();
  }

  @Override
  protected ResourceLocation getEntityTexture(Entity entity) {
    return texture;
  }

  public static void register() {
    RenderingRegistry.registerEntityRenderingHandler(
        EntityStoneGolem.class, new RenderStoneGolem());
  }
}
