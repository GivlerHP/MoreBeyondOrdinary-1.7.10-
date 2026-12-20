package ru.givler.mbo.client.lighting;
import ru.givler.mbo.integration.angelica.client.AngelicaDynamicLightBridge;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.client.Minecraft;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.EmptyChunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.event.world.ChunkEvent;
import ru.givler.mbo.config.ColoredLightConfig;
import ru.givler.mbo.lighting.*;

/** Persistent section inputs and budgeted incremental RGB updates on the client thread. */
public final class ColoredLightClient {
  public static final ColoredLightClient INSTANCE = new ColoredLightClient();
  public static final ColoredLightCache CACHE = new ColoredLightCache();
  public static volatile boolean cacheActive;
  public static volatile int skyDarkness;
  /** Legacy volume fallback for isolated renderer tests; unused by the running client. */
  public static volatile ColoredLightVolume volume;
  private World world;
  private ColoredLightSections lighting = new ColoredLightSections();
  private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(task -> {
    Thread thread = new Thread(task, "MBO RGB propagation");
    thread.setDaemon(true);
    thread.setPriority(Thread.NORM_PRIORITY - 1);
    return thread;
  });
  private CompletableFuture<Long> job;
  private final Set<Section> invalidColumns = new LinkedHashSet<>();
  private final Section columnProbe = new Section(0, 0, 0);
  private long lastFrame, frameNanos = 16_666_667L;
  private final Set<Section> dirty = new LinkedHashSet<>(), waiting = new LinkedHashSet<>(), known = new LinkedHashSet<>();
  private final ArrayDeque<Section> scans = new ArrayDeque<>(), nearScans = new ArrayDeque<>();
  private int nearBurst;
  private long scannedSections, deepSections, publishedSections, batchSections;
  private long oldestBatchNs, lastDelayNs, maxDelayNs, firstNearNs, discoveryNs;

  /** BurdenTest samples on the client thread. Counters are per world/reset.
   * Delay ends at CPU publication, before the terrain renderer rebuild. */
  public static Map<String,Object> rgbTelemetry() {
    return INSTANCE.snapshotMetrics();
  }

