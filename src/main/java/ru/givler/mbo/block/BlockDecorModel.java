package ru.givler.mbo.block;

import ru.givler.mbo.api.content.MboBlocks;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDirectional;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import ru.givler.mbo.block.model.AnimatedModelHitboxes;
import ru.givler.mbo.block.model.AnimatedModelHitboxes.Pose;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.particle.EntityDiggingFX;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import ru.givler.mbo.MoreBeyondOrdinary;
import ru.givler.mbo.block.model.ModelCollisionPart;
import ru.givler.mbo.block.model.ModelCollisionPart.Axis;
import ru.givler.mbo.item.ItemBlockDecorModel;
import ru.givler.mbo.registry.BlockRegistry;
import ru.givler.mbo.registry.CreativeTabRegistry;
import ru.givler.mbo.tileentity.ModelTileBase;
import ru.givler.mbo.tileentity.TileEntityModelCollision;

/** Base for decorative model blocks, also extended by Seasonal Expansion. */
public class BlockDecorModel extends BlockDirectional implements ITileEntityProvider {
  private static final List<BlockDecorModel> ALL_MODELS = new ArrayList<BlockDecorModel>();

  private String name;
  private String textureName;
  private float sleepingHeight=-1;
  private int sleepingDirectionOffset;
  private float[] sleepingHeadPosition;
  private float[][] seatingPositions;
  public BlockDecorModel withSleepingNoRespawn(float height,int directionOffset) {
    sleepingHeight=height;sleepingDirectionOffset=directionOffset;return this;
  }
  public boolean isTemporaryBed(){return sleepingHeight>=0;}
  public BlockDecorModel withSleepingNoRespawn(float height,int directionOffset,float headX,float headZ) {
    withSleepingNoRespawn(height,directionOffset);sleepingHeadPosition=new float[]{headX,headZ};return this;
  }
  public float[] getSleepingHeadPosition(){return sleepingHeadPosition;}
  public float getSleepingHeight(){return sleepingHeight;}
  public BlockDecorModel withSeats(float[]... positions) {
    for(float[] p:positions)if(p.length!=3)throw new IllegalArgumentException("seat needs x,y,z");
    seatingPositions=positions;return this;
  }
  public float[][] getSeatingPositions(){return seatingPositions;}
  public boolean includesModelCollisionBox(World world,int x,int y,int z,float[] rotatedBox){return true;}
  @Override public boolean isBed(net.minecraft.world.IBlockAccess world,int x,int y,int z,net.minecraft.entity.EntityLivingBase player){return isTemporaryBed();}
  @Override public boolean isBedFoot(net.minecraft.world.IBlockAccess world,int x,int y,int z){return false;}
  @Override public int getBedDirection(net.minecraft.world.IBlockAccess world,int x,int y,int z){return (world.getBlockMetadata(x,y,z)+sleepingDirectionOffset)&3;}
  @Override public net.minecraft.util.ChunkCoordinates getBedSpawnPosition(net.minecraft.world.IBlockAccess world,int x,int y,int z,EntityPlayer player){return new net.minecraft.util.ChunkCoordinates(x,y+1,z);}
  private String modelName;
  private float modelOffsetY;
  private AnimatedModelHitboxes motion;
  private ItemDisplay itemDisplay;

  /** Sprite centre in local block units from the bottom centre, +Z towards the viewer. Tilt is in degrees. */
  @FunctionalInterface
  public interface ItemPlacement {
    void draw(ItemStack stack,float x,float y,float z,float tilt,float size,float reveal);
  }

  @FunctionalInterface
  public interface ItemDisplay {
    void place(ModelTileBase tile,float partialTicks,ItemPlacement out);
  }

  public BlockDecorModel withDisplayedItems(ItemDisplay display) {
    itemDisplay=java.util.Objects.requireNonNull(display);
    return withDynamicModelRender();
  }

  public ItemDisplay getItemDisplay() { return itemDisplay; }


  protected void withAnimatedHitboxes(String model, String clip) {
    withAnimatedHitboxes(model,clip,new float[0][],null);
  }

  protected void withAnimatedHitboxes(String model,String clip,float[][] fixed,
                                      java.util.function.Consumer<com.google.gson.JsonArray> prepare) {
    withAnimatedHitboxes(new AnimatedModelHitboxes(model,clip,modelOffsetY,fixed,prepare,textureName));
  }

  protected void withAnimatedHitboxes(AnimatedModelHitboxes animation) {
    motion=animation;
    withDynamicModelRender();
  }

  public AnimatedModelHitboxes motion(ModelTileBase tile) { return motion; }

  /** Negative time selects the regular static shape. */
  public float animationTime(ModelTileBase tile,float partial) { return -1; }

  private Pose pose(IBlockAccess world,int x,int y,int z) {
    if (motion==null) return null;
    TileEntity raw=world.getTileEntity(x,y,z);
    if (!(raw instanceof ModelTileBase)) return null;
    ModelTileBase tile=(ModelTileBase)raw;
    float time=animationTime(tile,0);
    if (time<0) return null;
    return motion(tile).pose((int)time,world.getBlockMetadata(x,y,z));
  }

  public float[][] collisionCell(IBlockAccess world,int x,int y,int z,int dx,int dy,int dz) {
    Pose p=pose(world,x,y,z);
    if (p!=null) return p.boxes(dx,dy,dz);
    return getMultipartBoxesForCell(dx,dy,dz,world.getBlockMetadata(x,y,z));
  }

  public boolean keepsCollisionCell(World world,int x,int y,int z,int dx,int dy,int dz) {
    return collisionCell(world,x,y,z,dx,dy,dz).length!=0;
  }


  /** Vertical render offset from the placement block's lower face. */
  public BlockDecorModel withModelOffsetY(float offset) {
    this.modelOffsetY = offset;
    return this;
  }

