package ru.givler.mbo.entity.fauna;

import ru.givler.mbo.api.content.MboItems;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCarrot;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import ru.givler.mbo.registry.FoodRegistry;
import ru.givler.mbo.registry.ItemRegistry;

public class EntityRabbit extends EntityAnimal {

  @Override
  public boolean getCanSpawnHere() {
    int x = MathHelper.floor_double(posX);
    int y = MathHelper.floor_double(boundingBox.minY);
    int z = MathHelper.floor_double(posZ);
    Block ground = worldObj.getBlock(x, y - 1, z);
    // EntityAnimal's grass-only check prevents the desert and snowy variants spawning.
    return (ground == Blocks.grass || ground == Blocks.sand || ground == Blocks.snow)
        && ru.givler.mbo.config.MobSpawnConfig.allowsPosition("rabbit", worldObj, x, y, z)
        && worldObj.checkNoEntityCollision(boundingBox)
        && worldObj.getCollidingBoundingBoxes(this, boundingBox).isEmpty()
        && !worldObj.isAnyLiquid(boundingBox);
  }

  private static final double ESCAPE_SPEED = 2.2D;
  private int jumpTicks = 0;
  private int jumpDuration = 0;
  boolean hopInProgress = false;
  private boolean wasOnGround = false;
  private int currentMoveTypeDuration = 0;
  private EntityRabbit.EnumMoveType moveType;
  private final RabbitJumpHelper rabbitJumpHelper;
  private final RabbitMoveHelper rabbitMoveHelper;
  int carrotTicks;

  public EntityRabbit(World world) {
    super(world);
    moveType = EntityRabbit.EnumMoveType.HOP;
    carrotTicks = 0;
    setSize(0.4F, 0.5F);
    rabbitJumpHelper = new RabbitJumpHelper(this);
    rabbitMoveHelper = new RabbitMoveHelper();
    installMovementHelpers();
    getNavigator().setAvoidsWater(true);
    tasks.addTask(0, new EntityAISwimming(this));
    tasks.addTask(1, new AIPanic());
    tasks.addTask(2, new EntityAIMate(this, 0.8D));
    tasks.addTask(3, new EntityAITempt(this, 1.0D, Items.carrot, false));
    tasks.addTask(5, new EntityRabbit.AIRaidFarm());
    tasks.addTask(5, new EntityAIWander(this, 0.6D));
    tasks.addTask(11, new EntityAIWatchClosest(this, EntityPlayer.class, 10.0F));
    tasks.addTask(4, new EntityAIAvoidEntity(this, EntityWolf.class, 10.0F, ESCAPE_SPEED, ESCAPE_SPEED));
    tasks.addTask(4, new EntityAIAvoidEntity(this, EntityPlayer.class, 8.0F, ESCAPE_SPEED, ESCAPE_SPEED));
    tasks.addTask(4, new EntityAIAvoidEntity(this, EntityMBOFox.class, 10.0F, ESCAPE_SPEED, ESCAPE_SPEED));
  }

  private void installMovementHelpers() {
    try {
      for (Field field : EntityLiving.class.getDeclaredFields()) {
        if (field.getType() == EntityJumpHelper.class
            || field.getType() == EntityMoveHelper.class) {
          field.setAccessible(true);
          field.set(
              this,
              field.getType() == EntityJumpHelper.class ? rabbitJumpHelper : rabbitMoveHelper);
        }
      }
    } catch (IllegalAccessException error) {
      throw new IllegalStateException("Cannot install rabbit movement helpers", error);
    }
  }

  @Override
  public EntityMoveHelper getMoveHelper() {
    return rabbitMoveHelper;
  }

  @Override
  public EntityJumpHelper getJumpHelper() {
    return rabbitJumpHelper;
  }

  public void setMoveType(EntityRabbit.EnumMoveType type) {
    moveType = type;
  }

  public float getJumpCompletion(float p_175521_1_) {
    if(ridingEntity instanceof ru.givler.mbo.entity.boat.EntityMBOBoat
        || ridingEntity instanceof ru.givler.mbo.entity.boat.EntityMBOBoatSeat)return 0;
    return jumpDuration == 0 ? 0.0F : (jumpTicks + p_175521_1_) / jumpDuration;
  }

