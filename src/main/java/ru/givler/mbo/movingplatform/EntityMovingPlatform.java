package ru.givler.mbo.movingplatform;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockBasePressurePlate;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;

public class EntityMovingPlatform extends Entity implements IEntityAdditionalSpawnData {
  private static final int MAX_SPAWN_NBT_BYTES = 2 * 1024 * 1024;
  public static final int STOPPED_A = 0, MOVING_TO_B = 1, STOPPED_B = 2, MOVING_TO_A = 3;
  private final List<PlatformBlock> blocks = new ArrayList<PlatformBlock>();
  private final List<PlatformBlock> outerBlocks = new ArrayList<PlatformBlock>();
  private final List<PlatformBlock> topBlocks = new ArrayList<PlatformBlock>();
  private final List<PlatformBlock> bottomBlocks = new ArrayList<PlatformBlock>();
  private final java.util.Map<List<PlatformBlock>,List<PlatformBlock>> clippedSurfaces =
      new java.util.IdentityHashMap<List<PlatformBlock>,List<PlatformBlock>>();
  private double clippedSurfaceY = Double.NaN, clippedSurfaceCeiling = Double.NaN;
  private UUID platformId = UUID.randomUUID();
  private UUID ownerId;
  private int sizeX = 1, sizeY = 1, sizeZ = 1;
  private int direction;
  private int distance = 3;
  private int durationTicks = 60;
  private int state = STOPPED_A;
  private int motionTick;
  private int movementStartTick;
  private int returnMode = 2, delayTicks = 20, waitTicks;
  private final java.util.Map<UUID,Integer> waitingPlayers=new java.util.HashMap<>();
  private final java.util.Set<UUID> passengersMustExit=new java.util.HashSet<>();
  private int doorClosingTicks;
  private String movementSound = "";
  private boolean clipAboveSelection;
  private boolean migrateVisualClipping;
  private transient ru.givler.mbo.client.sound.MovingSoundPlatform activeSound;
  private boolean configured;
  private boolean virtualized;
  private transient int clientRenderHandoffTicks;
  private final HashSet<Long> poweredOnboardLevers = new HashSet<Long>();
  private final HashSet<Long> pressedOnboardControls = new HashSet<Long>();
  private boolean onboardControlInitialized;
  private int pressurePlateSettleTicks;
  private boolean pendingConfiguration;
  private boolean rebuildPending;
  private int pendingDirection,
      pendingDistance,
      pendingDurationTicks,
      pendingReturnMode,
      pendingDelayTicks;
  private double homeX, homeY, homeZ;
  private double lerpX, lerpY, lerpZ;
  private int lerpSteps;

  public EntityMovingPlatform(World world) {
    super(world);
    noClip = true;
    ignoreFrustumCheck = true;
    preventEntitySpawning = false;
    setSize(1F, 1F);
  }

  @Override
  public boolean isInRangeToRender3d(double x, double y, double z) {
    // The entity's 1x1 physics box is only an anchor, not the rendered structure.
    // Measure from the nearest point of the selection, including both tick positions
    // so interpolation cannot cull a nearby end of a long moving platform.
    double dx = Math.max(0D, Math.max(Math.min(posX, lastTickPosX) - x,
        x - (Math.max(posX, lastTickPosX) + sizeX)));
    double dy = Math.max(0D, Math.max(Math.min(posY, lastTickPosY) - y,
        y - (Math.max(posY, lastTickPosY) + sizeY)));
    double dz = Math.max(0D, Math.max(Math.min(posZ, lastTickPosZ) - z,
        z - (Math.max(posZ, lastTickPosZ) + sizeZ)));
    return isInRangeToRenderDist(dx * dx + dy * dy + dz * dz);
  }

  /** Visual bounds only: using these as physics bounds would fill the whole lift shaft. */
  public AxisAlignedBB getPlatformRenderBounds() {
    return AxisAlignedBB.getBoundingBox(
        Math.min(posX, lastTickPosX), Math.min(posY, lastTickPosY), Math.min(posZ, lastTickPosZ),
        Math.max(posX, lastTickPosX) + sizeX, Math.max(posY, lastTickPosY) + sizeY,
        Math.max(posZ, lastTickPosZ) + sizeZ);
  }

  @Override
  protected void entityInit() {
    dataWatcher.addObject(20, Integer.valueOf(STOPPED_A));
    dataWatcher.addObject(21, Integer.valueOf(0));
    dataWatcher.addObject(22, Integer.valueOf(3));
    dataWatcher.addObject(23, Integer.valueOf(60));
    dataWatcher.addObject(24, Integer.valueOf(0));
    dataWatcher.addObject(25, Byte.valueOf((byte) 0));
  }

  public static EntityMovingPlatform create(
      World world, EntityPlayer owner, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
    EntityMovingPlatform entity = new EntityMovingPlatform(world);
    entity.homeX = minX;
    entity.homeY = minY;
    entity.homeZ = minZ;
    entity.sizeX = maxX - minX + 1;
    entity.sizeY = maxY - minY + 1;
    entity.sizeZ = maxZ - minZ + 1;
    entity.ownerId = owner == null ? null : owner.getUniqueID();
    entity.setPosition(minX, minY, minZ);
    return entity.rebuild(owner) ? entity : null;
  }

  public boolean rebuild(EntityPlayer feedback) {
    if (isMoving()) return false;
    List<PlatformBlock> found = new ArrayList<PlatformBlock>();
    int ox = floor(posX), oy = floor(posY), oz = floor(posZ);
    for (int x = 0; x < sizeX; x++)
      for (int y = 0; y < sizeY; y++)
        for (int z = 0; z < sizeZ; z++) {
          int wx = ox + x, wy = oy + y, wz = oz + z;
          Block block = worldObj.getBlock(wx, wy, wz);
          if (block == Blocks.air) continue;
          TileEntity tile = worldObj.getTileEntity(wx, wy, wz);
          if ((tile != null && !(tile.getClass()==ru.givler.mbo.tileentity.ModelTileBase.class)
              && !(tile instanceof ru.givler.mbo.tileentity.TileEntityModelCollision)) || block.getBlockHardness(worldObj, wx, wy, wz) < 0F) {
            if (feedback != null)
              feedback.addChatMessage(
                  new ChatComponentTranslation("mbo.platform.error.unsupported", wx, wy, wz));
            return false;
          }
          PlatformBlock saved =
              new PlatformBlock(
                  x, y, z, block,
                  snapshotMetadata(block, worldObj.getBlockMetadata(wx, wy, wz)));
          saved.captureCollision(worldObj, wx, wy, wz);
          found.add(saved);
        }
    if (found.isEmpty()) {
      if (feedback != null)
        feedback.addChatMessage(new ChatComponentTranslation("mbo.platform.error.empty"));
      return false;
    }
    for(PlatformBlock saved:found)if(saved.block instanceof ru.givler.mbo.block.model.BlockModelCollision) {
      boolean ownerIncluded=false;
      for(PlatformBlock owner:found)if(owner.x==saved.ownerX&&owner.y==saved.ownerY&&owner.z==saved.ownerZ)ownerIncluded=true;
      if(!ownerIncluded) {if(feedback!=null)feedback.addChatMessage(new ChatComponentTranslation("mbo.platform.error.incompleteModel"));return false;}
    }
    for(PlatformBlock saved:found)if(saved.block instanceof ru.givler.mbo.block.BlockDecorModel)
      for(int[] part:((ru.givler.mbo.block.BlockDecorModel)saved.block).getCollisionPartPositions(saved.x,saved.y,saved.z,saved.meta&3)) {
        boolean included=false;
        for(PlatformBlock helper:found)if(helper.x==part[0]&&helper.y==part[1]&&helper.z==part[2])included=true;
        if(!included) {if(feedback!=null)feedback.addChatMessage(new ChatComponentTranslation("mbo.platform.error.incompleteModel"));return false;}
      }
    blocks.clear();
    blocks.addAll(found);
    onboardControlInitialized = false;
    poweredOnboardLevers.clear();
    pressedOnboardControls.clear();
    rebuildCollisionCache();
    return true;
  }

