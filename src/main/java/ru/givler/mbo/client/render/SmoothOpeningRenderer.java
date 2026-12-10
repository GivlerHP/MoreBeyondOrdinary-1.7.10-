package ru.givler.mbo.client.render;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.integration.carpentersblocks.client.render.CarpenterOpeningBridge;
import ru.givler.mbo.integration.thaumcraft.client.render.ThaumcraftOpeningBridge;

/** Rotates vertices produced by Minecraft's own renderer, retaining native models and UVs. */
public final class SmoothOpeningRenderer {
  private static final int DOOR = 0, TRAPDOOR = 1, GATE = 2, GARAGE = 3;
  /** Set while a garage piece is drawn with forced closed data: begin() must not read it as a state change. */
  private static final ThreadLocal<Boolean> FORCED_GARAGE = new ThreadLocal<Boolean>();
  private static boolean thaumcraftLoaded, carpenters;
  private static boolean neodymiumLoaded;
  private static volatile boolean renderedBeforeTranslucent;
  private static float framePartialTicks;
  private static final long DURATION = 400L;
  private static final long RESTORE_GRACE = 150L;

  /**
   * begin() can be called from FalseTweaks chunk worker threads while tick()/render()/interact()
   * run on the client thread. A plain HashMap is therefore unsafe here.
   */
  private static final ConcurrentMap<Key, State> STATES = new ConcurrentHashMap<Key, State>();

  private static final ThreadLocal<Context> ACTIVE = new ThreadLocal<Context>();
  private static final ThreadLocal<Integer> DEPTH =
      new ThreadLocal<Integer>() {
        protected Integer initialValue() {
          return 0;
        }
      };
  private static final ThreadLocal<double[]> RESULT =
      new ThreadLocal<double[]>() {
        protected double[] initialValue() {
          return new double[3];
        }
      };
  private static final ThreadLocal<float[]> COLOR_RESULT =
      new ThreadLocal<float[]>() {
        protected float[] initialValue() {
          return new float[3];
        }
      };
  private static final ThreadLocal<Boolean> SPLITTING_CARPENTER_CUBOID = new ThreadLocal<Boolean>();
  private static Method carpenterRenderCuboid;

  public static void configureIntegrations() {
    thaumcraftLoaded = Loader.isModLoaded("Thaumcraft");
    carpenters = Loader.isModLoaded("CarpentersBlocks");
    neodymiumLoaded = Loader.isModLoaded("neodymium") || Loader.isModLoaded("angelica");
    makePanesMainThreadOnly();
  }

  private static void makePanesMainThreadOnly() {
    if (!Loader.isModLoaded("falsetweaks")) return;
    try {
      Method setter = Block.class.getMethod("ft$isThreadSafe", boolean.class);
      int changed = 0;
      for (Object value : Block.blockRegistry)
        if (value instanceof BlockPane) {
          setter.invoke(value, false);
          changed++;
        }
      System.out.println("[MBO] FalseTweaks pane compatibility enabled for " + changed + " blocks");
    } catch (Throwable error) {
      System.err.println("[MBO] Could not configure FalseTweaks panes: " + error);
    }
  }

  public static boolean begin(RenderBlocks renderer, Block block, int x, int y, int z) {
    DEPTH.set(DEPTH.get() + 1);
    IBlockAccess access = renderer.blockAccess;
    if (access == null) return false;
    Snapshot snapshot = snapshot(access, block, x, y, z);
    if (snapshot == null) return false;
    int baseY = snapshot.baseY;
    if (access.getBlock(x, baseY, z) != block) return false;
    int meta = snapshot.meta;
    boolean open = (meta & 4) != 0;
    long now = System.currentTimeMillis();
    Key key = new Key(x, baseY, z);
    State state = STATES.get(key);
    if (Boolean.TRUE.equals(FORCED_GARAGE.get())) {
      if (state != null && state.active(now)) ACTIVE.set(new Context(state, renderer, now, y, false));
      return false;
    }
    if (state == null || state.block != block) {
      STATES.put(key, new State(block, x, baseY, z, meta, open, now, snapshot.kind));
      return OpeningJsonRenderer.render(renderer, block, x, y, z);
    }
    state.seen = now;
    if (state.open != open) {
      // Chunk builders read snapshots that can lag or disagree with the world
      // (incomplete neighbours, missing tile data). Without a real block change
      // at this door, adopt the new pose silently instead of animating.
      if (recentlyChanged(x, baseY, z, now)) state.begin(open, meta, now);
      else state.settle(open, meta);
    }
    else state.meta = meta;
    if (!state.active(now) && !(access instanceof World) && state.rebuiltAt == 0L
        && now - state.start >= DURATION) state.rebuiltAt = now;
    if (state.active(now))
      ACTIVE.set(
          new Context(
              state, renderer, now, y, isCarpenterBlock(block) && !(access instanceof World)));
    // Chunk display lists must omit a moving block. The World-backed
    // renderer below draws it every frame instead.
    if (state.active(now) && !(access instanceof World) && !isCarpenterBlock(block)) return true;
    if (OpeningJsonRenderer.render(renderer, block, x, y, z)) return true;
    if (state.active(now) && access instanceof World && snapshot.kind == TRAPDOOR
        && !isCarpenterBlock(block)) {
      OpeningJsonRenderer.renderAnimatedTrapdoor(renderer, block, x, y, z);
      return true;
    }
    return false;
  }

