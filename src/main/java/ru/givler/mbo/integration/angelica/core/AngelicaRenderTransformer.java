package ru.givler.mbo.integration.angelica.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Optional adapter: Angelica tessellates RenderBlocks in absolute world coordinates. */
public final class AngelicaRenderTransformer implements IClassTransformer, Opcodes {
  @Override public byte[] transform(String name, String transformedName, byte[] bytes) {
    if (bytes == null) return bytes;
    if ("org.embeddedt.embeddium.impl.render.chunk.RenderSectionManager".equals(transformedName))
      return timeEntry(warmEntry(traceEntryRebuilds(bytes)));
    if ("org.embeddedt.embeddium.impl.render.chunk.compile.executor.ChunkBuilder".equals(transformedName))
      return timeEntry(bytes);
    if ("me.jellysquid.mods.sodium.client.gui.SodiumGameOptions".equals(transformedName))
      return patchOptions(bytes);
    if ("com.gtnewhorizons.angelica.glsm.backend.MainThreadPump".equals(transformedName)
        && !Boolean.getBoolean("mbo.disablePumpCoalescing")) return patchPump(bytes);
    if ("com.gtnewhorizons.angelica.rendering.celeritas.CeleritasWorldRenderer".equals(transformedName)) return timeEntry(patchOpeningLayer(patchTiles(bytes)));
    if (!"com.gtnewhorizons.angelica.rendering.celeritas.world.WorldSlice".equals(transformedName)) return bytes;
    ClassNode node = new ClassNode(); new ClassReader(bytes).accept(node, 0);
    String coordinates="ru/givler/mbo/client/lighting/ColoredLightRenderHooks$WorldCoordinates";
    if(node.interfaces.contains(coordinates))return bytes;
    node.interfaces.add(coordinates);
    for(String method:new String[]{"lightOriginX","lightOriginY","lightOriginZ"}) {
      MethodNode m=new MethodNode(ACC_PUBLIC,method,"()D",null,null);
      m.instructions.add(new InsnNode(DCONST_0)); m.instructions.add(new InsnNode(DRETURN)); node.methods.add(m);
    }
    ClassWriter writer=new ClassWriter(ClassWriter.COMPUTE_MAXS); node.accept(writer);
    System.out.println("[MBO] Angelica WorldSlice: world-space colored light enabled");
    return writer.toByteArray();
  }
  private static byte[] timeEntry(byte[] bytes) {
    if (!ru.givler.mbo.core.EntryDiagnostics.ENABLED) return bytes;
    ClassNode node = new ClassNode();
    new ClassReader(bytes).accept(node, 0);
    String owner = "ru/givler/mbo/client/gui/EntryRendererTimer";
    boolean changed = false;
    for (MethodNode method : node.methods) {
      if ((method.access & (ACC_BRIDGE | ACC_SYNTHETIC | ACC_ABSTRACT | ACC_NATIVE)) != 0) continue;
      String phase;
      if ("initRenderer".equals(method.name)) phase = "Renderer";
      else if ("createRenderSectionManager".equals(method.name)) phase = "Manager";
      else if ("<init>".equals(method.name) && node.name.endsWith("/RenderSectionManager")) phase = "Sections";
      else if ("<init>".equals(method.name) && node.name.endsWith("/ChunkBuilder")) phase = "Builder";
      else continue;
      AbstractInsnNode[] original = method.instructions.toArray();
      boolean present = false;
      for (AbstractInsnNode n : original)
        if (n instanceof MethodInsnNode && owner.equals(((MethodInsnNode)n).owner)) present = true;
      if (present) continue;
      method.instructions.insert(new MethodInsnNode(INVOKESTATIC, owner, "start" + phase, "()V", false));
      for (AbstractInsnNode n : original) {
        if (n.getOpcode() == RETURN || n.getOpcode() == ARETURN)
          method.instructions.insertBefore(n, new MethodInsnNode(INVOKESTATIC, owner, "end" + phase, "()V", false));
      }
      changed = true;
    }
    if (!changed) return bytes;
    ClassWriter out = new ClassWriter(0);
    node.accept(out);
    return out.toByteArray();
  }

