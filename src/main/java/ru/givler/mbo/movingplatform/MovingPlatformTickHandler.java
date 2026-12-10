package ru.givler.mbo.movingplatform;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Broad-phase platform collision pass with cached active platforms and surface blocks. */
public final class MovingPlatformTickHandler {
  private static final Map<World, Set<EntityMovingPlatform>> ACTIVE =
      new WeakHashMap<World, Set<EntityMovingPlatform>>();
  private static final Map<World, Map<UUID, Integer>> CARRIERS =
      new WeakHashMap<World, Map<UUID, Integer>>();
  private static final Map<World, Map<Entity, Integer>> ENTITY_CARRIERS =
      new WeakHashMap<World, Map<Entity, Integer>>();
  private static final Map<World, Map<Entity, RideOffset>> CLIENT_OFFSETS =
      new WeakHashMap<World, Map<Entity, RideOffset>>();

  public static void track(EntityMovingPlatform platform) {
    if (platform.worldObj == null) return;
    Set<EntityMovingPlatform> set = ACTIVE.get(platform.worldObj);
    if (set == null) {
      set = Collections.newSetFromMap(new IdentityHashMap<EntityMovingPlatform, Boolean>());
      ACTIVE.put(platform.worldObj, set);
    }
    set.add(platform);
  }
  /** Add thin moving model walls to vanilla's swept movement, on client and server. */
  public static java.util.List addDecorCollisions(java.util.List result,World world,Entity entity,AxisAlignedBB query) {
    if(entity instanceof EntityMovingPlatform)return result;
    Set<EntityMovingPlatform> platforms=ACTIVE.get(world);
    if(platforms==null)return result;
    for(EntityMovingPlatform platform:platforms) {
      if(platform.isDead||!platform.isCollisionActive()||!bounds(platform).expand(.01,.01,.01).intersectsWith(query))continue;
      for(PlatformBlock b:platform.getOuterBlocks()) {
        if(!(b.block instanceof ru.givler.mbo.block.BlockDecorModel)&&!(b.block instanceof ru.givler.mbo.block.model.BlockModelCollision))continue;
        AxisAlignedBB box=blockBox(platform,b);
        if(box!=null&&box.intersectsWith(query))result.add(box);
      }
    }
    return result;
  }

  public static void untrack(EntityMovingPlatform platform) {
    World world = platform.worldObj;
    if (world == null) return;
    Set<EntityMovingPlatform> set = ACTIVE.get(world);
    if (set != null) set.remove(platform);
    int entityId = platform.getEntityId();
    Map<UUID, Integer> players = CARRIERS.get(world);
    if (players != null) removeCarrierId(players, entityId);
    Map<Entity, Integer> entities = ENTITY_CARRIERS.get(world);
    if (entities != null) removeCarrierId(entities, entityId);
    Map<Entity, RideOffset> offsets = CLIENT_OFFSETS.get(world);
    if (offsets != null) {
      for (Iterator<Map.Entry<Entity, RideOffset>> it = offsets.entrySet().iterator();
          it.hasNext(); ) if (it.next().getValue().platformId == entityId) it.remove();
    }
  }

  private static <K> void removeCarrierId(Map<K, Integer> map, int entityId) {
    for (Iterator<Map.Entry<K, Integer>> it = map.entrySet().iterator(); it.hasNext(); )
      if (it.next().getValue().intValue() == entityId) it.remove();
  }

  @SubscribeEvent
  public void onPlayerLogout(cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent event) {
    if (event.player == null || event.player.worldObj == null) return;
    Map<UUID, Integer> carriers = CARRIERS.get(event.player.worldObj);
    if (carriers != null) carriers.remove(event.player.getUniqueID());
  }

  @SubscribeEvent
  public void onServerTick(TickEvent.ServerTickEvent event) {
    if (event.phase != TickEvent.Phase.END) return;
    MinecraftServer server = MinecraftServer.getServer();
    if (server == null || server.worldServers == null) return;
    for (WorldServer world : server.worldServers) if (world != null) processWorld(world);
  }

