package ru.givler.mbo.core;

import cpw.mods.fml.common.asm.transformers.deobf.FMLDeobfuscatingRemapper;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Marks the tooltip method itself, preserving GuiContainer instruction patterns used by NEI. */
public final class ItemTooltipContextTransformer implements IClassTransformer, Opcodes {
  private static final String TARGET = "net.minecraft.client.gui.GuiScreen";
  private static final String VIDEO_SETTINGS = "net.minecraft.client.gui.GuiVideoSettings";
  private static final String ANGELICA_SETTINGS =
      "me.flashyreese.mods.reeses_sodium_options.client.gui.ReeseSodiumVideoOptionsScreen";
  private static final String HOOK = "ru/givler/mbo/client/gui/TooltipFrameHooks";
  private static final String DROPDOWN = "ru/givler/mbo/client/settings/GraphicsPresetDropdown";
  private static final String TOOLTIP_DESC =
      "(Lnet/minecraft/item/ItemStack;II)V";

  @Override
  public byte[] transform(String name, String transformedName, byte[] bytes) {
    boolean video = VIDEO_SETTINGS.equals(transformedName) || ANGELICA_SETTINGS.equals(transformedName);
    if (bytes == null || (!TARGET.equals(transformedName) && !video)) return bytes;
    ClassNode node = new ClassNode();
    new ClassReader(bytes).accept(node, 0);
    if (video) {
      if (!patchDropdownHover(node)) return bytes;
      ClassWriter writer = SafeClassWriter.create();
      node.accept(writer);
      return writer.toByteArray();
    }
    boolean inputPatched = patchDropdownInput(node);
    boolean patched = false;
    for (MethodNode method : node.methods) {
      if (!TOOLTIP_DESC.equals(FMLDeobfuscatingRemapper.INSTANCE.mapMethodDesc(method.desc)))
        continue;
      for(AbstractInsnNode insn:method.instructions.toArray()) {
        if(insn instanceof MethodInsnNode && HOOK.equals(((MethodInsnNode)insn).owner)
            && "beginItemTooltip".equals(((MethodInsnNode)insn).name)) {
          if (!inputPatched) return bytes;
          patched = true;
          break;
        }
      if (patched) break;
      }
      LabelNode start=new LabelNode(),end=new LabelNode(),handler=new LabelNode();
      InsnList entry=new InsnList();entry.add(new MethodInsnNode(INVOKESTATIC,HOOK,"beginItemTooltip","()V",false));entry.add(start);
      method.instructions.insert(entry);
      for(AbstractInsnNode insn:method.instructions.toArray())if(insn.getOpcode()==RETURN)
        method.instructions.insertBefore(insn,new MethodInsnNode(INVOKESTATIC,HOOK,"endItemTooltip","()V",false));
      int error=method.maxLocals++;
      method.instructions.add(end);method.instructions.add(handler);
      method.instructions.add(new VarInsnNode(ASTORE,error));
      method.instructions.add(new MethodInsnNode(INVOKESTATIC,HOOK,"endItemTooltip","()V",false));
      method.instructions.add(new VarInsnNode(ALOAD,error));method.instructions.add(new InsnNode(ATHROW));
      method.tryCatchBlocks.add(new TryCatchBlockNode(start,end,handler,null));
      patched=true;break;
    }
    if (!patched && !inputPatched) {
      System.err.println("[MBO ASM] Item tooltip renderToolTip call was not found");
      return bytes;
    }
    ClassWriter writer = SafeClassWriter.create();
    node.accept(writer);
    System.out.println("[MBO ASM] Limited ornamental frame to ItemStack tooltips");
    return writer.toByteArray();
  }

  private static boolean patchDropdownHover(ClassNode node) {
    for (MethodNode method : node.methods) {
      if (!"(IIF)V".equals(method.desc)) continue;
      String name = FMLDeobfuscatingRemapper.INSTANCE.mapMethodName(node.name, method.name, method.desc);
      if (!"drawScreen".equals(name) && !"func_73863_a".equals(name)) continue;
      for (AbstractInsnNode instruction : method.instructions.toArray()) {
        if (instruction instanceof MethodInsnNode && DROPDOWN.equals(((MethodInsnNode) instruction).owner))
          return false;
      }
      LabelNode proceed = new LabelNode();
      InsnList entry = new InsnList();
      entry.add(new VarInsnNode(ALOAD, 0));
      entry.add(new MethodInsnNode(INVOKESTATIC, DROPDOWN, "blocksHover",
          "(Lnet/minecraft/client/gui/GuiScreen;)Z", false));
      entry.add(new JumpInsnNode(IFEQ, proceed));
      entry.add(new InsnNode(ICONST_M1));
      entry.add(new VarInsnNode(ISTORE, 1));
      entry.add(new InsnNode(ICONST_M1));
      entry.add(new VarInsnNode(ISTORE, 2));
      entry.add(proceed);
      method.instructions.insert(entry);
      return true;
    }
    return false;
  }

  private static boolean patchDropdownInput(ClassNode node) {
    boolean patched = false;
    for (MethodNode method : node.methods) {
      if (!"()V".equals(method.desc)) continue;
      String name = FMLDeobfuscatingRemapper.INSTANCE.mapMethodName(node.name, method.name, method.desc);
      String hook;
      if ("handleMouseInput".equals(name) || "func_146274_d".equals(name)) {
        hook = "handleMouse";
      } else if ("handleKeyboardInput".equals(name) || "func_146282_l".equals(name)) {
        hook = "handleKeyboard";
      } else {
        continue;
      }
      boolean alreadyPatched = false;
      for (AbstractInsnNode instruction : method.instructions.toArray()) {
        if (instruction instanceof MethodInsnNode && DROPDOWN.equals(((MethodInsnNode) instruction).owner))
          alreadyPatched = true;
      }
      if (alreadyPatched) continue;
      LabelNode proceed = new LabelNode();
      InsnList entry = new InsnList();
      entry.add(new VarInsnNode(ALOAD, 0));
      entry.add(new MethodInsnNode(INVOKESTATIC, DROPDOWN, hook, "(Lnet/minecraft/client/gui/GuiScreen;)Z", false));
      entry.add(new JumpInsnNode(IFEQ, proceed));
      entry.add(new InsnNode(RETURN));
      entry.add(proceed);
      method.instructions.insert(entry);
      patched = true;
    }
    return patched;
  }
}
