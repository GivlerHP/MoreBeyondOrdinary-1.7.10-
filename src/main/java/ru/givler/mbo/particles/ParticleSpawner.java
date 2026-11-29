package ru.givler.mbo.particles;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Creates particles and submits them to the client effect renderer. */
public final class ParticleSpawner {
  private ParticleSpawner() {}

  public static void spawnParticle(
      EnumParticleType type,
      World world,
      double x,
      double y,
      double z,
      double motionX,
      double motionY,
      double motionZ) {
    spawnParticle(type, world, x, y, z, motionX, motionY, motionZ,
        ParticleSettings.defaults(type));
  }

  public static void spawnParticle(
      EnumParticleType type, World world, double x, double y, double z,
      double motionX, double motionY, double motionZ, ParticleSettings settings) {
    String vanilla = type.getVanillaName();
    if (vanilla != null) {
      world.spawnParticle(vanilla, x, y, z, motionX, motionY, motionZ);
      return;
    }
    EntityFX particle = create(type, world, x, y, z, motionX, motionY, motionZ, settings);
    if (particle != null) Minecraft.getMinecraft().effectRenderer.addEffect(particle);
  }

  private static EntityFX create(
      EnumParticleType type, World world, double x, double y, double z,
      double motionX, double motionY, double motionZ, ParticleSettings settings) {
    switch (type) {
      case SACRED:
        ParticleWhiteMagic sacred = new ParticleWhiteMagic(world, x, y, z, motionX, motionY,
            motionZ, settings.red, settings.green, settings.blue);
        sacred.setBaseSpellTextureIndex(145);
        return sacred;
      case DARK_MAGIC:
        ParticleDarkMagic dark = new ParticleDarkMagic(world, x, y, z, motionX, motionY,
            motionZ, settings.red, settings.green, settings.blue);
        dark.setBaseSpellTextureIndex(162);
        return dark;
      case ICE:
        return atlas(world, x, y, z, motionX, motionY, motionZ, settings, "ice_particles.png", 4, 4, false);
      case SNOW:
        return atlas(world, x, y, z, motionX, motionY, motionZ, settings, "snow_particles.png", 4, 4, false);
      case BLIZZARD:
        return new ParticleBlizzard(world, x, y, z, settings);
      case SPARK:
        return atlas(world, x, y, z, motionX, motionY, motionZ, settings, "lightning_particles.png", 4, 8, true);
      case SPARKLE:
        return new ParticleSparkle(
            world, x, y, z, motionX, motionY, motionZ, settings);
      case COPPER_WAX_ON:
      case COPPER_WAX_OFF:
      case COPPER_SCRAPE:
        float red = type == EnumParticleType.COPPER_SCRAPE ? 0.47F : 1.0F;
        float green = type == EnumParticleType.COPPER_WAX_ON ? 0.64F
                : type == EnumParticleType.COPPER_SCRAPE ? 0.85F : 1.0F;
        float blue = type == EnumParticleType.COPPER_WAX_ON ? 0.17F
                : type == EnumParticleType.COPPER_SCRAPE ? 0.76F : 1.0F;
        return new ParticleSparkle(world, x, y, z, motionX, motionY, motionZ,
                30 + world.rand.nextInt(26), red, green, blue);
      case DUST:
        return new ParticleSpell(world, x, y, z, motionX, motionY, motionZ, settings, 7);
      case MAGIC_FIRE:
        return new ParticleSpell(world, x, y, z, motionX, motionY, motionZ, settings, 48);
      case LEAF:
        return atlas(world, x, y, z, motionX, motionY, motionZ, settings, "leaf_particles.png", 4, 4, false);
      case PATH:
        return new ParticlePath(world, x, y, z, motionX, motionY, motionZ, settings);
      default: return null;
    }
  }

  private static EntityFX atlas(World world, double x, double y, double z,
      double motionX, double motionY, double motionZ, ParticleSettings settings,
      String texture, int columns, int rows, boolean animated) {
    return new ParticleTextured(world, x, y, z, motionX, motionY, motionZ,
        settings, texture, columns, rows, animated);
  }

  public static void spawnSparkle(
      World world,
      double x,
      double y,
      double z,
      double motionX,
      double motionY,
      double motionZ,
      int maxAge,
      float red,
      float green,
      float blue) {
    Minecraft.getMinecraft().effectRenderer.addEffect(
        new ParticleSparkle(
            world, x, y, z, motionX, motionY, motionZ, maxAge, red, green, blue));
  }

  public static void spawnCampfireParticles(World world, int x, int y, int z, ItemStack[] food) {
    if (world.rand.nextFloat() < .11F) {
      int count = 2 + world.rand.nextInt(2);
      for (int i = 0; i < count; i++)
        Minecraft.getMinecraft().effectRenderer.addEffect(new ParticleCampfireSmoke(world, x, y, z));
    }
    double[][] smoke = {{.78125,.51,.1875},{.78125,.51,.78125},
        {.21875,.51,.8125},{.1875,.51,.21875}};
    for (int i = 0; i < 4; i++) if (food[i] != null && world.rand.nextFloat() < .2F)
      world.spawnParticle("smoke", x + smoke[i][0], y + smoke[i][1], z + smoke[i][2],
          0, .0005, 0);
  }

  public static void spawnTornadoParticle(World world, double centreX, double y, double centreZ,
      double velocityX, double velocityZ, double radius, Block block,
      int metadata) {
    Minecraft.getMinecraft().effectRenderer.addEffect(new ParticleTornado(world, 48,
        centreX, centreZ, radius, y, velocityX, velocityZ, block, metadata));
  }
}