  public static void processWorld(World world) {
    if (world.isRemote) return;
    Set<EntityMovingPlatform> platforms = ACTIVE.get(world);
    if (platforms == null || platforms.isEmpty()) return;
    Map<UUID, Integer> carriers = CARRIERS.get(world);
    if (carriers == null) {
      carriers = new java.util.HashMap<UUID, Integer>();
      CARRIERS.put(world, carriers);
    }
    Map<Entity, Integer> entityCarriers = entityCarriers(world);
    for (Iterator<EntityMovingPlatform> it = platforms.iterator(); it.hasNext(); ) {
      EntityMovingPlatform platform = it.next();
      if (platform == null || platform.isDead || platform.worldObj != world) {
        it.remove();
        continue;
      }
      if (!platform.isCollisionActive()) continue;
      processServerPlatform(platform, carriers, entityCarriers);
    }
  }

  /** Applies the final platform displacement before its blocks replace the moving snapshot. */
  public static void processServerArrival(EntityMovingPlatform platform) {
    World world = platform.worldObj;
    if (world == null || world.isRemote) return;
    Map<UUID, Integer> carriers = CARRIERS.get(world);
    if (carriers == null) {
      carriers = new java.util.HashMap<UUID, Integer>();
      CARRIERS.put(world, carriers);
    }
    processServerPlatform(platform, carriers, entityCarriers(world));
  }

  private static void processServerPlatform(
      EntityMovingPlatform platform, Map<UUID, Integer> carriers,
      Map<Entity, Integer> entityCarriers) {
    AxisAlignedBB broad = bounds(platform).expand(1.5D, 2.5D, 1.5D);
    for (Object object : platform.worldObj.getEntitiesWithinAABBExcludingEntity(platform, broad)) {
      if (!(object instanceof Entity)) continue;
      Entity entity = (Entity) object;
      if (entity instanceof EntityMovingPlatform
          || entity.isDead
          || entity.boundingBox == null
          || !entity.boundingBox.intersectsWith(broad)) continue;
      if (entity instanceof IProjectile) {
        stopProjectile(entity, platform);
        continue;
      }
      if (entity instanceof EntityPlayer)
        processPlayer((EntityPlayer) entity, platform, carriers);
      else processEntity(entity, platform, entityCarriers, null, false);
    }
  }

  public static void processClientArrival(EntityMovingPlatform platform, EntityPlayer player) {
    World world = platform.worldObj;
    if (world == null || !world.isRemote) return;
    if (player == null || player.worldObj != world) return;
    Map<UUID, Integer> carriers = CARRIERS.get(world);
    if (carriers == null) {
      carriers = new java.util.HashMap<UUID, Integer>();
      CARRIERS.put(world, carriers);
    }
    if (player.boundingBox.intersectsWith(bounds(platform).expand(1.5D, 2.5D, 1.5D)))
      processPlayer(player, platform, carriers);
  }

  public static void processClientPlayer(World world, EntityPlayer player) {
    if (world == null || player == null) return;
    Set<EntityMovingPlatform> platforms = ACTIVE.get(world);
    if (platforms == null || platforms.isEmpty()) return;
    Map<UUID, Integer> carriers = CARRIERS.get(world);
    if (carriers == null) {
      carriers = new java.util.HashMap<UUID, Integer>();
      CARRIERS.put(world, carriers);
    }
    for (EntityMovingPlatform platform : platforms)
      if (platform != null
          && !platform.isDead
          && platform.isCollisionActive()
          && player.boundingBox.intersectsWith(bounds(platform).expand(1.5D, 2.5D, 1.5D)))
        processPlayer(player, platform, carriers);
    Map<Entity, Integer> entityCarriers = entityCarriers(world);
    Map<Entity, RideOffset> offsets = clientOffsets(world);
    for (EntityMovingPlatform platform : platforms)
      if (platform != null && !platform.isDead && platform.isCollisionActive()) {
        AxisAlignedBB broad = bounds(platform).expand(1.5D, 2.5D, 1.5D);
        for (Object object : world.getEntitiesWithinAABBExcludingEntity(platform, broad))
          if (object instanceof Entity
              && object != player
              && !(object instanceof EntityMovingPlatform)
              && !(object instanceof IProjectile)) {
            Entity entity = (Entity) object;
            if (!entity.isDead
                && entity.boundingBox != null
                && entity.boundingBox.intersectsWith(broad))
              processEntity(entity, platform, entityCarriers, offsets, true);
          }
      }
  }

