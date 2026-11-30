package ru.givler.mbo.entity.ai;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

/** Follow the current target instead of limiting melee revenge to players. */
public final class EntityAISkeletonMeleeAttack extends EntityAIAttackOnCollide {
  private final EntityCreature skeleton;
  private final double speed;
  private final boolean longMemory;
  private int attackCooldown, pathCooldown;

  public EntityAISkeletonMeleeAttack(
      EntityCreature skeleton, Class targetClass, double speed, boolean memory) {
    super(skeleton, speed, memory);
    this.skeleton = skeleton;
    this.speed = speed;
    this.longMemory = memory;
  }

  @Override
  public boolean shouldExecute() {
    EntityLivingBase target = skeleton.getAttackTarget();
    // A visible target may still be reachable after the next navigation retry.
    return canFight(target)
        && (skeleton.getEntitySenses().canSee(target) || super.shouldExecute());
  }

  @Override
  public boolean continueExecuting() {
    EntityLivingBase target = skeleton.getAttackTarget();
    return canFight(target)
        && (skeleton.getEntitySenses().canSee(target) || super.continueExecuting());
  }

  @Override
  public void startExecuting() {
    pathCooldown = 0;
    EntityLivingBase target = skeleton.getAttackTarget();
    if (target != null && !skeleton.getEntitySenses().canSee(target)) super.startExecuting();
  }

  @Override
  public void updateTask() {
    EntityLivingBase target = skeleton.getAttackTarget();
    if (!canFight(target)) return;
    skeleton.getLookHelper().setLookPositionWithEntity(target, 30F, 30F);
    boolean canHit = canHit(target);
    if (canHit) {
      skeleton.getNavigator().clearPathEntity();
      pathCooldown = 0;
    } else if (--pathCooldown <= 0) {
      skeleton.getNavigator().tryMoveToEntityLiving(target, speed);
      pathCooldown = 4 + skeleton.getRNG().nextInt(7);
    }
    if (attackCooldown > 0) attackCooldown--;
    if (attackCooldown == 0 && canHit) {
      attackCooldown = 20;
      skeleton.swingItem();
      skeleton.attackEntityAsMob(target);
    }
  }

  private boolean canFight(EntityLivingBase target) {
    ItemStack held = skeleton.getHeldItem();
    return target != null
        && target.isEntityAlive()
        && (!longMemory
            || skeleton.isWithinHomeDistance(
                MathHelper.floor_double(target.posX),
                MathHelper.floor_double(target.posY),
                MathHelper.floor_double(target.posZ)))
        && (held == null || !EntityAISkeletonBowAttack.isBow(held.getItem()));
  }

  private boolean canHit(EntityLivingBase target) {
    double reach = skeleton.width * 2D;
    return target != null
        && skeleton.getDistanceSq(target.posX, target.boundingBox.minY, target.posZ)
            <= reach * reach + target.width
        && skeleton.getEntitySenses().canSee(target);
  }
}
