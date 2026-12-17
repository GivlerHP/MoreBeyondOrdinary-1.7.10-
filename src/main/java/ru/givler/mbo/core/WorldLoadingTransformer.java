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
        if (integrated && !pauseServer(node)) return bytes;
        if (minecraft) pauseClient(node);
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

    private static boolean pauseServer(ClassNode node) {
        for (MethodNode method : node.methods) {
            if (!"()V".equals(method.desc) || !("tick".equals(method.name)
                    || "func_71217_p".equals(method.name) || "u".equals(method.name))) continue;
            for (AbstractInsnNode i : method.instructions.toArray()) {
                if (i instanceof MethodInsnNode && "ru/givler/mbo/core/LocalEntryPause".equals(((MethodInsnNode)i).owner))
                    return false;
            }
            LabelNode normal = new LabelNode();
            InsnList code = new InsnList();
            code.add(new VarInsnNode(ALOAD, 0));
            code.add(new MethodInsnNode(INVOKESTATIC, "ru/givler/mbo/core/LocalEntryPause",
                    "service", "(L" + node.name + ";)Z", false));
            code.add(new JumpInsnNode(IFEQ, normal));
            code.add(new InsnNode(RETURN));
            code.add(normal);
            code.add(new FrameNode(F_SAME, 0, null, 0, null));
            method.instructions.insert(code);
            return true;
        }
        return false;
    }

    private static void pauseClient(ClassNode node) {
        for (MethodNode method : node.methods) {
            if (!"()V".equals(method.desc) || !("runTick".equals(method.name)
                    || "func_71407_l".equals(method.name) || "p".equals(method.name))) continue;
            for (AbstractInsnNode i : method.instructions.toArray()) {
                if (i.getOpcode() != INVOKEVIRTUAL) continue;
                MethodInsnNode call = (MethodInsnNode)i;
                if (!"()V".equals(call.desc) || !("net/minecraft/client/multiplayer/WorldClient".equals(call.owner)
                        || "bjf".equals(call.owner))) continue;
                String hook;
                if ("tick".equals(call.name) || "func_72835_b".equals(call.name) || "b".equals(call.name))
                    hook = "tickLocalWorld";
                else if ("updateEntities".equals(call.name) || "func_72939_s".equals(call.name) || "h".equals(call.name))
                    hook = "updateLocalEntities";
                else continue;
                method.instructions.set(call, new MethodInsnNode(INVOKESTATIC,
                        "ru/givler/mbo/client/gui/ClientEntryStaging", hook, "(L" + call.owner + ";)V", false));
            }
        }
    }

    private static MethodInsnNode hook(String name) {
        return new MethodInsnNode(INVOKESTATIC, "ru/givler/mbo/client/gui/SingleplayerLoading", name, "()V", false);
    }
}
