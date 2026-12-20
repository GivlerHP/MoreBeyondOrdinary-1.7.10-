package ru.givler.mbo.entity.ai;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import java.lang.reflect.Field;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

public final class ZombieMoveHelper extends EntityMoveHelper {
  private static final Field MOVE_HELPER =
      ReflectionHelper.findField(EntityLiving.class, "moveHelper", "field_70765_h");
  private final EntityZombie zombie;

  public static final class Events {
    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent event) {
      if (event.world.isRemote || !(event.entity instanceof EntityZombie)) return;
      EntityZombie mob = (EntityZombie) event.entity;
      if (mob.getMoveHelper().getClass() != EntityMoveHelper.class) return;
      try {
        MOVE_HELPER.set(mob, new ZombieMoveHelper(mob));
      } catch (IllegalAccessException failure) {
        throw new IllegalStateException("Cannot install zombie movement helper", failure);
      }
    }
  }

  private ZombieMoveHelper(EntityZombie zombie) {
    super(zombie);
    this.zombie = zombie;
  }

  @Override
  public void setMoveTo(double x, double y, double z, double speed) {
    double dx = x - zombie.posX;
    double dz = z - zombie.posZ;
    int floor = MathHelper.floor_double(zombie.boundingBox.minY + 0.5D);
    // Vanilla requests a jump for a higher nearby waypoint even on walkable decorations.
    if (y > floor && dx * dx + dz * dz < 1.0D && zombie.onGround
        && !zombie.isInWater() && !zombie.handleLavaMovement() && !zombie.isOnLadder()) {
      AxisAlignedBB probe = zombie.boundingBox.addCoord(dx, 0, dz);
      probe.maxY = probe.minY + 1.0D;
      probe.minY += zombie.stepHeight + 1.0E-6D;
      if (probe.minY >= probe.maxY || zombie.worldObj.func_147461_a(probe).isEmpty()) {
        y = floor;
      }
    }
    super.setMoveTo(x, y, z, speed);
  }
}
