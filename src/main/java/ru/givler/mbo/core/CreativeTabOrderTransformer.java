package ru.givler.mbo.core;

import cpw.mods.fml.common.asm.transformers.deobf.FMLDeobfuscatingRemapper;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Orders block variants after the owning creative tab has populated its list. */
public final class CreativeTabOrderTransformer implements IClassTransformer, Opcodes {
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !("net.minecraft.creativetab.CreativeTabs".equals(transformedName)
                || "minefantasy.mf2.item.list.CreativeTabMF".equals(transformedName)
                || "thaumcraft.common.lib.CreativeTabThaumcraft".equals(transformedName)
                || "biomesoplenty.common.helpers.CreativeTabsBOP".equals(transformedName))) return bytes;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            // Production bytes still carry obfuscated names here; map them like the other transformers.
            String mapped = FMLDeobfuscatingRemapper.INSTANCE.mapMethodName(node.name, method.name, method.desc);
            if (!(mapped.equals("displayAllReleventItems") || mapped.equals("func_78018_a"))
                    || !method.desc.equals("(Ljava/util/List;)V")) continue;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn.getOpcode() != RETURN) continue;
                InsnList hook = new InsnList();
                hook.add(new VarInsnNode(ALOAD, 0)); hook.add(new VarInsnNode(ALOAD, 1));
                hook.add(new MethodInsnNode(INVOKESTATIC,
                        "ru/givler/mbo/registry/CreativeTabOrder", "arrange",
                        "(Lnet/minecraft/creativetab/CreativeTabs;Ljava/util/List;)V", false));
                method.instructions.insertBefore(insn, hook);
                changed = true;
            }
        }
        if (!changed) return bytes;
        ClassWriter writer = SafeClassWriter.create(); node.accept(writer);
        return writer.toByteArray();
    }
}