  private static Map<Entity, Integer> entityCarriers(World world) {
    Map<Entity, Integer> map = ENTITY_CARRIERS.get(world);
    if (map == null) {
      map = new WeakHashMap<Entity, Integer>();
      ENTITY_CARRIERS.put(world, map);
    }
    return map;
  }

  private static Map<Entity, RideOffset> clientOffsets(World world) {
    Map<Entity, RideOffset> map = CLIENT_OFFSETS.get(world);
    if (map == null) {
      map = new WeakHashMap<Entity, RideOffset>();
      CLIENT_OFFSETS.put(world, map);
    }
    return map;
  }

  private static AxisAlignedBB bounds(EntityMovingPlatform p) {
    double minX = Math.min(p.prevPosX, p.posX),
        minY = Math.min(p.prevPosY, p.posY),
        minZ = Math.min(p.prevPosZ, p.posZ);
    double maxX = Math.max(p.prevPosX, p.posX) + p.getSizeX(),
        maxY = Math.max(p.prevPosY, p.posY) + p.getSizeY(),
        maxZ = Math.max(p.prevPosZ, p.posZ) + p.getSizeZ();
    return AxisAlignedBB.getBoundingBox(minX, minY, minZ, maxX, maxY, maxZ);
  }

  private static void stopProjectile(Entity projectile, EntityMovingPlatform platform) {
    Vec3
        from =
            Vec3.createVectorHelper(projectile.prevPosX, projectile.prevPosY, projectile.prevPosZ),
        to = Vec3.createVectorHelper(projectile.posX, projectile.posY, projectile.posZ);
    for (PlatformBlock block : platform.getOuterBlocks()) {
      AxisAlignedBB raw = blockBox(platform, block);
      if (raw == null) continue;
      AxisAlignedBB box = raw.expand(.15D, .15D, .15D);
      if (box.isVecInside(to) || box.calculateIntercept(from, to) != null) {
        projectile.setDead();
        return;
      }
    }
  }