  public boolean requestRebuild(EntityPlayer feedback) {
    if ((isMoving() || state == STOPPED_B) && !stopAndReturn(feedback)) return false;
    rebuildPending = true;
    return true;
  }

  public boolean isRebuildPending() {
    return rebuildPending;
  }

  public void finishRebuild() {
    rebuildPending = false;
  }

  private static int snapshotMetadata(Block block, int metadata) {
    if (block instanceof BlockButton) return metadata & 7;
    if (block instanceof BlockBasePressurePlate) return 0;
    return metadata;
  }

  public boolean start(boolean toB, EntityPlayer feedback) {
    if (rebuildPending) {
      if (feedback != null)
        feedback.addChatMessage(new ChatComponentTranslation("mbo.platform.error.rebuildPending"));
      return false;
    }
    if (!configured) {
      if (feedback != null)
        feedback.addChatMessage(new ChatComponentTranslation("mbo.platform.error.notConfigured"));
      return false;
    }
    if (isMoving() || (toB && state == STOPPED_B) || (!toB && state == STOPPED_A)) return false;
    int targetOffset = toB ? distance : 0;
    if (!routeIsClear(targetOffset)) {
      if (feedback != null)
        feedback.addChatMessage(new ChatComponentTranslation("mbo.platform.error.blocked"));
      return false;
    }
    if (!worldObj.isRemote && ru.givler.mbo.api.event.MboEvents.post(
        new ru.givler.mbo.api.event.PlatformEvent.Depart(this, toB))) return false;
    if (!removeMaterializedBlocks()) {
      if (feedback != null)
        feedback.addChatMessage(new ChatComponentTranslation("mbo.platform.error.blocked"));
      return false;
    }
    setVirtualized(true);
    state = toB ? MOVING_TO_B : MOVING_TO_A;
    dataWatcher.updateObject(20, Integer.valueOf(state));
    movementStartTick = worldTick();
    dataWatcher.updateObject(24, Integer.valueOf(movementStartTick));
    motionTick = 0;
    boolean hasDecor=false;for(PlatformBlock saved:blocks)if(saved.tileData!=null)hasDecor=true;
    if(!worldObj.isRemote&&hasDecor)ru.givler.mbo.network.PacketManager.INSTANCE.sendToDimension(
        new ru.givler.mbo.network.packet.PacketPlatformSync(this),worldObj.provider.dimensionId);
    return true;
  }

  /** Changes an active trip's destination without changing the platform's current position. */
  public boolean redirect(boolean toB) {
    if (!isMoving()) return start(toB, null);
    if ((toB && state == MOVING_TO_B) || (!toB && state == MOVING_TO_A)) return true;
    int now = worldTick();
    int elapsed = Math.max(0, Math.min(durationTicks, now - movementStartTick));
    int reversedElapsed = Math.max(0, durationTicks - elapsed);
    state = toB ? MOVING_TO_B : MOVING_TO_A;
    dataWatcher.updateObject(20, Integer.valueOf(state));
    movementStartTick = now - reversedElapsed;
    dataWatcher.updateObject(24, Integer.valueOf(movementStartTick));
    motionTick = reversedElapsed;
    waitTicks = 0;
    return true;
  }

  private boolean routeIsClear(int targetOffset) {
    PlatformDirection d = getDirection();
    int currentOffset = state == STOPPED_B ? distance : 0;
    int step = targetOffset >= currentOffset ? 1 : -1;
    for (int offset = currentOffset + step; offset != targetOffset + step; offset += step) {
      for (PlatformBlock saved : blocks) {
        int x = floor(homeX) + saved.x + d.x * offset;
        int y = floor(homeY) + saved.y + d.y * offset;
        int z = floor(homeZ) + saved.z + d.z * offset;
        if (isHiddenAt(y)) continue;
        if (!worldObj.blockExists(x, y, z)) return false;
        if (worldObj.getBlock(x, y, z) != Blocks.air && !isCurrentPlatformBlock(x, y, z))
          return false;
      }
    }
    return true;
  }

  private boolean isCurrentPlatformBlock(int x, int y, int z) {
    if (virtualized || isHiddenAt(y)) return false;
    int ox = floor(posX), oy = floor(posY), oz = floor(posZ);
    for (PlatformBlock b : blocks)
      if (x == ox + b.x
          && y == oy + b.y
          && z == oz + b.z
          && worldObj.getBlock(x, y, z) == b.block) return true;
    return false;
  }

  private boolean removeMaterializedBlocks() {
    if (virtualized) return true;
    int ox = floor(posX), oy = floor(posY), oz = floor(posZ);
    for (PlatformBlock saved : blocks) {
      int x = ox + saved.x;
      int y = oy + saved.y;
      int z = oz + saved.z;
      if (isHiddenAt(y)) continue;
      if (worldObj.getBlock(x, y, z) != saved.block) return false;
    }
    refreshMaterializedSnapshot();
    rebuildCollisionCache();
    for (PlatformBlock saved : blocks)
      if (!isHiddenAt(oy + saved.y))
        worldObj.setBlock(ox + saved.x, oy + saved.y, oz + saved.z, Blocks.air, 0, 2);
    return true;
  }

