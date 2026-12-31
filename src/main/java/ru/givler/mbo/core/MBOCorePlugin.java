package ru.givler.mbo.core;

import cpw.mods.fml.relauncher.IFMLLoadingPlugin;
import java.util.Map;

@IFMLLoadingPlugin.Name("MBOCore")
@IFMLLoadingPlugin.MCVersion("1.7.10")
@IFMLLoadingPlugin.TransformerExclusions({"ru.givler.mbo.core", "ru.givler.mbo.integration.thaumcraft.core", "ru.givler.mbo.integration.angelica.core", "ru.givler.mbo.integration.nei.core"})
public class MBOCorePlugin implements IFMLLoadingPlugin {
  public String[] getASMTransformerClass() {
    return new String[] {
      "ru.givler.mbo.core.WorldLoadingTransformer",
      "ru.givler.mbo.core.WorldEntryTransformer",
      "ru.givler.mbo.core.TextureInterpolationTransformer",
      "ru.givler.mbo.core.TileRgbUpdateTransformer",
      "ru.givler.mbo.integration.angelica.core.AngelicaPackSettingsTransformer",
      "ru.givler.mbo.integration.angelica.core.AngelicaGuiScaleTransformer",
      "ru.givler.mbo.integration.angelica.core.AngelicaSkyTransformer",
      "ru.givler.mbo.integration.angelica.core.AngelicaColorStateTransformer",
      "ru.givler.mbo.integration.angelica.core.AngelicaShaderCompatTransformer",
      "ru.givler.mbo.core.FaunaBreedTransformer",
      "ru.givler.mbo.core.RandomMobTextureTransformer",
      "ru.givler.mbo.integration.angelica.core.AngelicaCtmTransformer",
      "ru.givler.mbo.integration.angelica.core.AngelicaRenderTransformer",
      "ru.givler.mbo.integration.angelica.core.AngelicaSpectatorTransformer",
      "ru.givler.mbo.integration.angelica.core.AngelicaTileEntityTransformer",
      "ru.givler.mbo.integration.angelica.core.AngelicaWaterloggingTransformer",
      "ru.givler.mbo.core.NaturalTextureTransformer",
      "ru.givler.mbo.core.KeyBindingListTransformer",
      "ru.givler.mbo.core.DebugOverlayTransformer",
      "ru.givler.mbo.core.BiomeNameTransformer",
      "ru.givler.mbo.core.TickRateTransformer",
      "ru.givler.mbo.core.DecorSleepTransformer",
      "ru.givler.mbo.core.DecorSleepRenderTransformer",
      "ru.givler.mbo.core.DecorParticleTransformer",
      "ru.givler.mbo.core.ParticleTransformer",
      "ru.givler.mbo.core.PossessionTransformer",
      "ru.givler.mbo.core.BlockButtonTransformer",
      "ru.givler.mbo.core.BoatCreativeTransformer",
      "ru.givler.mbo.core.CreativeTabOrderTransformer",
      "ru.givler.mbo.core.BoatRiderRenderTransformer",
      "ru.givler.mbo.core.PortableCarryTransformer",
      "ru.givler.mbo.core.TrapdoorPlacementTransformer",
      "ru.givler.mbo.core.LadderTransformer",
      "ru.givler.mbo.core.RailTransformer",
      "ru.givler.mbo.core.CauldronTransformer",
      "ru.givler.mbo.core.PistonTransformer",
      "ru.givler.mbo.core.FenceConnectionTransformer",
      "ru.givler.mbo.core.PaneTransformer",
      "ru.givler.mbo.core.LootingPotionTransformer",
      "ru.givler.mbo.core.DungeonAreaRenderTransformer",
      "ru.givler.mbo.core.SmoothOpeningTransformer",
      "ru.givler.mbo.core.TessellatorEmptyBufferTransformer",
      "ru.givler.mbo.core.ItemSpriteOutlineTransformer",
      "ru.givler.mbo.core.ColoredLightTransformer",
      "ru.givler.mbo.core.ColoredEntityLightTransformer",
      "ru.givler.mbo.core.ColoredDynamicLightTransformer",
      "ru.givler.mbo.core.ColoredLightShaderTransformer",
      "ru.givler.mbo.integration.thaumcraft.core.ThaumcraftFontTransformer",
      "ru.givler.mbo.integration.thaumcraft.core.ThaumometerLensTransformer",
      "ru.givler.mbo.integration.thaumcraft.core.ResearchScrollTransformer",
      "ru.givler.mbo.core.MineTweakerScriptTransformer",
      "ru.givler.mbo.core.TooltipFrameTransformer",
      "ru.givler.mbo.core.ItemTooltipContextTransformer",
      "ru.givler.mbo.core.WeaponSettingsTransformer",
      "ru.givler.mbo.core.ArmorSkinTransformer",
      "ru.givler.mbo.core.DollPoseTransformer",
      "ru.givler.mbo.core.ItemSearchTransformer",
      "ru.givler.mbo.integration.nei.core.NeiTooltipFrameTransformer",
      "ru.givler.mbo.integration.nei.core.NeiRecipeTextColorTransformer",
      "ru.givler.mbo.core.PotionDurationFontTransformer",
      "ru.givler.mbo.core.PotionParticleTransformer",
      "ru.givler.mbo.core.AirRefillTransformer",
      "ru.givler.mbo.core.AirHudTransformer",
      "ru.givler.mbo.core.HangingInputTransformer",
      "ru.givler.mbo.core.ColoredBurningTransformer",
      "ru.givler.mbo.core.SpectatorCollisionTransformer",
      "ru.givler.mbo.core.SpectatorStaminaTransformer",
      "ru.givler.mbo.core.WaterloggingFlowTransformer",
      "ru.givler.mbo.core.WaterloggingNeighborTransformer",
      "ru.givler.mbo.core.ObserverTransformer",
      "ru.givler.mbo.core.WaterloggingEntityTransformer",
      "ru.givler.mbo.core.WaterloggingCameraTransformer",
      "ru.givler.mbo.core.WaterloggingMovementTransformer",
      "ru.givler.mbo.core.WaterloggingRenderTransformer",
      "ru.givler.mbo.core.WaterloggedPaneChunkTransformer",
      "ru.givler.mbo.core.PlatformClippingTransformer",
      "ru.givler.mbo.core.PlatformDecorCollisionTransformer",
      "ru.givler.mbo.core.PlatformPassengerBodyTransformer",
      "ru.givler.mbo.core.PlatformVisibilityTransformer",
      "ru.givler.mbo.core.WaterloggingLiquidHeightTransformer",
      "ru.givler.mbo.core.WaterloggingFarmlandTransformer",
      "ru.givler.mbo.core.GuiStatsTransformer",
      "ru.givler.mbo.core.PlayerPingTransformer",
      "ru.givler.mbo.core.SwimmingTransformer",
      "ru.givler.mbo.core.SkeletonCombatTransformer",
      "ru.givler.mbo.core.SkeletonPoseTransformer",
      "ru.givler.mbo.core.UndeadMechanicsTransformer"
    };
  }

  public String getModContainerClass() {
    return null;
  }

  public String getSetupClass() {
    return null;
  }

  public void injectData(Map<String, Object> data) {
    ru.givler.mbo.integration.angelica.core.AngelicaColorMixinExtension.install();
  }

  public String getAccessTransformerClass() {
    return null;
  }
}