  public void setMovementSpeed(double newSpeed) {
    getNavigator().setSpeed(newSpeed);
    rabbitMoveHelper.setMoveTo(
        rabbitMoveHelper.getX(), rabbitMoveHelper.getY(), rabbitMoveHelper.getZ(), newSpeed);
  }

  public void setJumping(boolean jump, EntityRabbit.EnumMoveType moveTypeIn) {
    super.setJumping(jump);

    if (!jump) {
      if (moveType == EntityRabbit.EnumMoveType.ATTACK) moveType = EntityRabbit.EnumMoveType.HOP;
    } else {
      // Keep the speed selected by the active navigation task throughout the hop.
      playSound(
          getJumpingSound(),
          getSoundVolume(),
          ((rand.nextFloat() - rand.nextFloat()) * 0.2F + 1.0F) * 0.8F);
    }

    hopInProgress = jump;
  }

  public void doMovementAction(EntityRabbit.EnumMoveType movetype) {
    setJumping(true, movetype);
    jumpDuration = movetype.func_180073_d();
    jumpTicks = 0;
  }

  @Override
  protected void entityInit() {
    super.entityInit();
    dataWatcher.addObject(18, (byte) 0);
  }

  @Override
  public IEntityLivingData onSpawnWithEgg(IEntityLivingData livingdata) {
    BiomeGenBase biome = worldObj.getBiomeGenForCoords((int) posX, (int) posZ);
    List<BiomeDictionary.Type> types = Arrays.asList(BiomeDictionary.getTypesForBiome(biome));
    if (types.contains(BiomeDictionary.Type.SANDY)) {
      setRabbitType(RabbitTypes.GOLD.ordinal());
    } else if (types.contains(BiomeDictionary.Type.SNOWY)) {
      setRabbitType(
          rand.nextBoolean() ? RabbitTypes.WHITE.ordinal() : RabbitTypes.WHITE_SPLOTCHED.ordinal());
    } else if (types.contains(BiomeDictionary.Type.PLAINS)
        || types.contains(BiomeDictionary.Type.FOREST)) {
      int type = rand.nextInt(3);
      switch (type) {
        case 0:
          type = RabbitTypes.BLACK.ordinal();
          break;
        case 1:
          type = RabbitTypes.BROWN.ordinal();
          break;
        case 2:
          type = RabbitTypes.SALT.ordinal();
          break;
      }
      setRabbitType(type);
    } else {
      setRabbitType(rand.nextInt(6));
    }
    return super.onSpawnWithEgg(livingdata);
  }

  @Override
  protected boolean isAIEnabled() {
    return true;
  }

  @Override
  protected void updateAITick() {
    // In 1.7.10 this hook runs after navigation, before move and jump helpers.
    super.updateAITick();

    if (rabbitMoveHelper.isUpdating() && rabbitMoveHelper.getSpeed() >= ESCAPE_SPEED) {
      setMoveType(EnumMoveType.SPRINT);
      currentMoveTypeDuration = Math.min(currentMoveTypeDuration, moveType.getDuration());
    } else if (moveType != EntityRabbit.EnumMoveType.ATTACK)
      setMoveType(EntityRabbit.EnumMoveType.HOP);

    if (currentMoveTypeDuration > 0) currentMoveTypeDuration--;

    if (carrotTicks > 0) {
      carrotTicks -= rand.nextInt(3);

      if (carrotTicks < 0) carrotTicks = 0;
    }

    if (onGround) {
      if (!wasOnGround) {
        setJumping(false, EntityRabbit.EnumMoveType.NONE);
        checkLandingDelay();
      }

      EntityJumpHelper jumpHelper = getJumpHelper();

      if (jumpHelper instanceof RabbitJumpHelper) {
        RabbitJumpHelper rabbitJumpHelper = (RabbitJumpHelper) jumpHelper;
        if (!rabbitJumpHelper.getIsJumping()) {
          if (!getNavigator().noPath() && currentMoveTypeDuration == 0) {
            PathEntity pathentity = getNavigator().getPath();
            Vec3 vec3 =
                Vec3.createVectorHelper(
                    rabbitMoveHelper.getX(), rabbitMoveHelper.getY(), rabbitMoveHelper.getZ());

            if (pathentity != null
                && pathentity.getCurrentPathIndex() < pathentity.getCurrentPathLength())
              vec3 = pathentity.getPosition(this);

            calculateRotationYaw(vec3.xCoord, vec3.zCoord);
            doMovementAction(moveType);
          }
        } else if (!rabbitJumpHelper.canJump()) {
          enableJumpControl();
        }
      }
    }

    wasOnGround = onGround;
  }

