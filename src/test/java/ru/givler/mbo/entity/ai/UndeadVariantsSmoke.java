package ru.givler.mbo.entity.ai;

import ru.givler.mbo.api.content.MboBlocks;

import ru.givler.mbo.api.content.MboPotions;

import cpw.mods.fml.relauncher.FMLInjectionData;
import cpw.mods.fml.relauncher.FMLRelaunchLog;
import cpw.mods.fml.relauncher.Side;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderSurface;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.BiomeGenBase.SpawnListEntry;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.util.CheckClassAdapter;
import ru.givler.mbo.block.fauna.BlockPowderSnow;
import ru.givler.mbo.client.model.monster.ModelMBOHusk;
import ru.givler.mbo.client.model.monster.ModelMBOVariantSkeleton;
import ru.givler.mbo.config.MobSpawnConfig;
import ru.givler.mbo.core.UndeadMechanicsTransformer;
import ru.givler.mbo.entity.fauna.EntityMBOCamelHusk;
import ru.givler.mbo.entity.fauna.EntityMBOCamelSeat;
import ru.givler.mbo.entity.monster.*;
import ru.givler.mbo.handler.FaunaEvents;
import ru.givler.mbo.handler.UndeadEvents;
import ru.givler.mbo.potion.Frost;
import ru.givler.mbo.registry.BlockRegistry;
import sun.misc.Unsafe;