  /** Copies live block states into the entity snapshot while the platform is materialized. */
  private void refreshMaterializedSnapshot() {
    if (worldObj == null || virtualized || isMoving()) return;
    int ox = floor(posX), oy = floor(posY), oz = floor(posZ);
    for (PlatformBlock saved : blocks) {
      int x = ox + saved.x, y = oy + saved.y, z = oz + saved.z;
      if (isHiddenAt(y)) continue;
      if (worldObj.getBlock(x, y, z) == saved.block)
      {
        saved.meta = snapshotMetadata(saved.block, worldObj.getBlockMetadata(x, y, z));
        saved.captureCollision(worldObj, x, y, z);
      }
    }
  }

  private boolean materialize() {
    int ox = floor(posX), oy = floor(posY), oz = floor(posZ);
    for (PlatformBlock saved : blocks) {
      if (isHiddenAt(oy + saved.y)) continue;
      if (worldObj.getBlock(ox + saved.x, oy + saved.y, oz + saved.z) != Blocks.air) return false;
    }
    for (PlatformBlock saved : blocks)
      if (!isHiddenAt(oy + saved.y)) worldObj.setBlock(
          ox + saved.x, oy + saved.y, oz + saved.z,
          saved.block, snapshotMetadata(saved.block, saved.meta), 2);
    setVirtualized(false);
    for(PlatformBlock saved:blocks)if(!isHiddenAt(oy+saved.y))saved.restoreTile(worldObj,ox,oy,oz);
    captureOnboardControlState();
    return true;
  }

  /**
   * Closes the packet-order gap between the virtualized flag and vanilla block updates. The
   * server has already validated and materialized this snapshot before clearing the flag.
   */
  private void materializeClientBlocks() {
    int ox = floor(posX), oy = floor(posY), oz = floor(posZ);
    for (PlatformBlock saved : blocks) {
      int x = ox + saved.x, y = oy + saved.y, z = oz + saved.z;
      if (isHiddenAt(y)) continue;
      if (worldObj.getBlock(x, y, z) == Blocks.air)
        worldObj.setBlock(x, y, z, saved.block, snapshotMetadata(saved.block, saved.meta), 2);
    }
    for(PlatformBlock saved:blocks)if(!isHiddenAt(oy+saved.y))saved.restoreTile(worldObj,ox,oy,oz);
  }

  public boolean reset(EntityPlayer feedback) {
    if (isMoving()) return false;
    int ox = floor(posX), oy = floor(posY), oz = floor(posZ);
    int hx = floor(homeX), hy = floor(homeY), hz = floor(homeZ);
    if (!canResetToHome(ox, oy, oz, hx, hy, hz)) {
      if (feedback != null)
        feedback.addChatMessage(new ChatComponentTranslation("mbo.platform.error.blocked"));
      return false;
    }
    removeMatchingSnapshotAt(ox, oy, oz);
    if (ox != hx || oy != hy || oz != hz) removeMatchingSnapshotAt(hx, hy, hz);
    setPosition(homeX, homeY, homeZ);
    state = STOPPED_A;
    dataWatcher.updateObject(20, Integer.valueOf(state));
    motionTick = 0;
    return materialize();
  }

  private boolean canResetToHome(int ox, int oy, int oz, int hx, int hy, int hz) {
    for (PlatformBlock saved : blocks) {
      int x = hx + saved.x, y = hy + saved.y, z = hz + saved.z;
      if (isHiddenAt(y)) continue;
      Block existing = worldObj.getBlock(x, y, z);
      if (existing == Blocks.air) continue;
      PlatformBlock current = findSavedBlock(x - ox, y - oy, z - oz);
      if (virtualized || current == null || isHiddenAt(oy + current.y)
          || existing != current.block
          || worldObj.getBlockMetadata(x, y, z) != current.meta) return false;
    }
    return true;
  }

  private PlatformBlock findSavedBlock(int x, int y, int z) {
    for (PlatformBlock saved : blocks)
      if (saved.x == x && saved.y == y && saved.z == z) return saved;
    return null;
  }

  private void removeMatchingSnapshotAt(int ox, int oy, int oz) {
    for (PlatformBlock saved : blocks) {
      int x = ox + saved.x, y = oy + saved.y, z = oz + saved.z;
      if (isHiddenAt(y) || virtualized) continue;
      if (worldObj.getBlock(x, y, z) == saved.block
          && worldObj.getBlockMetadata(x, y, z) == saved.meta)
        worldObj.setBlock(x, y, z, Blocks.air, 0, 2);
    }
  }

  public boolean stopAndReturn(EntityPlayer feedback) {
    if (!isMoving()) return reset(feedback);
    int ox = floor(homeX), oy = floor(homeY), oz = floor(homeZ);
    for (PlatformBlock saved : blocks)
      if (!isHiddenAt(oy + saved.y) && worldObj.getBlock(ox + saved.x, oy + saved.y, oz + saved.z) != Blocks.air) {
        if (feedback != null)
          feedback.addChatMessage(new ChatComponentTranslation("mbo.platform.error.blocked"));
        return false;
      }
    setPosition(homeX, homeY, homeZ);
    state = STOPPED_A;
    motionTick = 0;
    waitTicks = 0;
    pendingConfiguration = false;
    dataWatcher.updateObject(20, Integer.valueOf(state));
    return materialize();
  }