  private static byte[] warmEntry(byte[] bytes) {
    ClassNode node = new ClassNode();
    new ClassReader(bytes).accept(node, 0);
    String owner = "ru/givler/mbo/client/gui/ClientEntryStaging";
    MethodNode update = null;
    MethodInsnNode gate = null;
    for (MethodNode method : node.methods) {
      if (!"updateChunks".equals(method.name) || !"(Z)V".equals(method.desc)) continue;
      for (AbstractInsnNode n : method.instructions.toArray()) {
        if (!(n instanceof MethodInsnNode)) continue;
        MethodInsnNode call = (MethodInsnNode)n;
        if (node.name.equals(call.owner) && "rebuildListHasUpdates".equals(call.name) && "()Z".equals(call.desc)) {
          update = method;
          gate = call;
        }
      }
    }
    if (gate == null) return bytes;
    for (MethodNode method : node.methods) {
      if (!method.name.equals("submitRebuildTasks") || (method.access & ACC_STATIC) != 0
          || !method.desc.endsWith("/ChunkJobCollector;Lorg/embeddedt/embeddium/impl/render/chunk/ChunkUpdateType;)V"))
        continue;
      for (AbstractInsnNode n : method.instructions.toArray())
        if (n instanceof MethodInsnNode && owner.equals(((MethodInsnNode)n).owner)) return bytes;
      for (AbstractInsnNode n : method.instructions.toArray()) {
        // Revisit the queue after each job, including when normal work just drained.
        if (!(n instanceof MethodInsnNode)) continue;
        MethodInsnNode queueTest = (MethodInsnNode)n;
        if (!"java/util/ArrayDeque".equals(queueTest.owner) || !"isEmpty".equals(queueTest.name)
            || !"()Z".equals(queueTest.desc)) continue;
        InsnList probe = new InsnList();
        probe.add(new InsnNode(DUP));
        probe.add(new VarInsnNode(ALOAD, 0));
        probe.add(new VarInsnNode(ALOAD, 2));
        probe.add(new VarInsnNode(ALOAD, 1));
        probe.add(new MethodInsnNode(INVOKEVIRTUAL, Type.getArgumentTypes(method.desc)[0].getInternalName(),
            "canOffer", "()Z", false));
        probe.add(new MethodInsnNode(INVOKESTATIC, owner, "warmEntry",
            "(Ljava/util/ArrayDeque;Ljava/lang/Object;Ljava/lang/Object;Z)V", false));
        method.instructions.insertBefore(n, probe);
        method.maxStack = Math.max(method.maxStack, 5);
        InsnList check = new InsnList();
        check.add(new VarInsnNode(ALOAD, 0));
        check.add(new MethodInsnNode(INVOKESTATIC, owner, "hasEntryWork", "(ZLjava/lang/Object;)Z", false));
        update.instructions.insert(gate, check);
        update.maxStack = Math.max(update.maxStack, 2);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
      }
    }
    return bytes;
  }

  private static byte[] traceEntryRebuilds(byte[] bytes) {
    if (!ru.givler.mbo.core.EntryDiagnostics.ENABLED) return bytes;
    ClassNode node = new ClassNode();
    new ClassReader(bytes).accept(node, 0);
    String hook = "ru/givler/mbo/client/gui/EntryRebuildTrace";
    for (MethodNode method : node.methods) {
      if (!"scheduleRebuild".equals(method.name) || !"(IIIZ)V".equals(method.desc)
          || (method.access & (ACC_STATIC | ACC_ABSTRACT | ACC_NATIVE)) != 0) continue;
      for (AbstractInsnNode insn : method.instructions.toArray())
        if (insn instanceof MethodInsnNode && hook.equals(((MethodInsnNode) insn).owner)) return bytes;
      InsnList probe = new InsnList();
      for (int slot = 1; slot <= 3; slot++) probe.add(new VarInsnNode(ILOAD, slot));
      probe.add(new MethodInsnNode(INVOKESTATIC, hook, "request", "(III)V", false));
      method.instructions.insert(probe);
      method.maxStack = Math.max(3, method.maxStack);
      ClassWriter out = new ClassWriter(0);
      node.accept(out);
      System.out.println("[MBO] Entry rebuild diagnostics installed");
      return out.toByteArray();
    }
    return bytes;
  }

