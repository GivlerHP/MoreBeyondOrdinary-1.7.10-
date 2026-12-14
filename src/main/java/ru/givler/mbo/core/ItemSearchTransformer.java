package ru.givler.mbo.core;

import java.util.regex.Pattern;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Fold Russian yo only in search comparisons, leaving displayed text intact. */
public final class ItemSearchTransformer implements IClassTransformer, Opcodes {
    private static final String OWNER = "ru/givler/mbo/core/ItemSearchTransformer";

    public static String fold(String text) {
        return text.replace('ё', 'е').replace('Ё', 'Е');
    }

    // NEI constructs one filter per query and reuses it for all stacks.
    public static Pattern foldPattern(Pattern pattern) {
        String source = fold(pattern.pattern());
        return source.equals(pattern.pattern()) ? pattern : Pattern.compile(source, pattern.flags());
    }

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        boolean creative = "net.minecraft.client.gui.inventory.GuiContainerCreative".equals(transformedName);
        if (bytes == null || (!creative && !"codechicken.nei.ItemList$PatternItemFilter".equals(transformedName)
                && !"codechicken.nei.search.TooltipFilter".equals(transformedName))) return bytes;

        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (creative) {
                // Forge moves the comparison into updateFilteredItems for custom tabs.
                if (!"updateFilteredItems".equals(method.name) && !"updateCreativeSearch".equals(method.name)
                        && !"func_147053_i".equals(method.name)) continue;
            } else if ("<init>".equals(method.name) && "(Ljava/util/regex/Pattern;)V".equals(method.desc)) {
                InsnList init = new InsnList();
                init.add(new VarInsnNode(ALOAD, 1));
                init.add(new MethodInsnNode(INVOKESTATIC, OWNER, "foldPattern",
                        "(Ljava/util/regex/Pattern;)Ljava/util/regex/Pattern;", false));
                init.add(new VarInsnNode(ASTORE, 1));
                method.instructions.insert(init);
                continue;
            } else if (!"matches".equals(method.name)) continue;

            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) insn;
                MethodInsnNode fold = new MethodInsnNode(INVOKESTATIC, OWNER, "fold",
                        "(Ljava/lang/String;)Ljava/lang/String;", false);
                if (creative && "java/lang/String".equals(call.owner) && "toLowerCase".equals(call.name)) {
                    method.instructions.insert(call, fold);
                } else if (!creative && "java/util/regex/Pattern".equals(call.owner) && "matcher".equals(call.name)) {
                    method.instructions.insertBefore(call, fold);
                }
            }
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }
}
