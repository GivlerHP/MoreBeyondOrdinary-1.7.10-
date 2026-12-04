package ru.givler.mbo.client.render;

import java.lang.reflect.Method;
import net.minecraft.init.Blocks;

/**
 * Virtual waterlogged water is tessellated inside its host block, so shader packs
 * would otherwise receive the host's mc_Entity id (plant, glass, slab...). Angelica's
 * material override tags those vertices as water so the pack's water shading applies.
 */
final class ShaderWaterMaterial {
  private static final Method SET, RESET;

  static {
    Method set = null, reset = null;
    try {
      Class<?> iris = Class.forName("net.coderbot.iris.Iris");
      set = iris.getMethod("setShaderMaterialOverride", net.minecraft.block.Block.class, int.class);
      reset = iris.getMethod("resetShaderMaterialOverride");
    } catch (ReflectiveOperationException | LinkageError ignored) { }
    SET = set;
    RESET = reset;
  }

  private ShaderWaterMaterial() { }

  static boolean begin() {
    if (SET == null) return false;
    try {
      SET.invoke(null, Blocks.water, 0);
      return true;
    } catch (ReflectiveOperationException error) {
      return false;
    }
  }

  static void end(boolean active) {
    if (!active) return;
    try {
      RESET.invoke(null);
    } catch (ReflectiveOperationException ignored) { }
  }
}