  @Override
  public void onUpdate() {
    MovingPlatformTickHandler.track(this);
    prevPosX = posX;
    prevPosY = posY;
    prevPosZ = posZ;
    if (worldObj.isRemote) {
      int previousStartTick = movementStartTick;
      state = dataWatcher.getWatchableObjectInt(20);
      direction = dataWatcher.getWatchableObjectInt(21);
      distance = dataWatcher.getWatchableObjectInt(22);
      durationTicks = dataWatcher.getWatchableObjectInt(23);
      movementStartTick = dataWatcher.getWatchableObjectInt(24);
      boolean watchedVirtualized = dataWatcher.getWatchableObjectByte(25) != 0;
      boolean materializing = virtualized && !watchedVirtualized;
      if (watchedVirtualized) clientRenderHandoffTicks = 0;
      else if (clientRenderHandoffTicks > 0) --clientRenderHandoffTicks;
      updateClientPosition();
      if (returnMode == 3 && state == MOVING_TO_B && previousStartTick != movementStartTick) {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
      }
      if (materializing) {
        MovingPlatformTickHandler.processClientArrival(
            this, net.minecraft.client.Minecraft.getMinecraft().thePlayer);
        materializeClientBlocks();
        clientRenderHandoffTicks = 6;
      }
      virtualized = watchedVirtualized;
      updateMovementSound();
      return;
    }
    if (migrateVisualClipping) {
      migrateVisualClipping = false;
      if (!virtualized && !isMoving()) {
        clipAboveSelection = false;
        setClipAboveSelection(true);
      }
    }
    if (!isMoving()) {
      if (rebuildPending) return;
      if (checkOnboardControl()) return;
      if(returnMode==4) { tickPlayerWait();return; }
      if (returnMode == 3) {
        if (state == STOPPED_B) teleportToStartAndContinue();
        else if (state == STOPPED_A && !virtualized) start(true, null);
        return;
      }
      if (!worldObj.isRemote
          && returnMode != 2
          && ++waitTicks >= (returnMode == 0 ? 1 : delayTicks)) start(state == STOPPED_A, null);
      return;
    }
    int previousMotionTick = motionTick;
    motionTick = Math.max(0, worldTick() - movementStartTick);
    double t = Math.min(1D, motionTick / (double) Math.max(1, durationTicks));
    double eased = t * t * (3D - 2D * t);
    double offset = state == MOVING_TO_B ? distance * eased : distance * (1D - eased);
    PlatformDirection d = getDirection();
    double nextX = homeX + d.x * offset, nextY = homeY + d.y * offset,
        nextZ = homeZ + d.z * offset;
    if (clipAboveSelection && !sweptVisibleSpaceIsClear(nextX, nextY, nextZ)) {
      // Freeze the trip clock as well as the position, including on clients.
      movementStartTick = worldTick() - previousMotionTick;
      motionTick = previousMotionTick;
      dataWatcher.updateObject(24, Integer.valueOf(movementStartTick));
      return;
    }
    setPosition(nextX, nextY, nextZ);
    if (t >= 1D && !worldObj.isRemote) {
      if (pendingConfiguration || returnMode == 2 || returnMode == 3 || returnMode == 4)
        MovingPlatformTickHandler.processServerArrival(this);
      boolean arrivedAtB = state == MOVING_TO_B;
      ru.givler.mbo.api.event.MboEvents.post(
          new ru.givler.mbo.api.event.PlatformEvent.Arrive(this, arrivedAtB));
      if (pendingConfiguration) {
        applyPendingConfiguration();
        if ((returnMode == 2||returnMode==4) && !materialize()) setVirtualized(true);
        return;
      }
      if (returnMode == 0) {
        state = state == MOVING_TO_B ? MOVING_TO_A : MOVING_TO_B;
        dataWatcher.updateObject(20, Integer.valueOf(state));
        movementStartTick = worldTick();
        dataWatcher.updateObject(24, Integer.valueOf(movementStartTick));
        motionTick = 0;
        waitTicks = 0;
        return;
      }
      if (returnMode == 3 && arrivedAtB) {
        if (teleportToStartAndContinue()) return;
        state = STOPPED_B;
        dataWatcher.updateObject(20, Integer.valueOf(state));
        motionTick = 0;
        waitTicks = 0;
        if (virtualized) materialize();
        return;
      }
      state = arrivedAtB ? STOPPED_B : STOPPED_A;
      dataWatcher.updateObject(20, Integer.valueOf(state));
      motionTick = 0;
      waitTicks = 0;
      if ((returnMode == 2 || returnMode == 3 || returnMode==4) && !materialize()) {
        // The destination became occupied while the platform was in
        // transit. Keep the foreign block and return to the endpoint
        // which was clear when movement began.
        state = arrivedAtB ? MOVING_TO_A : MOVING_TO_B;
        dataWatcher.updateObject(20, Integer.valueOf(state));
        movementStartTick = worldTick();
        dataWatcher.updateObject(24, Integer.valueOf(movementStartTick));
        motionTick = 0;
        return;
      }
      applyPendingConfiguration();
    }
  }

  private boolean teleportToStartAndContinue() {
    int hx = floor(homeX), hy = floor(homeY), hz = floor(homeZ);
    for (PlatformBlock block : blocks) {
      int x = hx + block.x, y = hy + block.y, z = hz + block.z;
      if (isHiddenAt(y)) continue;
      if (!worldObj.blockExists(x, y, z) || worldObj.getBlock(x, y, z) != Blocks.air)
        return false;
    }
    if (!virtualized && !removeMaterializedBlocks()) return false;
    setVirtualized(true);
    setPosition(homeX, homeY, homeZ);
    prevPosX = posX;
    prevPosY = posY;
    prevPosZ = posZ;
    state = MOVING_TO_B;
    dataWatcher.updateObject(20, Integer.valueOf(state));
    movementStartTick = worldTick();
    dataWatcher.updateObject(24, Integer.valueOf(movementStartTick));
    motionTick = 0;
    waitTicks = 0;
    return true;
  }

  private void tickPlayerWait() {
    if(!configured||virtualized){waitingPlayers.clear();return;}
    java.util.Set<UUID> present=new java.util.HashSet<>();boolean ready=false;
    for(Object raw:worldObj.playerEntities) {
      EntityPlayer player=(EntityPlayer)raw;
      if(player.isDead||player.isPlayerSleeping()||player.isRiding())continue;
      if(!isPlayerInWaitingZone(player))continue;
      UUID id=player.getUniqueID();present.add(id);
      if(passengersMustExit.contains(id))continue;
      int ticks=waitingPlayers.containsKey(id)?waitingPlayers.get(id)+1:1;
      waitingPlayers.put(id,ticks);if(ticks>=Math.max(1,delayTicks))ready=true;
    }
    waitingPlayers.keySet().retainAll(present);
    passengersMustExit.retainAll(present);
    if(!passengersMustExit.isEmpty()){waitingPlayers.clear();doorClosingTicks=0;return;}
    if(!ready){doorClosingTicks=0;return;}
    if(doorClosingTicks>0&&--doorClosingTicks>0)return;
    if(!ready||!closeCagesForDeparture())return;
    if(start(state==STOPPED_A,null)){passengersMustExit.addAll(present);waitingPlayers.clear();}
  }
  public boolean isPlayerInWaitingZone(EntityPlayer player) {
    double feet=player.boundingBox.minY;boolean hasCage=false;
    for(PlatformBlock b:blocks)if(b.block instanceof ru.givler.mbo.block.model.BlockDecorCage) {
      hasCage=true;
      if(player.posX>posX+b.x&&player.posX<posX+b.x+1&&player.posZ>posZ+b.z&&player.posZ<posZ+b.z+1
          &&feet>=posY+b.y-.05&&feet<posY+b.y+1.95)return true;
    }
    return !hasCage&&player.posX>=posX&&player.posX<posX+sizeX&&player.posZ>=posZ&&player.posZ<posZ+sizeZ
        &&feet>=posY-.05&&feet<=posY+sizeY+.15;
  }