  private Map<String,Object> snapshotMetrics() {
    Map<String,Object> row = new LinkedHashMap<>();
    row.put("mode", !ColoredLightConfig.enabled || disabled ? "off"
        : ColoredLightConfig.threadedPropagation ? "threaded" : "adaptive");
    row.put("pending", waiting.size());
    row.put("nearPending", nearScans.size() + (scanning != null && near(scanning) ? 1 : 0));
    row.put("solving", job != null || lighting.hasWork());
    row.put("scanned", scannedSections);
    row.put("deepDirect", deepSections);
    row.put("published", publishedSections);
    row.put("lastBatchOldestMs", lastDelayNs / 1_000_000L);
    row.put("worldMaxDelayMs", maxDelayNs / 1_000_000L);
    row.put("firstNearReadyMs", firstNearNs == 0 ? -1L : firstNearNs / 1_000_000L);
    row.put("scanBudgetUs", scanBudgetNanos() / 1000);
    return row;
  }
  private final Set<Section> changedCells = new LinkedHashSet<>();
  private final ColoredLightWorldAccess observer = new ColoredLightWorldAccess(this);
  private final Section probe = new Section(0, 0, 0);
  private Section scanning;
  private byte[] scanOpacity;
  private int[] scanEmission;
  private int cursor, cx = Integer.MIN_VALUE, cy, cz, discoveryDistance = -1;
  private int cleanupTicks;
  private boolean disabled, urgent;
  private long geometryVersion;
  public long geometryVersion() { return geometryVersion; }
  public int opacity(int x, int y, int z) {
    if (!invalidColumns.isEmpty()) {
      columnProbe.x = x >> 4; columnProbe.y = ColoredLightApi.minimumY(world) >> 4; columnProbe.z = z >> 4;
      if (invalidColumns.contains(columnProbe)) return 15;
    }
    return lighting.opacity(x, y, z);
  }
  public String statistics() { return "mode=" + (ColoredLightConfig.threadedPropagation ? "threaded" : "adaptive")
      + ", sections=" + known.size() + ", pending=" + waiting.size() + ", solving=" + (job != null || lighting.hasWork())
      + ", scanUs=" + scanBudgetNanos() / 1000 + ", ready=" + cacheActive; }
  public void applyDynamicOptions() {
    Minecraft mc=Minecraft.getMinecraft();ColoredDynamicLights.INSTANCE.clear(mc);rebuild(mc);
  }
  public void applyOptions() {
    if(!ColoredLightConfig.entityLighting)ColoredEntityLightHooks.release();
    Minecraft mc = Minecraft.getMinecraft();
    if (!ColoredLightConfig.enabled) release(mc);
    else { CACHE.invalidateAll(this::mark); ColoredDynamicLights.INSTANCE.invalidate(); rebuild(mc); }
  }
  private void release(Minecraft mc) {
    CACHE.invalidateAll(this::mark);
    Set<Section> previous = new LinkedHashSet<>(dirty);
    if (world != null) world.removeWorldAccess(observer);
    world = null; reset(); dirty.addAll(previous);
    ColoredDynamicLights.INSTANCE.clear(mc);
    ColoredLightShaderBridge.release();
    ColoredEntityLightHooks.release();
    geometryVersion++; dirty.clear();
    // Clear all baked vertex colors, including diagonal sampling and previously lit moving sources.
    if (mc.theWorld != null && mc.renderGlobal != null) mc.renderGlobal.loadRenderers();
  }
  public void reloadInputs() {
    CACHE.invalidateAll(this::mark);
    Set<Section> previous = new LinkedHashSet<>(dirty);
    reset(); dirty.addAll(previous); geometryVersion++;
  }
  private ColoredLightClient() {}

