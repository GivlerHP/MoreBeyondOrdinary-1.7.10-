package ru.givler.mbo.entity.fauna;

import java.lang.reflect.Field;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.profiler.Profiler;
import net.minecraft.world.WorldServer;
import sun.misc.Unsafe;

/** Exercise navigation and both movement helpers in 1.7.10 tick order on flat terrain. */
public final class RabbitEscapeSmoke {
  public static void main(String[] args) throws Exception {
    Field field = Unsafe.class.getDeclaredField("theUnsafe");
    field.setAccessible(true);
    FlatWorld world = (FlatWorld) ((Unsafe) field.get(null)).allocateInstance(FlatWorld.class);
    Field provider = net.minecraft.world.World.class.getDeclaredField("provider");
    provider.setAccessible(true);
    provider.set(world, new net.minecraft.world.WorldProviderSurface());
    world.rand = new Random(1);
    final EntityRabbit[] threat = new EntityRabbit[1];
    EntityRabbit rabbit = new EntityRabbit(world) {
      @Override public EntityRabbit getAITarget() { return threat[0]; }
    };
    EntityRabbit attacker = new EntityRabbit(world);
    rabbit.getRNG().setSeed(42);
    rabbit.setPosition(0, 64, 0);
    attacker.setPosition(-2, 64, 0);
    rabbit.onGround = true;
    rabbit.updateAITick(); // start a normal landing pause
    EntityRabbit.AIPanic panic = rabbit.new AIPanic();
    if (panic.shouldExecute()) throw new AssertionError("Calm rabbit panicked");
    threat[0] = attacker;
    if (!panic.shouldExecute()) throw new AssertionError("No escape after attack");
    panic.startExecuting();
    PathPoint end = rabbit.getNavigator().getPath().getFinalPathPoint();
    if (end.xCoord < 0) throw new AssertionError("Rabbit ran towards attacker");
    for (int tick = 0; tick < 4; tick++) {
      rabbit.onGround = tick != 1;
      panic.updateTask();
      rabbit.getNavigator().onUpdateNavigation();
      rabbit.updateAITick();
      rabbit.getMoveHelper().onUpdateMoveHelper();
      rabbit.getJumpHelper().doJump();
      if ((tick == 0 || tick == 3) && (!rabbit.hopInProgress || rabbit.getAIMoveSpeed() < .6F))
        throw new AssertionError("Escape stalled at tick " + tick);
    }
    System.out.println("Rabbit escape and second hop passed");
  }

  private static final class FlatWorld extends WorldServer {
    private static final Block AIR = new Block(Material.air) {};
    FlatWorld() { super(null, null, "rabbit", 0, null, new Profiler()); }
    @Override public Block getBlock(int x, int y, int z) { return AIR; }
    @Override public float getLightBrightness(int x, int y, int z) { return 1; }
    @Override public void playSoundAtEntity(Entity e, String sound, float volume, float pitch) {}
    @Override public PathEntity getEntityPathToXYZ(Entity e, int x, int y, int z, float range,
        boolean doors, boolean breakDoors, boolean water, boolean swim) {
      return new PathEntity(new PathPoint[] {new PathPoint(x, 64, z)});
    }
  }
}