  private boolean closeCagesForDeparture() {
    int ox=floor(posX),oy=floor(posY),oz=floor(posZ);
    boolean closing=false;
    // Validate every open door first: closing must never trap an entity in its plane.
    for(PlatformBlock saved:blocks)if(saved.block instanceof ru.givler.mbo.block.model.BlockDecorCage) {
      TileEntity tile=worldObj.getTileEntity(ox+saved.x,oy+saved.y,oz+saved.z);
      if(tile instanceof ru.givler.mbo.tileentity.ModelTileBase&&((ru.givler.mbo.tileentity.ModelTileBase)tile).cageOpen
          &&!((ru.givler.mbo.block.model.BlockDecorCage)saved.block).canClose(worldObj,ox+saved.x,oy+saved.y,oz+saved.z))return false;
    }
    for(PlatformBlock saved:blocks)if(saved.block instanceof ru.givler.mbo.block.model.BlockDecorCage) {
      int x=ox+saved.x,y=oy+saved.y,z=oz+saved.z;
      TileEntity tile=worldObj.getTileEntity(x,y,z);
      if(tile instanceof ru.givler.mbo.tileentity.ModelTileBase&&((ru.givler.mbo.tileentity.ModelTileBase)tile).cageOpen) {
        ((ru.givler.mbo.tileentity.ModelTileBase)tile).cageOpen=false;tile.markDirty();worldObj.markBlockForUpdate(x,y,z);
        worldObj.playSoundEffect(x+.5,y+1,z+.5,"mbo:copper.door.close",.7F,1);
        closing=true;
      }
    }
    if(closing){doorClosingTicks=10;return false;}
    return true;
  }

  private boolean sweptVisibleSpaceIsClear(double nextX, double nextY, double nextZ) {
    for (PlatformBlock saved : blocks) {
      double minY = Math.min(posY, nextY) + saved.y;
      double maxY = clipCollisionTop(Math.max(posY, nextY) + saved.y + 1D);
      if (minY >= maxY) continue;
      int minX = (int) Math.floor(Math.min(posX, nextX) + saved.x);
      int maxX = (int) Math.floor(Math.max(posX, nextX) + saved.x + 1D - 1E-7D);
      int minZ = (int) Math.floor(Math.min(posZ, nextZ) + saved.z);
      int maxZ = (int) Math.floor(Math.max(posZ, nextZ) + saved.z + 1D - 1E-7D);
      for (int x = minX; x <= maxX; ++x)
        for (int y = (int) Math.floor(minY); y <= (int) Math.floor(maxY - 1E-7D); ++y)
          for (int z = minZ; z <= maxZ; ++z)
            if (!worldObj.blockExists(x, y, z) || worldObj.getBlock(x, y, z) != Blocks.air)
              return false;
    }
    return true;
  }

  public boolean dismantle(EntityPlayer feedback) {
    if (isMoving() && !stopAndReturn(feedback)) return false;
    for (Object object : new java.util.ArrayList(worldObj.loadedEntityList))
      if (object instanceof EntityMovingPlatform) {
        EntityMovingPlatform other = (EntityMovingPlatform) object;
        if (platformId.equals(other.platformId)) other.setDead();
      }
    return true;
  }

  public boolean contains(int x, int y, int z) {
    if (isMoving() || isHiddenAt(y)) return false;
    int ox = floor(posX), oy = floor(posY), oz = floor(posZ);
    for (PlatformBlock block : blocks)
      if (x == ox + block.x && y == oy + block.y && z == oz + block.z) return true;
    return false;
  }

  public boolean isMoving() {
    return state == MOVING_TO_A || state == MOVING_TO_B;
  }

  public boolean isCollisionActive() {
    return virtualized || isMoving();
  }

  public boolean shouldRenderMovingBlocks() {
    return virtualized || isMoving() || clientRenderHandoffTicks > 0;
  }

  public boolean isClipAboveSelection() { return clipAboveSelection; }

  public boolean setClipAboveSelection(boolean enabled) {
    if (enabled == clipAboveSelection) return true;
    if (worldObj == null || worldObj.isRemote || virtualized || isMoving()) {
      clipAboveSelection = enabled;
      return true;
    }
    int ox = floor(posX), oy = floor(posY), oz = floor(posZ);
    // Validate all restored cells before changing anything; foreign blocks must survive.
    if (!enabled) {
      for (PlatformBlock saved : blocks)
        if (isHiddenAt(oy + saved.y)
            && worldObj.getBlock(ox + saved.x, oy + saved.y, oz + saved.z) != Blocks.air)
          return false;
    }
    for (PlatformBlock saved : blocks) {
      int x = ox + saved.x, y = oy + saved.y, z = oz + saved.z;
      if (y < getRenderCeilingY()) continue;
      if (enabled) {
        if (worldObj.getBlock(x, y, z) == saved.block) {
          saved.meta = snapshotMetadata(saved.block, worldObj.getBlockMetadata(x, y, z));
          worldObj.setBlock(x, y, z, Blocks.air, 0, 2);
        }
      } else worldObj.setBlock(x, y, z, saved.block, saved.meta, 2);
    }
    clipAboveSelection = enabled;
    return true;
  }

  public boolean isHiddenAt(double bottomY) {
    return clipAboveSelection && !rebuildPending && bottomY >= getRenderCeilingY();
  }

  public double clipCollisionTop(double topY) {
    return clipAboveSelection && !rebuildPending ? Math.min(topY, getRenderCeilingY()) : topY;
  }

  public double getRenderCeilingY() { return homeY + sizeY; }

  public boolean hidesMaterializedBlock(Block block, int x, int y, int z) {
    // Hidden pieces are absent from the world. A block here belongs to the world,
    // even when it happens to have the same type as a stored platform piece.
    return false;
  }

  public boolean isAwaitingMaterialization() {
    return clientRenderHandoffTicks > 0;
  }

  public boolean shouldRenderPlatformBlock(PlatformBlock block) {
    if (!isAwaitingMaterialization()) return true;
    int ox = floor(posX), oy = floor(posY), oz = floor(posZ);
    return worldObj.getBlock(ox + block.x, oy + block.y, oz + block.z) != block.block
        || worldObj.getBlockMetadata(ox + block.x, oy + block.y, oz + block.z) != block.meta;
  }

  public PlatformDirection getDirection() {
    return PlatformDirection.byOrdinal(direction);
  }

  public List<PlatformBlock> getBlocks() {
    return blocks;
  }

  public List<PlatformBlock> getOuterBlocks() {
    return withClippedSurface(outerBlocks);
  }

  public List<PlatformBlock> getTopBlocks() {
    return withClippedSurface(topBlocks);
  }

  private List<PlatformBlock> withClippedSurface(List<PlatformBlock> surfaces) {
    if (!clipAboveSelection || rebuildPending) return surfaces;
    double ceiling = getRenderCeilingY();
    if (clippedSurfaceY != posY || clippedSurfaceCeiling != ceiling) {
      clippedSurfaces.clear(); clippedSurfaceY = posY; clippedSurfaceCeiling = ceiling;
    }
    List<PlatformBlock> cached = clippedSurfaces.get(surfaces);
    if (cached != null) return cached;
    List<PlatformBlock> result = new ArrayList<PlatformBlock>(surfaces);
    HashSet<PlatformBlock> included = new HashSet<PlatformBlock>(surfaces);
    for (PlatformBlock block : blocks)
      if (posY + block.y + block.minY < ceiling
          && posY + block.y + block.maxY >= ceiling && included.add(block))
        result.add(block);
    clippedSurfaces.put(surfaces,result);
    return result;
  }

