package ru.givler.mbo.proxy;

import ru.givler.mbo.api.content.MboBlocks;

import cpw.mods.fml.common.FMLCommonHandler;
import ru.givler.mbo.integration.biomesoplenty.BiomesOPlentyCompat;
import ru.givler.mbo.integration.minefantasy2.MineFantasyCompat;
import ru.givler.mbo.integration.thaumcraft.ThaumcraftCompat;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import ru.givler.mbo.dungeon.DungeonAreaLifecycleHandler;
import ru.givler.mbo.dungeon.DungeonAreaProtectionHandler;
import ru.givler.mbo.dungeon.DungeonTriggerEventHandler;
import ru.givler.mbo.dungeon.IllusoryWallHitHandler;
import ru.givler.mbo.editor.AreaEditorInteractionHandler;
import ru.givler.mbo.handler.*;
import ru.givler.mbo.handler.ColoredBurning;
import ru.givler.mbo.magic.MagicModule;
import ru.givler.mbo.magic.item.SpectralItemEvents;
import ru.givler.mbo.movingplatform.MovingPlatformTickHandler;
import ru.givler.mbo.tileentity.TileEntityPlatformStation;
import ru.givler.mbo.network.EditorNetworkTickHandler;
import ru.givler.mbo.network.PacketManager;
import ru.givler.mbo.particles.EnumParticleType;
import ru.givler.mbo.particles.ParticleSettings;
import ru.givler.mbo.recipes.registry.*;
import ru.givler.mbo.registry.*;
import ru.givler.mbo.registry.PotionArrayExpander;
import ru.givler.mbo.spectator.SpectatorEventHandler;
import ru.givler.mbo.swimming.SwimmingEvents;
import ru.givler.mbo.tileentity.ModelTileBase;
import ru.givler.mbo.tileentity.TileEntityArcanum;
import ru.givler.mbo.tileentity.TileEntityBarrel;
import ru.givler.mbo.tileentity.TileEntityCampfire;
import ru.givler.mbo.tileentity.TileEntityLockableChest;
import ru.givler.mbo.tileentity.TileEntityLockableDoor;
import ru.givler.mbo.tileentity.TileEntityLockableTrapdoor;
import ru.givler.mbo.tileentity.TileEntityLootContainer;
import ru.givler.mbo.tileentity.TileEntityMagicSnare;
import ru.givler.mbo.tileentity.TileEntityPetrifiedStatue;
import ru.givler.mbo.tileentity.TileEntityTemporaryMagicBlock;
import ru.givler.mbo.waterlogging.WaterloggingEventHandler;

public class CommonProxy {
  public final ru.givler.mbo.magic.morph.CreatureForms creatureForms =
      new ru.givler.mbo.magic.morph.CreatureForms();

  public void openCreatureForms() {}
  public void creatureForm(java.util.UUID owner, String form, boolean flying) {}
    public float camelForwardInput(EntityPlayer player) {
        return player.moveForward;
    }

    public boolean camelSprintInput(EntityPlayer player) {
        return player.isSprinting();
    }

  public void initPackets() {
    PacketManager.registerCommonPackets();
    PacketManager.registerClientPacketTypesForServer();
  }

  public void registerRenderers() {}

  public void registerPackets() {}

  public World getClientWorld() {
    return null;
  }

  public boolean hideOwnPotionParticles(EntityLivingBase entity) {
    return false;
  }

  public void recordColoredFire(Entity entity, int color, int remaining) {}
  public void possessionState(ru.givler.mbo.network.packet.PacketPossessionState state) {}
  public boolean possessionTurn(Entity entity,float x,float y) { return false; }
  public net.minecraft.entity.player.EntityPlayer possessionListener(net.minecraft.entity.player.EntityPlayer player){return player;}
  public EntityLivingBase possessionView(net.minecraft.entity.player.EntityPlayer player){return player;}

  public void openAdminFireColorGui(ItemStack stack) {}

