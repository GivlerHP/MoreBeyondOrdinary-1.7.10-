package ru.givler.mbo.integration.weather;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

/** Classifies local climate independently of the current intensity of rain or snow. */
public enum WeatherClimate {
  RAIN, SNOW, DRY, NONE;

  public interface Provider {
    WeatherClimate at(World world, BiomeGenBase biome, int x, int y, int z);

    /** Changes when cached climate-dependent geometry needs to be rebuilt. */
    default int revision(World world) { return 0; }
  }

  private static final Provider VANILLA = (world, biome, x, y, z) -> {
    if (biome.getEnableSnow() || biome.getFloatTemperature(x, y, z) < 0.15F) return SNOW;
    return biome.canSpawnLightningBolt() ? RAIN : DRY;
  };
  private static volatile Provider provider = VANILLA;

  public static void install(Provider integration) {
    provider = java.util.Objects.requireNonNull(integration);
  }

  public static WeatherClimate at(World world, int x, int y, int z) {
    return provider.at(world, world.getBiomeGenForCoords(x, z), x, y, z);
  }

  public static int revision(World world) { return provider.revision(world); }
}