  public List<PlatformBlock> getBottomBlocks() {
    return bottomBlocks;
  }

  public int getSizeX() {
    return sizeX;
  }

  public int getSizeY() {
    return sizeY;
  }

  public int getSizeZ() {
    return sizeZ;
  }

  public int getDirectionIndex() {
    return pendingConfiguration ? pendingDirection : direction;
  }

  public int getDistance() {
    return pendingConfiguration ? pendingDistance : distance;
  }

  public int getDurationTicks() {
    return pendingConfiguration ? pendingDurationTicks : durationTicks;
  }

  public int getState() {
    return state;
  }

  public int getReturnMode() {
    return pendingConfiguration ? pendingReturnMode : returnMode;
  }

  public int getDelayTicks() {
    return pendingConfiguration ? pendingDelayTicks : delayTicks;
  }

  public UUID getPlatformId() {
    return platformId;
  }

  public void setPlatformId(UUID value) {
    if (value != null) platformId = value;
  }

  /**
   * Новый id для платформы/станции, перенесённой извне (WorldEdit //paste, //move).
   * Платформа и станции из одной вставки получают одинаковую новую точку A, поэтому
   * независимо вычисляют один и тот же id и остаются связаны, не пересекаясь с оригиналом.
   */
  public static UUID relinkedId(UUID oldId, int ax, int ay, int az) {
    String key = oldId + "@" + ax + "," + ay + "," + az;
    return UUID.nameUUIDFromBytes(key.getBytes(java.nio.charset.StandardCharsets.UTF_8));
  }

  public int getEndpointAX() {
    return floor(homeX);
  }

  public int getEndpointAY() {
    return floor(homeY);
  }

  public int getEndpointAZ() {
    return floor(homeZ);
  }

  public int getEndpointBX() {
    return floor(homeX) + getDirection().x * distance;
  }

  public int getEndpointBY() {
    return floor(homeY) + getDirection().y * distance;
  }

  public int getEndpointBZ() {
    return floor(homeZ) + getDirection().z * distance;
  }

  public boolean isConfigured() {
    return configured;
  }

  public void confirmConfiguration() {
    configured = true;
  }

  public void configure(
      int direction, int distance, double seconds, int returnMode, double delaySeconds) {
    int newDirection = PlatformDirection.byOrdinal(direction).ordinal();
    int newDistance = Math.max(1, Math.min(256, distance));
    int newDuration = ticksFromSeconds(seconds, 1);
    int newReturnMode = Math.max(0, Math.min(4, returnMode));
    int newDelay = ticksFromSeconds(delaySeconds, 0);
    if (isMoving()) {
      pendingConfiguration = true;
      pendingDirection = newDirection;
      pendingDistance = newDistance;
      pendingDurationTicks = newDuration;
      pendingReturnMode = newReturnMode;
      pendingDelayTicks = newDelay;
      return;
    }
    this.direction = newDirection;
    this.distance = newDistance;
    this.durationTicks = newDuration;
    this.returnMode = newReturnMode;
    waitingPlayers.clear();
    this.delayTicks = newDelay;
    dataWatcher.updateObject(21, Integer.valueOf(this.direction));
    dataWatcher.updateObject(22, Integer.valueOf(this.distance));
    dataWatcher.updateObject(23, Integer.valueOf(this.durationTicks));
  }

  public String getMovementSound() { return movementSound; }

  public void setMovementSound(String sound) {
    movementSound = sound == null ? "" : sound.trim();
  }

  @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
  private void updateMovementSound() {
    if (!isMoving() || movementSound.isEmpty()) {
      if (activeSound != null) activeSound.stop();
      activeSound = null;
    } else if (activeSound != null
        && ru.givler.mbo.client.sound.MovingSoundPlatform.isListenerFarAway(this)) {
      if (activeSound != null) activeSound.stop();
      activeSound = null;
    } else if (activeSound == null
        && !ru.givler.mbo.client.sound.MovingSoundPlatform.isListenerNearby(this)) {
      return;
    } else if (activeSound == null || activeSound.isStopped()
        || !movementSound.equals(activeSound.getSoundName())) {
      if (activeSound != null) activeSound.stop();
      activeSound = new ru.givler.mbo.client.sound.MovingSoundPlatform(this, movementSound);
      net.minecraft.client.Minecraft.getMinecraft().getSoundHandler().playSound(activeSound);
    }
  }

  private static int ticksFromSeconds(double seconds, int minimum) {
    if (Double.isNaN(seconds)) return minimum;
    double bounded = Math.max(minimum / 20D, Math.min(3600D, seconds));
    return Math.max(minimum, (int) Math.round(bounded * 20D));
  }

  private void applyPendingConfiguration() {
    if (!pendingConfiguration) return;
    homeX = posX;
    homeY = posY;
    homeZ = posZ;
    state = STOPPED_A;
    motionTick = 0;
    waitTicks = 0;
    direction = pendingDirection;
    distance = pendingDistance;
    durationTicks = pendingDurationTicks;
    returnMode = pendingReturnMode;
    delayTicks = pendingDelayTicks;
    pendingConfiguration = false;
    dataWatcher.updateObject(20, Integer.valueOf(state));
    dataWatcher.updateObject(21, Integer.valueOf(direction));
    dataWatcher.updateObject(22, Integer.valueOf(distance));
    dataWatcher.updateObject(23, Integer.valueOf(durationTicks));
  }

  public NBTTagCompound writePlatformTag() {
    NBTTagCompound tag = new NBTTagCompound();
    writeEntityToNBT(tag);
    return tag;
  }

  public void readPlatformTag(NBTTagCompound tag) {
    readEntityFromNBT(tag);
  }

