package ru.givler.mbo.config;

import java.io.File;
import net.minecraftforge.common.config.Configuration;

/** Client-only preferences shared by the sections of client.cfg. */
public final class ClientSettingsConfig {
  private ClientSettingsConfig() {}

  public static void load(File configDirectory) {
    Configuration config = new Configuration(new File(configDirectory, "MoreBeyondOrdinary/client.cfg"));
    try {
      config.load();
      CutsceneConfig.loadClient(config);
      PlayerPingConfig.load(config);
    } catch (RuntimeException exception) {
      System.err.println("[MBO] Failed to load client settings: " + exception.getMessage());
    } finally {
      if (config.hasChanged()) config.save();
    }
  }
}
