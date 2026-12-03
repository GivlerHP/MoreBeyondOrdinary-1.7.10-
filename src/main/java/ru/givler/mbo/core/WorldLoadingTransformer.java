package ru.givler.mbo.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Draw startup progress and finish server-side terrain preparation before login. */
public final class WorldLoadingTransformer implements IClassTransformer, Opcodes {
    public byte[] transform(String name, String transformed, byte[] bytes) {
        boolean minecraft = "net.minecraft.client.Minecraft".equals(transformed);
        boolean integrated = "net.minecraft.server.integrated.IntegratedServer".equals(transformed);
        if (bytes == null || (!minecraft && !integrated && !"net.minecraft.client.LoadingScreenRenderer".equals(transformed))) return bytes;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) insn;
                if (integrated && "cpw/mods/fml/common/FMLCommonHandler".equals(call.owner)
                        && "handleServerStarting".equals(call.name)) {
                    InsnList prepare = new InsnList();
                    prepare.add(new VarInsnNode(ALOAD, 0));
                    prepare.add(new MethodInsnNode(INVOKESTATIC, "ru/givler/mbo/core/WorldEntryPreparation",
                            "prepare", "(ZLnet/minecraft/server/integrated/IntegratedServer;)Z", false));
                    method.instructions.insert(call, prepare);
                    ClassWriter out = new ClassWriter(ClassWriter.COMPUTE_MAXS);
                    node.accept(out);
                    return out.toByteArray();
                }
                if (!"cpw/mods/fml/client/FMLClientHandler".equals(call.owner)) continue;
                if (minecraft && "startIntegratedServer".equals(call.name)) {
                    method.instructions.insert(call, hook("beginStartup"));
                    for (AbstractInsnNode end : method.instructions.toArray())
                        if (end.getOpcode() == RETURN) method.instructions.insertBefore(end, hook("endStartup"));
                    ClassWriter out = new ClassWriter(0);
                    node.accept(out);
                    return out.toByteArray();
                }
                if (!minecraft && "handleLoadingScreen".equals(call.name)) {
                    method.instructions.insert(call, new MethodInsnNode(INVOKESTATIC,
                        "ru/givler/mbo/client/gui/SingleplayerLoading", "drawStartup", "(Z)Z", false));
                    ClassWriter out = new ClassWriter(0);
                    node.accept(out);
                    return out.toByteArray();
                }
            }
        }
        return bytes;
    }

    private static MethodInsnNode hook(String name) {
        return new MethodInsnNode(INVOKESTATIC, "ru/givler/mbo/client/gui/SingleplayerLoading", name, "()V", false);
    }
}