  public float getModelOffsetY() {
    return modelOffsetY;
  }

  private boolean disableCollision = false;
  private int blockHeight = 1;
  private float[][] rotationBounds = null;
  private float[] simpleBounds = null;
  private String animationName = null;
  private boolean loopAnimation = true;
  private int textureFrameCount = 1;
  private int textureFrameSpeed = 100;
  private boolean dynamicModelRender;
  private boolean modelLogicTicks;
  // Assigned only by the client after atlas/geometry validation. Never persisted in worlds.
  public static int decorChunkRenderId = -1;
  public static boolean decorChunkRendering = true;
  public static boolean decorInstancedRendering;
  private boolean decorChunkReady;
  private boolean cameraSensitiveDecor() {
    return modelName!=null && (modelName.endsWith("/hook") || modelName.endsWith("/hanged_corpse")
        || modelName.endsWith("/suspended_corpse") || modelName.endsWith("/rope_around_the_neck"));
  }
  @Override public void onBlockAdded(World world,int x,int y,int z) {
    super.onBlockAdded(world,x,y,z);
    if(cameraSensitiveDecor())world.markBlockRangeForRenderUpdate(x-3,y-3,z-3,x+3,y+3,z+3);
  }
  public void setDecorChunkReady(boolean ready) { decorChunkReady = ready; }
  public boolean isDecorChunkReady() { return decorChunkReady && !usesDynamicModelRender(); }
  public boolean usesDecorChunkRendering() {
    return decorChunkRendering && !decorInstancedRendering && isDecorChunkReady();
  }

  /** Visual animation and gameplay ticks are independent capabilities. */
  public boolean usesDynamicModelRender() {
    return dynamicModelRender || (animationName != null && !animationName.isEmpty()) || textureFrameCount > 1;
  }

  public boolean needsModelLogicTicks() {
    return modelLogicTicks || this instanceof ru.givler.mbo.block.model.BlockModelFood;
  }

  /** Optional capability for future renderers that change geometry continuously. */
  public BlockDecorModel withDynamicModelRender() { dynamicModelRender = true; return this; }
  public BlockDecorModel withModelLogicTicks() { modelLogicTicks = true; return this; }
  public String getModelAnimationName() { return animationName; }
  public boolean isModelAnimationLooped() { return loopAnimation; }
  public int getModelFrameCount() { return textureFrameCount; }
  public int getModelFrameSpeed() { return textureFrameSpeed; }
  private Item dropItem = null;
  private int dropMeta = 0;
  private Item pickupItem = null;
  private int pickupMeta = 0;
  private Block particleBlock = Blocks.planks;
  private int particleMeta = 0;
  private boolean customParticleBlock = false;
  private String particleTextureName;

  @SideOnly(Side.CLIENT)
  private IIcon modelParticleIcon;

  private boolean requiresSupport = false;
  private Item unsupportedDropItem = null;
  private final List<ModelCollisionPart> collisionParts = new ArrayList<ModelCollisionPart>();
  private float[][] collisionBoxes;
  private final java.util.Map<String,float[][]> currentShapeCells = new java.util.HashMap<String,float[][]>();

  /** Current shapes also replace the old envelope saved in existing helper tiles. */
  public boolean hasMultipartCollisionBoxes() { return collisionBoxes != null; }

  public float[][] getMultipartBoxesForCell(int x, int y, int z, int facing) {
    float[][] result = currentShapeCells.get((facing & 3)+":"+x+","+y+","+z);
    return result == null ? new float[0][] : result;
  }