  public static void end() {
    int depth = DEPTH.get() - 1;
    if (depth <= 0) {
      // Keep the tiny per-thread slots, but drop the world/context reference.
      // Removing them recreated two ThreadLocalMap.Entry objects on every rendered block.
      DEPTH.set(0);
      ACTIVE.set(null);
    } else DEPTH.set(depth);
  }

  public static double[] transform(double x, double y, double z) {
    double[] out = RESULT.get();
    out[0] = x;
    out[1] = y;
    out[2] = z;
    Context c = ACTIVE.get();
    if (c == null) return out;
    // Some block renderers emit connected or decorative geometry for neighbouring blocks.
    // The animation context belongs only to the block currently passed to RenderBlocks;
    // transforming every nested vertex makes plants and other cutout blocks disappear or rotate.
    if (!belongsToRenderedBlock(c, x, y, z)) return out;
    // Keep vertices in the chunk buffer (Carpenter's renderer requires
    // that), but move its static copy out of view during the transition.
    if (c.hideChunkCopy) {
      // Collapse the static copy into one point inside its block: zero-area quads are
      // never drawn. Moving it 4096 blocks down worked with display lists, but Celeritas
      // packs positions relative to the section and clamped it back into view (doubling).
      out[0] = c.state.x + 0.5D;
      out[1] = c.renderY + 0.5D;
      out[2] = c.state.z + 0.5D;
      return out;
    }
    State s = c.state;
    float shown = s.shownAngle(c.now);
    if (s.kind == GARAGE) {
      rollGarage(out, s, shown / 90F);
      return out;
    }
    float target = s.open ? 90F : 0F;
    float delta = shown - target;
    if (Math.abs(delta) < .01F) return out;
    if (s.kind == DOOR) rotateDoor(out, s, delta);
    else if (s.kind == TRAPDOOR) rotateTrapdoor(out, s, delta);
    else rotateGate(out, c, delta);
    return out;
  }
  /**
   * Garage door piece drawn in its closed shape. t = 0 closed, 1 open: the piece rises to
   * the host (topmost) piece and shrinks to the rolled-up box in its upper half.
   */
  private static void rollGarage(double[] p, State s, float t) {
    if (t <= 0F) return;
    int above = s.meta >>> 8;
    double top = s.y + 1D;
    double scale = 1D - 0.5D * t;
    p[1] = top - (top - p[1]) * scale + above * t;
  }

  public static boolean hasAnimationContext() { return ACTIVE.get()!=null; }

  private static boolean belongsToRenderedBlock(Context context, double x, double y, double z) {
    State state = context.state;
    final double epsilon = 0.001D;
    // Handles and hinges stick out of the block (Carpenter's door handle does); their
    // vertices must move with the door, otherwise the handle stretches between the two
    // positions. Neighbour geometry starts a whole block away, so 0.4 stays safe.
    final double overhang = 0.4D;
    if (x < state.x - overhang
        || x > state.x + 1D + overhang
        || z < state.z - overhang
        || z > state.z + 1D + overhang) return false;
    // Gates and tall modded models can extend above their block; two blocks also covers a door half.
    // Hatch handles hang below the block, the same overhang applies downwards.
    return y >= context.renderY - overhang && y <= context.renderY + 2D + epsilon;
  }