  public void preInit(FMLPreInitializationEvent event) {
    // Content: every registry creates objects directly into the api.content holders.
    PotionArrayExpander.expand(256);
    VanillaBlockReplacer.tuneWaterOpacity();
    PotionRegistry.register();
    EnchantmentRegistry.register();
    BlockRegistry.register();
    ItemRegistry.register();
    ArmorRegistry.register();
    FoodRegistry.register();
    DrinkRegistry.register();
    MagicItemRegistry.register();
    DecorBlockRegistry.register();
    BoatRegistry.register();
    BannerRegistry.register();
    StonecutterRegistry.register();
    MagicModule.preInit(event);
    FMLCommonHandler.instance().bus().register(ru.givler.mbo.mirror.SilverMirrorStreaming.INSTANCE);
    net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(ru.givler.mbo.mirror.SilverMirrorStreaming.INSTANCE);
    ThaumcraftCompat.preInit(event);
    BiomesOPlentyCompat.preInit();
    // After all registries: decor models are also created in BlockRegistry (description workbench).
    DecorBlockRegistry.registerModels();
    cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(creatureForms);
    MinecraftForge.EVENT_BUS.register(new PotionEvents());
    MinecraftForge.EVENT_BUS.register(new RabbitEvents());
    MinecraftForge.EVENT_BUS.register(new BeltEvents());
    ru.givler.mbo.handler.LanternBeltVisualSync lanternVisualSync = new ru.givler.mbo.handler.LanternBeltVisualSync();
    MinecraftForge.EVENT_BUS.register(lanternVisualSync);
    FMLCommonHandler.instance().bus().register(lanternVisualSync);
    FMLCommonHandler.instance().bus().register(new BeltEvents());
    MinecraftForge.EVENT_BUS.register(new RingEvents());
    MinecraftForge.EVENT_BUS.register(new SpectralItemEvents());
    MinecraftForge.EVENT_BUS.register(new EnchantmentEvents());
    MinecraftForge.EVENT_BUS.register(new GoldenAppleEvents());
    MinecraftForge.EVENT_BUS.register(new ru.givler.mbo.magic.handler.SoulbindingEvents());
    FMLCommonHandler.instance().bus().register(new RingEvents());
    SpectatorEventHandler spectatorHandler = new SpectatorEventHandler();
    MinecraftForge.EVENT_BUS.register(spectatorHandler);
    FMLCommonHandler.instance().bus().register(spectatorHandler);
    FMLCommonHandler.instance().bus().register(new SwimmingEvents());
    FMLCommonHandler.instance().bus().register(new ru.givler.mbo.handler.DecorSleepEvents());
    FMLCommonHandler.instance().bus().register(new MovingPlatformTickHandler());
    FMLCommonHandler.instance().bus().register(new EditorNetworkTickHandler());
    MinecraftForge.EVENT_BUS.register(new AreaEditorInteractionHandler());
    MinecraftForge.EVENT_BUS.register(new DungeonAreaProtectionHandler());
    MinecraftForge.EVENT_BUS.register(new IllusoryWallHitHandler());
    MinecraftForge.EVENT_BUS.register(new ColoredBurning());
    MinecraftForge.EVENT_BUS.register(new DaylightDetectorEvents());
    MinecraftForge.EVENT_BUS.register(new ru.givler.mbo.handler.LogStrippingEvents());
    BlockConnectionEvents blockConnectionEvents = new BlockConnectionEvents();
    MinecraftForge.EVENT_BUS.register(blockConnectionEvents);
    FMLCommonHandler.instance().bus().register(blockConnectionEvents);
    TrapdoorLatchEvents trapdoorLatchEvents = new TrapdoorLatchEvents();
    MinecraftForge.EVENT_BUS.register(trapdoorLatchEvents);
    FMLCommonHandler.instance().bus().register(trapdoorLatchEvents);
    MinecraftForge.EVENT_BUS.register(new DungeonTriggerEventHandler());
    FMLCommonHandler.instance().bus().register(new DungeonAreaLifecycleHandler());
    WaterloggingEventHandler waterloggingHandler = new WaterloggingEventHandler();
    MinecraftForge.EVENT_BUS.register(waterloggingHandler);
    FMLCommonHandler.instance().bus().register(waterloggingHandler);
    ThaumcraftCompat.registerHandlers();
  }

