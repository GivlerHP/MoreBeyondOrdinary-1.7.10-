package ru.givler.mbo.entity.fauna;

import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemSeeds;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import ru.givler.mbo.api.content.MboItems;
import ru.givler.mbo.config.MobSpawnConfig;

public final class EntityMBODuck extends EntityAnimal {
  int egg=Poultry.interval(rand,false);
  // Positive ticks for feeding, negative ticks for bathing. Both use the same synced pose.
  private int dabble;
  private int waterTicks;
  private int flapCooldown;
  public EntityMBODuck(World w){
    super(w);
    setSize(.55F,.7F);
    getNavigator().setAvoidsWater(false);
    getNavigator().setCanSwim(true);
    tasks.addTask(0,new EntityAISwimming(this));
    tasks.addTask(1,new EntityAIPanic(this,1.4));
    tasks.addTask(3,new FollowFeeder());
    tasks.addTask(4,new EntityAIFollowParent(this,1.1));
    tasks.addTask(5,new EntityAIWander(this,1));
    tasks.addTask(6,new EntityAIWatchClosest(this,EntityPlayer.class,6));
    tasks.addTask(7,new EntityAILookIdle(this));
  }
  @Override protected void applyEntityAttributes(){
    super.applyEntityAttributes();
    getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(6);
    getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.24);
  }
  @Override protected void entityInit(){super.entityInit();dataWatcher.addObject(20,(byte)0);dataWatcher.addObject(21,DuckFlight.REST);}
  @Override public boolean isAIEnabled(){return true;}
  @Override public boolean getCanSpawnHere(){
    return super.getCanSpawnHere() && MobSpawnConfig.allowsPosition("duck",worldObj,
      MathHelper.floor_double(posX),MathHelper.floor_double(boundingBox.minY),MathHelper.floor_double(posZ));
  }
  // Forge persists these flags in ForgeData. SeasonalExpansion reads them before blocking breeding.
  private static final String FRIENDS = "MBODuckFeeders";
  static final String DOMESTIC = "MBODomesticDuck";
  private boolean raisedByPeople() {
    return getEntityData().getBoolean(DOMESTIC) || getEntityData().hasKey(FRIENDS, 10);
  }
  public boolean trusts(EntityPlayer player) {
    NBTTagCompound data = getEntityData();
    return data.getBoolean(DOMESTIC) || data.hasKey(FRIENDS, 10)
        && data.getCompoundTag(FRIENDS).getBoolean(player.getUniqueID().toString());
  }
  @Override public boolean interact(EntityPlayer player) {
    ItemStack stack = player.getHeldItem();
    if (!isBreedingItem(stack) || stack.stackSize <= 0) return super.interact(player);
    if (worldObj.isRemote) return true;
    if (trusts(player)) {
      Poultry.feed(this,player);
      return true;
    }
    NBTTagCompound data = getEntityData();
    if (!data.hasKey(FRIENDS, 10)) data.setTag(FRIENDS, new NBTTagCompound());
    data.getCompoundTag(FRIENDS).setBoolean(player.getUniqueID().toString(), true);
    if (!player.capabilities.isCreativeMode && --stack.stackSize == 0)
      player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
    playSound("random.eat", .7F, getSoundPitch());
    worldObj.setEntityState(this, (byte)18);
    return true;
  }
  @Override public EntityAgeable createChild(EntityAgeable mate) {
    EntityMBODuck baby = new EntityMBODuck(worldObj);
    baby.inheritTrust(raisedByPeople() && mate instanceof EntityMBODuck && ((EntityMBODuck)mate).raisedByPeople());
    return baby;
  }
  void inheritTrust(boolean domestic) {
    if (domestic) getEntityData().setBoolean(DOMESTIC, true);
  }

  private final class FollowFeeder extends EntityAIBase {
    private EntityPlayer feeder;
    private int nextCheck;
    FollowFeeder() { setMutexBits(3); }
    private boolean canFollow(EntityPlayer player) {
      return player.isEntityAlive() && isBreedingItem(player.getHeldItem()) && trusts(player);
    }
    @Override public boolean shouldExecute() {
      if (!raisedByPeople() || ticksExisted < nextCheck) return false;
      nextCheck = ticksExisted + 10;
      double best = 100;
      feeder = null;
      for (Object obj : worldObj.playerEntities) {
        EntityPlayer player = (EntityPlayer)obj;
        double d = getDistanceSqToEntity(player);
        if (d < best && canFollow(player)) {
          feeder = player;
          best = d;
        }
      }
      return feeder != null;
    }
    @Override public boolean continueExecuting() {
      return feeder.worldObj == worldObj && getDistanceSqToEntity(feeder) < 144 && canFollow(feeder);
    }
    @Override public void updateTask() {
      getLookHelper().setLookPositionWithEntity(feeder, 30, getVerticalFaceSpeed());
      if (getDistanceSqToEntity(feeder) < 4) getNavigator().clearPathEntity();
      else if (getNavigator().noPath() || ticksExisted % 10 == 0) getNavigator().tryMoveToEntityLiving(feeder, 1.1);
    }
    @Override public void resetTask() {
      feeder = null;
      getNavigator().clearPathEntity();
    }
  }
  @Override public boolean isBreedingItem(ItemStack stack){return stack!=null && stack.getItem() instanceof ItemSeeds;}
  @Override protected void fall(float distance){}
  @Override public void onLivingUpdate(){
    super.onLivingUpdate();
    if(worldObj.isRemote){
      updatePose();
      return;
    }
    if (!isChild() && egg > 1 && !Poultry.paused(this)) egg--;
    updateWaterSounds();
    if (dataWatcher.getWatchableObjectByte(20) != dabble) dataWatcher.updateObject(20, (byte)dabble);
  }
  ItemStack laidEgg() {
    ItemStack laid = new ItemStack(MboItems.duckEgg);
    if (raisedByPeople()) {
      laid.setTagCompound(new NBTTagCompound());
      laid.getTagCompound().setBoolean(DOMESTIC, true);
    }
    return laid;
  }
  @Override public boolean handleWaterMovement() {
    // Vanilla contracts both ends by 0.4 blocks, inverting even an adult duck's box.
    inWater = AquaticMovement.updateWaterContact(this);
    return inWater;
  }

  private int splashDelay, escapeDelay, flightDelay = 240 + rand.nextInt(360);
  private DuckFlight flight;
  private float extension, oldExtension, beat, oldBeat, intensity, oldIntensity;
  private float bank, oldBank, tilt, oldTilt, legTuck, oldLegTuck;

  private void updatePose() {
    byte mode = dataWatcher.getWatchableObjectByte(21);
    oldExtension = extension;
    oldBeat = beat;
    oldIntensity = intensity;
    oldBank = bank;
    oldTilt = tilt;
    oldLegTuck = legTuck;
    boolean flying = mode != DuckFlight.REST;
    boolean lift = mode == DuckFlight.LIFT, flare = mode == DuckFlight.FLARE;
    extension += MathHelper.clamp_float((flying ? 1 : 0)-extension, -.18F,.22F);
    beat += lift ? 1.55F : flare ? 1.25F : .98F;
    float strength = mode == DuckFlight.GLIDE ? .07F : lift ? 1F : flare ? .65F : .78F;
    intensity += (strength-intensity)*.25F;
    float turn = MathHelper.wrapAngleTo180_float(rotationYaw-prevRotationYaw);
    bank += (MathHelper.clamp_float(turn*.06F,-.52F,.52F)-bank)*.24F;
    tilt += ((lift ? .24F : flare ? .31F : mode == DuckFlight.GLIDE ? -.14F : .02F)-tilt)*.23F;
    legTuck += ((flying && !flare ? 1F : 0F)-legTuck)*.30F;
  }

  public float extension(float t){return oldExtension + (extension-oldExtension)*t;}
  public float wingBeat(float t){
    return MathHelper.sin(oldBeat + (beat-oldBeat)*t)*(oldIntensity + (intensity-oldIntensity)*t);
  }
  public float bank(float t){return (oldBank + (bank-oldBank)*t)*extension(t);}
  public float tilt(float t){return (oldTilt + (tilt-oldTilt)*t)*extension(t);}
  public float tuck(float t){return oldLegTuck + (legTuck-oldLegTuck)*t;}

  @Override protected void updateAITasks() {
    if (flight == null) super.updateAITasks();
  }

  private void splash(float volume) {
    if (splashDelay > 0) return;
    playSound("mbo:entity.duck.splash", volume, getSoundPitch());
    splashDelay = 15;
  }

  private double waterDepth() {
    int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY);
    int z = MathHelper.floor_double(posZ);
    if (worldObj.getBlock(x, y + 1, z).getMaterial() == Material.water) return 1;
    int level = worldObj.getBlockMetadata(x, y, z);
    double surface = y + 1 - BlockLiquid.getLiquidHeightPercent(level);
    return surface - boundingBox.minY;
  }

  @Override public void moveEntityWithHeading(float strafe, float forward) {
    if (worldObj.isRemote) {
      if (dataWatcher.getWatchableObjectByte(21)==DuckFlight.REST) super.moveEntityWithHeading(strafe, forward);
      return;
    }
    if (splashDelay > 0) splashDelay--;
    if (flightDelay > 0) flightDelay--;
    if (escapeDelay > 0) escapeDelay--;
    boolean wet = isInWater();
    double depth = wet ? waterDepth() : 0;
    if (wet && waterTicks == 0) splash(.85F);
    if (!wet) waterTicks = 0;
    else waterTicks = Math.min(waterTicks + 1, 20);

    if (flight == null && (wet ? depth < height * .7 && waterTicks >= 5 : onGround))
      considerFlight(wet);
    if (flight != null) {
      byte mode = getLeashed() || ridingEntity != null || !isEntityAlive() ? DuckFlight.REST : flight.tick();
      dataWatcher.updateObject(21,mode);
      if (mode != DuckFlight.REST) return;
      flight = null;
      motionX *= .45;
      motionZ *= .45;
    }

    if (wet) {
      // Use a shallow draft at rest. Keep the vanilla impulse for climbing onto a bank.
      if (depth > height * .75) {
        motionY = Math.min(.30, Math.max(.16, motionY + .045));
        forward *= .25F;
      } else if (!isCollidedHorizontally || motionY < .1) {
        motionY = MathHelper.clamp_double((depth - height * .36) * .48, -.07, .16);
      }
      if (depth < height && motionX * motionX + motionZ * motionZ > .0016 && splashDelay == 0) {
        splash(.62F);
        splashDelay = 23 + rand.nextInt(14);
      }
    }
    super.moveEntityWithHeading(strafe, forward);
    if (!wet && !onGround && motionY < 0) motionY *= .6;
  }

  private void considerFlight(boolean wet) {
    if (isChild() || getLeashed() || ridingEntity != null || isInLove() || !isEntityAlive()) return;
    boolean startled = hurtTime > 0;
    if (escapeDelay > 0 || (!startled && ticksExisted % 5 != 0)) return;
    EntityPlayer player = null;
    if (!startled) {
      if (getEntityData().getBoolean(DOMESTIC)) return;
      boolean nearby = false;
      double closest = 16;
      for (Object obj : worldObj.playerEntities) {
        EntityPlayer candidate = (EntityPlayer)obj;
        double d = getDistanceSqToEntity(candidate);
        if (d >= closest || !candidate.isEntityAlive()) continue;
        nearby = true;
        if (candidate.capabilities.isCreativeMode || candidate.isSneaking() || trusts(candidate)) continue;
        if (candidate.isSprinting() || d < 6.25) {
          player = candidate;
          closest = d;
        }
      }
      if (player == null && (isSneaking() || egg <= 2 || nearby || raisedByPeople() || flightDelay > 0 || dabble != 0)) return;
    }
    if (!worldObj.getCollidingBoundingBoxes(this, boundingBox.addCoord(0, 1.6, 0)).isEmpty()) return;

    Entity threat = startled ? getAITarget() : player;
    double yaw = Math.toRadians(rotationYaw);
    if (threat != null) yaw = Math.atan2(threat.posX - posX, posZ - threat.posZ);
    for (int turn : new int[]{0, 1, -1, 2}) {
      double angle = yaw + turn * Math.PI / 2;
      double dx = -Math.sin(angle), dz = Math.cos(angle);
      if (!worldObj.getCollidingBoundingBoxes(this, boundingBox.addCoord(dx * 2, 1, dz * 2)).isEmpty()) continue;
      flight = new DuckFlight(this,angle,wet);
      escapeDelay = 130;
      flightDelay = 680 + rand.nextInt(480);
      dabble = 0;
      if (wet) {
        splash(.95F);
        flapWings(.85F);
      }
      return;
    }
  }

  private void updateWaterSounds() {
    if (flapCooldown > 0) flapCooldown--;
    if (!isInWater() || flight != null || waterDepth() > height * .75) {
      dabble = 0;
      return;
    }
    if (dabble < 0) {
      dabble++;
    } else if (dabble > 0) {
      if (--dabble == 24) splash(.78F);
    } else if (waterTicks >= 6 && hurtTime == 0 && rand.nextInt(160) == 0) {
      if (flapCooldown == 0 && rand.nextInt(4) == 0) {
        dabble = -22;
        splash(.72F);
        flapWings(.72F);
      } else {
        dabble = 28;
      }
    }
  }

  private void flapWings(float volume) {
    playSound("mbo:entity.duck.flap", volume, getSoundPitch());
    flapCooldown = 80;
  }

  public int dabbling() { return Math.max(0, dataWatcher.getWatchableObjectByte(20)); }
  public int bathing() { return Math.max(0, -dataWatcher.getWatchableObjectByte(20)); }
  @Override protected String getSwimSound() { return "mbo:entity.duck.splash"; }
  @Override public void writeEntityToNBT(NBTTagCompound tag){super.writeEntityToNBT(tag);tag.setInteger("DuckEgg",egg);}
  @Override public void readEntityFromNBT(NBTTagCompound tag){super.readEntityFromNBT(tag);if(tag.hasKey("DuckEgg"))egg=tag.getInteger("DuckEgg");}
  @Override protected void dropFewItems(boolean hit,int looting){
    if(isChild())return;
    dropItem(isBurning()?MboItems.duckCooked:MboItems.duckRaw,1);
    int count=rand.nextInt(3+looting);
    if(count>0)dropItem(Items.feather,count);
  }
  @Override protected String getLivingSound(){return "mbo:entity.duck.ambient";}
  @Override protected String getHurtSound(){return "mbo:entity.duck.hurt";}
  @Override protected String getDeathSound(){return "mbo:entity.duck.death";}
}
