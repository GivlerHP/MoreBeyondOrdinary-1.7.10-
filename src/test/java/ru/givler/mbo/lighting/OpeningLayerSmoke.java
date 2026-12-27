package ru.givler.mbo.lighting;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.*;
import ru.givler.mbo.integration.angelica.core.AngelicaRenderTransformer;

/** Exercise the installed Java 8/17 Angelica terrain boundaries, not vanilla's overwritten method. */
public final class OpeningLayerSmoke {
  private static final boolean TRACE = Boolean.getBoolean("mbo.entryTrace");
  public static void main(String[] args)throws Exception {
    verifyIdleChecks();
    verifyTileBudget();
    verifyPackets();
    verifyLoginOrder();
    ru.givler.mbo.server.AutosavePacerSmoke.run();
    verifyPause("net.minecraft.server.integrated.IntegratedServer", "tick", "service", "prepare");
    verifyPause("net.minecraft.client.Minecraft", "runTick", "tickLocalWorld", "updateLocalEntities");
    java.io.File mods = new java.io.File(args[0]).getParentFile();
    verifyWarmupApis(mods);
    verifyOptional(mods, "DynamicSurroundings-1.7.10-1.0.8.0-Ariamis.jar",
        "org.blockartistry.mod.DynSurround.client.sound.SoundManager", "flushSound");
    verifyOptional(mods, "npcgecko-1.4.jar", "com.goodbird.npcgecko.client.model.ModelCustom", "setLivingAnimations");
    verifyOptional(mods, "NotEnoughItems-2.8.161-GTNH.jar", "codechicken.nei.NEIClientConfig", "loadWorld");
    verifyOptional(mods, "hodgepodge-2.7.216.jar", "com.mitchej123.hodgepodge.mixins.hooks.ChunkGenScheduler", "hasTickingStarted");
    verifyOptional(mods, "SereneSeasons-1.7.10-1.3.3.jar", "sereneseasons.handler.season.SeasonHandler", "onClientTick");
    verifyOptional(mods, "SeasonalExpansion-1.15.1.jar", "ru.givler.seasonalexpansion.handler.SeasonAnnouncementHandler", "onClientTick");
    verifyOptional(mods, "SeasonalExpansion-1.15.1.jar", "ru.givler.seasonalexpansion.handler.YearCycleHandler", "onClientTick");
    verifyOptional(mods, "TownyGui-0.2.0.jar", "ru.ariamis.townygui.client.TownAvailability", "tick");
    verifyOptional(mods, "TownyGui-0.2.0.jar", "ru.ariamis.townygui.client.TownInvitationNotifications", "tick");
    verifyOptional(mods, "Ariamis-attack-delay-1.13.jar", "ru.givler.attackdelay.client.SwingHandler", "onClientTick");
    verifyOptional(mods, "Ariamis-attack-delay-1.13.jar", "ru.givler.attackdelay.client.TickHandler", "onClientTick");
    verifyOptional(mods, "MF2-2.12.1.2.jar", "minefantasy.mf2.client.ShieldBlockClientHandler", "onClientTick");
    verifyOptional(mods, "DarkrootGarden-1.1.jar", "com.geco.darkrootgarden.client.animation.BoatInputClientHandler", "onClientTick");
    verifyOptional(mods, "DarkrootGarden-1.1.jar", "com.geco.darkrootgarden.client.ResinApplicationClientHandler", "onClientTick");
    verifyOptional(mods, "gtnhlib-0.11.54.jar", "com.gtnewhorizon.gtnhlib.keybind.SyncedKeybind", "onClientTick");
    verifyOptional(mods, "CustomNPC-Plus-1.11.2.jar", "noppes.npcs.client.KeyPressHandler", "onClientTick");
    verifyOptional(mods, "DynamicSurroundings-1.7.10-1.0.8.0-Ariamis.jar", "org.blockartistry.mod.DynSurround.client.ClientEffectHandler", "clientTick");
    verifyOptional(mods, "Wavify-1.2.3-backport.jar", "net.superkat.wavify.client.ClientProxy", "tick");
    verifyOptional(mods, "geckolib-unofficial-1.7.10-1.0.5.jar", "software.bernie.geckolib3.animation.AnimationTicker", "tickEvent");
    verifyOptional(mods, "CustomNPC-Plus-1.11.2.jar", "noppes.npcs.client.ClientTickHandler", "onClientTick");
    verifyOptional(mods, "CaveAbyss-1.0.2.63.jar", "ru.givler.caveabyss.client.MagmaBubbleEffects", "onClientTick");
    verifyOptional(mods, "ExtraWeather-1.7.10-0.0.5.jar", "com.garden.weather.client.weather.WeatherClient", "tick");
    ru.givler.mbo.core.PauseScopeCheck.verify();
    verifyBatch();
    verifyWarmupAndConfig();
    ru.givler.mbo.client.gui.EntryChunkWarmupSmoke.run();
    String target="com.gtnewhorizons.angelica.rendering.celeritas.CeleritasWorldRenderer";
    try(ZipFile jar=new ZipFile(args[0])) {
      verifyPump(jar);
      for(String prefix:new String[]{"","META-INF/versions/17/"}) {
        verifyEntryTrace(jar, prefix);
        verifyConstructor(jar, prefix, "org.embeddedt.embeddium.impl.render.chunk.RenderSectionManager", "Sections");
        verifyConstructor(jar, prefix, "org.embeddedt.embeddium.impl.render.chunk.compile.executor.ChunkBuilder", "Builder");
        ZipEntry entry=jar.getEntry(prefix+target.replace('.','/')+".class");
        if(entry==null)throw new AssertionError("Missing installed renderer "+prefix);
        byte[] input;
        try(java.io.InputStream in=jar.getInputStream(entry);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){
          byte[] b=new byte[8192];for(int n;(n=in.read(b))>=0;)out.write(b,0,n);input=out.toByteArray();
        }
        // This standalone Forge test uses ASM5. Inspect the unchanged Java17 method bodies
        // with a supported header; no renderer class is defined or executed by this test.
        if((input[7]&255)>52){input[6]=0;input[7]=52;}
        AngelicaRenderTransformer patch=new AngelicaRenderTransformer();
        byte[] output=patch.transform(target,target,input);
        if(Arrays.equals(input,output)||!Arrays.equals(output,patch.transform(target,target,output)))throw new AssertionError("Missing or repeated terrain hook");
        ClassNode node=new ClassNode();new ClassReader(output).accept(node,0);int boundaries=0;
        for(MethodNode method:node.methods)if(method.name.equals("drawChunkLayer")&&method.desc.startsWith("(Lcom/gtnewhorizons/angelica/rendering/celeritas/BlockRenderLayer;")){
          new Analyzer(new BasicVerifier()).analyze(node.name,method);
          for(AbstractInsnNode i:method.instructions.toArray())if(i.getOpcode()==Opcodes.RETURN){
            AbstractInsnNode call=i.getPrevious();
            if(!(call instanceof MethodInsnNode)||!((MethodInsnNode)call).name.equals("renderAfterAngelicaOpaqueLayer"))throw new AssertionError("Terrain exit misses animation draw");
            boundaries++;
          }
        }
        Set<String> timers = new HashSet<>();
        for (MethodNode method : node.methods) {
          if (!method.name.equals("initRenderer") && !method.name.equals("createRenderSectionManager")) continue;
          new Analyzer(new BasicVerifier()).analyze(node.name, method);
          for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (insn instanceof MethodInsnNode && ((MethodInsnNode)insn).owner.endsWith("/EntryRendererTimer"))
              timers.add(((MethodInsnNode)insn).name);
          }
        }
        if (TRACE ? !timers.containsAll(Arrays.asList("startRenderer","endRenderer","startManager","endManager")) : !timers.isEmpty())
          throw new AssertionError("Unexpected renderer timers: " + timers);
        System.out.println("PASS Angelica init timers enabled=" + TRACE + " " + prefix);
        if(boundaries==0)throw new AssertionError("No real terrain boundary");
      }
    }
    AngelicaTileEntitySmoke.run();
    System.out.println("PASS installed Angelica Java 8/17 opaque animation boundaries, ASM stacks, idempotency and TESR collection");
  }

  private static void verifyTileBudget() {
    ru.givler.mbo.client.gui.EntryTiles tiles = new ru.givler.mbo.client.gui.EntryTiles();
    tiles.nextFrame();
    Object first = new Object();
    if (!tiles.admit(first) || !tiles.admit(first) || tiles.admit("other"))
      throw new AssertionError("TESR type batching");
    for (int i = 1; i < 12; i++) if (!tiles.admit(new Object())) throw new AssertionError("Early limit");
    if (tiles.admit(new Object()) || !tiles.admit(first)) throw new AssertionError("Instance budget");
    tiles.nextFrame();
    if (!tiles.admit("other") || !tiles.admit(first)) throw new AssertionError("Deferred tile not admitted");
    System.out.println("PASS TESR frame limit and repeat passes");
  }

  private static void verifyWarmupAndConfig() throws Exception {
    java.lang.reflect.Method prepare = Class.forName("ru.givler.mbo.client.gui.AnimationWarmup").getDeclaredMethod("prepare");
    prepare.setAccessible(true);
    prepare.invoke(null);
    prepare.invoke(null);
    java.io.File a = java.io.File.createTempFile("mbo-original", ".cfg");
    java.io.File b = java.io.File.createTempFile("mbo-timed", ".cfg");
    try {
      Class<?> config = Class.forName("codechicken.lib.config.ConfigFile");
      Object original = config.getConstructor(java.io.File.class).newInstance(a);
      Object timed = Class.forName("ru.givler.mbo.integration.nei.TimedConfigFile")
              .getConstructor(java.io.File.class).newInstance(b);
      for (Object target : new Object[]{original, timed}) {
        config.getMethod("setComment", String.class).invoke(target, "MBO test");
        config.getMethod("saveConfig").invoke(target);
      }
      if (a.length()==0 || !Arrays.equals(java.nio.file.Files.readAllBytes(a.toPath()),
              java.nio.file.Files.readAllBytes(b.toPath()))) throw new AssertionError("Config output mismatch");
    } finally {
      java.nio.file.Files.deleteIfExists(a.toPath());
      java.nio.file.Files.deleteIfExists(b.toPath());
    }
    System.out.println("PASS isolated animation warmup and identical config writes");
  }

  private static int flushes;
  public static void flushSound() {
    if (ru.givler.mbo.core.EntryPacketTimer.defer(OpeningLayerSmoke.class)) return;
    flushes++;
    ru.givler.mbo.core.EntryPacketTimer.soundEnd();
  }

  private static void verifyBatch() {
    ru.givler.mbo.core.EntryPacketTimer.begin();
    ru.givler.mbo.core.EntryPacketTimer.start(new Object());
    flushSound();
    flushSound();
    ru.givler.mbo.core.EntryPacketTimer.stop();
    if (flushes != 0) throw new AssertionError("premature flush");
    ru.givler.mbo.core.EntryPacketTimer.drain();
    ru.givler.mbo.core.EntryPacketTimer.drain();
    if (flushes != 1) throw new AssertionError("expected one flush");
    flushSound();
    if (flushes != 2) throw new AssertionError("outside packet handling");
  }

  private static void verifyOptional(java.io.File mods, String file, String name, String methodName) throws Exception {
    java.io.File path = new java.io.File(mods, file);
    if (!path.isFile()) return;
    try (ZipFile jar = new ZipFile(path)) {
      ZipEntry entry = jar.getEntry(name.replace('.', '/') + ".class");
      byte[] input = new byte[(int)entry.getSize()];
      try (java.io.DataInputStream in = new java.io.DataInputStream(jar.getInputStream(entry))) { in.readFully(input); }
      if ((input[7] & 255) > 52) input[7] = 52;
      ru.givler.mbo.core.WorldEntryTransformer patch = new ru.givler.mbo.core.WorldEntryTransformer();
      byte[] output = patch.transform(name, name, input);
      if (!TRACE && (name.equals("com.goodbird.npcgecko.client.model.ModelCustom")
          || name.equals("codechicken.nei.NEIClientConfig"))) {
        if (input != output) throw new AssertionError("Inactive timer transformed " + name);
        return;
      }
      if (input == output || patch.transform(name, name, output) != output) throw new AssertionError(name);
      ClassNode node = new ClassNode();
      new ClassReader(output).accept(node, 0);
      boolean tested = false;
      for (MethodNode method : node.methods) if (method.name.equals(methodName)) {
        new Analyzer(new BasicVerifier()).analyze(node.name, method);
        tested = true;
      }
      if (!tested) throw new AssertionError(name + "." + methodName);
      if (name.endsWith(".WeatherClient")) {
        Set<String> calls = new HashSet<>();
        for (MethodNode m : node.methods) if (methodName.equals(m.name))
          for (AbstractInsnNode i : m.instructions.toArray())
            if (i instanceof MethodInsnNode) calls.add(((MethodInsnNode)i).name);
        if (!calls.containsAll(Arrays.asList("resetAll", "weatherTickStep", "includeLocalPause")))
          throw new AssertionError("Weather reset or pause missing");
      }
      System.out.println("PASS " + name);
    }
  }

  private static void verifyLoginOrder() throws Exception {
    ru.givler.mbo.core.WorldEntryTransformer patch = new ru.givler.mbo.core.WorldEntryTransformer();
    String login = "net.minecraft.server.network.NetHandlerLoginServer";
    byte[] bytes = new ClassReader(login).b;
    if (patch.transform(login,login,bytes) != bytes) throw new AssertionError("Login handler modified");
    ClassNode node = new ClassNode();
    new ClassReader(bytes).accept(node,0);
    boolean checked = false;
    for (MethodNode method : node.methods) {
      List<String> calls = new ArrayList<>();
      for (AbstractInsnNode i : method.instructions.toArray())
        if (i instanceof MethodInsnNode) calls.add(((MethodInsnNode)i).name);
      if (calls.contains("fmlServerHandshake")) {
        if (calls.indexOf("allowUserToConnect") < 0 || calls.indexOf("allowUserToConnect") >= calls.indexOf("createPlayerForUser")
            || calls.indexOf("createPlayerForUser") >= calls.indexOf("fmlServerHandshake"))
          throw new AssertionError("Unexpected Forge login order");
        checked = true;
      }
    }
    String manager = "net.minecraft.server.management.ServerConfigurationManager";
    byte[] before = new ClassReader(manager).b;
    byte[] after = patch.transform(manager, manager, before);
    ClassNode result = new ClassNode();
    new ClassReader(after).accept(result,0);
    boolean whitelist = false, joined = false;
    for (MethodNode m : result.methods) {
      for (AbstractInsnNode i : m.instructions.toArray()) {
        if (!(i instanceof MethodInsnNode)) continue;
        String name = ((MethodInsnNode)i).name;
        if ("allowUserToConnect".equals(m.name) && "func_152607_e".equals(name)) whitelist = true;
        if ("mboFinishEntry".equals(m.name) && "playerLoggedIn".equals(name)) joined = true;
      }
    }
    if (!checked || !whitelist || !joined) throw new AssertionError("Missing login boundary");
    System.out.println("PASS Forge admission before handshake, whitelist and delayed player registration");
  }

  private static void verifyWarmupApis(java.io.File mods) throws Exception {
    String[][] expected = {
      {"DynamicSurroundings-1.7.10-1.0.8.0-Ariamis.jar", "org/blockartistry/mod/DynSurround/client/footsteps/Footsteps", "INSTANCE", "isFirstTime", "reloadEverything()V"},
      {"Wavify-1.2.3-backport.jar","net/superkat/wavify/client/ClientProxy","scene"},
      {"Wavify-1.2.3-backport.jar","net/superkat/wavify/client/WaveScene","surface"},
      {"Wavify-1.2.3-backport.jar","net/superkat/wavify/client/SurfaceCache","tick(II)V"},
      {"CaveAbyss-1.0.2.63.jar","ru/givler/caveabyss/data/MinusOneLayer","needsRandomTick(Lnet/minecraft/world/chunk/Chunk;I)Z"},
      {"BetterStorage.jar","net/mcft/copy/betterstorage/tile/crate/CratePileCollection"},
      {"BetterStorage.jar","net/mcft/copy/betterstorage/tile/crate/CratePileData"},
      {"CustomNPC-Plus-1.11.2.jar","noppes/npcs/NPCSpawning"},
      {"CustomNPC-Plus-1.11.2.jar","noppes/npcs/NPCSpawning$RuntimeChunkState"}
    };
    int count = 0;
    for (String[] spec : expected) {
      java.io.File file = new java.io.File(mods,spec[0]);
      if (!file.isFile()) continue;
      try (ZipFile zip = new ZipFile(file)) {
        ZipEntry entry = zip.getEntry(spec[1]+".class");
        if (entry == null) throw new AssertionError(spec[1]);
        byte[] input = new byte[(int)entry.getSize()];
        try (java.io.DataInputStream in = new java.io.DataInputStream(zip.getInputStream(entry))) { in.readFully(input); }
        if ((input[7]&255)>52) input[7]=52;
        ClassNode node = new ClassNode();
        new ClassReader(input).accept(node,ClassReader.SKIP_CODE);
        Set<String> found = new HashSet<>();
        for (FieldNode f : node.fields) found.add(f.name);
        for (MethodNode m : node.methods) found.add(m.name+m.desc);
        for (int i=2;i<spec.length;i++) if (!found.contains(spec[i])) throw new AssertionError(spec[i]);
        count++;
      }
    }
    System.out.println("PASS entry warmup classes: " + count);
  }

  private static void verifyPause(String name, String tick, String first, String second) throws Exception {
    ru.givler.mbo.core.WorldLoadingTransformer patch = new ru.givler.mbo.core.WorldLoadingTransformer();
    byte[] input = new ClassReader(name).b;
    byte[] output = patch.transform(name, name, input);
    if (input == output) throw new AssertionError("No pause hook for " + name);
    ClassNode node = new ClassNode();
    new ClassReader(output).accept(node, 0);
    int a=0, b=0;
    for (MethodNode method : node.methods) {
      if (tick.equals(method.name)) new Analyzer(new BasicVerifier()).analyze(node.name, method);
      for (AbstractInsnNode instruction : method.instructions.toArray()) {
        if (!(instruction instanceof MethodInsnNode)) continue;
        MethodInsnNode call = (MethodInsnNode)instruction;
        if (!call.owner.startsWith("ru/givler/mbo/")) continue;
        if (first.equals(call.name)) a++;
        if (second.equals(call.name)) b++;
      }
    }
    if (a!=1 || b!=1) throw new AssertionError(name + " pause hooks: " + a + "/" + b);
    if (name.equals("net.minecraft.client.Minecraft")) {
      int aborted = 0, connected = 0;
      for (MethodNode m : node.methods) {
        if (!m.name.equals("launchIntegratedServer")) continue;
        boolean connecting = false;
        for (AbstractInsnNode i : m.instructions.toArray()) {
          if (!(i instanceof MethodInsnNode)) continue;
          MethodInsnNode call = (MethodInsnNode)i;
          if ("displayGuiScreen".equals(call.name)) {
            AbstractInsnNode arg = call.getPrevious();
            if (arg.getOpcode() == Opcodes.CHECKCAST) arg = arg.getPrevious();
            if (arg.getOpcode() == Opcodes.ACONST_NULL) aborted++;
            else if (arg instanceof MethodInsnNode && "localConnectionScreen".equals(((MethodInsnNode)arg).name)
                    && "()Lnet/minecraft/client/gui/GuiScreen;".equals(((MethodInsnNode)arg).desc))
              connecting = true;
          }
          if ("addLocalEndpoint".equals(call.name) && connecting) connected++;
        }
      }
      if (aborted != 1 || connected != 1) throw new AssertionError("Wrong screen at local login or cancellation");
      System.out.println("PASS local loading screen handover and cancellation");
      int waits = 0;
      for (MethodNode m : node.methods) for (AbstractInsnNode i : m.instructions.toArray()) {
        if (!(i instanceof MethodInsnNode) || !"startupDelay".equals(((MethodInsnNode)i).name)) continue;
        if (!m.name.equals("launchIntegratedServer") || !(i.getNext() instanceof MethodInsnNode)
                || !((MethodInsnNode)i.getNext()).name.equals("sleep"))
          throw new AssertionError("Startup pacing changed the wrong wait");
        new Analyzer(new BasicVerifier()).analyze(node.name, m);
        waits++;
      }
      if (waits != 1 || patch.transform(name,name,output) != output) throw new AssertionError("Startup pacing");
      int guarded = 0;
      for (MethodNode m : node.methods) for (AbstractInsnNode i : m.instructions.toArray()) {
        if (!(i instanceof MethodInsnNode) || !"collectOutsideEntry".equals(((MethodInsnNode)i).name)) continue;
        if (!m.name.equals("launchIntegratedServer") && !m.name.equals("loadWorld"))
          throw new AssertionError("Forced collection outside the login path changed: " + m.name);
        new Analyzer(new BasicVerifier()).analyze(node.name, m);
        guarded++;
      }
      if (guarded != 2) throw new AssertionError("Missing startup collection guard: " + guarded);
      System.out.println("PASS integrated startup frame pacing, stack and idempotence");
    }
    if (patch.transform("net.minecraft.server.MinecraftServer","net.minecraft.server.MinecraftServer",input)!=input)
      throw new AssertionError("Shared server patched");
    System.out.println("PASS local pause " + name);
  }

  private static void verifyPackets() throws Exception {
    String name = "net.minecraft.network.NetworkManager";
    byte[] input = new ClassReader(name).b;
    ru.givler.mbo.core.WorldEntryTransformer patch = new ru.givler.mbo.core.WorldEntryTransformer();
    byte[] output = patch.transform(name, name, input);
    if (input == output || patch.transform(name, name, output) != output)
      throw new AssertionError("Packet timer missing or duplicated");
    ClassNode node = new ClassNode();
    new ClassReader(output).accept(node, 0);
    for (MethodNode method : node.methods) if (method.name.equals("processReceivedPackets"))
      new Analyzer(new BasicVerifier()).analyze(node.name, method);
    System.out.println("PASS NetworkManager packet timer");
  }

  private static void verifyConstructor(ZipFile jar, String prefix, String target, String timer) throws Exception {
    ZipEntry entry = jar.getEntry(prefix + target.replace('.', '/') + ".class");
    byte[] input = new byte[(int)entry.getSize()];
    try (java.io.DataInputStream in = new java.io.DataInputStream(jar.getInputStream(entry))) { in.readFully(input); }
    if ((input[7] & 255) > 52) { input[6] = 0; input[7] = 52; }
    AngelicaRenderTransformer patch = new AngelicaRenderTransformer();
    byte[] output = patch.transform(target, target, input);
    ClassNode node = new ClassNode();
    new ClassReader(output).accept(node, 0);
    Set<String> calls = new HashSet<>();
    for (MethodNode method : node.methods) if (method.name.equals("<init>")) {
      new Analyzer(new BasicVerifier()).analyze(node.name, method);
      for (AbstractInsnNode i : method.instructions.toArray())
        if (i instanceof MethodInsnNode) calls.add(((MethodInsnNode)i).name);
    }
    if (calls.contains("start"+timer) != TRACE || calls.contains("end"+timer) != TRACE) throw new AssertionError(timer);
    System.out.println("PASS nested timer " + prefix + timer);
  }

  private static void verifyIdleChecks() {
    ru.givler.mbo.client.gui.EntryIdleCheck check = new ru.givler.mbo.client.gui.EntryIdleCheck();
    Object[] sections = new Object[9];
    for (int j=0; j<sections.length; j++) sections[j]=new Object();
    for (int i=0; i<16; i++) {
      check.begin();
      if (i==6) sections[0]=new Object();
      for (int j=0; j<sections.length; j++) check.observe(i==11 && j==0 ? null : sections[j]);
      boolean result=check.accept(i*250_000_000L,77,9,i!=2);
      if (result != (i==5 || i==10)) throw new AssertionError("Incorrect idle decision at " + i);
    }
    check.begin();
    check.observe(sections[0]);
    if (check.accept(9_000_000_000L,1,1,true)) throw new AssertionError("No built nearby geometry");
    for (int i=0; i<8; i++) {
      check.begin();
      for (Object section : sections) check.observe(section);
      boolean accepted=check.accept(10_000_000_000L+i*250_000_000L,77,9,i%2==0,true);
      if (accepted != (i>=6)) throw new AssertionError("Intermittent idle decision " + i);
    }
    for (int i=0; i<10; i++) {
      check.begin();
      for (Object section : sections) check.observe(section);
      if (!check.accept(12_000_000_000L+i*150_000_000L,77,9,false,true))
        throw new AssertionError("Distant jobs revoked stable local readiness");
    }
    check.begin();
    check.observe(null);
    if (check.accept(14_000_000_000L,77,1,true,true)) throw new AssertionError("Accepted active work");
    System.out.println("PASS idle entry: stable identities, busy workers, missing/changed sections");
  }

  private static void verifyPump(ZipFile jar) throws Exception {
    String name = "com.gtnewhorizons.angelica.glsm.backend.MainThreadPump";
    ZipEntry entry = jar.getEntry(name.replace('.', '/') + ".class");
    byte[] input = new byte[(int)entry.getSize()];
    try (java.io.DataInputStream in = new java.io.DataInputStream(jar.getInputStream(entry))) {
      in.readFully(input);
    }
    if ((input[7] & 255) > 52) { input[6] = 0; input[7] = 52; }
    AngelicaRenderTransformer patch = new AngelicaRenderTransformer();
    byte[] output = patch.transform(name, name, input);
    if (output == input || patch.transform(name, name, output) != output) throw new AssertionError("Pump guard");
    ClassNode node = new ClassNode();
    new ClassReader(output).accept(node, 0);
    int waits = 0, windows = 0;
    for (MethodNode m : node.methods) {
      if (!"pumpMessages".equals(m.name) && !"runPumpOnMainThread".equals(m.name)) continue;
      new Analyzer(new BasicVerifier()).analyze(node.name, m);
      for (AbstractInsnNode n : m.instructions.toArray()) {
        if (n instanceof MethodInsnNode && "await".equals(((MethodInsnNode)n).name)) waits++;
        if (n instanceof LdcInsnNode && Long.valueOf(1_500_000L).equals(((LdcInsnNode)n).cst)) windows++;
      }
    }
    if (waits != 2 || windows != 1) throw new AssertionError("Missing pump fence or window");
    System.out.println("PASS installed Angelica pump: both waits retained, bounded coalescing");
  }

  private static void verifyEntryTrace(ZipFile jar, String prefix) throws Exception {
    String target = "org.embeddedt.embeddium.impl.render.chunk.RenderSectionManager";
    ZipEntry entry = jar.getEntry(prefix + target.replace('.', '/') + ".class");
    byte[] input = new byte[(int)entry.getSize()];
    try (java.io.DataInputStream in = new java.io.DataInputStream(jar.getInputStream(entry))) {
      in.readFully(input);
    }
    if ((input[7] & 255) > 52) { input[6] = 0; input[7] = 52; }
    AngelicaRenderTransformer patch = new AngelicaRenderTransformer();
    byte[] output = patch.transform(target, target, input);
    if (patch.transform(target, target, output) != output) throw new AssertionError("Duplicate entry hook");
    ClassNode node = new ClassNode();
    new ClassReader(output).accept(node, 0);
    int hooks = 0;
    int warm = 0;
    int gates = 0;
    for (MethodNode method : node.methods) {
      if (method.name.equals("updateChunks")) {
        new Analyzer(new BasicVerifier()).analyze(node.name, method);
        for (AbstractInsnNode insn : method.instructions.toArray())
          if (insn instanceof MethodInsnNode && ((MethodInsnNode) insn).name.equals("hasEntryWork")) gates++;
      }
      if (method.name.equals("submitRebuildTasks")) {
        new Analyzer(new BasicVerifier()).analyze(node.name, method);
        for (AbstractInsnNode insn : method.instructions.toArray())
          if (insn instanceof MethodInsnNode && ((MethodInsnNode) insn).name.equals("warmEntry")) warm++;
      }
      if (!method.name.equals("scheduleRebuild") || !method.desc.equals("(IIIZ)V")) continue;
      new Analyzer(new BasicVerifier()).analyze(node.name, method);
      for (AbstractInsnNode insn : method.instructions.toArray()) {
        if (insn instanceof MethodInsnNode && ((MethodInsnNode) insn).owner.endsWith("/EntryRebuildTrace")) hooks++;
      }
    }
    if (hooks != (TRACE ? 1 : 0)) throw new AssertionError("Entry trace hook count " + hooks);
    if (warm != 1) throw new AssertionError("Entry warm hook count " + warm);
    if (gates != 1) throw new AssertionError("Entry queue gate count " + gates);
    System.out.println("PASS entry trace " + prefix + target);
  }
}