  public static float[] correctColor(float red, float green, float blue) {
    float[] out = COLOR_RESULT.get();
    out[0] = red;
    out[1] = green;
    out[2] = blue;
    Context context = ACTIVE.get();
    if (context == null) return out;
    // JSON models supply their own per-face shading. The legacy AO repair
    // below would brighten their dark sides every time an animation runs.
    // Carpenter's colours already carry dye, cover tint and face shading; lifting them
    // to 0.8 washed animated Carpenter blocks out to nearly white.
    if (OpeningJsonRenderer.supports(context.state.block) || context.state.kind == TRAPDOOR
        || isCarpenterBlock(context.state.block)) return out;
    float max = Math.max(red, Math.max(green, blue));
    // RenderBlocks calculates ambient occlusion before our vertices are
    // rotated. A face touching a neighbour therefore carries its old dark
    // AO patch into open space. Remove that multiplier during animation;
    // Tessellator brightness/lightmap still supplies the actual world light.
    if (max > 0F && max < 0.8F) {
      float scale = 0.8F / max;
      out[0] = Math.min(1F, red * scale);
      out[1] = Math.min(1F, green * scale);
      out[2] = Math.min(1F, blue * scale);
    }
    return out;
  }

  public static int correctBrightness(int brightness) {
    Context context = ACTIVE.get();
    if (context == null) return brightness;
    State state = context.state;
    IBlockAccess access = context.renderer.blockAccess;
    int corrected =
        state.block.getMixedBrightnessForBlock(access, state.x, context.renderY, state.z);
    int oldBlock = brightness & 0xFFFF, oldSky = (brightness >>> 16) & 0xFFFF;
    int ownBlock = corrected & 0xFFFF, ownSky = (corrected >>> 16) & 0xFFFF;
    // Only repair a strong occlusion leak. Small differences are normal
    // vanilla face lighting and must remain untouched.
    if (ownBlock - oldBlock < 64 && ownSky - oldSky < 64) return brightness;
    return Math.max(oldSky, ownSky) << 16 | Math.max(oldBlock, ownBlock);
  }

  private static void rotateDoor(double[] p, State s, float delta) {
    int dir = s.meta & 3;
    boolean right = (s.meta & 16) != 0;
    double px, pz;
    final double h = 0.09375D, far = 1D - h;
    switch (dir) {
      case 0:
        px = s.x + h;
        pz = s.z + (right ? far : h);
        break;
      case 1:
        px = s.x + (right ? h : far);
        pz = s.z + h;
        break;
      case 2:
        px = s.x + far;
        pz = s.z + (right ? h : far);
        break;
      default:
        px = s.x + (right ? far : h);
        pz = s.z + far;
    }
    // Vanilla's four closed directions all use the same hinge rule:
    // left hinge opens -90 degrees, right hinge opens +90 degrees.
    rotateY(p, px, pz, delta * (right ? 1 : -1));
  }

  private static void rotateTrapdoor(double[] p, State s, float delta) {
    int dir = s.meta & 3;
    boolean top = (s.meta & 8) != 0;
    double hingeY = s.y + (top ? 1D : 0D);
    float side = top ? -1F : 1F;
    if (dir == 0) rotateX(p, hingeY, s.z + 1, delta * side);
    else if (dir == 1) rotateX(p, hingeY, s.z, -delta * side);
    else if (dir == 2) rotateZ(p, s.x + 1, hingeY, -delta * side);
    else rotateZ(p, s.x, hingeY, delta * side);
  }

