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
    Unsafe unsafe=(Unsafe)field.get(null);
    Field loader=cpw.mods.fml.common.Loader.class.getDeclaredField("instance");
    loader.setAccessible(true);
    loader.set(null,unsafe.allocateInstance(cpw.mods.fml.common.Loader.class));
    Field mods=cpw.mods.fml.common.Loader.class.getDeclaredField("namedMods");
    mods.setAccessible(true);
    mods.set(loader.get(null),new java.util.HashMap<>());
    net.minecraft.init.Bootstrap.func_151354_b();
    FlatWorld world = (FlatWorld) unsafe.allocateInstance(FlatWorld.class);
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
    for (int tick = 0; tick < 6; tick++) {
      rabbit.onGround = tick != 1;
      panic.updateTask();
      rabbit.getNavigator().onUpdateNavigation();
      rabbit.updateAITick();
      rabbit.getMoveHelper().onUpdateMoveHelper();
      rabbit.getJumpHelper().doJump();
      if ((tick == 0 || tick == 5) && (!rabbit.hopInProgress || rabbit.getAIMoveSpeed() < .6F))
        throw new AssertionError("Escape stalled at tick " + tick);
      if(tick==0 || tick==5) {
        rabbit.jump();
        if(Math.abs(rabbit.motionY-.3)>1e-5) throw new AssertionError("Escape jump height");
      } else if(tick>=2 && (rabbit.hopInProgress || rabbit.getAIMoveSpeed()!=0))
        throw new AssertionError("Moved during landing pause");
      if(world.hops!=(tick==5?2:1)) throw new AssertionError("Repeated hop sound");
    }
    EntityRabbit calm=new EntityRabbit(world);
    calm.setPosition(0,64,0);
    calm.onGround=true;
    for(int tick=0;tick<=10;tick++) {
      calm.getMoveHelper().setMoveTo(6,64,0,.6);
      calm.updateAITick();
      calm.getMoveHelper().onUpdateMoveHelper();
      calm.getJumpHelper().doJump();
      if(calm.hopInProgress!=(tick==10)) throw new AssertionError("Walking delay "+tick);
    }
    calm.jump();
    if(Math.abs(calm.motionY-.2)>1e-5 || world.hops!=3) throw new AssertionError("Walking hop");
    calm.isCollidedHorizontally=true;
    calm.jump();
    if(Math.abs(calm.motionY-.5)>1e-5) throw new AssertionError("Obstacle hop");
    measure(world, .6, .15, .5);
    measure(world, 1, .5, 1.2);
    measure(world, 2.2, 3, 5);
    System.out.println("Rabbit escape, landing pauses, hop heights and sounds passed");
  }

  // Use vanilla travel, acceleration, gravity and drag; only replace the world collision query.
  private static void measure(FlatWorld world, double speed, double minSpeed, double maxSpeed) {
    class Runner extends EntityRabbit {
      Runner(FlatWorld w) { super(w); }
      @Override public void moveEntity(double dx,double dy,double dz) {
        onGround=dy<=0 && posY+dy<=64;
        setPosition(posX+dx,Math.max(64,posY+dy),posZ+dz);
        if(onGround) motionY=0;
      }
      void step(double multiplier) {
        getMoveHelper().setMoveTo(0,64,1000,multiplier);
        updateAITick();
        getMoveHelper().onUpdateMoveHelper();
        getJumpHelper().doJump();
        if(isJumping && onGround) jump();
        moveEntityWithHeading(0,moveForward*.98F);
      }
    }
    Runner r=new Runner(world);
    r.setPosition(0,64,0);
    r.onGround=true;
    int first=world.hops;
    double peak=0;
    for(int t=0;t<400;t++) {
      double before=r.posZ;
      r.step(speed);
      peak=Math.max(peak,r.posZ-before);
    }
    double average = r.posZ / 20; // 400 ticks at 20 TPS
    int hops = world.hops - first;
    System.out.println("Travel " + speed + " average=" + average + " peak=" + peak * 20 + " hops=" + hops);
    if (average < minSpeed || average > maxSpeed || peak * 20 > 10 || hops < 15 || hops > 40)
      throw new AssertionError("Rabbit travel or hop cadence out of range at " + speed);
  }

  private static final class FlatWorld extends WorldServer {
    private static final Block AIR = new Block(Material.air) {};
    FlatWorld() { super(null, null, "rabbit", 0, null, new Profiler()); }
    @Override public Block getBlock(int x, int y, int z) { return AIR; }
    @Override public float getLightBrightness(int x, int y, int z) { return 1; }
    int hops;
    @Override public void playSoundAtEntity(Entity e, String sound, float volume, float pitch) {
      if ("mbo:rabbit.jump".equals(sound)) hops++;
    }
    @Override public PathEntity getEntityPathToXYZ(Entity e, int x, int y, int z, float range,
        boolean doors, boolean breakDoors, boolean water, boolean swim) {
      return new PathEntity(new PathPoint[] {new PathPoint(x, 64, z)});
    }
  }
}