  private static void processEntity(
      Entity entity,
      EntityMovingPlatform platform,
      Map<Entity, Integer> carriers,
      Map<Entity, RideOffset> offsets,
      boolean clientOnly) {
    double dx = platform.posX - platform.prevPosX,
        dy = platform.posY - platform.prevPosY,
        dz = platform.posZ - platform.prevPosZ;
    Integer previous = carriers.get(entity);
    if (previous != null && previous.intValue() == platform.getEntityId() && entity.motionY > .1D) {
      carriers.remove(entity);
      if (offsets != null) offsets.remove(entity);
      return;
    }
    RideOffset ride = offsets == null ? null : offsets.get(entity);
    if (clientOnly
        && previous != null
        && previous.intValue() == platform.getEntityId()
        && ride != null
        && ride.platformId == platform.getEntityId()) {
      ride.x += entity.motionX;
      ride.z += entity.motionZ;
      entity.setPosition(platform.posX + ride.x, entity.posY, platform.posZ + ride.z);
    }
    double feet = feet(entity);
    for (PlatformBlock block : platform.getTopBlocks()) {
      AxisAlignedBB box = blockBox(platform, block);
      if (box == null) continue;
      // Server passengers still occupy last tick's horizontal position here.
      // At an edge the new floor can already have moved out from under them.
      if (!overlapXZ(entity, box)) {
        boolean carriedFromOldSurface = !clientOnly && previous != null
            && previous.intValue() == platform.getEntityId()
            && overlapXZ(entity, box.getOffsetBoundingBox(-dx, 0D, -dz));
        if (!carriedFromOldSurface) continue;
      }
      double oldTop = platform.clipCollisionTop(platform.prevPosY + block.y + block.maxY),
          newTop = box.maxY;
      double oldGap = previousFeet(entity) - oldTop, newGap = feet - newTop;
      boolean remembered =
          previous != null
              && previous.intValue() == platform.getEntityId()
              && newGap >= -.65D - Math.abs(dy)
              && newGap <= .3D + Math.abs(dy);
      boolean landing =
          oldGap >= -.12D && newGap <= .18D && newGap >= -.55D && entity.motionY <= .2D;
      boolean resting = newGap >= -.35D && newGap <= .12D && entity.motionY <= .05D;
      if (remembered || landing || resting) {
        boolean vanillaGrounded = entity.onGround;
        snapFeet(entity, newTop);
        entity.moveEntity(clientOnly ? 0D : dx, 0D, clientOnly ? 0D : dz);
        if (entity.motionY < 0D) entity.motionY = 0D;
        entity.onGround = true;
        entity.fallDistance = 0;
        if (!vanillaGrounded && entity instanceof net.minecraft.entity.item.EntityItem) {
          // EntityItem already applied air drag because this virtual floor is
          // absent from vanilla's world blocks. Supply the missing ground
          // friction, retaining the material's slipperiness (including ice).
          entity.motionX *= block.block.slipperiness;
          entity.motionZ *= block.block.slipperiness;
        }
        carriers.put(entity, platform.getEntityId());
        if (clientOnly) {
          if (ride == null || ride.platformId != platform.getEntityId()) {
            ride = new RideOffset(platform.getEntityId(),entity.posX-platform.posX,entity.posZ-platform.posZ);
            offsets.put(entity,ride);
          }
          if (entity instanceof EntityLivingBase) {
            EntityLivingBase living=(EntityLivingBase)entity;
            if (ride.animation == null)
              ride.animation=new PassengerWalkAnimation(ride.x,ride.z,living.limbSwing,living.prevLimbSwingAmount);
            ride.animation.update(ride.x,ride.z);
            living.prevLimbSwingAmount=ride.animation.previousAmount;
            living.limbSwingAmount=ride.animation.amount;
            living.limbSwing=ride.animation.phase;
          }
        }
        return;
      }
    }
    if (previous != null && previous.intValue() == platform.getEntityId()) {
      carriers.remove(entity);
      if (offsets != null) offsets.remove(entity);
    }
    if (clientOnly) return;
    if (dx == 0D && dy == 0D && dz == 0D) {
      resolveSideCollision(entity, platform);
      return;
    }
    for (PlatformBlock block : platform.getOuterBlocks()) {
      AxisAlignedBB box = blockBox(platform, block);
      if (box == null) continue;
      if (!entity.boundingBox.intersectsWith(box)) continue;
      double beforeX = entity.posX, beforeY = entity.posY, beforeZ = entity.posZ;
      double pushX =
          dx > 0
              ? box.maxX - entity.boundingBox.minX
              : dx < 0 ? box.minX - entity.boundingBox.maxX : 0D;
      double pushY =
          dy > 0
              ? box.maxY - entity.boundingBox.minY
              : dy < 0 ? box.minY - entity.boundingBox.maxY : 0D;
      double pushZ =
          dz > 0
              ? box.maxZ - entity.boundingBox.minZ
              : dz < 0 ? box.minZ - entity.boundingBox.maxZ : 0D;
      entity.moveEntity(pushX, pushY, pushZ);
      boolean blocked =
          Math.abs(entity.posX - beforeX - pushX) > .02D
              || Math.abs(entity.posY - beforeY - pushY) > .02D
              || Math.abs(entity.posZ - beforeZ - pushZ) > .02D;
      if (blocked && entity instanceof EntityLivingBase && entity.ticksExisted % 10 == 0)
        entity.attackEntityFrom(DamageSource.inWall, 4F);
      if (dy > 0) {
        entity.onGround = true;
        entity.fallDistance = 0;
      }
      return;
    }
  }

