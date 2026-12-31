package ru.givler.mbo.entity.fauna;

import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.util.MathHelper;

/** Server-side steering. Pick short air waypoints, then approach an actual landing surface. */
final class DuckFlight {
  static final byte REST = 0, LIFT = 1, CRUISE = 2, GLIDE = 3, FLARE = 4;
  private static final int[] APPROACH = {0, -32, 32, -65, 65};
  private final EntityMBODuck bird;
  private final Random random;
  private int age, approachAt, nextWaypoint, turn, paddle;
  private double goalX, goalY, goalZ, altitude, heading;
  private boolean landing;

  DuckFlight(EntityMBODuck bird, double yaw, boolean wet) {
    this.bird = bird;
    random = bird.getRNG();
    heading = yaw;
    paddle = wet ? 5 : 0;
    approachAt = 72 + random.nextInt(60);
    altitude = bird.posY + 4 + random.nextInt(4);
    turn = random.nextBoolean() ? 1 : -1;
    aim(yaw, 11, altitude);
    nextWaypoint = 23;
    bird.getNavigator().clearPathEntity();
  }

  private void aim(double angle, double distance, double y) {
    goalX = bird.posX - Math.sin(angle) * distance;
    goalZ = bird.posZ + Math.cos(angle) * distance;
    goalY = y;
  }

  private boolean clear(double angle, double range, double rise) {
    double x = -Math.sin(angle) * range, z = Math.cos(angle) * range;
    if (!bird.worldObj.blockExists(MathHelper.floor_double(bird.posX+x),
        MathHelper.floor_double(bird.posY+rise), MathHelper.floor_double(bird.posZ+z))) return false;
    return bird.worldObj.getCollidingBoundingBoxes(bird, bird.boundingBox.addCoord(x,rise,z)).isEmpty();
  }

  private boolean findLanding() {
    double best = Double.POSITIVE_INFINITY;
    int top = MathHelper.floor_double(bird.posY);
    for (int offset : APPROACH) {
      double angle = heading + Math.toRadians(offset);
      int x = MathHelper.floor_double(bird.posX - Math.sin(angle)*12);
      int z = MathHelper.floor_double(bird.posZ + Math.cos(angle)*12);
      if (!bird.worldObj.blockExists(x,top,z)) continue;
      for (int y = top; y >= top-18; y--) {
        Material surface = bird.worldObj.getBlock(x,y,z).getMaterial();
        if (!surface.isLiquid() && !surface.blocksMovement()) continue;
        boolean pond = surface == Material.water;
        if ((!pond && !surface.isSolid()) || y >= top || !bird.worldObj.isAirBlock(x,y+1,z)
            || !bird.worldObj.isAirBlock(x,y+2,z)) break;
        double cost = Math.abs(offset)*.04 + (pond ? 0 : 6) + (top-y)*.15;
        if (cost < best) {
          goalX = x+.5;
          goalZ = z+.5;
          goalY = y + (pond ? .68 : 1.0);
          best = cost;
        }
        break;
      }
    }
    return best < Double.POSITIVE_INFINITY;
  }

  private void steerAroundObstacle() {
    landing = false;
    nextWaypoint = age+16;
    if (clear(heading,0,2.4)) {
      // Climb before committing to a turn. Keep the same turn direction along a wall.
      aim(heading + turn*.48, 7, bird.posY+2.5);
    } else {
      double side = heading + turn*1.45;
      if (!clear(side,2,0)) {
        turn = -turn;
        side = heading + turn*1.45;
      }
      aim(clear(side,2,0) ? side : heading+Math.PI, 7, bird.posY);
    }
  }

  byte tick() {
    if (age > paddle+5 && (bird.onGround || bird.isInWater())) return REST;
    if (age >= nextWaypoint && !landing) {
      if (age >= approachAt) landing = findLanding();
      if (!landing) {
        if (random.nextInt(3)==0) turn = -turn;
        if (age >= approachAt) altitude = bird.posY - 3;
        aim(heading + turn*(.38 + random.nextDouble()*.75), 9+random.nextInt(6),
            altitude + random.nextDouble()*2 - 1);
        nextWaypoint = age + 18 + random.nextInt(14);
      }
    }

    boolean blocked = bird.isCollidedHorizontally ||
        (age%3 == 0 && !clear(heading, 2.6, 0));
    if (blocked) steerAroundObstacle();
    if (bird.isCollidedVertically && !bird.onGround) goalY = bird.posY - .5;
    double x = goalX-bird.posX, z = goalZ-bird.posZ;
    double distance = Math.sqrt(x*x+z*z);
    double delta = Math.atan2(-x,z)-heading;
    double turnAngle = Math.atan2(Math.sin(delta), Math.cos(delta));
    heading += MathHelper.clamp_double(turnAngle,-.15,.15);
    double dy = goalY-bird.posY;
    boolean flare = landing && distance < 3.5;
    double speed = landing ? MathHelper.clamp_double(distance*.085,.045,.34) : .39;
    double rise = MathHelper.clamp_double(dy*.15,-.20,.22);
    if (age < paddle) {
      speed = .16 + .035*age;
      rise = .012;
    } else if (landing) {
      rise = MathHelper.clamp_double(dy*.41/Math.max(2,distance),-.27,.08);
      if (distance < 1.4) {
        speed = 0;
        rise = Math.min(-.09,rise);
      }
    }
    if (blocked) speed = .05;
    double blend = blocked ? .57 : .23;
    bird.motionX += (-Math.sin(heading)*speed - bird.motionX)*blend;
    bird.motionZ += (Math.cos(heading)*speed - bird.motionZ)*blend;
    bird.motionY += (rise - bird.motionY)*.32;
    AquaticMovement.face(bird,bird.motionX,bird.motionZ,16);
    bird.moveEntity(bird.motionX,bird.motionY,bird.motionZ);
    bird.fallDistance = 0;
    age++;
    if (bird.onGround || age > 320) return REST;
    if (flare) return FLARE;
    if (age <= paddle+12 || bird.motionY > .10) return LIFT;
    return landing || bird.motionY < -.08 ? GLIDE : CRUISE;
  }
}
