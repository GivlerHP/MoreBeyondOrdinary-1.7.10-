package ru.givler.mbo;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLInterModComms;
import cpw.mods.fml.common.event.FMLMissingMappingsEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import net.minecraftforge.common.MinecraftForge;
import ru.givler.mbo.command.CommandEffectExtended;
import ru.givler.mbo.command.CommandGameModeExtended;
import ru.givler.mbo.command.CommandSpeed;
import ru.givler.mbo.command.CommandTick;
import ru.givler.mbo.command.SpeedEventHandler;
import ru.givler.mbo.command.TickRateEvents;
import ru.givler.mbo.config.MobSpawnConfig;
import ru.givler.mbo.handler.UndeadEvents;
import ru.givler.mbo.handler.EffectArrowEvents;
import ru.givler.mbo.integration.caveabyss.FaunaCaveAbyss;
import ru.givler.mbo.config.GameplayConfig;
import ru.givler.mbo.config.IntegrationConfig;
import ru.givler.mbo.config.LockSecurityConfig;
import ru.givler.mbo.config.TooltipFrameConfig;
import ru.givler.mbo.core.TickRateHooks;
import ru.givler.mbo.gui.MboGuiHandler;
import ru.givler.mbo.handler.FaunaEvents;
import ru.givler.mbo.handler.SkeletonCombatEvents;
import ru.givler.mbo.entity.ai.ZombieMoveHelper;
import ru.givler.mbo.handler.FaunaAquaticSpawner;
import ru.givler.mbo.integration.minefantasy2.FaunaMineFantasy;
import ru.givler.mbo.integration.biomesoplenty.FaunaBiomesOPlenty;
import ru.givler.mbo.integration.bukkit.BukkitSpectatorCommandBridge;
import ru.givler.mbo.integration.bukkit.BukkitSpeedCommandBridge;
import ru.givler.mbo.proxy.CommonProxy;
import ru.givler.mbo.registry.EntityMobRegistry;
import ru.givler.mbo.registry.MagicEntityRegistry;
import ru.givler.mbo.registry.VanillaBlockReplacer;

@Mod(
    modid = MoreBeyondOrdinary.MODID,
    name = MoreBeyondOrdinary.MODNAME,
    version = MoreBeyondOrdinary.VERSION,
    dependencies = MoreBeyondOrdinary.DEPENDENCIES)
public class MoreBeyondOrdinary {

  @SidedProxy(
      clientSide = "ru.givler.mbo.proxy.ClientProxy",
      serverSide = "ru.givler.mbo.proxy.CommonProxy")
  public static CommonProxy proxy;

  public static final String MODID = "mbo";
  public static final String MODNAME = "MoreBeyondOrdinary";
  public static final String VERSION = "@VERSION@";
  public static final String DEPENDENCIES =
      "required-after:geckolib3;required-after:Baubles;"
          + "after:angelica;after:Thaumcraft;after:BiomesOPlenty;after:minefantasy2;after:customnpcs;after:NotEnoughItems;"
          + "before:Growthcraft;before:Growthcraft|Apples";

  @Mod.Instance(value = MoreBeyondOrdinary.MODID)
  public static MoreBeyondOrdinary instance;