  /** Every cell of the shape for a facing, as {dx, dy, dz} offsets from the owner and its boxes. */
  public void forEachShapeCell(int facing, ShapeCellVisitor visitor) {
    String prefix = (facing & 3) + ":";
    for (java.util.Map.Entry<String,float[][]> entry : currentShapeCells.entrySet()) {
      if (!entry.getKey().startsWith(prefix)) continue;
      String[] xyz = entry.getKey().substring(prefix.length()).split(",");
      visitor.visit(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2]), entry.getValue());
    }
  }

  public interface ShapeCellVisitor { void visit(int dx, int dy, int dz, float[][] boxes); }

  public BlockDecorModel withMultipartCollisionBoxes(float[][] boxes) {
    java.util.Map<String,float[][]> cells = ru.givler.mbo.block.model.CollisionShapeParts.cells(boxes);
    collisionBoxes = cells.remove("0,0,0");
    if (collisionBoxes == null) throw new IllegalArgumentException("shape misses placement cell: " + modelName);
    collisionParts.clear();
    blockHeight = 1;
    float[] b = ru.givler.mbo.block.model.CollisionShapeParts.envelope(collisionBoxes);
    withRotatingBounds(b[0],b[1],b[2],b[3],b[4],b[5]);
    for (java.util.Map.Entry<String,float[][]> cell : cells.entrySet()) {
      String[] xyz=cell.getKey().split(",");
      collisionParts.add(new ModelCollisionPart(Integer.parseInt(xyz[0]),Integer.parseInt(xyz[1]),
          Integer.parseInt(xyz[2]),cell.getValue()));
    }
    currentShapeCells.clear();
    for (int facing=0;facing<4;facing++) {
      currentShapeCells.put(facing+":0,0,0", rotateShape(collisionBoxes, facing));
      for (ModelCollisionPart part : collisionParts) {
        int[] pos=collisionPosition(0,0,0,facing,part);
        currentShapeCells.put(facing+":"+pos[0]+","+pos[1]+","+pos[2], rotateShape(part.boxes, facing));
      }
    }
    return this;
  }

  /** Decor with hand-made or behaviour-specific shapes keeps them. */
  private static final java.util.Set<String> CUSTOM_COLLISIONS = new java.util.HashSet<String>(java.util.Arrays.asList(
      "iron_cage", "bed_on_chains", "hook", "hanged_corpse", "suspended_corpse", "rope_around_the_neck", "rope_core"));

  /**
   * Replaces the configured bounds with the hitboxes baked from the geo model
   * (ModelHitboxes builds them from the geo file). A block that was a single cell stays a single cell:
   * the shape is clipped to it, so no new helper blocks appear in existing worlds or around
   * placements. Multi-cell decor keeps its cells, now with the model's real shape.
   */
  public void applyModelHitboxes() {
    if (modelName == null || this instanceof ru.givler.mbo.block.model.BlockConnectedRope
        || this instanceof ru.givler.mbo.block.model.BlockDecorCage
        || this instanceof ru.givler.mbo.block.craft.BlockDescriptionWorkbench) return;
    String local = ru.givler.mbo.client.model.decormodels.DecorResourcePaths.localName(modelName);
    // The death horse intentionally only targets the wooden base, excluding the spikes.
    if ("death_horse".equals(local)) return;
    double[][] parts = ru.givler.mbo.block.model.ModelHitboxes.parts(local,textureName);
    if (parts != null) {
      // Match TemplateModelRenderer in local SOUTH space before applying the placement facing.
      if ("hook".equals(local)) parts = ru.givler.mbo.block.model.ModelParts.rotate(parts,2,0);
      if ("hanged_corpse".equals(local)) for (double[] part : parts) part[2] += 1.0 / 16;
      java.util.Arrays.fill(modelOutlines,null);
      modelParts = new double[4][][];
      modelPartInverses = new double[4][][];
      for (int f = 0; f < 4; f++) {
        modelParts[f] = ru.givler.mbo.block.model.ModelParts.rotate(parts, f, modelOffsetY);
        modelPartInverses[f] = ru.givler.mbo.block.model.ModelParts.inverses(modelParts[f]);
      }
    }
    // Keep placement and movement rules independent of visual targeting.
    if (blockHeight > 1 || CUSTOM_COLLISIONS.contains(local) || (collisionBoxes != null && !modelCells)) return;
    float[][] boxes = ru.givler.mbo.block.model.ModelHitboxes.get(local,textureName);
    if (boxes == null || boxes.length == 0) return;
    for (float[] box : boxes) { box[1] += modelOffsetY; box[4] += modelOffsetY; }
    boolean multiCell = modelCells || !collisionParts.isEmpty();
    if (!multiCell) {
      // Clip sideways to the cell, but keep up to two blocks of height: 1.7.10 collects
      // collision from the block below an entity, so tall single-cell decor (dummy, broom)
      // keeps its full height without a helper block above it.
      java.util.List<float[]> clipped = new java.util.ArrayList<float[]>();
      for (float[] b : boxes) {
        float[] c = {Math.max(0, b[0]), Math.max(0, b[1]), Math.max(0, b[2]),
            Math.min(1, b[3]), Math.min(2, b[4]), Math.min(1, b[5])};
        if (c[0] < c[3] && c[1] < c[4] && c[2] < c[5]) clipped.add(c);
      }
      if (clipped.isEmpty()) return;
      applySingleCellShape(clipped.toArray(new float[clipped.size()][]));
      return;
    }
    // Decor stands on its floor: nothing reaches into the supporting block below.
    java.util.List<float[]> above = new java.util.ArrayList<float[]>();
    for (float[] b : boxes) {
      if (b[4] <= 0) continue;
      float[] c = b.clone(); c[1] = Math.max(0, c[1]); above.add(c);
    }
    if (above.isEmpty()) return;
    boxes = above.toArray(new float[above.size()][]);
    if (!ru.givler.mbo.block.model.CollisionShapeParts.cells(boxes).containsKey("0,0,0")) return;
    withMultipartCollisionBoxes(boxes);
  }

  /** Oriented model cubes per facing (owner-relative), for exact selection; null if absent. */
  private double[][][] modelParts, modelPartInverses;
  private final float[][] modelOutlines = new float[4][];

  public boolean hasModelParts() { return modelParts != null || motion != null; }

  /** Silhouette outline segments (owner-relative) for a facing, built on first use. */
  public float[] getModelOutline(IBlockAccess world,int x,int y,int z) {
    return getModelOutline(world,x,y,z,0);
  }

  public float outlineLift() { return .01F; }

  public float[] getModelOutline(IBlockAccess world,int x,int y,int z,float partial) {
    int facing=world.getBlockMetadata(x,y,z);
    if (motion!=null) {
      TileEntity raw=world.getTileEntity(x,y,z);
      if (raw instanceof ModelTileBase) {
        ModelTileBase tile=(ModelTileBase)raw;
        float time=animationTime(tile,partial);
        if (time>=0) return motion(tile).outline(time,facing);
      }
    }
    return getModelOutline(facing);
  }

  public float[] getModelOutline(int facing) {
    if (modelParts == null) return null;
    facing &= 3;
    if (modelOutlines[facing] == null) {
      if (facing == 0) modelOutlines[0] = ru.givler.mbo.block.model.ModelParts.outline(modelParts[0]);
      else {
        float[] base = getModelOutline(0);
        float[] out = new float[base.length];
        for (int i = 0; i < base.length; i += 3) {
          float x = base[i] - .5F, z = base[i + 2] - .5F, rx, rz;
          switch (facing) {
            case 1: rx = -z; rz = x; break;
            case 2: rx = -x; rz = -z; break;
            default: rx = z; rz = -x; break;
          }
          out[i] = rx + .5F; out[i + 1] = base[i + 1]; out[i + 2] = rz + .5F;
        }
        modelOutlines[facing] = out;
      }
    }
    return modelOutlines[facing];
  }

  /**
   * Ray trace against the model cubes, for the cell (cx, cy, cz) of the structure owned at
   * (ox, oy, oz). Only hits inside that cell count, so each helper block reports its own part.
   */
  public MovingObjectPosition rayTraceModel(World world, int ox, int oy, int oz, int cx, int cy, int cz,
      net.minecraft.util.Vec3 start, net.minecraft.util.Vec3 end) {
    int facing = world.getBlockMetadata(ox, oy, oz) & 3;
    Pose p=pose(world,ox,oy,oz);
    double lift=outlineLift();
    if (p!=null) return p.trace(ox,oy,oz,cx,cy,cz,start,end,lift);
    if (modelParts==null) return null;
    double[] hit = ru.givler.mbo.block.model.ModelParts.rayTrace(modelParts[facing], modelPartInverses[facing],
        start.xCoord - ox, start.yCoord - oy - lift, start.zCoord - oz, end.xCoord - ox, end.yCoord - oy - lift, end.zCoord - oz);
    if (hit == null) return null;
    hit[2]+=lift;
    double e = 1e-4;
    double top = cx == ox && cy == oy + blockHeight - 1 && cz == oz && collisionParts.isEmpty() ? 2 : 1;
    double lx = hit[1] - (cx - ox), ly = hit[2] - (cy - oy), lz = hit[3] - (cz - oz);
    if (lx < -e || lx > 1 + e || ly < -e || ly > top + e + lift || lz < -e || lz > 1 + e) return null;
    return new MovingObjectPosition(cx, cy, cz, (int) hit[4],
        net.minecraft.util.Vec3.createVectorHelper(hit[1] + ox, hit[2] + oy, hit[3] + oz));
  }

  private boolean modelCells;

  /** Lets the model hitboxes span several blocks (helper blocks fill the cells around the owner). */
  public BlockDecorModel withModelCells() {
    modelCells = true;
    return this;
  }

  /** One-cell shape that may rise above the cell; no helper parts. */
  private void applySingleCellShape(float[][] boxes) {
    collisionBoxes = boxes;
    collisionParts.clear();
    float[] b = ru.givler.mbo.block.model.CollisionShapeParts.envelope(boxes);
    withRotatingBounds(b[0], b[1], b[2], b[3], b[4], b[5]);
    currentShapeCells.clear();
    for (int facing = 0; facing < 4; facing++) currentShapeCells.put(facing + ":0,0,0", rotateShape(boxes, facing));
  }

  private float[][] rotateShape(float[][] boxes, int facing) {
    float[][] result=new float[boxes.length][];
    for(int i=0;i<boxes.length;i++) result[i]=rotateBounds(boxes[i],facing);
    return result;
  }

  @Override
  public void addCollisionBoxesToList(World world,int x,int y,int z,AxisAlignedBB query,
      java.util.List list,net.minecraft.entity.Entity entity) {
    if (collisionBoxes == null) { super.addCollisionBoxesToList(world,x,y,z,query,list,entity); return; }
    if (disableCollision) return;
    // Rotations are precomputed per facing; no per-query allocation or metadata read per box.
    for(float[] b:collisionCell(world,x,y,z,0,0,0)) {
      if(!includesModelCollisionBox(world,x,y,z,b))continue;
      AxisAlignedBB a=AxisAlignedBB.getBoundingBox(x+b[0],y+b[1],z+b[2],x+b[3],y+collisionTop(b),z+b[5]);
      if(a.intersectsWith(query)) list.add(a);
    }
  }

  private static final int TOP_META_OFFSET = 4;

  public BlockDecorModel(Material material, String name, String texture, String model) {
    this(material, name, texture, model, true);
  }

  /** Blocks with a dedicated ItemBlock and renderer handle their own registration. */
  protected BlockDecorModel(Material material, String name, String texture, String model, boolean autoRegister) {
    super(material);
    if (autoRegister) ALL_MODELS.add(this);
    setBlockName(name);
    setCreativeTab(CreativeTabRegistry.tabMBOdecors);
    this.setHardness(1.0F);
    if (autoRegister) this.setHarvestLevel("axe", 1);
    applyMaterialDefaults(material);
    this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.5F, 1.0F);
    this.textureName = texture;
    this.particleTextureName = texture;
    this.modelName = model;
    this.name = name;
  }

  public static List<BlockDecorModel> getAllModels() {
    return Collections.unmodifiableList(ALL_MODELS);
  }

  /** Sets the default sound and breaking-particle texture for the material. */
  private void applyMaterialDefaults(Material material) {
    // Unknown/custom materials intentionally retain the old planks fallback.
    particleBlock = Blocks.planks;
    particleMeta = 0;
    setStepSound(soundTypeWood);

    if (material == Material.rock) {
      setStepSound(soundTypeStone);
      particleBlock = Blocks.stone;
    } else if (material == Material.iron || material == Material.anvil) {
      setStepSound(soundTypeMetal);
      particleBlock = Blocks.iron_block;
    } else if (material == Material.glass
        || material == Material.ice
        || material == Material.packedIce) {
      setStepSound(soundTypeGlass);
      particleBlock = Blocks.glass;
    } else if (material == Material.ground) {
      setStepSound(soundTypeGravel);
      particleBlock = Blocks.dirt;
    } else if (material == Material.grass
        || material == Material.leaves
        || material == Material.plants
        || material == Material.vine) {
      setStepSound(soundTypeGrass);
      particleBlock = material == Material.leaves ? Blocks.leaves : Blocks.grass;
    } else if (material == Material.sand) {
      setStepSound(soundTypeSand);
      particleBlock = Blocks.sand;
    } else if (material == Material.cloth) {
      setStepSound(soundTypeCloth);
      particleBlock = Blocks.wool;
    } else if (material == Material.snow || material == Material.craftedSnow) {
      setStepSound(soundTypeSnow);
      particleBlock = Blocks.snow;
    } else if (material == Material.clay) {
      setStepSound(soundTypeGravel);
      particleBlock = Blocks.clay;
    }
  }

  public BlockDecorModel setModelHeight(int height) {
    this.blockHeight = height;
    return this;
  }

  public BlockDecorModel setCollisionEnabled(boolean enabled) {
    this.disableCollision = !enabled;
    return this;
  }

  public BlockDecorModel setRotationBounds(float[][] bounds) {
    if (bounds == null || bounds.length < 4)
      throw new IllegalArgumentException("Need bounds for all 4 directions");
    this.simpleBounds = null;
    this.rotationBounds = bounds;
    return this;
  }

  /**
   * Sets one bounding box in the model's local NORTH-facing coordinates. The other three horizontal
   * orientations are calculated automatically.
   */
  public BlockDecorModel withRotatingBounds(
      float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
    this.simpleBounds = new float[] {minX, minY, minZ, maxX, maxY, maxZ};
    this.rotationBounds = null;
    super.setBlockBounds(minX, minY, minZ, maxX, maxY, maxZ);
    return this;
  }

  protected float collisionTop(float[] box) { return box[4]; }

  public boolean isModelCollisionEnabled() {
    return !disableCollision;
  }

  @Override
  public net.minecraft.util.MovingObjectPosition collisionRayTrace(World world, int x, int y, int z,
      net.minecraft.util.Vec3 start, net.minecraft.util.Vec3 end) {
    if (ru.givler.mbo.core.HangingCameraContext.ignore(world, x, y, z)) return null;
    if (hasModelParts()) {
      MovingObjectPosition hit = rayTraceModel(world, x, modelBaseY(y,world.getBlockMetadata(x,y,z)), z, x, y, z, start, end);
      setBlockBoundsBasedOnState(world,x,y,z);
      return hit;
    }
    if (collisionBoxes != null) {
      MovingObjectPosition closest=null;
      for(float[] b:collisionCell(world,x,y,z,0,0,0)) {
        if(!includesModelCollisionBox(world,x,y,z,b))continue;
        MovingObjectPosition raw=AxisAlignedBB.getBoundingBox(x+b[0],y+b[1],z+b[2],x+b[3],y+b[4],z+b[5]).calculateIntercept(start,end);
        MovingObjectPosition hit=raw==null?null:new MovingObjectPosition(x,y,z,raw.sideHit,raw.hitVec);
        if(hit!=null && (closest==null || start.squareDistanceTo(hit.hitVec)<start.squareDistanceTo(closest.hitVec))) closest=hit;
      }
      setBlockBoundsBasedOnState(world,x,y,z);
      return closest;
    }
    return super.collisionRayTrace(world, x, y, z, start, end);
  }

  /** Divides a manually chosen model envelope into actual occupied blocks. */
  public BlockDecorModel withMultipartBounds(
      float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
    if (!collisionParts.isEmpty() || blockHeight != 1)
      throw new IllegalStateException("multipart bounds require an unconfigured structure");
    if (!(minX < maxX && minY < maxY && minZ < maxZ)
        || minX >= 1 || maxX <= 0 || minY >= 1 || maxY <= 0 || minZ >= 1 || maxZ <= 0)
      throw new IllegalArgumentException("bounds must intersect the owner block");
    withRotatingBounds(Math.max(0, minX), Math.max(0, minY), Math.max(0, minZ),
        Math.min(1, maxX), Math.min(1, maxY), Math.min(1, maxZ));
    collisionParts.addAll(ModelCollisionPart.partition(
        new float[] {minX, minY, minZ, maxX, maxY, maxZ}));
    return this;
  }

  public BlockDecorModel addVerticalCollision(int offset) {
    return addVerticalCollision(offset, 0, 0, 0, 1, 1, 1);
  }

  public BlockDecorModel addVerticalCollision(
      int offset, float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
    return addCollisionPart(Axis.VERTICAL, offset, minX, minY, minZ, maxX, maxY, maxZ);
  }

  public BlockDecorModel addVerticalCollisionUsingBaseBounds(int offset) {
    if (simpleBounds == null) {
      throw new IllegalStateException("base bounds must be set before reusing them");
    }
    return addVerticalCollision(
        offset,
        simpleBounds[0],
        simpleBounds[1],
        simpleBounds[2],
        simpleBounds[3],
        simpleBounds[4],
        simpleBounds[5]);
  }

  public BlockDecorModel addSideCollision(int offset) {
    return addSideCollision(offset, 0, 0, 0, 1, 1, 1);
  }

  public BlockDecorModel addSideCollision(
      int offset, float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
    return addCollisionPart(Axis.SIDE, offset, minX, minY, minZ, maxX, maxY, maxZ);
  }

  public BlockDecorModel addForwardCollision(int offset) {
    return addForwardCollision(offset, 0, 0, 0, 1, 1, 1);
  }

  public BlockDecorModel addForwardCollision(
      int offset, float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
    return addCollisionPart(Axis.FORWARD, offset, minX, minY, minZ, maxX, maxY, maxZ);
  }

  private BlockDecorModel addCollisionPart(
      Axis axis,
      int offset,
      float minX,
      float minY,
      float minZ,
      float maxX,
      float maxY,
      float maxZ) {
    if (minX < 0
        || minY < 0
        || minZ < 0
        || maxX > 1
        || maxY > 1
        || maxZ > 1
        || minX >= maxX
        || minY >= maxY
        || minZ >= maxZ) {
      throw new IllegalArgumentException("collision bounds must be inside 0..1 and min < max");
    }
    ModelCollisionPart part = new ModelCollisionPart(axis, offset,
        new float[] {minX, minY, minZ, maxX, maxY, maxZ});
    for (ModelCollisionPart existing : collisionParts) {
      if (existing.localX == part.localX && existing.localY == part.localY
          && existing.localZ == part.localZ) {
        throw new IllegalArgumentException(
            "collision part already exists at " + axis + " " + offset);
      }
    }
    collisionParts.add(part);
    return this;
  }

  public BlockDecorModel withDrop(Item item) {
    return withDrop(item, 0);
  }

  public BlockDecorModel withDrop(Item item, int meta) {
    this.dropItem = item;
    this.dropMeta = meta;
    return this;
  }

  public BlockDecorModel withPickup(Item item) {
    return withPickup(item, 0);
  }

  public BlockDecorModel withPickup(Item item, int meta) {
    this.pickupItem = item;
    this.pickupMeta = meta;
    return this;
  }

  public BlockDecorModel withParticle(Block block) {
    return withParticle(block, 0);
  }

  public BlockDecorModel withParticle(Block block, int meta) {
    this.particleBlock = block;
    this.particleMeta = meta;
    this.customParticleBlock = true;
    return this;
  }

  /** Uses another model texture as the source for vanilla breaking particles. */
  public BlockDecorModel withParticleTexture(String texture) {
    if (texture == null || texture.isEmpty())
      throw new IllegalArgumentException("texture must not be empty");
    this.particleTextureName = texture;
    this.customParticleBlock = false;
    return this;
  }

  public BlockDecorModel withRequiredSupport() {
    this.requiresSupport = true;
    return this;
  }

  public BlockDecorModel withRequiredSupport(Item collapseDrop) {
    this.requiresSupport = true;
    this.unsupportedDropItem = collapseDrop;
    return this;
  }

  public BlockDecorModel withAnimation(String animation, boolean loop) {
    this.animationName = animation;
    this.loopAnimation = loop;
    if(animation!=null && !animation.isEmpty()) dynamicModelRender=true;
    return this;
  }

  /**
   * Enables manual texture animation for Gecko models. GeckoLib 1.7.10 does not apply vanilla PNG
   * .mcmeta animation to model textures, so frames are loaded from texture_0.png, texture_1.png,
   * ... texture_N.png.
   */
  public BlockDecorModel withAnimatedTexture(int frameCount, int frameSpeedMs) {
    if (frameCount < 1) throw new IllegalArgumentException("frameCount must be >= 1");
    if (frameSpeedMs < 1) throw new IllegalArgumentException("frameSpeedMs must be >= 1");
    this.textureFrameCount = frameCount;
    this.textureFrameSpeed = frameSpeedMs;
    if(frameCount>1) dynamicModelRender=true;
    return this;
  }

  public BlockDecorModel withBounds(
      float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
    return withRotatingBounds(minX, minY, minZ, maxX, maxY, maxZ);
  }

  @Override
  public boolean renderAsNormalBlock() {
    return false;
  }

  @Override
  public boolean isOpaqueCube() {
    return false;
  }

  @Override
  public int getRenderType() {
    return usesDecorChunkRendering() ? decorChunkRenderId : -1;
  }

  @Override
  @SideOnly(Side.CLIENT)
  public IIcon getIcon(int side, int metadata) {
    if (!customParticleBlock && modelParticleIcon != null) return modelParticleIcon;
    return particleBlock.getIcon(side, particleMeta);
  }

  /**
   * Gecko textures are normally bound directly by the TESR. Registering the same PNG in the block
   * atlas gives vanilla EntityDiggingFX a real IIcon.
   */
  @Override
  @SideOnly(Side.CLIENT)
  public void registerBlockIcons(IIconRegister iconRegister) {
    modelParticleIcon = ru.givler.mbo.client.render.decormodels.DecorAtlasSprite.registerParticles(iconRegister,
        ru.givler.mbo.client.model.decormodels.DecorResources.texture(particleTextureName, ""));
  }

  @Override
  public boolean onBlockActivated(
      World world,
      int x,
      int y,
      int z,
      EntityPlayer player,
      int side,
      float hitX,
      float hitY,
      float hitZ) {
    if (ru.givler.mbo.handler.HangingEvents.activate(world, x, y, z, player)) return true;
    if(isTemporaryBed())return ru.givler.mbo.handler.DecorInteractions.sleep(this,world,x,y,z,player);
    if(seatingPositions!=null)return ru.givler.mbo.handler.DecorInteractions.sit(this,world,x,y,z,player,hitX,hitZ);
    if (pickupItem == null) return false;
    if (world.isRemote) return true;
    world.setBlockToAir(x, y, z);
    ItemStack pickup = new ItemStack(pickupItem, 1, pickupMeta);
    if (!player.inventory.addItemStackToInventory(pickup)) {
      world.spawnEntityInWorld(new EntityItem(world, x + 0.5, y + 0.5, z + 0.5, pickup));
    }
    player.inventoryContainer.detectAndSendChanges();
    world.playSoundAtEntity(
        player,
        "random.pop",
        0.2F,
        ((world.rand.nextFloat() - world.rand.nextFloat()) * 0.7F + 1.0F) * 2.0F);
    return true;
  }

  @Override
  public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
    super.onNeighborBlockChange(world, x, y, z, neighbor);
    if (!requiresSupport || world.isRemote || isTopPart(world.getBlockMetadata(x, y, z))) return;
    Block below = world.getBlock(x, y - 1, z);
    if (below.isSideSolid(world, x, y - 1, z, ForgeDirection.UP)) return;
    Item item =
        unsupportedDropItem != null
            ? unsupportedDropItem
            : (dropItem != null ? dropItem : Item.getItemFromBlock(this));
    int meta = unsupportedDropItem != null ? 0 : (dropItem != null ? dropMeta : 0);
    if (item != null)
      world.spawnEntityInWorld(
          new EntityItem(world, x + 0.5, y + 0.5, z + 0.5, new ItemStack(item, 1, meta)));
    world.setBlockToAir(x, y, z);
  }

  @SideOnly(Side.CLIENT)
  @Override
  public boolean addDestroyEffects(
      World world, int x, int y, int z, int meta, EffectRenderer effectRenderer) {
    for (int i = 0; i < 4; ++i) {
      for (int j = 0; j < 4; ++j) {
        for (int k = 0; k < 4; ++k) {
          double px = x + (i + 0.5D) / 4.0D;
          double py = y + (j + 0.5D) / 4.0D;
          double pz = z + (k + 0.5D) / 4.0D;
          effectRenderer.addEffect(
              (new EntityDiggingFX(
                      world, px, py, pz, px - x - 0.5D, py - y - 0.5D, pz - z - 0.5D, this, meta))
                  .applyColourMultiplier(x, y, z));
        }
      }
    }
    return true;
  }

  @SideOnly(Side.CLIENT)
  @Override
  public boolean addHitEffects(
      World world, MovingObjectPosition target, EffectRenderer effectRenderer) {
    int x = target.blockX;
    int y = target.blockY;
    int z = target.blockZ;
    int side = target.sideHit;
    int meta = world.getBlockMetadata(x, y, z);
    setBlockBoundsBasedOnState(world,x,y,z);
    float inset = 0.1F;

    double px =
        x
            + world.rand.nextDouble()
                * (this.getBlockBoundsMaxX() - this.getBlockBoundsMinX() - 0.2F)
            + 0.1F
            + this.getBlockBoundsMinX();
    double py =
        y
            + world.rand.nextDouble()
                * (this.getBlockBoundsMaxY() - this.getBlockBoundsMinY() - 0.2F)
            + 0.1F
            + this.getBlockBoundsMinY();
    double pz =
        z
            + world.rand.nextDouble()
                * (this.getBlockBoundsMaxZ() - this.getBlockBoundsMinZ() - 0.2F)
            + 0.1F
            + this.getBlockBoundsMinZ();

    if (side == 0) py = y + this.getBlockBoundsMinY() - inset;
    if (side == 1) py = y + this.getBlockBoundsMaxY() + inset;
    if (side == 2) pz = z + this.getBlockBoundsMinZ() - inset;
    if (side == 3) pz = z + this.getBlockBoundsMaxZ() + inset;
    if (side == 4) px = x + this.getBlockBoundsMinX() - inset;
    if (side == 5) px = x + this.getBlockBoundsMaxX() + inset;

    effectRenderer.addEffect(
        (new EntityDiggingFX(world, px, py, pz, 0.0D, 0.0D, 0.0D, this, meta))
            .applyColourMultiplier(x, y, z)
            .multiplyVelocity(0.2F)
            .multipleParticleScaleBy(0.6F));
    return true;
  }

  @Override
  public boolean hasTileEntity(int metadata) {
    return !isTopPart(metadata);
  }

  @Override
  public TileEntity createNewTileEntity(World world, int metadata) {
    if (isTopPart(metadata)) return null;
    ModelTileBase tile = new ModelTileBase(textureName, modelName, animationName, loopAnimation);
    tile.frameCount = textureFrameCount;
    tile.frameSpeed = textureFrameSpeed;
    return tile;
  }

  @Override
  public boolean canPlaceBlockAt(World world, int x, int y, int z) {
    if (!super.canPlaceBlockAt(world, x, y, z)) return false;
    for (int i = 1; i < blockHeight; i++) {
      if (!world.getBlock(x, y + i, z).isAir(world, x, y + i, z)) {
        return false;
      }
    }
    return true;
  }

  /** Shared by placement validation and helper creation, so oriented structures cannot disagree. */
  protected int getPlacementFacing(EntityLivingBase placer) {
    return MathHelper.floor_double((double) (placer.rotationYaw * 4.0F / 360.0F) + 2.5) & 3;
  }

  @Override
  public void onBlockPlacedBy(
      World world, int x, int y, int z, EntityLivingBase player, ItemStack stack) {
    int facing = getPlacementFacing(player);
    world.setBlockMetadataWithNotify(x, y, z, facing, 2);
    for (int i = 1; i < blockHeight; i++) {
      world.setBlock(x, y + i, z, this, facing + TOP_META_OFFSET, 2);
    }
    placeCollisionParts(world, x, y, z, facing);
  }

  public boolean canPlaceStructureAt(World world, int x, int y, int z, EntityLivingBase placer) {
    int facing = getPlacementFacing(placer);
    for (int i = 1; i < blockHeight; i++) {
      if (y + i < 0 || y + i >= world.getHeight()) return false;
      Block block = world.getBlock(x, y + i, z);
      if (!block.isAir(world, x, y + i, z) && !block.isReplaceable(world, x, y + i, z))
        return false;
    }
    for (ModelCollisionPart part : collisionParts) {
      int[] pos = collisionPosition(x, y, z, facing, part);
      if (pos[1] < 0 || pos[1] >= world.getHeight()) return false;
      Block block = world.getBlock(pos[0], pos[1], pos[2]);
      if (!block.isAir(world, pos[0], pos[1], pos[2])
          && !block.isReplaceable(world, pos[0], pos[1], pos[2])) return false;
    }
    return true;
  }

  private void placeCollisionParts(World world, int x, int y, int z, int facing) {
    for (ModelCollisionPart part : collisionParts) {
      int[] pos = collisionPosition(x, y, z, facing, part);
      world.setBlock(pos[0], pos[1], pos[2], MboBlocks.modelCollisionPart, 0, 3);
      TileEntity tile = world.getTileEntity(pos[0], pos[1], pos[2]);
      if (tile instanceof TileEntityModelCollision) {
        float[][] boxes=new float[part.boxes.length][];
        for(int i=0;i<boxes.length;i++) boxes[i]=rotateBounds(part.boxes[i],facing);
        ((TileEntityModelCollision) tile).configure(x, y, z, boxes);
        world.markBlockForUpdate(pos[0], pos[1], pos[2]);
      }
    }
  }
  public java.util.List<int[]> getCollisionPartPositions(int x,int y,int z,int facing) {
    java.util.List<int[]> positions=new java.util.ArrayList<>();
    for(ModelCollisionPart part:collisionParts)positions.add(collisionPosition(x,y,z,facing,part));
    return positions;
  }

  private int[] collisionPosition(int x, int y, int z, int facing, ModelCollisionPart part) {
    int localX = part.localX;
    int localY = part.localY;
    int localZ = part.localZ;
    int worldX;
    int worldZ;
    switch (facing & 3) {
      case 1:
        worldX = -localZ;
        worldZ = localX;
        break;
      case 2:
        worldX = -localX;
        worldZ = -localZ;
        break;
      case 3:
        worldX = localZ;
        worldZ = -localX;
        break;
      case 0:
      default:
        worldX = localX;
        worldZ = localZ;
        break;
    }
    return new int[] {x + worldX, y + localY, z + worldZ};
  }

  protected float[] rotateBounds(float[] b, int facing) {
    float minX = 1, minZ = 1, maxX = 0, maxZ = 0;
    float[] xs = {b[0], b[3]};
    float[] zs = {b[2], b[5]};
    for (float px : xs)
      for (float pz : zs) {
        float x = px - 0.5F;
        float z = pz - 0.5F;
        float rx, rz;
        switch (facing & 3) {
          case 1:
            rx = -z;
            rz = x;
            break;
          case 2:
            rx = -x;
            rz = -z;
            break;
          case 3:
            rx = z;
            rz = -x;
            break;
          case 0:
          default:
            rx = x;
            rz = z;
            break;
        }
        rx += 0.5F;
        rz += 0.5F;
        minX = Math.min(minX, rx);
        maxX = Math.max(maxX, rx);
        minZ = Math.min(minZ, rz);
        maxZ = Math.max(maxZ, rz);
      }
    return new float[] {minX, b[1], minZ, maxX, b[4], maxZ};
  }

  @Override
  public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
    if (isTopPart(meta)) {
      // Разрушили верх — убираем низ
      for (int i = 1; i < blockHeight; i++) {
        int checkY = y - i;
        if (world.getBlock(x, checkY, z) == this) world.setBlockToAir(x, checkY, z);
        else break;
      }
    } else {
      removeCollisionParts(world, x, y, z, meta & 3);
      for (int i = 1; i < blockHeight; i++) {
        if (world.getBlock(x, y + i, z) == this && isTopPart(world.getBlockMetadata(x, y + i, z))) {
          world.setBlockToAir(x, y + i, z);
        } else break;
      }
    }
    super.breakBlock(world, x, y, z, block, meta);
    if(cameraSensitiveDecor())world.markBlockRangeForRenderUpdate(x-3,y-3,z-3,x+3,y+3,z+3);
  }

  @Override
  public int quantityDropped(int meta, int fortune, java.util.Random random) {
    return isTopPart(meta) ? 0 : 1;
  }

  private void removeCollisionParts(World world, int x, int y, int z, int facing) {
    for (ModelCollisionPart part : collisionParts) {
      int[] pos = collisionPosition(x, y, z, facing, part);
      if (world.getBlock(pos[0], pos[1], pos[2]) == MboBlocks.modelCollisionPart) {
        TileEntity tile = world.getTileEntity(pos[0], pos[1], pos[2]);
        if (tile instanceof TileEntityModelCollision) {
          TileEntityModelCollision collision = (TileEntityModelCollision) tile;
          if (collision.getOwnerX() == x
              && collision.getOwnerY() == y
              && collision.getOwnerZ() == z) {
            world.setBlockToAir(pos[0], pos[1], pos[2]);
          }
        }
      }
    }
  }

  @Override
  public Item getItemDropped(int meta, java.util.Random random, int fortune) {
    if (isTopPart(meta)) return null;
    return dropItem != null ? dropItem : Item.getItemFromBlock(this);
  }

  @Override
  public int damageDropped(int meta) {
    return dropItem != null ? dropMeta : 0;
  }

  @Override
  public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
    Pose pose=pose(world,x,y,z);
    if (pose!=null) {
      float[] b=pose.bounds;
      super.setBlockBounds(b[0],b[1],b[2],b[3],b[4],b[5]);
      return;
    }
    if (simpleBounds != null) {
      float[] b = rotateBounds(simpleBounds, world.getBlockMetadata(x, y, z) & 3);
      super.setBlockBounds(b[0], b[1], b[2], b[3], b[4], b[5]);
      return;
    }
    if (rotationBounds == null) return;
    int meta = world.getBlockMetadata(x, y, z) & 3;
    if (meta < rotationBounds.length) {
      float[] b = rotationBounds[meta];
      super.setBlockBounds(b[0], b[1], b[2], b[3], b[4], b[5]);
    }
  }

  @Override
  public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
    if (disableCollision) return null;
    setBlockBoundsBasedOnState(world, x, y, z);
    return super.getCollisionBoundingBoxFromPool(world, x, y, z);
  }

  @Override
  public AxisAlignedBB getSelectedBoundingBoxFromPool(World world, int x, int y, int z) {
    int meta = world.getBlockMetadata(x, y, z);
    if (isTopPart(meta)) {
      return world.getBlock(x, y - 1, z).getSelectedBoundingBoxFromPool(world, x, y - 1, z);
    }
    setBlockBoundsBasedOnState(world, x, y, z);
    return super.getSelectedBoundingBoxFromPool(world, x, y, z);
  }

  public String getTextureName() {
    return textureName;
  }

  public String getModelName() {
    return modelName;
  }

  public void register() {
    GameRegistry.registerBlock(this, ItemBlockDecorModel.class, name);
  }

  public int modelBaseY(int y, int meta) {
    return blockHeight > 1 && isTopPart(meta) ? y - 1 : y;
  }

  private boolean isTopPart(int meta) {
    return (meta & TOP_META_OFFSET) != 0;
  }
}