  @SubscribeEvent public void tick(TickEvent.ClientTickEvent event) {
    if (event.phase != TickEvent.Phase.END) return;
    Minecraft mc = Minecraft.getMinecraft();
    if (!ColoredLightConfig.enabled) {
      if (world != null || cacheActive || volume != null) release(mc);
      return;
    }
    if (world != mc.theWorld) {
      if (world != null) world.removeWorldAccess(observer);
      world = mc.theWorld; reset(); ColoredDynamicLights.INSTANCE.clear(mc); ColoredLightShaderBridge.release();
      if (world != null) world.addWorldAccess(observer);
    }
    if (world == null || mc.renderViewEntity == null || mc.isGamePaused()) return;
    if (!ColoredLightConfig.enabled || disabled) {
      if (cacheActive) { CACHE.clear(this::mark); cacheActive = false; }
      rebuild(mc); return;
    }
    long diagnosticTick=ColoredLightDiagnostics.start();
    long allocationTick=ColoredLightAllocationDiagnostics.start();
    try {
      boolean available = finishPropagation();
      if (available && ++cleanupTicks >= 20) { cleanupTicks = 0; removeUnloadedSections(); }
      int darkness = world.calculateSkylightSubtracted(1F);
      if (skyDarkness != darkness) { skyDarkness = darkness; CACHE.invalidateAll(this::mark); ColoredDynamicLights.INSTANCE.invalidateGeometry(); }
      int sx = (int) Math.floor(mc.renderViewEntity.posX) >> 4;
      int sy = (int) Math.floor(mc.renderViewEntity.posY) >> 4;
      int sz = (int) Math.floor(mc.renderViewEntity.posZ) >> 4;
      int distance = mc.gameSettings == null ? 8 : mc.gameSettings.renderDistanceChunks;
      if (available && (sx != cx || sy != cy || sz != cz || distance != discoveryDistance)) {
        discoveryDistance = distance;
        cx = sx; cy = sy; cz = sz; requestArea();
        // Discover the whole loaded view, including sources never approached by the player.
        // Missing client chunks are EmptyChunk placeholders, not propagation inputs.
      }
      long diagnosticScan=ColoredLightDiagnostics.start();
      long allocationScan=ColoredLightAllocationDiagnostics.start();
      boolean discovered = false;
      if (available) {
        boolean backlog = lighting.hasWork();
        drainChanges();
        // Never feed another batch into a partially solved field. Otherwise
        // a stream of arriving chunks can postpone publication indefinitely.
        if (!backlog) {
          if (!lighting.hasWork()) publish();
          discovered = !waiting.isEmpty();
          if (discovered) scanInputs(scanBudgetNanos());
        }
      }
      ColoredLightAllocationDiagnostics.end(ColoredLightAllocationDiagnostics.SCAN,allocationScan);
      ColoredLightDiagnostics.scan(diagnosticScan);
      ColoredLightShaderBridge.tick(mc);
      long diagnosticDynamic=ColoredLightDiagnostics.start();
      long allocationDynamic=ColoredLightAllocationDiagnostics.start();
      ColoredDynamicLights.INSTANCE.tick(mc);
      ColoredLightAllocationDiagnostics.end(ColoredLightAllocationDiagnostics.DYNAMIC,allocationDynamic);
      ColoredLightDiagnostics.dynamic(diagnosticDynamic);
      long diagnosticPropagation=ColoredLightDiagnostics.start();
      long allocationPropagation=ColoredLightAllocationDiagnostics.start();
      if (available) propagate(discovered || !waiting.isEmpty());
      ColoredLightDiagnostics.propagation(diagnosticPropagation);
      ColoredLightAllocationDiagnostics.end(ColoredLightAllocationDiagnostics.PROPAGATION,allocationPropagation);
    } catch (RuntimeException error) {
      disabled = true; CACHE.clear(this::mark); cacheActive = false;
      System.err.println("[MBO] Colored lighting disabled for this world: " + error);
    }
    int diagnosticDirty=dirty.size();
    rebuild(mc);
    ColoredLightDiagnostics.end(diagnosticTick,diagnosticDirty);
    ColoredLightAllocationDiagnostics.end(ColoredLightAllocationDiagnostics.TICK,allocationTick);
  }

  @SubscribeEvent public void renderTick(TickEvent.RenderTickEvent event) {
    if (event.phase != TickEvent.Phase.START) return;
    long now = System.nanoTime();
    if (lastFrame != 0) {
      long elapsed = Math.min(50_000_000L, now - lastFrame);
      // Back off quickly after a hitch, recover gradually on smooth frames.
      frameNanos += (elapsed - frameNanos) / (elapsed > frameNanos ? 3 : 12);
    }
    lastFrame = now;
    ColoredLightShaderBridge.renderStart(event.renderTickTime);
  }

  private long scanBudgetNanos() {
    if (lastFrame == 0) return 2_000_000L; // No frame timing yet during world startup.
    long slack = Math.max(0L, 16_666_667L - frameNanos);
    return Math.min(3_500_000L, 850_000L + slack / 4);
  }

  private void publish() {
    lighting.publish(CACHE, this::mark);
    if (batchSections > 0) {
      long now = System.nanoTime();
      publishedSections += batchSections;
      lastDelayNs = now - oldestBatchNs;
      maxDelayNs = Math.max(maxDelayNs, lastDelayNs);
      if (firstNearNs == 0 && discoveryNs != 0 && nearScans.isEmpty()
          && (scanning == null || !near(scanning)) && known.contains(new Section(cx, cy, cz)))
        firstNearNs = now - discoveryNs;
      batchSections = 0;
    }
    cacheActive = true;
    urgent = false;
  }