  @Override
  protected void readEntityFromNBT(NBTTagCompound tag) {
    passengersMustExit.clear();
    NBTTagList exitList=tag.getTagList("PassengersMustExit",10);
    for(int i=0;i<exitList.tagCount();i++){UUID id=parseUuid(exitList.getCompoundTagAt(i).getString("Id"));if(id!=null)passengersMustExit.add(id);}
    doorClosingTicks=0;waitingPlayers.clear();
    UUID savedPlatformId = parseUuid(tag.getString("PlatformId"));
    if (savedPlatformId != null) platformId = savedPlatformId;
    ownerId = tag.hasKey("OwnerId") ? parseUuid(tag.getString("OwnerId")) : null;
    homeX = tag.getDouble("HomeX");
    homeY = tag.getDouble("HomeY");
    homeZ = tag.getDouble("HomeZ");
    // LinkA — точка A на момент сохранения. Если «дом» сдвинулся без нас (WorldEdit),
    // это копия или перенос: берём новый id, такой же, какой вычислят перенесённые станции.
    if (tag.hasKey("LinkAX") && (tag.getInteger("LinkAX") != getEndpointAX()
        || tag.getInteger("LinkAY") != getEndpointAY() || tag.getInteger("LinkAZ") != getEndpointAZ())) {
      platformId = relinkedId(platformId, getEndpointAX(), getEndpointAY(), getEndpointAZ());
    }
    sizeX = tag.getInteger("SizeX");
    sizeY = tag.getInteger("SizeY");
    sizeZ = tag.getInteger("SizeZ");
    direction = tag.getInteger("Direction");
    distance = tag.getInteger("Distance");
    durationTicks = tag.getInteger("Duration");
    state = tag.getInteger("State");
    motionTick = tag.getInteger("MotionTick");
    movementStartTick = tag.getInteger("MovementStart");
    returnMode = tag.hasKey("ReturnMode") ? tag.getInteger("ReturnMode") : 2;
    delayTicks = tag.hasKey("Delay") ? tag.getInteger("Delay") : 20;
    movementSound = tag.getString("MovementSound");
    clipAboveSelection = tag.getBoolean("ClipAboveSelection");
    migrateVisualClipping = clipAboveSelection && !tag.getBoolean("PhysicalClipping");
    configured = tag.getBoolean("Configured");
    virtualized = tag.getBoolean("Virtualized");
    pressurePlateSettleTicks = 20;
    pendingConfiguration = tag.getBoolean("PendingConfiguration");
    rebuildPending = tag.getBoolean("RebuildPending");
    pendingDirection = tag.getInteger("PendingDirection");
    pendingDistance = tag.getInteger("PendingDistance");
    pendingDurationTicks = tag.getInteger("PendingDuration");
    pendingReturnMode = tag.getInteger("PendingReturnMode");
    pendingDelayTicks = tag.getInteger("PendingDelay");
    blocks.clear();
    NBTTagList list = tag.getTagList("Blocks", 10);
    for (int i = 0; i < list.tagCount(); i++) {
      PlatformBlock b = PlatformBlock.read(list.getCompoundTagAt(i));
      if (b != null) {
        b.meta = snapshotMetadata(b.block, b.meta);
        blocks.add(b);
      }
    }
    rebuildCollisionCache();
    // Never mutate blocks while AnvilChunkLoader is still constructing this entity.
    // A platform saved in transit already owns its block snapshot and resumes normally
    // from the persisted world tick on the first regular server update.
    dataWatcher.updateObject(20, Integer.valueOf(state));
    dataWatcher.updateObject(21, Integer.valueOf(direction));
    dataWatcher.updateObject(22, Integer.valueOf(distance));
    dataWatcher.updateObject(23, Integer.valueOf(durationTicks));
    dataWatcher.updateObject(24, Integer.valueOf(movementStartTick));
    dataWatcher.updateObject(25, Byte.valueOf((byte) (virtualized ? 1 : 0)));
  }

  @Override
  protected void writeEntityToNBT(NBTTagCompound tag) {
    NBTTagList exitList=new NBTTagList();
    for(UUID id:passengersMustExit){NBTTagCompound entry=new NBTTagCompound();entry.setString("Id",id.toString());exitList.appendTag(entry);}
    tag.setTag("PassengersMustExit",exitList);
    if (worldObj != null && !worldObj.isRemote) refreshMaterializedSnapshot();
    tag.setString("PlatformId", platformId.toString());
    if (ownerId != null) tag.setString("OwnerId", ownerId.toString());
    tag.setDouble("HomeX", homeX);
    tag.setDouble("HomeY", homeY);
    tag.setDouble("HomeZ", homeZ);
    tag.setInteger("LinkAX", getEndpointAX());
    tag.setInteger("LinkAY", getEndpointAY());
    tag.setInteger("LinkAZ", getEndpointAZ());
    tag.setInteger("SizeX", sizeX);
    tag.setInteger("SizeY", sizeY);
    tag.setInteger("SizeZ", sizeZ);
    tag.setInteger("Direction", direction);
    tag.setInteger("Distance", distance);
    tag.setInteger("Duration", durationTicks);
    tag.setInteger("State", state);
    tag.setInteger("MotionTick", motionTick);
    tag.setInteger("MovementStart", movementStartTick);
    tag.setInteger("ReturnMode", returnMode);
    tag.setInteger("Delay", delayTicks);
    tag.setString("MovementSound", movementSound);
    tag.setBoolean("ClipAboveSelection", clipAboveSelection);
    tag.setBoolean("PhysicalClipping", !migrateVisualClipping);
    tag.setBoolean("Configured", configured);
    tag.setBoolean("Virtualized", virtualized);
    tag.setBoolean("PendingConfiguration", pendingConfiguration);
    tag.setBoolean("RebuildPending", rebuildPending);
    tag.setInteger("PendingDirection", pendingDirection);
    tag.setInteger("PendingDistance", pendingDistance);
    tag.setInteger("PendingDuration", pendingDurationTicks);
    tag.setInteger("PendingReturnMode", pendingReturnMode);
    tag.setInteger("PendingDelay", pendingDelayTicks);
    NBTTagList list = new NBTTagList();
    for (PlatformBlock b : blocks) list.appendTag(b.write());
    tag.setTag("Blocks", list);
  }

  private void setEndpointPosition() {
    PlatformDirection d = getDirection();
    int o = state == STOPPED_B ? distance : 0;
    setPosition(homeX + d.x * o, homeY + d.y * o, homeZ + d.z * o);
  }

  private static int floor(double v) {
    return (int) Math.floor(v + 1.0E-5D);
  }

  private int worldTick() {
    return (int) (worldObj.getTotalWorldTime() & 0x7fffffffL);
  }

  private void tickLerp() {
    if (lerpSteps <= 0) return;
    posX += (lerpX - posX) / lerpSteps;
    posY += (lerpY - posY) / lerpSteps;
    posZ += (lerpZ - posZ) / lerpSteps;
    --lerpSteps;
    setPosition(posX, posY, posZ);
  }

  /** Replays the authoritative trajectory locally so the platform and remote riders share a clock. */
  private void updateClientPosition() {
    if (!isMoving()) {
      setEndpointPosition();
      lerpSteps = 0;
      return;
    }
    int elapsed = Math.max(0, Math.min(durationTicks, worldTick() - movementStartTick));
    double t = elapsed / (double) Math.max(1, durationTicks);
    double eased = t * t * (3D - 2D * t);
    double offset = state == MOVING_TO_B ? distance * eased : distance * (1D - eased);
    PlatformDirection d = getDirection();
    setPosition(homeX + d.x * offset, homeY + d.y * offset, homeZ + d.z * offset);
    lerpSteps = 0;
  }