  @Mod.EventHandler
  public void preLoad(FMLPreInitializationEvent event) {
    FMLCommonHandler.instance().bus().register(new TickRateEvents());
    FMLInterModComms.sendMessage(
        "Waila",
        "register",
        "ru.givler.mbo.integration.waila.ModelCollisionWailaProvider.register");
    VanillaBlockReplacer.separateWoodenLocalizationKeys();
    VanillaBlockReplacer.replaceTrapdoor();
    proxy.preInit(event);
    proxy.initPackets();
    ru.givler.mbo.cutscene.Cutscenes.init(event.getModConfigurationDirectory());
    ru.givler.mbo.core.WorldEntryStaging.install();
    if (event.getSide().isServer())
      ru.givler.mbo.integration.bukkit.WorldGuardEntry.load(event.getModConfigurationDirectory());
    MinecraftForge.EVENT_BUS.register(new ru.givler.mbo.entity.monster.EntityMBODrowned.Events());
    EntityMobRegistry.registerEntities();
    MinecraftForge.EVENT_BUS.register(new FaunaEvents());
    MinecraftForge.EVENT_BUS.register(new ru.givler.mbo.entity.fauna.Breeds());
    MinecraftForge.EVENT_BUS.register(new ru.givler.mbo.entity.fauna.LayEgg.Events());
    ru.givler.mbo.network.packet.PacketWardrobe.Events wardrobeEvents = new ru.givler.mbo.network.packet.PacketWardrobe.Events();
    MinecraftForge.EVENT_BUS.register(wardrobeEvents);
    FMLCommonHandler.instance().bus().register(wardrobeEvents);
    MinecraftForge.EVENT_BUS.register(new ru.givler.mbo.data.world.QuarterCubeData.Events());
    MinecraftForge.EVENT_BUS.register(new SkeletonCombatEvents());
    MinecraftForge.EVENT_BUS.register(new ZombieMoveHelper.Events());
    MinecraftForge.EVENT_BUS.register(new UndeadEvents());
    MinecraftForge.EVENT_BUS.register(new EffectArrowEvents());
    MagicEntityRegistry.registerEntities();
    cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(
        ru.givler.mbo.entity.EntityHangingAnchor.class, "HangingAnchor",
        ru.givler.mbo.registry.ModEntityIds.next(), instance, 64, 1, false);
    cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(
        ru.givler.mbo.entity.monster.EntityDrownedSpear.class, "DrownedSpear",
        ru.givler.mbo.registry.ModEntityIds.next(), instance, 64, 1, true);
    FMLCommonHandler.instance().bus().register(new ru.givler.mbo.handler.HangingEvents());
    IntegrationConfig.load(event.getModConfigurationDirectory());
    GameplayConfig.load(event.getModConfigurationDirectory());
    ru.givler.mbo.config.ParticleConfig.load(event.getModConfigurationDirectory());
    MobSpawnConfig.load(event.getModConfigurationDirectory());
    FaunaCaveAbyss.init();
    FMLCommonHandler.instance().bus().register(new FaunaAquaticSpawner());
    TooltipFrameConfig.load(event.getModConfigurationDirectory());
    ru.givler.mbo.config.HudConfig.load(event.getModConfigurationDirectory());
    LockSecurityConfig.load(event.getModConfigurationDirectory());
    ru.givler.mbo.config.WorkbenchConfig.load(event.getModConfigurationDirectory());
  }

  @Mod.EventHandler
  public void init(FMLInitializationEvent event) {
    proxy.init(event);
    VanillaBlockReplacer.restrictTrapdoorRecipeToOak();
    NetworkRegistry.INSTANCE.registerGuiHandler(this, new MboGuiHandler());
  }

  @Mod.EventHandler
  public void recipesReady(cpw.mods.fml.common.event.FMLLoadCompleteEvent event) {
    ru.givler.mbo.recipes.EggRecipes.install();
  }

  @Mod.EventHandler
  public void postInit(FMLPostInitializationEvent event) {
    proxy.postInit(event);
    FaunaBiomesOPlenty.init();
    FaunaMineFantasy.init();
    EntityMobRegistry.registerConfiguredSpawns();
  }

  @Mod.EventHandler
  public void serverStarting(FMLServerStartingEvent event) {
    TickRateHooks.setServerRate(20);
    event.registerServerCommand(new CommandTick());
    event.registerServerCommand(new ru.givler.mbo.cutscene.Cutscenes());
    // Registering commands with vanilla names replaces their command-map entries.
    // Both implementations delegate all unchanged syntax to the vanilla commands.
    event.registerServerCommand(new CommandEffectExtended());
    event.registerServerCommand(new CommandGameModeExtended());
    event.registerServerCommand(new CommandSpeed());
    FMLCommonHandler.instance().bus().register(new SpeedEventHandler());
  }

  @Mod.EventHandler
  public void serverStarted(FMLServerStartedEvent event) {
    BukkitSpectatorCommandBridge.install();
    BukkitSpeedCommandBridge.install();
  }

  @Mod.EventHandler
  public void serverStopped(FMLServerStoppedEvent event) {
    ru.givler.mbo.cutscene.Cutscenes.reset();
    TickRateHooks.setServerRate(20);
  }

  @Mod.EventHandler
  public void missingMappings(FMLMissingMappingsEvent event) {
    ru.givler.mbo.registry.LegacyRegistryNames.remap(event);
  }
}