  // process() owns the queues and light arrays until join. Only the client
  // changes the section map and input arrays, and only between jobs.
  private boolean finishPropagation() {
    if (job == null) return true;
    if (!job.isDone()) return false;
    CompletableFuture<Long> done = job;
    job = null;
    ColoredLightAllocationDiagnostics.work(ColoredLightAllocationDiagnostics.PROPAGATION, done.join());
    if (!invalidColumns.isEmpty()) {
      for (Section column : invalidColumns)
        for (int y = column.y; y < 16; y++) lighting.remove(column.x, y, column.z);
      invalidColumns.clear();
      lighting.discardRemovedWork();
    }
    return true;
  }

  private void propagate(boolean bulk) {
    if (!lighting.hasWork()) { publish(); return; }
    int cells = ColoredLightConfig.propagationWorkBudget(urgent);
    ColoredLightSections target = lighting;
    long before = target.processedCells();
    if (ColoredLightConfig.threadedPropagation) {
      job = CompletableFuture.supplyAsync(() -> {
        target.process(cells, System.nanoTime() + 12_000_000L);
        return target.processedCells() - before;
      }, WORKER);
    } else {
      long limit = 1_250_000L + (scanBudgetNanos() - 850_000L) / 2;
      if (target.process(cells, bulk ? System.nanoTime() + limit : Long.MAX_VALUE)) publish();
      ColoredLightAllocationDiagnostics.work(ColoredLightAllocationDiagnostics.PROPAGATION, target.processedCells() - before);
    }
  }

  private void reset() {
    volume = null; cacheActive = false; CACHE.clear((x, y, z) -> {});
    // An already running slice can only finish on the detached solver.
    if (job != null) job.cancel(false);
    job = null; invalidColumns.clear();
    lighting = new ColoredLightSections(); dirty.clear(); waiting.clear(); known.clear(); scans.clear(); changedCells.clear();
    scanning = null; cx = Integer.MIN_VALUE; discoveryDistance = -1; disabled = false; urgent = true;
    scanOpacity = null; scanEmission = null; cursor = 0;
    cleanupTicks = 0; nearScans.clear(); nearBurst = 0;
    scannedSections = deepSections = publishedSections = batchSections = 0;
    oldestBatchNs = lastDelayNs = maxDelayNs = firstNearNs = discoveryNs = 0;
  }

  private Chunk loadedChunk(int x, int z) {
    IChunkProvider provider = world == null ? null : world.getChunkProvider();
    if (provider == null || !provider.chunkExists(x, z)) return null;
    // Client chunkExists() always returns true; provideChunk() only looks up its map.
    Chunk chunk = provider.provideChunk(x, z);
    return chunk == null || chunk instanceof EmptyChunk || !chunk.isChunkLoaded ? null : chunk;
  }

  private void removeUnloadedSections() {
    ColoredLightCache.Editor editor = null;
    for (Iterator<Section> iterator = known.iterator(); iterator.hasNext();) {
      Section section = iterator.next();
      if (loadedChunk(section.x, section.z) != null) continue;
      lighting.remove(section.x, section.y, section.z); iterator.remove();
      if (editor == null) editor = CACHE.edit();
      editor.remove(section.x, section.y, section.z, this::mark);
    }
    waiting.removeIf(s -> loadedChunk(s.x, s.z) == null);
    scans.removeIf(s -> loadedChunk(s.x, s.z) == null);
    nearScans.removeIf(s -> loadedChunk(s.x, s.z) == null);
    changedCells.removeIf(s -> loadedChunk(s.x >> 4, s.z >> 4) == null);
    if (scanning != null && loadedChunk(scanning.x, scanning.z) == null) scanning = null;
    if (editor != null) {
      editor.commit(); lighting.discardRemovedWork(); urgent = true; geometryVersion++;
      ColoredDynamicLights.INSTANCE.invalidate();
    }
  }

