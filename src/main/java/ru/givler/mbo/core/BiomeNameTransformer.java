package ru.givler.mbo.core;

import cpw.mods.fml.common.asm.transformers.deobf.FMLDeobfuscatingRemapper;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Translate the presentation of biome names in optional client interfaces. */
public final class BiomeNameTransformer implements IClassTransformer, Opcodes {
  private static final String HOOK = "ru/givler/mbo/client/handler/BiomeNames";
  private static final String NPC_SCREEN = "noppes.npcs.client.gui.SubGuiNpcBiomes";
  private static final String NPC_SCROLL = "noppes.npcs.client.gui.util.GuiCustomScroll";
  private static final String MF2_BESTIARY = "minefantasy.mf2.client.gui.GuiBestiary";

  @Override
  public byte[] transform(String name, String target, byte[] bytes) {
    if (bytes == null || target == null) return bytes;
    String action;
    switch (target) {
      case "net.minecraftforge.client.GuiIngameForge":
      case "com.gtnewhorizons.angelica.debug.screen.entries.PositionEntries$Biome":
        action = "detailed";
        break;
      case "mods.betterfoliage.client.gui.BiomeListConfigEntry":
      case MF2_BESTIARY:
        action = "localized";
        break;
      case NPC_SCREEN:
        action = "markNpcBiomeList";
        break;
      case NPC_SCROLL:
        action = "npcListLabel";
        break;
      default:
        return bytes;
    }
    ClassNode node = new ClassNode();
    new ClassReader(bytes).accept(node, 0);
    for (MethodNode method : node.methods) {
      for (AbstractInsnNode instruction : method.instructions.toArray()) {
        if (instruction instanceof MethodInsnNode && HOOK.equals(((MethodInsnNode) instruction).owner))
          return bytes;
      }
    }
    boolean changed = false;
    for (MethodNode method : node.methods) {
      if (NPC_SCROLL.equals(target)) {
        if (!"displayName".equals(method.name) || !"(Ljava/lang/String;)Ljava/lang/String;".equals(method.desc)) continue;
        InsnList instructions = new InsnList();
        instructions.add(new VarInsnNode(ALOAD, 0));
        instructions.add(new VarInsnNode(ALOAD, 1));
        instructions.add(hook(action, "(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/String;"));
        instructions.add(new VarInsnNode(ASTORE, 1));
        method.instructions.insert(instructions);
        changed = true;
        continue;
      }
      for (AbstractInsnNode instruction : method.instructions.toArray()) {
        if (MF2_BESTIARY.equals(target)) {
          if (isFirstEncounterBiome(instruction)) {
            method.instructions.insert(instruction, hook(action, "(Ljava/lang/String;)Ljava/lang/String;"));
            changed = true;
          }
          continue;
        }
        if (!(instruction instanceof FieldInsnNode)) continue;
        FieldInsnNode field = (FieldInsnNode) instruction;
        if (NPC_SCREEN.equals(target)) {
          if (field.getOpcode() != PUTFIELD || !node.name.equals(field.owner)
              || !"Lnoppes/npcs/client/gui/util/GuiCustomScroll;".equals(field.desc)) continue;
          InsnList mark = new InsnList();
          mark.add(new InsnNode(DUP));
          mark.add(hook(action, "(Ljava/lang/Object;)V"));
          method.instructions.insertBefore(field, mark);
        } else {
          if (!isBiomeName(field)) continue;
          method.instructions.insert(field, hook(action, "(Ljava/lang/String;)Ljava/lang/String;"));
        }
        changed = true;
      }
    }
    if (!changed) return bytes;
    ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
    node.accept(writer);
    return writer.toByteArray();
  }

  private static boolean isFirstEncounterBiome(AbstractInsnNode instruction) {
    if (!(instruction instanceof MethodInsnNode)) return false;
    MethodInsnNode call = (MethodInsnNode) instruction;
    FMLDeobfuscatingRemapper remapper = FMLDeobfuscatingRemapper.INSTANCE;
    if (!"net/minecraft/nbt/NBTTagCompound".equals(remapper.map(call.owner))
        || !"(Ljava/lang/String;)Ljava/lang/String;".equals(call.desc)) return false;
    String name = remapper.mapMethodName(call.owner, call.name, call.desc);
    if (!"getString".equals(name) && !"func_74779_i".equals(name)) return false;
    AbstractInsnNode key = call.getPrevious();
    while (key != null && key.getOpcode() < 0) key = key.getPrevious();
    return key instanceof LdcInsnNode && "Biome".equals(((LdcInsnNode) key).cst);
  }

  private static boolean isBiomeName(FieldInsnNode field) {
    FMLDeobfuscatingRemapper remapper = FMLDeobfuscatingRemapper.INSTANCE;
    if (field.getOpcode() != GETFIELD || !"Ljava/lang/String;".equals(field.desc)
        || !"net/minecraft/world/biome/BiomeGenBase".equals(remapper.map(field.owner))) return false;
    String name = remapper.mapFieldName(field.owner, field.name, field.desc);
    return "biomeName".equals(name) || "field_76791_y".equals(name);
  }

  private static MethodInsnNode hook(String name, String descriptor) {
    return new MethodInsnNode(INVOKESTATIC, HOOK, name, descriptor, false);
  }
}