  private void calculateRotationYaw(double p_175533_1_, double p_175533_3_) {
    rotationYaw =
        (float) (Math.atan2(p_175533_3_ - posZ, p_175533_1_ - posX) * 180.0D / Math.PI) - 90.0F;
  }

  private void enableJumpControl() {
    if (getJumpHelper() instanceof RabbitJumpHelper) {
      RabbitJumpHelper rabbitJumpHelper = (RabbitJumpHelper) getJumpHelper();
      rabbitJumpHelper.setCanJump(true);
    }
  }

  private void disableJumpControl() {
    if (getJumpHelper() instanceof RabbitJumpHelper) {
      RabbitJumpHelper rabbitJumpHelper = (RabbitJumpHelper) getJumpHelper();
      rabbitJumpHelper.setCanJump(false);
    }
  }

  private void updateMoveTypeDuration() {
    currentMoveTypeDuration = getMoveTypeDuration();
  }

  private void checkLandingDelay() {
    updateMoveTypeDuration();
    disableJumpControl();
  }

  @Override
  public void onLivingUpdate() {
    super.onLivingUpdate();

    if (jumpTicks != jumpDuration) {
      if (jumpTicks == 0 && !worldObj.isRemote) worldObj.setEntityState(this, (byte) 1);

      jumpTicks++;
    } else if (jumpDuration != 0) {
      jumpTicks = 0;
      jumpDuration = 0;
    }
  }