  private void requestArea() {
    int radius = Math.max(1, discoveryDistance) + 1; ArrayList<Section> requests = new ArrayList<>();
    for (int z = cz - radius; z <= cz + radius; z++) for (int x = cx - radius; x <= cx + radius; x++) {
      if (loadedChunk(x, z) == null) continue;
      for (int y = ColoredLightApi.minimumY(world) >> 4; y < 16; y++) {
        Section s = new Section(x, y, z);
        if (!lighting.contains(x, y, z) && !waiting.contains(s)) requests.add(s);
      }
    }
    requests.sort(Comparator.comparingInt(s -> s.squaredDistance(cx, cy, cz)));
    // Packets often queue columns before the first camera position is known.
    // Reclassify at section boundaries, never restart the current slice.
    scans.addAll(nearScans);
    nearScans.clear();
    for (Section s : requests) enqueueScan(s);
    int count = scans.size();
    while (count-- > 0) {
      Section s = scans.removeFirst();
      (near(s) ? nearScans : scans).addLast(s);
    }
  }

  private boolean near(Section s) {
    return cx != Integer.MIN_VALUE && s.distance(cx,cy,cz) <= 2;
  }

  private void enqueueScan(Section s) {
    s.queuedNs = System.nanoTime();
    if (discoveryNs == 0) discoveryNs = s.queuedNs;
    waiting.add(s);
    (near(s) ? nearScans : scans).addLast(s);
  }

  private Section nextScan() {
    // Reserve every eighth slot for distant work even during constant movement.
    if (!nearScans.isEmpty() && (nearBurst < 7 || scans.isEmpty())) {
      nearBurst = Math.min(7, nearBurst + 1);
      return nearScans.removeFirst();
    }
    nearBurst = 0;
    return scans.pollFirst();
  }

  private void scanInputs(long timeLimit) {
    int budget = ColoredLightConfig.scanWorkBudget(!nearScans.isEmpty() || !scans.isEmpty() || (scanning != null && !known.contains(scanning)));
    // Cell budget alone does not bound frame time: a 131072-cell urgent budget with slow
    // block lookups took tens of ms. Cap wall time too; the cursor resumes next tick.
    long deadline = System.nanoTime() + timeLimit;
    while (budget > 0) {
      if (System.nanoTime() > deadline) return;
      Chunk chunk = scanning == null ? null : loadedChunk(scanning.x, scanning.z);
      if (scanning != null && chunk == null) {
        waiting.remove(scanning); scanning = null;
      }
      if (scanning == null) {
        Section candidate;
        while ((candidate = nextScan()) != null) {
          chunk = loadedChunk(candidate.x, candidate.z);
          if (chunk != null) { scanning = candidate; break; }
          waiting.remove(candidate);
        }
        if (scanning == null) return;
        cursor = 0;
        // install() copies values into the persistent section; scratch arrays can serve the next scan.
        if(scanOpacity==null)scanOpacity=new byte[4096];
        if(scanEmission==null)scanEmission=new int[4096];
        // Absent vanilla storage is all air. Keep its propagation path without 4096 world reads.
        if(scanning.y>=0 && scanning.y<16 && chunk.getBlockStorageArray()[scanning.y]==null) {
          Arrays.fill(scanOpacity,(byte)1);Arrays.fill(scanEmission,0);cursor=4096;
          budget = Math.max(0, budget - 4096);
        }
      }
      // Custom worlds may override block lookup independently of their chunk storage.
      boolean direct = world.getClass() == net.minecraft.client.multiplayer.WorldClient.class
          && scanning.y >= 0 && scanning.y < 16;
      // Resolve once per slice, never retain a section across unloads or bulk packet updates.
      net.minecraft.world.chunk.storage.ExtendedBlockStorage storage =
          direct && chunk.getClass() == Chunk.class ? chunk.getBlockStorageArray()[scanning.y] : null;
      java.util.function.IntFunction<Block> deep = scanning.y < 0 && scanning.y >= -4
          && world.getClass() == net.minecraft.client.multiplayer.WorldClient.class
          && chunk.getClass() == Chunk.class && Math.abs((long)scanning.x) < 1874999 && Math.abs((long)scanning.z) < 1874999
          ? DeepReader.open(chunk, scanning.y) : null;
      int end = Math.min(4096, cursor + budget);
      ColoredLightAllocationDiagnostics.work(ColoredLightAllocationDiagnostics.SCAN,end-cursor);
      for (; cursor < end; cursor++, budget--) {
        if ((cursor & 127) == 0 && System.nanoTime() > deadline) break;
        int x = scanning.x * 16 + (cursor & 15), y = scanning.y * 16 + (cursor >> 8), z = scanning.z * 16 + (cursor >> 4 & 15);
        scanEmission[cursor]=0;
        Block block;
        if (deep != null) {
          block = deep.apply(cursor);
        } else if (direct) {
          block = storage == null ? chunk.getBlock(x & 15, y, z & 15)
              : storage.getBlockByExtId(x & 15, y & 15, z & 15);
        } else {
          if (!world.blockExists(x, y, z)) { scanOpacity[cursor] = 15; continue; }
          block = world.getBlock(x, y, z);
        }
        // Vanilla air: fully transparent, emits nothing. Skips the opacity call and emission
        // lookups. Not Material.air in general: mods use it for invisible light sources.
        if (block == Blocks.air) { scanOpacity[cursor] = 1; continue; }
        scanOpacity[cursor] = (byte) Math.max(1, Math.min(15, block.getLightOpacity(world, x, y, z)));
        scanEmission[cursor] = ColoredLightApi.sample(block, world, x, y, z);
      }
      if (cursor < 4096) return;
      if (!known.contains(scanning)) urgent = true;
      if (lighting.install(scanning.x, scanning.y, scanning.z, scanOpacity, scanEmission)) { geometryVersion++; ColoredDynamicLights.INSTANCE.invalidate(); }
      if (batchSections++ == 0 || scanning.queuedNs < oldestBatchNs) oldestBatchNs = scanning.queuedNs;
      scannedSections++;
      if (deep != null) deepSections++;
      known.add(scanning); waiting.remove(scanning); scanning = null;
    }
  }