  private static void rotateGate(double[] p, Context context, float delta) {
    State s = context.state;
    RenderBlocks renderer = context.renderer;
    int dir = s.meta & 3;
    boolean alongX = (dir & 1) == 0;
    double px, pz;
    boolean second;
    boolean carpenterGate = isCarpenterGate(s.block);
    if (carpenterGate) {
      // rotateBounds() has already converted Carpenter's local bounds
      // to world orientation before vertices reach the Tessellator.
      if (isCarpenterFixedGatePost(renderer, alongX)) return;
      second =
          alongX
              ? (renderer.renderMinX + renderer.renderMaxX) * .5D > .5D
              : (renderer.renderMinZ + renderer.renderMaxZ) * .5D > .5D;
    } else {
      if (isFixedGatePost(renderer, alongX)) return;
      second =
          alongX
              ? (renderer.renderMinX + renderer.renderMaxX) * .5D > .5D
              : (renderer.renderMinZ + renderer.renderMaxZ) * .5D > .5D;
    }
    // Select a leaf once from the cuboid bounds, not independently for
    // every vertex. Carpenter's rotates its cuboids before they reach the
    // tessellator, so vertex-based selection tears one rail into pieces.
    if (alongX) {
      px = s.x + (second ? .875D : .125D);
      pz = s.z + .5;
    } else {
      px = s.x + .5;
      pz = s.z + (second ? .875D : .125D);
    }
    // Vanilla gate metadata: 0=south, 1=west, 2=north, 3=east.
    // For north/south the opened bounds are mirrored relative to the
    // closed X-aligned rails; west/east use the opposite pair.
    int directionSign = dir < 2 ? -1 : 1;
    rotateY(p, px, pz, delta * directionSign * (second ? 1 : -1));
  }

  private static boolean isFixedGatePost(RenderBlocks renderer, boolean alongX) {
    // Vanilla (and subclasses used by MBO/BoP) has tall stationary posts;
    // its moving rails are shorter.  A footprint test also matches the
    // already-open rails and makes opening appear instantaneous.
    return renderer.renderMaxY - renderer.renderMinY > .65D;
  }

  private static boolean isCarpenterFixedGatePost(RenderBlocks renderer, boolean alongX) {
    double axisMin = alongX ? renderer.renderMinX : renderer.renderMinZ;
    double axisMax = alongX ? renderer.renderMaxX : renderer.renderMaxZ;
    double crossMin = alongX ? renderer.renderMinZ : renderer.renderMinX;
    double crossMax = alongX ? renderer.renderMaxZ : renderer.renderMaxX;
    double axisCenter = (axisMin + axisMax) * .5D;
    double crossCenter = (crossMin + crossMax) * .5D;
    double axisWidth = axisMax - axisMin;
    double crossWidth = crossMax - crossMin;
    // The permanent hinge posts used by Carpenter's renderer are the
    // narrow, centred-X cuboids at the two local Z edges.  Checking their
    // footprint instead of height keeps tall pickets and wall panels in
    // the animated leaf.
    return Math.abs(crossCenter - .5D) < .02D
        && axisWidth <= .14D
        && crossWidth <= .14D
        && (axisCenter <= .1D || axisCenter >= .9D);
  }

  /** Splits a closed Carpenter gate cuboid at local Z=0.5 before vertices are built. */
  public static boolean splitCarpenterGateCuboid(
      Object handler,
      net.minecraft.item.ItemStack cover,
      int x,
      int y,
      int z,
      double minX,
      double minY,
      double minZ,
      double maxX,
      double maxY,
      double maxZ,
      net.minecraftforge.common.util.ForgeDirection[] rotations) {
    Context context = ACTIVE.get();
    if (context == null
        || !isCarpenterGate(context.state.block)
        || context.state.open
        || !context.state.active(context.now)
        || Boolean.TRUE.equals(SPLITTING_CARPENTER_CUBOID.get())
        || minZ >= .5D
        || maxZ <= .5D) return false;
    try {
      if (carpenterRenderCuboid == null) {
        carpenterRenderCuboid =
            handler
                .getClass()
                .getSuperclass()
                .getDeclaredMethod(
                    "renderBlockWithRotation",
                    net.minecraft.item.ItemStack.class,
                    int.class,
                    int.class,
                    int.class,
                    double.class,
                    double.class,
                    double.class,
                    double.class,
                    double.class,
                    double.class,
                    net.minecraftforge.common.util.ForgeDirection[].class);
        carpenterRenderCuboid.setAccessible(true);
      }
      SPLITTING_CARPENTER_CUBOID.set(Boolean.TRUE);
      carpenterRenderCuboid.invoke(
          handler, cover, x, y, z, minX, minY, minZ, maxX, maxY, .5D, rotations);
      carpenterRenderCuboid.invoke(
          handler, cover, x, y, z, minX, minY, .5D, maxX, maxY, maxZ, rotations);
      return true;
    } catch (Exception ignored) {
      return false;
    } finally {
      SPLITTING_CARPENTER_CUBOID.remove();
    }
  }