  @Override
  protected void applyEntityAttributes() {
    super.applyEntityAttributes();
    getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(3.0);
    getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.3);
  }

  @Override
  public void writeEntityToNBT(NBTTagCompound nbt) {
    super.writeEntityToNBT(nbt);
    nbt.setInteger("RabbitType", getRabbitType());
    nbt.setInteger("MoreCarrotTicks", carrotTicks);
  }

  @Override
  public void readEntityFromNBT(NBTTagCompound nbt) {
    super.readEntityFromNBT(nbt);
    setRabbitType(nbt.getInteger("RabbitType"));
    carrotTicks = nbt.getInteger("MoreCarrotTicks");
  }

  protected String getJumpingSound() {
    return "mbo:rabbit.jump";
  }

  @Override
  protected String getLivingSound() {
    return "mbo:rabbit.ambient";
  }

  @Override
  protected String getHurtSound() {
    return "mbo:rabbit.hurt";
  }

  @Override
  protected String getDeathSound() {
    return "mbo:rabbit.death";
  }

  @Override
  protected void dropFewItems(boolean hitRencently, int fortune) {
    int j = rand.nextInt(2) + rand.nextInt(1 + fortune);

    for (int i = 0; i < j; i++) dropItem(MboItems.rabbitHide, 1);

    j = rand.nextInt(2);

    for (int i = 0; i < j; i++)
      if (isBurning()) dropItem(MboItems.rabbitCooked, 1);
      else dropItem(MboItems.rabbitRaw, 1);

    if (rand.nextInt(100) <= 10 + fortune)
      entityDropItem(new ItemStack(MboItems.rabbitFoot), 0.0F);
  }

  private boolean isRabbitBreedingItem(Item item) {
    return item == Items.carrot
        || item == Items.golden_carrot
        || item == Item.getItemFromBlock(Blocks.yellow_flower);
  }

  @Override
  public boolean isBreedingItem(ItemStack stack) {
    return stack != null && isRabbitBreedingItem(stack.getItem());
  }

  public byte getRabbitType() {
    return dataWatcher.getWatchableObjectByte(18);
  }

  public void setRabbitType(int type) {
    dataWatcher.updateObject(18, (byte) type);
  }

  @Override
  public EntityAgeable createChild(EntityAgeable mate) {
    EntityRabbit baby = new EntityRabbit(worldObj);
    if (mate instanceof EntityRabbit)
      baby.setRabbitType(
          rand.nextBoolean() ? getRabbitType() : ((EntityRabbit) mate).getRabbitType());
    return baby;
  }

  boolean isCarrotEaten() {
    return carrotTicks == 0;
  }

  protected int getMoveTypeDuration() {
    return moveType.getDuration();
  }

  protected void createRunningParticles() {
    //        int i = MathHelper.floor_double(posX);
    //        int j = MathHelper.floor_double(posY - 0.20000000298023224D);
    //        int k = MathHelper.floor_double(posZ);
    //        BlockPos blockpos = new BlockPos(i, j, k);
    //        IBlockState iblockstate = worldObj.getBlockState(blockpos);
    //        Block block = iblockstate.getBlock();
    //
    //        if (block.getRenderType() != -1)
    //            worldObj.spawnParticle(EnumParticleTypes.BLOCK_CRACK, posX + (rand.nextFloat() -
    // 0.5D) * width, this.getEntityBoundingBox().minY + 0.1D, posZ + (rand.nextFloat() - 0.5D) *
    // width, -motionX * 4.0D, 1.5D, -motionZ * 4.0D, new int[] { Block.getStateId(iblockstate) });
  }

  @Override
  public void handleHealthUpdate(byte id) {
    if (id == 1) {
      createRunningParticles();
      jumpDuration = 10;
      jumpTicks = 0;
    } else super.handleHealthUpdate(id);
  }

  class AIEvilAttack extends EntityAIAttackOnCollide {

    public AIEvilAttack() {
      super(EntityRabbit.this, EntityLivingBase.class, 1.4D, true);
    }

    protected double getAttackReachSqr(EntityLivingBase attackTarget) {
      return 4.0F + attackTarget.width;
    }
  }

  class AIPanic extends EntityAIPanic {

    private PathEntity escape;

    AIPanic() {
      super(EntityRabbit.this, ESCAPE_SPEED);
    }

    @Override
    public boolean shouldExecute() {
      escape = null;
      EntityLivingBase threat = getAITarget();
      if (threat != null && !isBurning()) {
        Vec3 from = Vec3.createVectorHelper(threat.posX, threat.posY, threat.posZ);
        Vec3 to = RandomPositionGenerator.findRandomTargetBlockAwayFrom(EntityRabbit.this, 12, 5, from);
        if (to != null) {
          escape = getNavigator().getPathToXYZ(to.xCoord, to.yCoord, to.zCoord);
          if (escape != null && escape.getFinalPathPoint() != null
              && threat.getDistanceSq(escape.getFinalPathPoint().xCoord + .5,
                  escape.getFinalPathPoint().yCoord, escape.getFinalPathPoint().zCoord + .5)
                  > getDistanceSqToEntity(threat)) return true;
          escape = null;
        }
      }
      return super.shouldExecute();
    }

    @Override
    public void startExecuting() {
      currentMoveTypeDuration = 0;
      if (escape != null) getNavigator().setPath(escape, ESCAPE_SPEED);
      else super.startExecuting();
    }

    @Override
    public void updateTask() {
      getNavigator().setSpeed(ESCAPE_SPEED);
    }
  }

  enum EnumMoveType {
    NONE(0.0F, 0.0F, 30, 1),
    HOP(0.8F, 0.2F, 10, 10),
    STEP(1.0F, 0.45F, 14, 14),
    SPRINT(1.75F, 0.4F, 1, 8),
    ATTACK(2.0F, 0.7F, 7, 8);
    private final float speed;
    private final float field_180077_g;
    private final int duration;
    private final int field_180085_i;

    EnumMoveType(float typeSpeed, float p_i45866_4_, int typeDuration, int p_i45866_6_) {
      speed = typeSpeed;
      field_180077_g = p_i45866_4_;
      duration = typeDuration;
      field_180085_i = p_i45866_6_;
    }

    public float getSpeed() {
      return speed;
    }

    public float func_180074_b() {
      return field_180077_g;
    }

    public int getDuration() {
      return duration;
    }

    public int func_180073_d() {
      return field_180085_i;
    }
  }

  public class RabbitJumpHelper extends EntityJumpHelper {

    private final EntityRabbit theEntity;
    private boolean field_180068_d = false;

    public RabbitJumpHelper(EntityRabbit rabbit) {
      super(rabbit);
      theEntity = rabbit;
    }

    public boolean getIsJumping() {
      return isJumping;
    }

    public boolean canJump() {
      return field_180068_d;
    }

    public void setCanJump(boolean p_180066_1_) {
      field_180068_d = p_180066_1_;
    }

    @Override
    public void doJump() {
      if (isJumping) {
        theEntity.doMovementAction(EntityRabbit.EnumMoveType.STEP);
        isJumping = false;
      }
    }
  }

  class RabbitMoveHelper extends EntityMoveHelper {

    private double posX;
    private double posY;
    private double posZ;

    public RabbitMoveHelper() {
      super(EntityRabbit.this);
    }

    @Override
    public void setMoveTo(
        double p_75642_1_, double p_75642_3_, double p_75642_5_, double p_75642_7_) {
      super.setMoveTo(p_75642_1_, p_75642_3_, p_75642_5_, p_75642_7_);
      posX = p_75642_1_;
      posY = p_75642_3_;
      posZ = p_75642_5_;
    }

    public double getX() {
      return posX;
    }

    public double getY() {
      return posY;
    }

    public double getZ() {
      return posZ;
    }

    @Override
    public void onUpdateMoveHelper() {
      // Pause only this tick's input. Clearing navigator speed stalls the entire path.
      if (isUpdating() && onGround && !hopInProgress && !rabbitJumpHelper.getIsJumping())
        super.setMoveTo(posX, posY, posZ, 0.0D);

      super.onUpdateMoveHelper();
    }
  }

  class AIRaidFarm extends EntityAIBase {
    private int delay;
    private int targetX, targetY, targetZ;
    private int timeout;

    AIRaidFarm() {
      setMutexBits(5);
    }

    @Override
    public boolean shouldExecute() {
      if (delay-- > 0
          || carrotTicks > 0
          || !worldObj.getGameRules().getGameRuleBooleanValue("mobGriefing")) return false;
      delay = 200 + rand.nextInt(200);
      int x = MathHelper.floor_double(posX);
      int y = MathHelper.floor_double(posY);
      int z = MathHelper.floor_double(posZ);
      for (int radius = 0; radius <= 16; radius++) {
        for (int dx = -radius; dx <= radius; dx++) {
          for (int dz = -radius; dz <= radius; dz++) {
            for (int dy = -1; dy <= 1; dy++) {
              int cropY = y + dy;
              if (worldObj.getBlock(x + dx, cropY, z + dz) instanceof BlockCarrot
                  && worldObj.getBlockMetadata(x + dx, cropY, z + dz) >= 7) {
                targetX = x + dx;
                targetY = cropY;
                targetZ = z + dz;
                return true;
              }
            }
          }
        }
      }
      return false;
    }

    @Override
    public boolean continueExecuting() {
      return timeout < 1200
          && worldObj.getGameRules().getGameRuleBooleanValue("mobGriefing")
          && worldObj.getBlock(targetX, targetY, targetZ) instanceof BlockCarrot
          && worldObj.getBlockMetadata(targetX, targetY, targetZ) >= 7;
    }

    @Override
    public void startExecuting() {
      timeout = 0;
      getNavigator().tryMoveToXYZ(targetX + 0.5D, targetY, targetZ + 0.5D, 0.7D);
    }

    @Override
    public void updateTask() {
      timeout++;
      getLookHelper()
          .setLookPosition(targetX + 0.5D, targetY, targetZ + 0.5D, 10.0F, getVerticalFaceSpeed());
      if (getDistanceSq(targetX + 0.5D, targetY, targetZ + 0.5D) < 2.0D) {
        worldObj.func_147480_a(targetX, targetY, targetZ, false);
        carrotTicks = 100;
        delay = 10;
      } else if (timeout % 40 == 0) {
        getNavigator().tryMoveToXYZ(targetX + 0.5D, targetY, targetZ + 0.5D, 0.7D);
      }
    }
  }

  private enum RabbitTypes {
    BROWN,
    WHITE,
    BLACK,
    WHITE_SPLOTCHED,
    GOLD,
    SALT
  }
}