public final class UndeadVariantsSmoke {
  public static void main(String[] args) throws Exception {
    Field home = FMLInjectionData.class.getDeclaredField("minecraftHome");
    home.setAccessible(true);
    home.set(null, new File("build/undead-smoke-config"));
    Field side = FMLRelaunchLog.class.getDeclaredField("side");
    side.setAccessible(true);
    side.set(null, Side.SERVER);
    MobSpawnConfig.load(new File("build/undead-smoke-config"));
    Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
    unsafeField.setAccessible(true);
    TestWorld world =
        (TestWorld) ((Unsafe) unsafeField.get(null)).allocateInstance(TestWorld.class);
    world.isRemote = true;
    world.rand = new Random(1);
    world.difficultySetting = EnumDifficulty.NORMAL;
    Field provider = World.class.getDeclaredField("provider");
    provider.setAccessible(true);
    provider.set(world, new WorldProviderSurface());
    Field profiler = World.class.getDeclaredField("theProfiler");
    profiler.setAccessible(true);
    profiler.set(world, new Profiler());
    Field listeners = World.class.getDeclaredField("worldAccesses");
    listeners.setAccessible(true);
    listeners.set(world, new ArrayList<Object>());
    EntityMBOParched parched = new EntityMBOParched(world);
    EntityMBOBogged bogged = new EntityMBOBogged(world);
    EntityMBOStray stray = new EntityMBOStray(world);
    EntityMBOHusk husk = new EntityMBOHusk(world);
    check(
        parched.getMaxHealth() == 16
            && bogged.getMaxHealth() == 16
            && stray.getMaxHealth() == 20
            && husk.getMaxHealth() == 20,
        "variant health");
    check(
        !parched.isPotionApplicable(new PotionEffect(Potion.weakness.id, 100)),
        "weakness immunity");
    check(
        !UndeadEvents.burnsInDaylight(world, parched)
            && !UndeadEvents.burnsInDaylight(world, husk)
            && UndeadEvents.burnsInDaylight(world, stray)
            && UndeadEvents.burnsInDaylight(world, bogged),
        "daylight immunity must be specific");
    check(
        !husk.isImmuneToFire() && !parched.isImmuneToFire(),
        "sun protection must not grant fire immunity");
    check(
        parched.bowCooldown(false) == 70
            && parched.bowCooldown(true) == 50
            && bogged.bowCooldown(false) == 70
            && stray.bowCooldown(false) == 40,
        "variant bow intervals");
    check(FaunaEvents.freezeImmune(stray), "stray freezing immunity");
    ModelMBOHusk huskModel = new ModelMBOHusk();
    check(
        huskModel.bipedLeftArm.mirror && huskModel.bipedLeftLeg.mirror,
        "Excalibur husk must mirror opaque right-limb UVs for the left limbs");
    new ru.givler.mbo.client.model.fauna.ModelMBOHorse();
    net.minecraft.client.model.ModelBiped[] models = {
      new ModelMBOVariantSkeleton("parched"), new ModelMBOVariantSkeleton("bogged"),
      new ModelMBOVariantSkeleton("stray"), huskModel
    };
    net.minecraft.entity.Entity[] mobs = {parched, bogged, stray, husk};
    for (int i = 0; i < models.length; i++) {
      net.minecraft.client.model.ModelBiped model = models[i];
      net.minecraft.entity.Entity mob = mobs[i];
      mob.getEntityData().setInteger("MF2JawPaw", 1);
      mob.getEntityData().setInteger("MF2JawAge", 6);
      model.setRotationAngles(0, 0, mob.ticksExisted, 0, 0, .0625F, mob);
      check(model.bipedRightLeg.rotateAngleX == 0 && model.bipedLeftLeg.rotateAngleX < -.4F,
          "caught leg stays still while the other flexes");
      net.minecraft.client.model.ModelBiped armour =
          new ru.givler.mbo.client.model.monster.ModelTrapBiped(1, model);
      armour.setRotationAngles(0, 0, mob.ticksExisted, 0, 0, .0625F, mob);
      check(armour.bipedLeftLeg.rotateAngleX == model.bipedLeftLeg.rotateAngleX,
          "armour follows the trapped model");
      mob.getEntityData().removeTag("MF2JawPaw");
      mob.getEntityData().removeTag("MF2JawAge");
      model.setRotationAngles(0, 0, mob.ticksExisted, 0, 0, .0625F, mob);
      check(model.bipedLeftLeg.rotateAngleX == 0, "release restores the walk pose");
    }
    world.isRemote = false;
    TestTarget target = new TestTarget(world);
    target.accept = false;
    check(
        !husk.attackEntityAsMob(target) && !target.isPotionActive(Potion.hunger),
        "rejected husk attack applies no hunger");
    target.accept = true;
    check(
        husk.attackEntityAsMob(target)
            && target.getActivePotionEffect(Potion.hunger).getDuration() == 280,
        "successful empty-handed hunger uses local difficulty");
    target.clearActivePotions();
    husk.setCurrentItemOrArmor(0, new ItemStack(new Item()));
    check(
        husk.attackEntityAsMob(target) && !target.isPotionActive(Potion.hunger),
        "armed husk does not apply hunger");
    husk.setCurrentItemOrArmor(0, null);
    for (EntityMBOVariantSkeleton shooter :
        new EntityMBOVariantSkeleton[] {parched, bogged, stray}) {
      target.clearActivePotions();
      EntityArrow arrow = new EntityArrow(world);
      arrow.shootingEntity = shooter;
      UndeadEvents.markArrow(arrow, shooter.arrowEffect());
      target.accept = false;
      check(
          !UndeadEvents.arrowHit(target, DamageSource.causeArrowDamage(arrow, shooter), 5F)
              && !target.isPotionActive(shooter.arrowEffect().getPotionID()),
          "rejected hit applies no potion");
      target.accept = true;
      check(
          UndeadEvents.arrowHit(target, DamageSource.causeArrowDamage(arrow, shooter), 5F),
          "accepted original damage callback");
      PotionEffect applied =
          target.getActivePotionEffect(Potion.potionTypes[shooter.arrowEffect().getPotionID()]);
      check(
          applied != null
              && applied.getDuration() == shooter.arrowEffect().getDuration()
              && target.damage == 5F,
          "arrow effect and original damage");
    }
    check(bogged.isShearable(null, world, 0, 0, 0), "initial shearing state");
    // Minimal vanilla block fixtures: Forge shears drops vanilla mushrooms.
    setBlock("red_mushroom", new Block(Material.plants) {});
    setBlock("brown_mushroom", new Block(Material.plants) {});
    check(
        bogged.onSheared(null, world, 0, 0, 0, 0).size() == 2
            && !bogged.isShearable(null, world, 0, 0, 0)
            && bogged.onSheared(null, world, 0, 0, 0, 0).isEmpty(),
        "single-use two mushroom shearing");
    NBTTagCompound tag = new NBTTagCompound();
    bogged.writeEntityToNBT(tag);
    EntityMBOBogged loaded = new EntityMBOBogged(world);
    loaded.readEntityFromNBT(tag);
    check(loaded.isSheared(), "shearing NBT");
    world.spawned = null;
    Item tool = new Item();
    Method rawRegister =
        Item.itemRegistry
            .getClass()
            .getDeclaredMethod("addObjectRaw", int.class, String.class, Object.class);
    rawRegister.setAccessible(true);
    rawRegister.invoke(Item.itemRegistry, 3002, "mbo:test_gear", tool);
    ItemStack gear = new ItemStack(tool);
    gear.setStackDisplayName("Named MF2 gear");
    gear.setTagCompound(new NBTTagCompound());
    gear.getTagCompound().setString("MF_Material", "Iron");
    husk.setCurrentItemOrArmor(0, gear);
    husk.setCustomNameTag("Named husk");
    husk.setHealth(9F);
    husk.getEntityData().setString("MF_TestMode", "keep");
    for (int i = 0; i < 600; i++) husk.tickConversion(true);
    check(world.spawned == null, "husk conversion must wait for immersion");
    for (int i = 0; i < 300; i++) husk.tickConversion(false);
    check(world.spawned == null, "husk conversion must complete its additional countdown");
    husk.tickConversion(false);
    check(
        husk.isDead
            && world.spawned instanceof EntityZombie
            && world.spawned.getClass() == EntityZombie.class,
        "husk converts to ordinary zombie");
    EntityZombie zombie = (EntityZombie) world.spawned;
    check(
        zombie.getHealth() == 9F
            && zombie.getCustomNameTag().equals("Named husk")
            && zombie.getEntityData().getString("MF_TestMode").equals("keep"),
        "conversion preserves health, name and mod data");
    check(
        zombie.getHeldItem() != null
            && zombie.getHeldItem().getItem() == tool
            && zombie.getHeldItem().getTagCompound().getString("MF_Material").equals("Iron")
            && husk.getHeldItem() == null,
        "conversion transfers modded gear without duplication");
    EntitySkeleton ordinary = new EntitySkeleton(world);
    ordinary.setHealth(7F);
    world.spawned = null;
    world.snow = true;
    BlockPowderSnow powder = new BlockPowderSnow();
    MboBlocks.powderSnow = powder;
    check(
        !powder.isOpaqueCube() && !powder.renderAsNormalBlock(),
        "sinking snow must not hide adjacent faces or count as an opaque full cube");
    int frostId = 24;
    while (Potion.potionTypes[frostId] != null) frostId++;
    MboPotions.frost = new Frost(frostId, true, 0x38ddec);
    TestTarget freezing = new TestTarget(world);
    FaunaEvents faunaEvents = new FaunaEvents();
    for (int tick = 1; tick <= 140; tick++) {
      freezing.ticksExisted = tick;
      faunaEvents.livingTick(new LivingUpdateEvent(freezing));
    }
    check(
        freezing.isPotionActive(MboPotions.frost),
        "snow applies the existing MBO Frost effect after freezing");
    freezing.setPosition(0, 1, 0);
    check(!BlockPowderSnow.contains(freezing), "standing above powder snow is not immersion");
    faunaEvents.livingTick(new LivingUpdateEvent(freezing));
    check(
        freezing.getEntityData().getInteger("MBOFrozenTicks") == 138,
        "leaving snow thaws the entity");

    UndeadEvents events = new UndeadEvents();
    for (int i = 0; i < 440; i++) events.freeze(new LivingUpdateEvent(ordinary));
    check(world.spawned == null, "snow conversion must not finish early");
    events.freeze(new LivingUpdateEvent(ordinary));
    check(
        world.spawned instanceof EntityMBOStray
            && ordinary.isDead
            && ((EntityMBOStray) world.spawned).getHealth() == 7F,
        "snow conversion and health");
    EntitySkeleton interrupted = new EntitySkeleton(world);
    for (int i = 0; i < 200; i++) events.freeze(new LivingUpdateEvent(interrupted));
    world.snow = false;
    events.freeze(new LivingUpdateEvent(interrupted));
    check(
        !interrupted.getEntityData().hasKey("MBOStrayConversionTicks"),
        "leaving powder snow cancels conversion");
    world.cancelSpawn = true;
    EntityMBOHusk canceled = new EntityMBOHusk(world);
    check(
        !UndeadEvents.convert(canceled, new EntityZombie(world)) && !canceled.isDead,
        "cancelled spawn preserves old entity");
    EntityMBOCamelHusk mount = new EntityMBOCamelHusk(world);
    mount.setPosition(10, 3, 10);
    mount.rotationYaw = 0;
    mount.getEntityData().setBoolean("MBOHostileCamel", true);
    EntityMBOHusk mountedHusk = new EntityMBOHusk(world);
    mountedHusk.mountEntity(mount);
    mount.updateRiderPosition();
    check(
        !mount.isHorseSaddled() && Math.abs(mountedHusk.posY - 4.65D) < .00001,
        "unsaddled camel seats humanoid riders at the same visual height as players");
    EntityMBOParched archer = new EntityMBOParched(world);
    EntityMBOCamelSeat rearSeat = new EntityMBOCamelSeat(world, mount);
    archer.mountEntity(rearSeat);
    rearSeat.updateRiderPosition();
    EntityArrow friendlyArrow = new EntityArrow(world);
    float riderHealth = mountedHusk.getHealth();
    check(
        !UndeadEvents.arrowHit(
                mountedHusk, DamageSource.causeArrowDamage(friendlyArrow, archer), 5F)
            && mountedHusk.getHealth() == riderHealth,
        "rear archer must not damage the front rider");
    float mountHealth = mount.getHealth();
    check(
        !UndeadEvents.arrowHit(mount, DamageSource.causeArrowDamage(friendlyArrow, archer), 5F)
            && mount.getHealth() == mountHealth,
        "rear archer must not damage its camel");
    archer.setPositionAndRotation2(100, 100, 100, 30, 0, 3);
    check(
        Math.abs(archer.posZ - 9.3D) < .00001 && Math.abs(archer.posY - 4.65D) < .00001,
        "network rider coordinates must not override the rear seat");
    ItemBow bow = new ItemBow();
    archer.setCurrentItemOrArmor(0, new ItemStack(bow));
    archer.getEntityData().setString("MBOJockeyCamel", mount.getUniqueID().toString());
    for (int slot = 1; slot <= 4; slot++) archer.setCurrentItemOrArmor(slot, new ItemStack(tool));
    events.jockeyEquipment(new LivingUpdateEvent(archer));
    check(
        archer.getHeldItem().getItem() == bow
            && archer.getEntityData().getBoolean("giveMFWeapon")
            && !archer.canPickUpLoot(),
        "rear rider preserves its bow and cannot switch to melee gear");
    for (int slot = 1; slot <= 4; slot++)
      check(
          archer.getEquipmentInSlot(slot) == null, "camel jockeys must have no armor in any slot");
    EntityAIUndeadCamelRider charge = new EntityAIUndeadCamelRider(mount);
    world.chargeGround = true;
    check(charge.clearChargePath(0, 1), "clear level ground permits a forward charge");
    world.chargeWall = true;
    check(!charge.clearChargePath(0, 1), "charging must reject a wall in the swept body volume");
    world.chargeWall = false;
    world.chargeCliff = true;
    check(!charge.clearChargePath(0, 1), "charging must reject a drop along the running path");
    world.chargeCliff = false;
    mount.onGround = true;
    mount.updateCamelWalkingSpeed(false);
    double walking =
        mount.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue();
    mount.setSprinting(true);
    mount.updateCamelWalkingSpeed(true);
    check(
        mount.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue()
            > walking * 2,
        "combat sprint removes the player's slow walking restriction");
    TestTarget chargeTarget = new TestTarget(world);
    chargeTarget.setPosition(10, 3, 15);
    check(
        charge.tryCharge(chargeTarget)
            && mount.motionZ > .5D
            && mount.motionY == .25D
            && mount.dashCooldown() == 55
            && mount.velocityChanged,
        "hostile charge applies a synchronized forward impulse and the ordinary camel dash cooldown");
    check(!charge.tryCharge(chargeTarget), "a charge cannot repeat during its cooldown");
    charge.resetTask();
    check(!mount.isSprinting(), "mount stops sprinting when its combat goal ends");
    world.chargeGround = false;
    EntityMBOCamelSeat unresolvedSeat = new EntityMBOCamelSeat(world);
    unresolvedSeat.setPosition(10, 5, 9.3);
    archer.mountEntity(unresolvedSeat);
    unresolvedSeat.updateRiderPosition();
    check(
        Math.abs(archer.posY - 4.65D) < .00001,
        "client seat fallback must retain the real riding height before its camel resolves: "
            + archer.posY
            + ", seat="
            + unresolvedSeat.posY
            + ", offset="
            + unresolvedSeat.getMountedYOffset()
            + ", rider="
            + archer.getYOffset());
    verifySpawns(world);
    verifyAsm();
    System.out.println(
        "Undead variants: effects, immunities, timers, conversion persistence, shearing, biome weights and ASM passed");
  }

