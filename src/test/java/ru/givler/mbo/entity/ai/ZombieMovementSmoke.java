package ru.givler.mbo.entity.ai;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderSurface;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

public final class ZombieMovementSmoke {
  static class Level extends WorldServer {
    double height;
    Level() { super(null, null, "test", 0, null, null); }
    @Override public List func_147461_a(AxisAlignedBB box) {
      AxisAlignedBB obstacle = AxisAlignedBB.getBoundingBox(1, 64, 0, 2, 64 + height, 1);
      return height > 0 && obstacle.intersectsWith(box)
          ? Collections.singletonList(obstacle) : Collections.emptyList();
    }
  }

  static class Mob extends EntityZombie {
    boolean jump;
    Mob(World world) { super(world); }
    @Override public boolean handleLavaMovement() { return false; }
    @Override public boolean isOnLadder() { return false; }
    @Override public void setJumping(boolean value) { jump = value; }
  }

  public static void main(String[] args) throws Exception {
    Field field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
    field.setAccessible(true);
    Level level = (Level) ((sun.misc.Unsafe) field.get(null)).allocateInstance(Level.class);
    level.rand = new Random(1);
    Field provider = World.class.getDeclaredField("provider");
    provider.setAccessible(true);
    provider.set(level, new WorldProviderSurface());
    Mob mob = new Mob(level);
    mob.setPosition(.65, 64, .5);
    mob.onGround = true;
    mob.stepHeight = .5F;
    new ZombieMoveHelper.Events().onJoin(new EntityJoinWorldEvent(mob, level));
    for (double height : new double[] {1, 0, .0625, .5, .75}) {
      level.height = height;
      mob.getMoveHelper().setMoveTo(1.5, 65, .5, 1);
      mob.getMoveHelper().onUpdateMoveHelper();
      mob.getJumpHelper().doJump();
      if (mob.jump != (height > mob.stepHeight)) throw new AssertionError("height " + height);
    }
  }
}