  private static byte[] patchOptions(byte[] bytes) {
    ClassNode node = new ClassNode();
    new ClassReader(bytes).accept(node, 0);
    for (MethodNode method : node.methods) {
      if (!"writeChanges".equals(method.name) || !"()V".equals(method.desc)) continue;
      for (AbstractInsnNode instruction : method.instructions.toArray()) {
        if (instruction.getOpcode() != INVOKESTATIC) continue;
        MethodInsnNode call = (MethodInsnNode) instruction;
        if (!"writeString".equals(call.name)
            || !"(Ljava/nio/file/Path;Ljava/lang/CharSequence;[Ljava/nio/file/OpenOption;)Ljava/nio/file/Path;".equals(call.desc)
            || !("java/nio/file/Files".equals(call.owner)
            || "xyz/wagyourtail/jvmdg/j11/stub/java_base/J_N_F_Files".equals(call.owner))) continue;
        call.owner = "ru/givler/mbo/integration/angelica/core/AngelicaOptionsFile";
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[MBO] Angelica options safe write enabled");
        return writer.toByteArray();
      }
    }
    return bytes;
  }

  // Only the ordinary executor round trip is redundant. Keep the outer present
  // barrier, exception propagation and keyboard/mouse polling on every call.
  private static byte[] patchPump(byte[] bytes) {
    ClassNode node = new ClassNode();
    new ClassReader(bytes).accept(node, 0);
    String field = "mbo$lastPumpNanos";
    for (FieldNode f : node.fields) if (field.equals(f.name)) return bytes;
    for (MethodNode m : node.methods) {
      if (!"runPumpOnMainThread".equals(m.name) || !"()V".equals(m.desc)
          || (m.access & (ACC_STATIC | ACC_PRIVATE)) != ACC_PRIVATE) continue;
      boolean dispatch = false, wait = false;
      AbstractInsnNode exit = null;
      for (AbstractInsnNode i : m.instructions.toArray()) {
        if (i.getOpcode() == RETURN) {
          if (exit != null) return bytes;
          exit = i;
        }
        if (!(i instanceof MethodInsnNode)) continue;
        MethodInsnNode call = (MethodInsnNode)i;
        dispatch |= "java/util/concurrent/Executor".equals(call.owner) && "execute".equals(call.name);
        wait |= node.name.equals(call.owner) && "await".equals(call.name) && "(Z)V".equals(call.desc);
      }
      if (!dispatch || !wait || exit == null) return bytes;
      node.fields.add(new FieldNode(ACC_PRIVATE | ACC_SYNTHETIC, field, "J", null, null));
      InsnList guard = new InsnList();
      LabelNode proceed = new LabelNode();
      guard.add(new VarInsnNode(ALOAD, 0));
      guard.add(new FieldInsnNode(GETFIELD, node.name, field, "J"));
      guard.add(new InsnNode(LCONST_0));
      guard.add(new InsnNode(LCMP));
      guard.add(new JumpInsnNode(IFEQ, proceed));
      guard.add(new MethodInsnNode(INVOKESTATIC, "java/lang/System", "nanoTime", "()J", false));
      guard.add(new VarInsnNode(ALOAD, 0));
      guard.add(new FieldInsnNode(GETFIELD, node.name, field, "J"));
      guard.add(new InsnNode(LSUB));
      // Only collapse a second dispatch shortly after a successful poll. The
      // outer present fence, exception propagation and input poll still run.
      guard.add(new LdcInsnNode(1_500_000L));
      guard.add(new InsnNode(LCMP));
      guard.add(new JumpInsnNode(IFGE, proceed));
      // Never suppress two requests in a row, even in a busy event loop.
      guard.add(new VarInsnNode(ALOAD, 0));
      guard.add(new InsnNode(LCONST_0));
      guard.add(new FieldInsnNode(PUTFIELD, node.name, field, "J"));
      guard.add(new InsnNode(RETURN));
      guard.add(proceed);
      guard.add(new FrameNode(F_SAME, 0, null, 0, null));
      m.instructions.insert(guard);
      InsnList success = new InsnList();
      success.add(new VarInsnNode(ALOAD, 0));
      success.add(new MethodInsnNode(INVOKESTATIC, "java/lang/System", "nanoTime", "()J", false));
      success.add(new FieldInsnNode(PUTFIELD, node.name, field, "J"));
      m.instructions.insertBefore(exit, success);
      ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
      node.accept(writer);
      System.out.println("[MBO] Angelica event pump coalescing enabled");
      return writer.toByteArray();
    }
    return bytes;
  }