  private static void rotateY(double[] p, double px, double pz, float degrees) {
    double a = Math.toRadians(degrees),
        c = Math.cos(a),
        s = Math.sin(a),
        x = p[0] - px,
        z = p[2] - pz;
    p[0] = px + x * c - z * s;
    p[2] = pz + x * s + z * c;
  }

  private static void rotateX(double[] p, double py, double pz, float degrees) {
    double a = Math.toRadians(degrees),
        c = Math.cos(a),
        s = Math.sin(a),
        y = p[1] - py,
        z = p[2] - pz;
    p[1] = py + y * c - z * s;
    p[2] = pz + y * s + z * c;
  }

  private static void rotateZ(double[] p, double px, double py, float degrees) {
    double a = Math.toRadians(degrees),
        c = Math.cos(a),
        s = Math.sin(a),
        x = p[0] - px,
        y = p[1] - py;
    p[0] = px + x * c - y * s;
    p[1] = py + x * s + y * c;
  }

  /** Positions (door base and the block above) with a real block change, by time. */
  private static final ConcurrentMap<Long, Long> CHANGES = new ConcurrentHashMap<Long, Long>();
  private static final long CHANGE_WINDOW = 3000L;
  private static final OpeningChangeWatcher WATCHER = new OpeningChangeWatcher();
  private static World watchedWorld;

  static void blockChanged(int x, int y, int z) {
    CHANGES.put(packedPosition(x, y, z), System.currentTimeMillis());
  }

  private static boolean recentlyChanged(int x, int baseY, int z, long now) {
    // A door's open bit lives in its lower half; the upper half can change too.
    return changedSince(packedPosition(x, baseY, z), now) || changedSince(packedPosition(x, baseY + 1, z), now);
  }

  private static boolean changedSince(long key, long now) {
    Long at = CHANGES.get(key);
    return at != null && now - at <= CHANGE_WINDOW;
  }

  private static long packedPosition(int x, int y, int z) {
    return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
  }

  @SubscribeEvent
  public void tick(TickEvent.ClientTickEvent e) {
    if (e.phase != TickEvent.Phase.END) return;
    renderedBeforeTranslucent = false;
    Minecraft mc = Minecraft.getMinecraft();
    World w = mc.theWorld;
    if (w != watchedWorld) {
      if (watchedWorld != null) watchedWorld.removeWorldAccess(WATCHER);
      if (w != null) w.addWorldAccess(WATCHER);
      watchedWorld = w;
      CHANGES.clear();
    }
    if (w == null) {
      STATES.clear();
      return;
    }
    long now = System.currentTimeMillis();
    if (!CHANGES.isEmpty())
      for (Map.Entry<Long, Long> change : CHANGES.entrySet())
        if (now - change.getValue() > CHANGE_WINDOW) CHANGES.remove(change.getKey(), change.getValue());

    // Weakly-consistent iteration is safe while chunk worker threads call begin().
    // Conditional remove avoids deleting a newer State that may have replaced this entry.
    for (Map.Entry<Key, State> entry : STATES.entrySet()) {
      State s = entry.getValue();
      if (w.getBlock(s.x, s.y, s.z) != s.block || now - s.seen > 30000) {
        STATES.remove(entry.getKey(), s);
        continue;
      }
      if (!s.active(now) && s.wasActive) {
        s.wasActive = false;
        w.markBlockRangeForRenderUpdate(s.x, s.y, s.z, s.x, s.y + (s.kind == DOOR ? 1 : 0), s.z);
      }
    }
  }