  private static void processPlayer(
      EntityPlayer player, EntityMovingPlatform platform, Map<UUID, Integer> carriers) {
    UUID id = player.getUniqueID();
    Integer previous = carriers.get(id);
    double feet = feet(player), head = player.boundingBox.maxY;
    double dx = platform.posX - platform.prevPosX,
        dy = platform.posY - platform.prevPosY,
        dz = platform.posZ - platform.prevPosZ;
    if (previous != null
        && previous.intValue() == platform.getEntityId()
        && player.motionY > .05D) {
      carriers.remove(id);
      return;
    }
    for (PlatformBlock block : platform.getBottomBlocks()) {
      AxisAlignedBB box = blockBox(platform, block);
      if (box == null) continue;
      double bottom = platform.posY + block.y + block.minY,
          oldBottom = platform.prevPosY + block.y + block.minY;
      if (overlapXZ(player, box)
          && oldBottom - (head + player.prevPosY - player.posY) >= -.08D
          && bottom - head <= .001D
          && player.boundingBox.minY < bottom) {
        snapHead(player, bottom - .001D);
        if (player.motionY > 0) player.motionY = 0;
        carriers.remove(id);
        return;
      }
    }
    PlatformBlock chosen = null;
    double best = Double.MAX_VALUE;
    for (PlatformBlock block : platform.getTopBlocks()) {
      AxisAlignedBB box = blockBox(platform, block);
      if (box == null || !overlapXZ(player, box)) continue;
      double oldTop = platform.clipCollisionTop(platform.prevPosY + block.y + block.maxY),
          newTop = box.maxY;
      double oldGap = previousFeet(player) - oldTop, newGap = feet - newTop;
      boolean descendingCrossing = oldGap >= -.08D && newGap <= .08D && player.motionY <= 0D;
      boolean remembered =
          previous != null
              && previous.intValue() == platform.getEntityId()
              && player.motionY <= .05D
              && newGap >= -.55D - Math.abs(dy)
              && newGap <= .12D + Math.abs(dy);
      boolean contact = newGap >= -.38D && newGap <= .12D && player.motionY <= 0D;
      if ((descendingCrossing || remembered || contact) && Math.abs(newGap) < best) {
        chosen = block;
        best = Math.abs(newGap);
      }
    }
    if (chosen != null) {
      double oldTop = platform.clipCollisionTop(platform.prevPosY + chosen.y + chosen.maxY);
      double newTop = platform.clipCollisionTop(platform.posY + chosen.y + chosen.maxY);
      // Vanilla decor collisions may already have placed the feet on the new floor.
      // Do not rewind to last tick's floor and apply the same ascent a second time.
      snapFeet(player, newTop);
      player.moveEntity(dx, 0D, dz);
      if (player.motionY < 0) player.motionY = 0;
      player.onGround = true;
      player.fallDistance = 0;
      carriers.put(id, platform.getEntityId());
    } else {
      resolveSideCollision(player, platform);
      if (previous != null && previous.intValue() == platform.getEntityId()) carriers.remove(id);
    }
  }

  private static void resolveSideCollision(Entity entity, EntityMovingPlatform platform) {
    // Resolve a few times because an entity can overlap two neighbouring platform blocks.
    for (int pass = 0; pass < 4; pass++) {
      boolean moved = false;
      for (PlatformBlock block : platform.getOuterBlocks()) {
        AxisAlignedBB box = blockBox(platform, block);
        if (box == null) continue;
        if (!entity.boundingBox.intersectsWith(box)) continue;
        double west = box.minX - entity.boundingBox.maxX;
        double east = box.maxX - entity.boundingBox.minX;
        double north = box.minZ - entity.boundingBox.maxZ;
        double south = box.maxZ - entity.boundingBox.minZ;
        double pushX = Math.abs(west) < Math.abs(east) ? west : east;
        double pushZ = Math.abs(north) < Math.abs(south) ? north : south;
        if (Math.abs(pushX) <= Math.abs(pushZ)) {
          entity.moveEntity(pushX, 0D, 0D);
          entity.motionX = 0D;
        } else {
          entity.moveEntity(0D, 0D, pushZ);
          entity.motionZ = 0D;
        }
        moved = true;
        break;
      }
      if (!moved) return;
    }
  }

