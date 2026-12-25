package ru.givler.mbo.fauna;

import java.io.File;
import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EnumCreatureType;
import net.minecraftforge.common.config.Configuration;
import ru.givler.mbo.config.MobSpawnConfig;
import ru.givler.mbo.entity.fauna.*;
import ru.givler.mbo.handler.FaunaAquaticSpawner;
import ru.givler.mbo.handler.FaunaAquaticSpawner.Group;

/** Exercises actual group spawning, quota isolation and existing configuration upgrades. */
public final class FaunaSpawnSmoke {
  public static void check(FaunaSmoke.AquaticWorld world) throws Exception {
    File directory = new File("build/fauna-balance-config-" + UUID.randomUUID());
    MobSpawnConfig.load(directory);
    Configuration config =
        new Configuration(new File(directory, "MoreBeyondOrdinary/mob_spawning.cfg"));
    config.load();
    if (config.getCategory("panda").get("weight").getInt() != 10
        || config.getCategory("turtle").get("maxGroup").getInt() != 5
        || config.getCategory("axolotl").get("minGroup").getInt() != 4)
      throw new AssertionError("Modern default spawn values missing");
    config.get("general", "balanceVersion", 1).set(0);
    config.getCategory("cod").get("weight").set(15);
    config.getCategory("cod").get("maxGroup").set(5);
    config.getCategory("fox").get("weight").set(37);
    config.getCategory("fox").get("biomeBlacklist").set(new String[] {"Taiga"});
    config.save();
    MobSpawnConfig.load(directory);
    config.load();
    if (config.getCategory("cod").get("weight").getInt() != 10
        || config.getCategory("cod").get("maxGroup").getInt() != 6
        || config.getCategory("fox").get("weight").getInt() != 37
        || config.getCategory("fox").get("biomeBlacklist").getStringList().length != 1)
      throw new AssertionError(
          "Balance migration overwrote custom settings or missed generated defaults");

    config.get("general", "balanceVersion", 2).set(1);
    config.getCategory("panda").get("weight").set(80);
    config.save();
    MobSpawnConfig.load(directory);
    config.load();
    if (config.getCategory("panda").get("weight").getInt() != 10)
      throw new AssertionError("Previous panda default was not reduced");
    config.get("general", "balanceVersion", 2).set(1);
    config.getCategory("panda").get("weight").set(7);
    config.save();
    MobSpawnConfig.load(directory);
    config.load();
    if (config.getCategory("panda").get("weight").getInt() != 7)
      throw new AssertionError("Custom panda weight was overwritten");

    world.habitatFixture = true;
    world.roofY = -1000;
    world.floorY = -60;
    world.habitatLight = 0;
    world.habitatBiome.biomeName = "Deep Ocean";
    java.nio.file.Path habitats =
        new File(directory, "MoreBeyondOrdinary/biome_habitats.json").toPath();
    String originalHabitats =
        new String(
            java.nio.file.Files.readAllBytes(habitats), java.nio.charset.StandardCharsets.UTF_8);
    java.nio.file.Files.write(
        habitats,
        originalHabitats
            .replace("Deep Ocean", "Configured Ocean")
            .getBytes(java.nio.charset.StandardCharsets.UTF_8));
    MobSpawnConfig.load(directory);
    world.habitatBiome.biomeName = "Configured Ocean";
    if (!MobSpawnConfig.allowsPosition("tropical_fish", world, 0, 50, 0))
      throw new AssertionError("External JSON edits do not control actual spawn profiles");
    if (!new String(
            java.nio.file.Files.readAllBytes(habitats), java.nio.charset.StandardCharsets.UTF_8)
        .contains("Configured Ocean"))
      throw new AssertionError("External habitat file was overwritten");
    java.nio.file.Files.write(
        habitats, originalHabitats.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    MobSpawnConfig.load(directory);
    world.habitatBiome.biomeName = "Deep Ocean";
    world.playerEntities = new ArrayList();
    java.lang.reflect.Field random = net.minecraft.world.World.class.getField("rand");
    random.setAccessible(true);
    random.set(world, new java.util.Random(42));
    for (int sample = 0; sample < 100; sample++) {
      int y = FaunaAquaticSpawner.fishSpawnY(world, 0, 0, 15, 255);
      if (y < 15 || y > 61 || !MobSpawnConfig.allowsPosition("tropical_fish", world, 0, y, 0))
        throw new AssertionError("Fish search selected air or an invalid water depth: " + y);
    }
    if (FaunaAquaticSpawner.fishSpawnY(world, 0, 0, 70, 255) != 69
        || FaunaAquaticSpawner.fishAttemptBudget(8, 289) != 32
        || FaunaAquaticSpawner.fishAttemptBudget(8, 578) != 64
        || FaunaAquaticSpawner.fishAttemptBudget(128, 10000) != 256)
      throw new AssertionError("Fish search budget or dry-column handling incorrect");
    net.minecraft.block.Block previousCoral = ru.givler.mbo.api.content.MboBlocks.coralBlock;
    try {
      world.floorY = 40;
      ru.givler.mbo.api.content.MboBlocks.coralBlock = world.getBlock(0, 40, 0);
      java.util.Set<String> reef = new java.util.HashSet<>();
      for (int sample = 0; sample < 128; sample++) {
        int y = FaunaAquaticSpawner.fishSpawnY(world, 0, 0, 15, 255);
        if (y < 42 || y > 46) throw new AssertionError("Fish too far from coral: " + y);
        reef.add(FaunaAquaticSpawner.chooseSpecies(Group.FISH, world, 0, y, 0));
      }
      if (!reef.equals(new java.util.HashSet<>(java.util.Arrays.asList("pufferfish", "tropical_fish"))))
        throw new AssertionError("Unexpected reef fish " + reef);
    } finally {
      ru.givler.mbo.api.content.MboBlocks.coralBlock = previousCoral;
      world.floorY = -60;
    }
    world.spawnedFauna = new ArrayList<Entity>();
    int spawned = FaunaAquaticSpawner.spawnGroup(world, "tropical_fish", 0, 50, 0);
    if (spawned != 8 || world.spawnedFauna.size() != 8)
      throw new AssertionError("A tropical fish school must contain eight members: " + spawned);
    EntityMBOFish fish = (EntityMBOFish) world.spawnedFauna.get(0);
    EntityMBOAxolotl axolotl = new EntityMBOAxolotl(world);
    EntityMBOGlowSquid glow = new EntityMBOGlowSquid(world);
    EntityMBOGuardian guardian = new EntityMBOGuardian(world);
    if (FaunaAquaticSpawner.category(fish) != Group.FISH
        || FaunaAquaticSpawner.category(axolotl) != Group.AXOLOTLS
        || FaunaAquaticSpawner.category(glow) != Group.GLOW_SQUID
        || FaunaAquaticSpawner.category(guardian) != Group.GUARDIANS
        || FaunaAquaticSpawner.category(new EntityMBOElderGuardian(world)) != null
        || FaunaAquaticSpawner.category(new EntityMBOTadpole(world)) != null)
      throw new AssertionError("Aquatic quotas overlap");
    for (EnumCreatureType type : EnumCreatureType.values())
      if (fish.isCreatureType(type, true)
          || axolotl.isCreatureType(type, true)
          || glow.isCreatureType(type, true))
        throw new AssertionError("Aquatic species still consume the vanilla land/squid quota");
    if (!guardian.isCreatureType(EnumCreatureType.monster, true))
      throw new AssertionError("Guardians must share the hostile quota");
    if (!FaunaAquaticSpawner.countsTowardQuota(fish))
      throw new AssertionError("Natural fish uncounted");
    fish.setFromBucket(true);
    if (FaunaAquaticSpawner.countsTowardQuota(fish))
      throw new AssertionError("Bucket fish consume quota");
    axolotl.setCustomNameTag("test");
    if (FaunaAquaticSpawner.countsTowardQuota(axolotl))
      throw new AssertionError("Named animal consumes quota");
    if (FaunaAquaticSpawner.scaledCap(20, 289) != 20
        || FaunaAquaticSpawner.scaledCap(5, 578) != 10
        || FaunaAquaticSpawner.scaledCap(0, 289) != 0)
      throw new AssertionError("Spawn area quota scaling incorrect");
    world.spawnedFauna.clear();
    int dolphins=FaunaAquaticSpawner.spawnGroup(world,"dolphin",0,55,0);
    int nautiluses=FaunaAquaticSpawner.spawnGroup(world,"nautilus",0,45,0);
    if(dolphins<1 || dolphins>2 || nautiluses!=1 || MobSpawnConfig.aquaticCap(Group.MARINE)!=5)
      throw new AssertionError("Marine group sizes "+dolphins+"/"+nautiluses);
    for(Entity animal:world.spawnedFauna)
      if(FaunaAquaticSpawner.category(animal)!=Group.MARINE) throw new AssertionError("Marine quota");
    EntityMBODolphin dolphin=(EntityMBODolphin)world.spawnedFauna.get(0);
    EntityMBONautilus nautilus=(EntityMBONautilus)world.spawnedFauna.get(dolphins);
    if(dolphin.getMaxHealth()!=10 || nautilus.getMaxHealth()!=15)
      throw new AssertionError("Marine attributes");
    if(!nautilus.isBreedingItem(new net.minecraft.item.ItemStack(net.minecraft.init.Items.fish,1,3))
        || dolphin.isBreedingItem(new net.minecraft.item.ItemStack(net.minecraft.init.Items.fish)))
      throw new AssertionError("Marine breeding food");
    world.waterPresent=true;
    dolphin.handleWaterMovement();
    nautilus.handleWaterMovement();
    EntityMBONautilus mate=new EntityMBONautilus(world);
    mate.setPosition(nautilus.posX+1,nautilus.posY,nautilus.posZ);
    world.ramVictim=mate;
    world.spawnedFauna.clear();
    java.lang.reflect.Method tick=EntityMBONautilus.class.getDeclaredMethod("swimTick");
    tick.setAccessible(true);
    nautilus.func_146082_f(null);
    mate.func_146082_f(null);
    for(int i=0;i<60;i++) tick.invoke(nautilus);
    if(world.spawnedFauna.isEmpty() || !(world.spawnedFauna.get(0) instanceof EntityMBONautilus)
        || !((EntityMBONautilus)world.spawnedFauna.get(0)).isChild() || mate.getGrowingAge()!=6000
        || nautilus.riddenByEntity!=null) throw new AssertionError("Nautilus courtship");
    world.ramVictim=null;
    world.spawnedFauna.clear();
    net.minecraft.nbt.NBTTagCompound state=new net.minecraft.nbt.NBTTagCompound();
    dolphin.writeEntityToNBT(state);
    state.setIntArray("DolphinGoal",new int[]{122,-50});
    state.setInteger("GuideTicks",200);
    dolphin.readEntityFromNBT(state);
    dolphin.setCurrentItemOrArmor(0,new net.minecraft.item.ItemStack(net.minecraft.init.Items.apple,3));
    tick=EntityMBODolphin.class.getDeclaredMethod("swimTick");
    tick.setAccessible(true);
    tick.invoke(dolphin);
    dolphin.writeEntityToNBT(state);
    if(state.getInteger("GuideTicks")!=199 || dolphin.getHeldItem()!=null || world.spawnedFauna.size()!=1
        || ((net.minecraft.entity.item.EntityItem)world.spawnedFauna.get(0)).getEntityItem().stackSize!=3)
      throw new AssertionError("Dolphin goal or toy duplication");
    java.lang.reflect.Method air=EntityMBODolphin.class.getDeclaredMethod("breathe");
    air.setAccessible(true);
    air.invoke(dolphin);
    if(dolphin.getAir()!=4799) throw new AssertionError("Dolphin underwater air "+dolphin.getAir());
    dolphin.setPosition(0,64,0);
    air.invoke(dolphin);
    if(dolphin.getAir()!=4800) throw new AssertionError("Dolphin surface air");
    world.waterPresent=false;
    world.habitatBiome.biomeName="FrozenOcean";
    if(MobSpawnConfig.spawnWeight("dolphin",world.habitatBiome)!=0
        || MobSpawnConfig.spawnWeight("nautilus",world.habitatBiome)!=2)
      throw new AssertionError("Frozen ocean species");
    world.habitatBiome.biomeName="River";
    if(MobSpawnConfig.spawnWeight("nautilus",world.habitatBiome)!=0
        || MobSpawnConfig.spawnWeight("dolphin",world.habitatBiome)!=0)
      throw new AssertionError("Ocean animal in river");
    world.habitatBiome.biomeName="Deep Ocean";
    new ru.givler.mbo.client.model.fauna.ModelMarineAnimal(true,false);
    new ru.givler.mbo.client.model.fauna.ModelMarineAnimal(false,false);
    new ru.givler.mbo.client.model.fauna.ModelMarineAnimal(false,true);
    System.out.println("Dolphin and nautilus models, attributes, quotas and habitat rules passed");
    world.spawnedFauna = null;
    world.habitatFixture = false;
    MobSpawnConfig.load(new File("build/fauna-smoke-config"));
    System.out.println("Aquatic groups, separate quotas and spawn balance migration passed");
  }
}