  /** Captures the old state even when the player interacts before a new chunk's first render. */
  @SubscribeEvent
  public void interact(PlayerInteractEvent event) {
    if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK
        || event.world == null
        || !event.world.isRemote) return;
    Block block = event.world.getBlock(event.x, event.y, event.z);
    Snapshot snapshot = snapshot(event.world, block, event.x, event.y, event.z);
    if (snapshot == null || event.world.getBlock(event.x, snapshot.baseY, event.z) != block) return;
    long now = System.currentTimeMillis();
    blockChanged(event.x, snapshot.baseY, event.z);
    Key key = new Key(event.x, snapshot.baseY, event.z);
    State state = STATES.get(key);
    boolean open = (snapshot.meta & 4) != 0;
    if (state == null || state.block != block)
      STATES.put(
          key,
          new State(
              block, event.x, snapshot.baseY, event.z, snapshot.meta, open, now, snapshot.kind));
    else {
      state.meta = snapshot.meta;
      state.open = open;
      state.seen = now;
    }
  }

  public static void renderBeforeTranslucent(
      EntityLivingBase viewEntity, int renderPass, double partialTicks) {
    if (renderPass != 1) return;
    renderedBeforeTranslucent = true;
    renderDynamicBlocks(viewEntity, partialTicks);
    DungeonAreaWorldRenderer.renderBeforeTranslucent((float) partialTicks);
    WaterloggedBlockRenderer.renderInTranslucentPass((float) partialTicks);
  }

  @SubscribeEvent
  public void frame(TickEvent.RenderTickEvent event) {
    if(event.phase==TickEvent.Phase.START) {
      framePartialTicks=event.renderTickTime;
      renderedBeforeTranslucent=false;
    }
  }

  /** Called after Angelica's last opaque/cutout terrain layer, before its water/depth pass. */
  public static void renderAfterAngelicaOpaqueLayer(Object layer) {
    if(!(layer instanceof Enum) || !"CUTOUT_MIPPED".equals(((Enum<?>)layer).name()))return;
    renderedBeforeTranslucent=true;
    renderDynamicBlocks(Minecraft.getMinecraft().renderViewEntity,framePartialTicks);
  }

  public static void renderBeforeNeodymiumTranslucent(int renderPass, double partialTicks) {
    if (renderPass != 1) return;
    renderedBeforeTranslucent = true;
    renderDynamicBlocks(Minecraft.getMinecraft().renderViewEntity, partialTicks);
    DungeonAreaWorldRenderer.renderBeforeTranslucent((float) partialTicks);
    WaterloggedBlockRenderer.renderInTranslucentPass((float) partialTicks);
  }

  @SubscribeEvent
  public void renderNeodymiumFallback(RenderWorldLastEvent event) {
    if (!neodymiumLoaded || renderedBeforeTranslucent) return;
    renderDynamicBlocks(Minecraft.getMinecraft().renderViewEntity, event.partialTicks);
  }

  private static void renderDynamicBlocks(EntityLivingBase viewEntity, double partialTicks) {
    Minecraft mc = Minecraft.getMinecraft();
    World world = mc.theWorld;
    if (world == null || viewEntity == null) return;
    long now = System.currentTimeMillis();
    boolean hasDynamicState = false;
    for (State state : STATES.values())
      if (state.visibleDuringRestore(now)) {
        hasDynamicState = true;
        break;
      }
    if (!hasDynamicState) return;
    double cx =
        viewEntity.lastTickPosX + (viewEntity.posX - viewEntity.lastTickPosX) * partialTicks;
    double cy =
        viewEntity.lastTickPosY + (viewEntity.posY - viewEntity.lastTickPosY) * partialTicks;
    double cz =
        viewEntity.lastTickPosZ + (viewEntity.posZ - viewEntity.lastTickPosZ) * partialTicks;
    RenderBlocks renderer = new RenderBlocks(world);
    renderer.renderAllFaces = true;
    // With a shader pack these immediate draws need the block-entity program; inside
    // Angelica's terrain pass the terrain program would read them wrong (white doors).
    boolean blockEntityPhase = ru.givler.mbo.integration.angelica.client.AngelicaBlockEntityPhase.begin();
    try {
      renderDynamicBlocksIn(world, renderer, now, cx, cy, cz, partialTicks);
    } finally {
      if (blockEntityPhase) ru.givler.mbo.integration.angelica.client.AngelicaBlockEntityPhase.end();
    }
  }

  private static void renderDynamicBlocksIn(World world, RenderBlocks renderer, long now, double cx, double cy, double cz, double partialTicks) {
    Minecraft mc = Minecraft.getMinecraft();
    int previousPass = MinecraftForgeClient.getRenderPass();
    int previousMatrixMode = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
    GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
    GL11.glMatrixMode(GL11.GL_MODELVIEW);
    GL11.glPushMatrix();
    try {
      mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
      mc.entityRenderer.enableLightmap(partialTicks);
      GL11.glColor4f(1F, 1F, 1F, 1F);
      GL11.glTranslated(-cx, -cy, -cz);
      // The translucent pass normally disables depth writes. These animated
      // doors and trapdoors are opaque and must populate the depth buffer so
      // their own model faces and the water drawn afterwards occlude correctly.
      GL11.glEnable(GL11.GL_DEPTH_TEST);
      GL11.glDepthFunc(GL11.GL_LEQUAL);
      GL11.glDepthMask(true);
      GL11.glDisable(GL11.GL_BLEND);
      GL11.glEnable(GL11.GL_ALPHA_TEST);
      GL11.glAlphaFunc(GL11.GL_GREATER,.1F);
      ForgeHooksClient.setRenderPass(0);
      for (State state : STATES.values()) {
        if (!state.visibleDuringRestore(now)) continue;
        if (isCarpenterBlock(state.block)) {
          // Carpenter's renderer reads its pass from a thread-local set by
          // canRenderInPass (as the chunk builder does), not from Forge's pass.
          // Without this it kept the last chunk's alpha pass: only glass animated.
          ForgeHooksClient.setRenderPass(0);
          state.block.canRenderInPass(0);
          renderDynamicState(renderer, state);
          GL11.glDepthMask(false);
          GL11.glEnable(GL11.GL_BLEND);
          GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
          ForgeHooksClient.setRenderPass(1);
          state.block.canRenderInPass(1);
          renderDynamicState(renderer, state);
          GL11.glDisable(GL11.GL_BLEND);
          GL11.glDepthMask(true);
        } else renderDynamicState(renderer, state);
      }
    } finally {
      ForgeHooksClient.setRenderPass(previousPass);
      ACTIVE.remove();
      DEPTH.remove();
      mc.entityRenderer.disableLightmap(partialTicks);
      GL11.glMatrixMode(GL11.GL_MODELVIEW);
      GL11.glPopMatrix();
      GL11.glPopAttrib();
      GL11.glMatrixMode(previousMatrixMode);
    }
  }

  private static void renderDynamicState(final RenderBlocks renderer, final State state) {
    boolean jsonModel = OpeningJsonRenderer.supports(state.block);
    boolean cullingEnabled = GL11.glIsEnabled(GL11.GL_CULL_FACE);
    if (jsonModel) GL11.glDisable(GL11.GL_CULL_FACE);
    try {
      Tessellator.instance.startDrawingQuads();
      final boolean[] drawnHolder = new boolean[1];
      // Only while moving: after the animation the real (open or closed) shape is the end pose.
      if (state.kind == GARAGE && state.active(System.currentTimeMillis())) {
        FORCED_GARAGE.set(Boolean.TRUE);
        try {
          CarpenterOpeningBridge.renderGarageClosed(renderer.blockAccess, state.x, state.y, state.z, new Runnable() {
            @Override public void run() { drawnHolder[0] = renderer.renderBlockByRenderType(state.block, state.x, state.y, state.z); }
          });
        } finally {
          FORCED_GARAGE.set(null);
        }
      } else drawnHolder[0] = renderer.renderBlockByRenderType(state.block, state.x, state.y, state.z);
      if (state.kind == DOOR)
        renderer.renderBlockByRenderType(state.block, state.x, state.y + 1, state.z);
      Tessellator.instance.draw();
    } finally {
      if (jsonModel && cullingEnabled) GL11.glEnable(GL11.GL_CULL_FACE);
    }
  }

  private static final class Context {
    final State state;
    final RenderBlocks renderer;
    final long now;
    final int renderY;
    final boolean hideChunkCopy;

    Context(State s, RenderBlocks r, long n, int y, boolean h) {
      state = s;
      renderer = r;
      now = n;
      renderY = y;
      hideChunkCopy = h;
    }
  }

  private static final class Key {
    final int x, y, z;

    Key(int x, int y, int z) {
      this.x = x;
      this.y = y;
      this.z = z;
    }

    public int hashCode() {
      return x * 7340033 ^ y ^ z * 19349663;
    }

    public boolean equals(Object o) {
      return o instanceof Key && ((Key) o).x == x && ((Key) o).y == y && ((Key) o).z == z;
    }
  }

  private static Snapshot snapshot(IBlockAccess access, Block block, int x, int y, int z) {
    int raw = access.getBlockMetadata(x, y, z);
    if (block instanceof BlockDoor) {
      int by = (raw & 8) != 0 ? y - 1 : y;
      return new Snapshot(DOOR, by, ((BlockDoor) block).func_150012_g(access, x, by, z));
    }
    if (block instanceof BlockTrapDoor) return new Snapshot(TRAPDOOR, y, raw);
    if (block instanceof BlockFenceGate) return new Snapshot(GATE, y, raw);
    if (thaumcraftLoaded && ThaumcraftOpeningBridge.isArcaneDoor(block)) {
      int by = (raw & 8) != 0 ? y - 1 : y;
      return new Snapshot(
          DOOR, by, ThaumcraftOpeningBridge.fullDoorMetadata(block, access, x, by, z));
    }
    if (carpenters) return carpenterSnapshot(access, block, x, y, z);
    return null;
  }

  private static Snapshot carpenterSnapshot(IBlockAccess access, Block block, int x, int y, int z) {
    if (CarpenterOpeningBridge.isDoor(block)) {
      int[] data = CarpenterOpeningBridge.door(access, x, y, z);
      return data == null ? null : new Snapshot(DOOR, data[0], data[1]);
    }
    if (CarpenterOpeningBridge.isHatch(block)) {
      Integer meta = CarpenterOpeningBridge.hatch(access, x, y, z);
      return meta == null ? null : new Snapshot(TRAPDOOR, y, meta);
    }
    if (CarpenterOpeningBridge.isGate(block)) {
      Integer meta = CarpenterOpeningBridge.gate(access, x, y, z);
      return meta == null ? null : new Snapshot(GATE, y, meta);
    }
    if (CarpenterOpeningBridge.isGarage(block)) {
      Integer meta = CarpenterOpeningBridge.garage(access, x, y, z);
      return meta == null ? null : new Snapshot(GARAGE, y, meta);
    }
    return null;
  }

  private static boolean isCarpenterBlock(Block block) {
    return carpenters && CarpenterOpeningBridge.isAny(block);
  }

  private static boolean isCarpenterGate(Block block) {
    return carpenters && CarpenterOpeningBridge.isGate(block);
  }

  private static final class Snapshot {
    final int kind, baseY, meta;

    Snapshot(int k, int y, int m) {
      kind = k;
      baseY = y;
      meta = m;
    }
  }

  private static final class State {
    final Block block;
    final int x, y, z, kind;

    // Read/written from the client thread and FalseTweaks chunk worker threads.
    volatile int meta;
    volatile boolean open;
    volatile long start, seen;
    volatile float from, to;
    volatile boolean wasActive;
    /** When the chunk was first rebuilt after the animation ended (0 = not yet). */
    volatile long rebuiltAt;

    State(Block b, int x, int y, int z, int m, boolean o, long n, int k) {
      block = b;
      this.x = x;
      this.y = y;
      this.z = z;
      meta = m;
      open = o;
      start = n - DURATION - RESTORE_GRACE;
      from = to = o ? 90 : 0;
      seen = n;
      kind = k;
      // Never animated: the chunk mesh already holds this pose, nothing to restore.
      // Left at 0 it drew every newly seen door each frame for ~2.5 s.
      rebuiltAt = n - 1000L;
    }

    synchronized void begin(boolean o, int m, long n) {
      from = shownAngle(n);
      to = o ? 90 : 0;
      open = o;
      meta = m;
      start = n;
      wasActive = true;
      rebuiltAt = 0L;
    }

    synchronized void settle(boolean o, int m) {
      open = o;
      meta = m;
      from = to = o ? 90 : 0;
    }

    boolean active(long n) {
      return n - start < DURATION;
    }

    boolean visibleDuringRestore(long n) {
      if (n - start < DURATION + RESTORE_GRACE) return true;
      // Keep drawing the end pose until the chunk really was rebuilt with the block in
      // place (Angelica rebuilds later than the grace period: the block vanished), plus
      // a short margin for the mesh upload. Give up after 3 s (chunk never rebuilt).
      long rebuilt = rebuiltAt;
      if (rebuilt == 0L) return n - start < DURATION + 3000L;
      return n - rebuilt < 100L;
    }

    float shownAngle(long n) {
      long localStart = start;
      float localFrom = from, localTo = to;
      float p = Math.max(0, Math.min(1, (n - localStart) / (float) DURATION));
      p = p * p * (3 - 2 * p);
      return localFrom + (localTo - localFrom) * p;
    }
  }
}