  private static AxisAlignedBB blockBox(EntityMovingPlatform p, PlatformBlock b) {
    if (!b.collidable) return null;
    double minY = p.posY + b.y + b.minY;
    double maxY = p.clipCollisionTop(p.posY + b.y + b.maxY);
    if (minY >= maxY) return null;
    return AxisAlignedBB.getBoundingBox(
        p.posX + b.x + b.minX,
        minY,
        p.posZ + b.z + b.minZ,
        p.posX + b.x + b.maxX,
        maxY,
        p.posZ + b.z + b.maxZ);
  }

  private static boolean overlapXZ(Entity entity, AxisAlignedBB box) {
    return entity.boundingBox.maxX > box.minX + .02D
        && entity.boundingBox.minX < box.maxX - .02D
        && entity.boundingBox.maxZ > box.minZ + .02D
        && entity.boundingBox.minZ < box.maxZ - .02D;
  }

  private static double feet(Entity p) {
    return p.boundingBox.minY;
  }

  private static double previousFeet(Entity p) {
    return feet(p) + (p.prevPosY - p.posY);
  }

  private static void snapFeet(Entity p, double target) {
    double d = target - feet(p);
    if (Math.abs(d) > 1E-9) p.setPosition(p.posX, p.posY + d, p.posZ);
  }

  private static void snapHead(Entity p, double target) {
    double d = target - p.boundingBox.maxY;
    if (Math.abs(d) > 1E-9) p.setPosition(p.posX, p.posY + d, p.posZ);
  }

  private static final class RideOffset {
    final int platformId;
    double x, z;
    PassengerWalkAnimation animation;

    RideOffset(int platformId, double x, double z) {
      this.platformId = platformId;
      this.x = x;
      this.z = z;
    }
  }

  /** Platform currently carrying the entity (server: tracked riders; client: own player and offsets), or null. */
  public static EntityMovingPlatform carrierOf(Entity entity) {
    if (entity == null || entity.worldObj == null) return null;
    Integer id = null;
    Map<Entity, Integer> entities = ENTITY_CARRIERS.get(entity.worldObj);
    if (entities != null) id = entities.get(entity);
    if (id == null) {
      Map<UUID, Integer> players = CARRIERS.get(entity.worldObj);
      if (players != null) id = players.get(entity.getUniqueID());
    }
    if (id == null) return null;
    Entity platform = entity.worldObj.getEntityByID(id.intValue());
    return platform instanceof EntityMovingPlatform && !platform.isDead ? (EntityMovingPlatform) platform : null;
  }

  private static boolean carried(EntityLivingBase entity) {
    Map<Entity,Integer> carriers=ENTITY_CARRIERS.get(entity.worldObj);
    return carriers!=null && carriers.containsKey(entity);
  }

  public static double animationPreviousX(EntityLivingBase entity) {
    return carried(entity) ? entity.posX-entity.motionX : entity.prevPosX;
  }

  public static double animationPreviousZ(EntityLivingBase entity) {
    return carried(entity) ? entity.posZ-entity.motionZ : entity.prevPosZ;
  }

  /** Vanilla limb smoothing, measured in the platform's coordinate system. */
  public static final class PassengerWalkAnimation {
    private double x,z;
    public float previousAmount,amount,phase;
    public PassengerWalkAnimation(double x,double z,float phase,float amount) {
      this.x=x; this.z=z; this.phase=phase; this.amount=amount;
    }
    public void update(double nextX,double nextZ) {
      double dx=nextX-x,dz=nextZ-z;
      float target=Math.min(1F,(float)Math.sqrt(dx*dx+dz*dz)*4F);
      previousAmount=amount;
      amount+=(target-amount)*0.4F;
      phase+=amount;
      x=nextX; z=nextZ;
    }
  }
}