  /** Angelica overwrites vanilla sortAndRender, so its actual terrain boundary owns this draw. */
  private static byte[] patchOpeningLayer(byte[] bytes) {
    ClassNode node=new ClassNode();new ClassReader(bytes).accept(node,0);
    String hook="ru/givler/mbo/client/render/SmoothOpeningRenderer";
    int patched=0;
    for(MethodNode m:node.methods)if(m.name.equals("drawChunkLayer")
        && m.desc.equals("(Lcom/gtnewhorizons/angelica/rendering/celeritas/BlockRenderLayer;DDD)V")) {
      for(AbstractInsnNode i:m.instructions.toArray())if(i instanceof MethodInsnNode) {
        MethodInsnNode call=(MethodInsnNode)i;
        if(call.owner.equals(hook) && call.name.equals("renderAfterAngelicaOpaqueLayer"))return bytes;
      }
      for(AbstractInsnNode i:m.instructions.toArray())if(i.getOpcode()==RETURN) {
        InsnList code=new InsnList();code.add(new VarInsnNode(ALOAD,1));
        code.add(new MethodInsnNode(INVOKESTATIC,hook,"renderAfterAngelicaOpaqueLayer","(Ljava/lang/Object;)V",false));
        m.instructions.insertBefore(i,code);patched++;
      }
    }
    if(patched==0)throw new IllegalStateException("Angelica opaque opening layer boundary missing");
    ClassWriter writer=new ClassWriter(ClassWriter.COMPUTE_MAXS);node.accept(writer);return writer.toByteArray();
  }
  private static byte[] patchTiles(byte[] bytes) {
    ClassNode node=new ClassNode();new ClassReader(bytes).accept(node,0);
    String hook="ru/givler/mbo/integration/angelica/client/render/AngelicaTileEntityHooks";
    FieldNode frame=null;
    for(FieldNode f:node.fields)if(f.name.equals("frameTEs"))frame=f;
    if(frame==null)throw new IllegalStateException("Angelica frameTEs missing");
    int patched=0;
    for(MethodNode m:node.methods)if(m.name.equals("renderBlockEntities") && m.desc.equals("(F)I")) {
      for(AbstractInsnNode i:m.instructions.toArray())if(i instanceof MethodInsnNode) {
        MethodInsnNode call=(MethodInsnNode)i;
        if(call.owner.equals(hook))return bytes;
        if(call.getOpcode()==INVOKESPECIAL && call.owner.equals("org/embeddedt/embeddium/impl/render/terrain/SimpleWorldRenderer")
            && call.name.equals("renderBlockEntities") && call.desc.equals("(Ljava/lang/Object;)I")) {
          InsnList code=new InsnList();code.add(new VarInsnNode(ALOAD,0));code.add(new VarInsnNode(ALOAD,0));
          code.add(new FieldInsnNode(GETFIELD,node.name,frame.name,frame.desc));
          code.add(new MethodInsnNode(INVOKESTATIC,hook,"complete","(Ljava/lang/Object;Ljava/util/List;)V",false));
          m.instructions.insert(i,code);patched++;
        }
      }
    }
    if(patched!=1)throw new IllegalStateException("Angelica TESR collection anchors: "+patched);
    ClassWriter writer=new ClassWriter(ClassWriter.COMPUTE_MAXS);node.accept(writer);
    System.out.println("[MBO] Angelica TESR continuity hook installed");
    return writer.toByteArray();
  }
}