  void changed(int x, int y, int z) {
    if (world == null || disabled || !ColoredLightConfig.enabled || y < ColoredLightApi.minimumY(world) || y >= 256) return;
    changedCells.add(new Section(x,y,z));
  }

  void changedRange(int x,int y,int z,int x2,int y2,int z2) {
    if(world==null || disabled || !ColoredLightConfig.enabled)return;
    int minimumY=ColoredLightApi.minimumY(world);
    long cells=((long)x2-x+1)*((long)Math.min(255,y2)-Math.max(minimumY,y)+1)*((long)z2-z+1);
    if(cells>0 && cells<=512) {
      for(int by=Math.max(minimumY,y);by<=Math.min(255,y2);by++)for(int bz=z;bz<=z2;bz++)for(int bx=x;bx<=x2;bx++)changed(bx,by,bz);
      return;
    }
    if(scanning!=null && scanning.x>=(x>>4) && scanning.x<=(x2>>4)
        && scanning.y>=(y>>4) && scanning.y<=(y2>>4) && scanning.z>=(z>>4) && scanning.z<=(z2>>4))cursor=0;
    // Bulk chunk/light notifications share the same bounded section discovery queue.
    for(int sy=Math.max(minimumY>>4,y>>4);sy<=Math.min(15,y2>>4);sy++)
      for(int sz=z>>4;sz<=z2>>4;sz++)for(int sx=x>>4;sx<=x2>>4;sx++) {
        queueSection(sx,sy,sz);
      }
  }

  private void queueSection(int sx,int sy,int sz) {
    probe.x=sx;probe.y=sy;probe.z=sz;
    if(sy<(ColoredLightApi.minimumY(world)>>4) || sy>=16)return;
    if(waiting.contains(probe))return;
    enqueueScan(new Section(sx,sy,sz));
  }