  private static void setBlock(String name, Block block) throws Exception {
    Field field = Blocks.class.getDeclaredField(name);
    field.setAccessible(true);
    Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
    unsafeField.setAccessible(true);
    Unsafe unsafe = (Unsafe) unsafeField.get(null);
    unsafe.putObject(unsafe.staticFieldBase(field), unsafe.staticFieldOffset(field), block);
  }

  private static void verifySpawns(TestWorld world) {
    BiomeGenBase desert = BiomeGenBase.desert,
        snow = BiomeGenBase.icePlains,
        swamp = BiomeGenBase.swampland;
    int before = weight(desert, EntitySkeleton.class) + weight(desert, EntityZombie.class);
    MobSpawnConfig.registerUndeadSpawns();
    check(
        weight(desert, EntityMBOHusk.class) == 80
            && weight(desert, EntityMBOParched.class) == 50
            && weight(snow, EntityMBOStray.class) == 80
            && weight(swamp, EntityMBOBogged.class) == 30,
        "reference variant percentages");
    int after =
        weight(desert, EntitySkeleton.class)
            + weight(desert, EntityZombie.class)
            + weight(desert, EntityMBOHusk.class)
            + weight(desert, EntityMBOParched.class);
    check(
        before == after && weight(BiomeGenBase.plains, EntityMBOHusk.class) == 0,
        "unchanged spawn total and untouched unrelated biomes");
    MobSpawnConfig.registerUndeadSpawns();
    check(weight(desert, EntityMBOHusk.class) == 80, "no duplicate spawn registration");
    world.biome = desert;
    world.sky = true;
    check(MobSpawnConfig.allowsUndead("husk", new EntityMBOHusk(world)), "husk desert surface");
    world.sky = false;
    check(!MobSpawnConfig.allowsUndead("husk", new EntityMBOHusk(world)), "no cave husks");
  }