  private void setVirtualized(boolean value) {
    virtualized = value;
    dataWatcher.updateObject(25, Byte.valueOf((byte) (value ? 1 : 0)));
  }

  private boolean checkOnboardControl() {
    if (worldObj.isRemote || virtualized || !configured) return false;
    HashSet<Long> levers = new HashSet<Long>();
    HashSet<Long> controls = new HashSet<Long>();
    readOnboardControlState(levers, controls);
    HashSet<Long> newlyPressed = new HashSet<Long>(controls);
    newlyPressed.removeAll(pressedOnboardControls);
    if (pressurePlateSettleTicks > 0) {
      --pressurePlateSettleTicks;
      // Materialization resets plate metadata; its next update must not count
      // as a fresh press by a passenger who stayed on the platform.
      for (PlatformBlock saved : blocks)
        if (saved.block instanceof BlockBasePressurePlate)
          newlyPressed.remove(blockKey(saved.x, saved.y, saved.z));
    }
    if (!onboardControlInitialized) {
      onboardControlInitialized = true;
      boolean pressed = !newlyPressed.isEmpty();
      poweredOnboardLevers.addAll(levers);
      pressedOnboardControls.addAll(controls);
      return pressed && start(this.state == STOPPED_A, null);
    }
    boolean leverChanged = !levers.equals(poweredOnboardLevers);
    boolean momentaryPressed = !newlyPressed.isEmpty();
    poweredOnboardLevers.clear();
    poweredOnboardLevers.addAll(levers);
    pressedOnboardControls.clear();
    pressedOnboardControls.addAll(controls);
    return (leverChanged || momentaryPressed) && start(this.state == STOPPED_A, null);
  }

  private void captureOnboardControlState() {
    poweredOnboardLevers.clear();
    pressedOnboardControls.clear();
    readOnboardControlState(poweredOnboardLevers, pressedOnboardControls);
    onboardControlInitialized = true;
    pressurePlateSettleTicks = 20;
  }

  private void readOnboardControlState(HashSet<Long> levers, HashSet<Long> controls) {
    int ox = floor(posX), oy = floor(posY), oz = floor(posZ);
    for (PlatformBlock saved : blocks) {
      int x = ox + saved.x, y = oy + saved.y, z = oz + saved.z;
      if (isHiddenAt(y)) continue;
      Block block = worldObj.getBlock(x, y, z);
      int metadata = worldObj.getBlockMetadata(x, y, z);
      long key = blockKey(saved.x, saved.y, saved.z);
      if (block instanceof BlockLever && (metadata & 8) != 0) levers.add(key);
      if (block instanceof BlockButton && (metadata & 8) != 0) controls.add(key);
      if (block instanceof BlockBasePressurePlate
          && block.isProvidingWeakPower(worldObj, x, y, z, 1) > 0)
        controls.add(key);
    }
  }

  private void rebuildCollisionCache() {
    clippedSurfaces.clear();
    outerBlocks.clear();
    topBlocks.clear();
    bottomBlocks.clear();
    HashSet<Long> occupied = new HashSet<Long>();
    java.util.HashMap<Long, PlatformBlock> indexed = new java.util.HashMap<Long, PlatformBlock>();
    for (PlatformBlock b : blocks) {
      occupied.add(blockKey(b.x, b.y, b.z));
      indexed.put(blockKey(b.x, b.y, b.z), b);
    }
    for (PlatformBlock b : blocks) {
      if(b.collisionBoxes!=null) {
        for(double[] box:b.collisionBoxes) {
          PlatformBlock part=new PlatformBlock(b.x,b.y,b.z,b.block,b.meta);
          part.collidable=true;part.minX=box[0];part.minY=box[1]==box[4]?box[1]-.001:box[1];part.minZ=box[2];
          part.maxX=box[3];part.maxY=box[4];part.maxZ=box[5];
          outerBlocks.add(part);topBlocks.add(part);bottomBlocks.add(part);
        }
        continue;
      }
      PlatformBlock above = indexed.get(blockKey(b.x, b.y + 1, b.z)),
          below = indexed.get(blockKey(b.x, b.y - 1, b.z));
      boolean top = above == null || !above.block.isNormalCube(),
          bottom = below == null || !below.block.isNormalCube();
      if (top) topBlocks.add(b);
      if (bottom) bottomBlocks.add(b);
      if (top
          || bottom
          || !occupied.contains(blockKey(b.x + 1, b.y, b.z))
          || !occupied.contains(blockKey(b.x - 1, b.y, b.z))
          || !occupied.contains(blockKey(b.x, b.y, b.z + 1))
          || !occupied.contains(blockKey(b.x, b.y, b.z - 1))) outerBlocks.add(b);
    }
  }

  private static long blockKey(int x, int y, int z) {
    return ((long) (x & 0x1fffff) << 42) | ((long) (y & 0x1fffff) << 21) | (long) (z & 0x1fffff);
  }

  @Override
  public void setPositionAndRotation2(
      double x, double y, double z, float yaw, float pitch, int steps) {
    lerpX = x;
    lerpY = y;
    lerpZ = z;
    lerpSteps = 5;
  }

  @Override
  public void writeSpawnData(ByteBuf buf) {
    try {
      byte[] bytes = net.minecraft.nbt.CompressedStreamTools.compress(writePlatformTag());
      buf.writeInt(bytes.length);
      buf.writeBytes(bytes);
    } catch (java.io.IOException e) {
      buf.writeInt(0);
    }
  }

  @Override
  public void readSpawnData(ByteBuf buf) {
    try {
      if (buf.readableBytes() < 4) return;
      int length = buf.readInt();
      if (length <= 0 || length > MAX_SPAWN_NBT_BYTES || length > buf.readableBytes()) return;
      byte[] bytes = new byte[length];
      buf.readBytes(bytes);
      readPlatformTag(
          net.minecraft.nbt.CompressedStreamTools.func_152457_a(
              bytes, new net.minecraft.nbt.NBTSizeTracker(MAX_SPAWN_NBT_BYTES)));
    } catch (Exception ignored) {
    }
  }

  private static UUID parseUuid(String value) {
    if (value == null || value.isEmpty()) return null;
    try {
      return UUID.fromString(value);
    } catch (IllegalArgumentException ignored) {
      return null;
    }
  }

  @Override
  public AxisAlignedBB getCollisionBox(Entity other) {
    return null;
  }

  @Override
  public AxisAlignedBB getBoundingBox() {
    return null;
  }

  @Override
  public boolean canBeCollidedWith() {
    return false;
  }

  @Override
  public void setDead() {
    MovingPlatformTickHandler.untrack(this);
    super.setDead();
  }
}
