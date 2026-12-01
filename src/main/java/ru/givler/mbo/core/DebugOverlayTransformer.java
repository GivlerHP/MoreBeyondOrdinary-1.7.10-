package ru.givler.mbo.core;

import cpw.mods.fml.common.asm.transformers.deobf.FMLDeobfuscatingRemapper;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

public final class DebugOverlayTransformer implements IClassTransformer, Opcodes {
  private static final String HOOK = "ru/givler/mbo/client/handler/AriamisDebugOverlay";

  @Override
  public byte[] transform(String name, String transformedName, byte[] bytes) {
    boolean renderer = "net.minecraft.client.renderer.EntityRenderer".equals(transformedName);
    if (bytes == null || (!renderer && !"net.minecraft.client.Minecraft".equals(transformedName))) return bytes;
    ClassNode node = new ClassNode();
    new ClassReader(bytes).accept(node, 0);
    if (renderer ? !patchHud(node) : !patchKeyboard(node)) return bytes;
    ClassWriter writer = SafeClassWriter.create();
    node.accept(writer);
    return writer.toByteArray();
  }

  private static boolean patchKeyboard(ClassNode node) {
    for (MethodNode method : node.methods) {
      String mapped = FMLDeobfuscatingRemapper.INSTANCE.mapMethodName(node.name, method.name, method.desc);
      if (!"()V".equals(method.desc) || (!"runTick".equals(mapped) && !"func_71407_l".equals(mapped))) continue;
      for (AbstractInsnNode insn : method.instructions.toArray()) {
        if (insn instanceof MethodInsnNode && HOOK.equals(((MethodInsnNode) insn).owner)) return false;
      }
      for (AbstractInsnNode insn : method.instructions.toArray()) {
        if (!(insn instanceof MethodInsnNode)) continue;
        MethodInsnNode call = (MethodInsnNode) insn;
        if (!"org/lwjgl/input/Keyboard".equals(call.owner) || !"next".equals(call.name)
            || !"()Z".equals(call.desc)) continue;
        AbstractInsnNode test = call.getNext();
        while (test != null && test.getOpcode() < 0) test = test.getNext();
        if (test == null || test.getOpcode() != IFEQ) continue;
        LabelNode nextEvent = new LabelNode();
        method.instructions.insertBefore(call, nextEvent);
        InsnList check = new InsnList();
        check.add(new MethodInsnNode(INVOKESTATIC, HOOK, "consumeDebugKey", "()Z", false));
        check.add(new JumpInsnNode(IFNE, nextEvent));
        method.instructions.insert(test, check);
        return true;
      }
    }
    System.err.println("[MBO ASM] Minecraft keyboard loop not found for F3+I");
    return false;
  }

  private static boolean patchHud(ClassNode node) {
    FMLDeobfuscatingRemapper remapper = FMLDeobfuscatingRemapper.INSTANCE;
    for (MethodNode method : node.methods) {
      String mapped = remapper.mapMethodName(node.name, method.name, method.desc);
      if (!"(F)V".equals(method.desc)
          || (!"updateCameraAndRender".equals(mapped) && !"func_78480_b".equals(mapped))) continue;
      MethodInsnNode renderHud = null;
      for (AbstractInsnNode insn : method.instructions.toArray()) {
        if (!(insn instanceof MethodInsnNode)) continue;
        MethodInsnNode call = (MethodInsnNode) insn;
        if (HOOK.equals(call.owner)) return false;
        String desc = remapper.mapMethodDesc(call.desc);
        if ("net/minecraft/client/gui/GuiIngame".equals(remapper.map(call.owner))
            && "(FZII)V".equals(desc)) renderHud = call;
        if (node.name.equals(call.owner) && call.name.contains("angelica$renderCachedHUD")
            && "(Lnet/minecraft/client/gui/GuiIngame;FZII)V".equals(desc)) renderHud = call;
      }
      if (renderHud != null) {
        // This runs after the whole HUD, including Angelica's cached HUD composite.
        method.instructions.insert(renderHud,
            new MethodInsnNode(INVOKESTATIC, HOOK, "drawCompactOverHud", "()V", false));
        return true;
      }
    }
    System.err.println("[MBO ASM] HUD render call not found for compact F3");
    return false;
  }
}