  private static int weight(BiomeGenBase biome, Class<?> type) {
    int weight = 0;
    for (Object raw : biome.getSpawnableList(EnumCreatureType.monster)) {
      SpawnListEntry entry = (SpawnListEntry) raw;
      if (entry.entityClass == type) weight += entry.itemWeight;
    }
    return weight;
  }

  private static void verifyAsm() throws Exception {
    for (String name :
        new String[] {
          "net.minecraft.entity.monster.EntityZombie",
          "net.minecraft.entity.monster.EntitySkeleton",
          "net.minecraft.entity.projectile.EntityArrow",
          "net.minecraft.world.SpawnerAnimals",
          "minefantasy.mf2.entity.EntityArrowMF"
        }) {
      try (InputStream input =
          UndeadVariantsSmoke.class.getResourceAsStream("/" + name.replace('.', '/') + ".class")) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int read; (read = input.read(buffer)) >= 0; ) output.write(buffer, 0, read);
        byte[] transformed =
            new UndeadMechanicsTransformer().transform(name, name, output.toByteArray());
        StringWriter errors = new StringWriter();
        CheckClassAdapter.verify(new ClassReader(transformed), false, new PrintWriter(errors));
        check(errors.toString().isEmpty(), errors.toString());
      }
    }
    verifyObfuscatedDescriptor();
  }

  private static void verifyObfuscatedDescriptor() throws Exception {
    // Forge coremods receive notch descriptors before the deobfuscating transformer runs.
    cpw.mods.fml.common.asm.transformers.deobf.FMLDeobfuscatingRemapper remapper =
        cpw.mods.fml.common.asm.transformers.deobf.FMLDeobfuscatingRemapper.INSTANCE;
    Field classes = remapper.getClass().getDeclaredField("classNameBiMap"); classes.setAccessible(true);
    Field methods = remapper.getClass().getDeclaredField("methodNameMaps"); methods.setAccessible(true);
    Object previousClasses = classes.get(remapper), previousMethods = methods.get(remapper);
    try (InputStream input = UndeadVariantsSmoke.class.getResourceAsStream("/net/minecraft/entity/projectile/EntityArrow.class")) {
      org.objectweb.asm.ClassWriter writer = new org.objectweb.asm.ClassWriter(0);
      org.objectweb.asm.commons.Remapper notch = new org.objectweb.asm.commons.Remapper() {
        @Override public String map(String name) { return name.equals("net/minecraft/util/DamageSource") ? "ro" : name; }
      };
      new ClassReader(input).accept(new org.objectweb.asm.commons.RemappingClassAdapter(writer, notch), ClassReader.EXPAND_FRAMES);
      com.google.common.collect.BiMap<String, String> classMap = com.google.common.collect.HashBiMap.create();
      classMap.put("ro", "net/minecraft/util/DamageSource"); classes.set(remapper, classMap);
      java.util.Map<String, java.util.Map<String, String>> methodMap = new java.util.HashMap<>();
      org.objectweb.asm.tree.ClassNode before = new org.objectweb.asm.tree.ClassNode(); new ClassReader(writer.toByteArray()).accept(before, 0);
      methodMap.put(before.name, Collections.emptyMap());
      for (org.objectweb.asm.tree.MethodNode method : before.methods)
        for (org.objectweb.asm.tree.AbstractInsnNode instruction : method.instructions.toArray())
          if (instruction instanceof org.objectweb.asm.tree.MethodInsnNode)
            methodMap.put(((org.objectweb.asm.tree.MethodInsnNode) instruction).owner, Collections.emptyMap());
      methods.set(remapper, methodMap);
      byte[] patched = new UndeadMechanicsTransformer().transform(before.name, "net.minecraft.entity.projectile.EntityArrow", writer.toByteArray());
      org.objectweb.asm.tree.ClassNode after = new org.objectweb.asm.tree.ClassNode(); new ClassReader(patched).accept(after, 0);
      int hits = 0;
      for (org.objectweb.asm.tree.MethodNode method : after.methods) {
        new org.objectweb.asm.tree.analysis.Analyzer<org.objectweb.asm.tree.analysis.BasicValue>(new org.objectweb.asm.tree.analysis.BasicVerifier()).analyze(after.name, method);
        for (org.objectweb.asm.tree.AbstractInsnNode instruction : method.instructions.toArray())
          if (instruction instanceof org.objectweb.asm.tree.MethodInsnNode && ((org.objectweb.asm.tree.MethodInsnNode) instruction).name.equals("arrowHit")) hits++;
      }
      check(hits == 1, "Arrow hit hook must match notch DamageSource descriptor");
      System.out.println("Production arrow descriptor: obfuscated DamageSource matched and transformed bytecode verified");
    } finally { classes.set(remapper, previousClasses); methods.set(remapper, previousMethods); }
  }

  private static void check(boolean ok, String message) {
    if (!ok) throw new AssertionError(message);
  }

  public static final class TestWorld extends WorldServer {
    Entity spawned;
    boolean cancelSpawn, snow, sky;
    BiomeGenBase biome;
    boolean chargeGround, chargeWall, chargeCliff;
    private static final Block CHARGE_GROUND = new Block(Material.rock) {};
    private static final Block AIR = new Block(Material.air) {};

    private TestWorld() {
      super(null, null, null, 0, null, null);
    }

    @Override
    public boolean isDaytime() {
      return true;
    }

    @Override
    public float func_147462_b(double x, double y, double z) {
      return 2F;
    }

    @Override
    public boolean spawnEntityInWorld(Entity entity) {
      if (cancelSpawn) return false;
      spawned = entity;
      return true;
    }

    @Override
    public Block getBlock(int x, int y, int z) {
      if (chargeGround && y <= 2 && !(chargeCliff && z >= 13)) return CHARGE_GROUND;
      return snow && y == 0 ? MboBlocks.powderSnow : AIR;
    }

    @Override
    public List getCollidingBoundingBoxes(Entity entity, AxisAlignedBB box) {
      return chargeWall && box.maxZ >= 13D
          ? Collections.singletonList(AxisAlignedBB.getBoundingBox(9, 3, 13, 12, 7, 14))
          : Collections.emptyList();
    }

    @Override
    public MovingObjectPosition rayTraceBlocks(Vec3 start, Vec3 end) {
      return null;
    }

    @Override
    public boolean blockExists(int x, int y, int z) {
      return true;
    }

    @Override
    public boolean canBlockSeeTheSky(int x, int y, int z) {
      return sky;
    }

    @Override
    public BiomeGenBase getBiomeGenForCoords(int x, int z) {
      return biome == null ? BiomeGenBase.desert : biome;
    }

    @Override
    public void playSoundAtEntity(Entity entity, String sound, float volume, float pitch) {}
  }

  public static final class TestTarget extends EntityLivingBase {
    boolean accept;
    float damage;

    TestTarget(World world) {
      super(world);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float value) {
      damage = value;
      return accept;
    }

    @Override
    public ItemStack[] getLastActiveItems() {
      return new ItemStack[5];
    }

    @Override
    public ItemStack getHeldItem() {
      return null;
    }

    @Override
    public ItemStack getEquipmentInSlot(int slot) {
      return null;
    }

    @Override
    public void setCurrentItemOrArmor(int slot, ItemStack stack) {}
  }
}