  private void drainChanges() {
    for(Section cell:changedCells)applyChange(cell.x,cell.y,cell.z);
    changedCells.clear();
  }

  private void applyChange(int x,int y,int z) {
    if (loadedChunk(x >> 4, z >> 4) == null) return;
    if(!world.blockExists(x,y,z)) {
      if(lighting.contains(x>>4,y>>4,z>>4)) { lighting.update(x,y,z,15,0);urgent=true;geometryVersion++;ColoredDynamicLights.INSTANCE.invalidate(); }
      return;
    }
    if (scanning != null && scanning.x == (x >> 4) && scanning.y == (y >> 4) && scanning.z == (z >> 4)
        && !lighting.contains(x>>4,y>>4,z>>4)) cursor = 0;
    if(!lighting.contains(x>>4,y>>4,z>>4)) {
      queueSection(x>>4,y>>4,z>>4);return;
    }
    Block block = world.getBlock(x, y, z);
    int opacity = block.getLightOpacity(world, x, y, z), emission = ColoredLightApi.sample(block, world, x, y, z);
    if (!lighting.matches(x, y, z, opacity, emission)) {
      lighting.update(x, y, z, opacity, emission); urgent = true; geometryVersion++;
      ColoredDynamicLights.INSTANCE.invalidate();
    }
    if (scanning != null && scanning.x == (x >> 4) && scanning.y == (y >> 4) && scanning.z == (z >> 4)) {
      int i = ((y & 15) * 16 + (z & 15)) * 16 + (x & 15);
      if (i < cursor) { scanOpacity[i] = (byte) Math.max(1, Math.min(15, opacity)); scanEmission[i] = emission; }
    }
  }

  @SubscribeEvent public void chunkLoaded(ChunkEvent.Load event) { chunkChanged(event); }
  @SubscribeEvent public void chunkUnloaded(ChunkEvent.Unload event) { chunkChanged(event); }
  private void chunkChanged(ChunkEvent event) {
    if (!event.world.isRemote || event.world != world) return;
    invalidateColumn(event.getChunk().xPosition, event.getChunk().zPosition, event instanceof ChunkEvent.Load);
  }

  private void invalidateColumn(int x, int z, boolean loaded) {
    int min = ColoredLightApi.minimumY(world) >> 4;
    if (job != null) invalidColumns.add(new Section(x, min, z));
    for (int y = min; y < 16; y++) {
      if (job == null) lighting.remove(x, y, z);
      probe.x = x; probe.y = y; probe.z = z; known.remove(probe); waiting.remove(probe);
    }
    ColoredLightCache.Editor editor = CACHE.edit();
    for (int y = ColoredLightApi.minimumY(world)>>4; y < 16; y++) editor.remove(x, y, z, this::mark);
    editor.commit(); if (job == null) lighting.discardRemovedWork();
    scans.removeIf(s -> s.x == x && s.z == z);
    nearScans.removeIf(s -> s.x == x && s.z == z);
    changedCells.removeIf(s -> (s.x >> 4) == x && (s.z >> 4) == z);
    if (scanning != null && scanning.x == x && scanning.z == z) scanning = null;
    urgent = true;
    geometryVersion++;
    if (loaded) for(int y=ColoredLightApi.minimumY(world)>>4;y<16;y++)queueSection(x,y,z);
  }