  public void init(FMLInitializationEvent event) {
    ru.givler.mbo.integration.attackdelay.AttackDelayCombatIntegration.register();
    CreativeTabRegistry.init(event);
    BiomesOPlentyCompat.init();
    MineFantasyCompat.init();
    ThaumcraftCompat.init();
    GameRegistry.registerTileEntity(ModelTileBase.class, "ModelTileBase");
    GameRegistry.registerTileEntity(ru.givler.mbo.tileentity.TileEntityDescriptionWorkbench.class, "mbo_description_workbench");
    GameRegistry.registerTileEntity(
        ru.givler.mbo.tileentity.TileEntityModelCollision.class, "ModelCollisionPartTile");
    GameRegistry.registerTileEntity(TileEntityArcanum.class, "magic_furnace");
    GameRegistry.registerTileEntity(TileEntityLootContainer.class, "loot_container_tile");
    GameRegistry.registerTileEntity(TileEntityBarrel.class, "mbo_barrel");
    GameRegistry.registerTileEntity(TileEntityCampfire.class, "mbo_campfire");
    GameRegistry.registerTileEntity(ru.givler.mbo.tileentity.TileEntityShelf.class, "mbo:shelf");
    GameRegistry.registerTileEntity(ru.givler.mbo.tileentity.TileEntityBanner.class, "mbo_banner");
    GameRegistry.registerTileEntity(TileEntityLockableChest.class, "mbo_lockable_chest");
    GameRegistry.registerTileEntity(TileEntityLockableDoor.class, "mbo_lockable_door");
    GameRegistry.registerTileEntity(TileEntityLockableTrapdoor.class, "mbo_lockable_trapdoor");
    GameRegistry.registerTileEntity(TileEntityPlatformStation.class, "mbo_platform_station");
    GameRegistry.registerTileEntity(TileEntityMagicSnare.class, "mbo_magic_snare");
    GameRegistry.registerTileEntity(TileEntityPetrifiedStatue.class, "mbo_petrified_statue");
    GameRegistry.registerTileEntity(TileEntityTemporaryMagicBlock.class, "mbo_temporary_magic_block");

    BlockRegistry.registerCaveAbyssShapes();
    BlockRegistry.orderCreativeTabs();
    BlockRecipeRegistry.register();
    RoofRecipeRegistry.register();
    ItemRecipeRegistry.register();
    BoatRecipeRegistry.register();
    StonecutterRecipeRegistry.register();
    MineFantasyCompat.registerArcanumRecipes();
    GameRegistry.addSmelting(
        net.minecraft.init.Blocks.stone,
        new net.minecraft.item.ItemStack(MboBlocks.smoothStone),
        0.1F);
  }

  public void postInit(FMLPostInitializationEvent event) {
    MineFantasyCompat.postInit();
    ThaumcraftCompat.postInit();
  }

  public void spawnParticle(
      EnumParticleType type,
      World world,
      double x,
      double y,
      double z,
      double motionX,
      double motionY,
      double motionZ) {}

  public void spawnCampfireParticles(World world, int x, int y, int z, ItemStack[] food) {}

  public void spawnParticle(
      EnumParticleType type, World world, double x, double y, double z,
      double motionX, double motionY, double motionZ, ParticleSettings settings) {}

  public void spawnSparkle(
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
      float blue) {}

  public void playMovingSound(
      Entity entity, String soundName, float volume, float pitch, boolean repeat) {}

  public void spawnTornadoParticle(World world, double centreX, double y, double centreZ,
      double velocityX, double velocityZ, double radius, Block block, int metadata) {}
}