  void markRange(int x,int y,int z,int x2,int y2,int z2) {
    for(int sy=Math.max(ColoredLightApi.minimumY(world)>>4,y>>4);sy<=Math.min(15,y2>>4);sy++)
      for(int sz=z>>4;sz<=z2>>4;sz++)for(int sx=x>>4;sx<=x2>>4;sx++)mark(sx*16+8,sy*16+8,sz*16+8);
  }
  private void mark(int x, int y, int z) {
    if (y < ColoredLightApi.minimumY(world) || y >= 256) return;
    probe.x = x >> 4; probe.y = y >> 4; probe.z = z >> 4;
    if (!dirty.contains(probe)) dirty.add(new Section(probe.x, probe.y, probe.z));
  }
  public void flushDynamicRebuilds(Minecraft mc) {
    if(AngelicaDynamicLightBridge.available()) {
      java.util.Iterator<Section> sections=dirty.iterator();
      while(sections.hasNext()) {
        Section s=sections.next();
        if(AngelicaDynamicLightBridge.schedule(s.x,s.y,s.z))sections.remove();
      }
    }
    rebuild(mc);
  }
  private void rebuild(Minecraft mc) {
    for (Section s : dirty) if (mc.renderGlobal != null) mc.renderGlobal.markBlockRangeForRenderUpdate(s.x * 16 + 1, s.y * 16 + 1, s.z * 16 + 1, s.x * 16 + 14, s.y * 16 + 14, s.z * 16 + 14);
    // Vanilla skips markDirty for a renderer already queued. Explicitly notify it again so
    // FalseTweaks/Neodymium discard an in-flight build made with the previous RGB field.
    if(mc.renderGlobal!=null && !dirty.isEmpty()) {
      try {
        net.minecraft.client.renderer.WorldRenderer[] renderers=(net.minecraft.client.renderer.WorldRenderer[])RendererFields.ALL.get(mc.renderGlobal);
        if(renderers!=null)for(net.minecraft.client.renderer.WorldRenderer renderer:renderers) {
          if(renderer==null)continue;
          probe.x=renderer.posX>>4;probe.y=renderer.posY>>4;probe.z=renderer.posZ>>4;
          if(dirty.contains(probe))renderer.markDirty();
        }
      } catch(IllegalAccessException e) { throw new IllegalStateException("Cannot invalidate RGB terrain builds",e); }
    }
    dirty.clear();
  }
  private static final class RendererFields {
    static final java.lang.reflect.Field ALL=cpw.mods.fml.relauncher.ReflectionHelper.findField(
        net.minecraft.client.renderer.RenderGlobal.class,"worldRenderers","field_72765_l");
  }

  // Optional CaveAbyss API. No references to a layer or chunk survive a scan slice.
  private static final class DeepReader {
    private static java.lang.reflect.Method openMethod = resolve();
    private static java.lang.reflect.Method resolve() {
      try {
        return Class.forName("ru.givler.caveabyss.data.MinusOneLayer")
            .getMethod("rgbSection", Chunk.class, int.class);
      } catch (ReflectiveOperationException | LinkageError absent) { return null; }
    }
    @SuppressWarnings("unchecked")
    static java.util.function.IntFunction<Block> open(Chunk chunk, int y) {
      if (openMethod == null) return null;
      try {
        return (java.util.function.IntFunction<Block>)openMethod.invoke(null, chunk, y);
      } catch (ReflectiveOperationException | LinkageError | ClassCastException incompatible) {
        openMethod = null;
        System.err.println("[MBO] Falling back to world reads for negative RGB sections: " + incompatible);
        return null;
      }
    }
  }

  private static final class Section {
    long queuedNs;
    int x, y, z;
    Section(int x, int y, int z) { this.x = x; this.y = y; this.z = z; }
    int distance(int sx, int sy, int sz) { return Math.max(Math.abs(x - sx), Math.max(Math.abs(y - sy), Math.abs(z - sz))); }
    int squaredDistance(int sx, int sy, int sz) { int dx = x - sx, dy = y - sy, dz = z - sz; return dx * dx + dy * dy + dz * dz; }
    @Override public int hashCode() { return (x * 31 + y) * 31 + z; }
    @Override public boolean equals(Object other) { if (!(other instanceof Section)) return false; Section s = (Section) other; return x == s.x && y == s.y && z == s.z; }
  }
}
