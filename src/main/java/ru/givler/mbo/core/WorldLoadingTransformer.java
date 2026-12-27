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
                    // Only the wait loop in launchIntegratedServer. Do not touch other sleeps
                    // or the simulation tick rate. Forge resets the loading timer each pass.
                    for (AbstractInsnNode step = call.getNext(); step != null; step = step.getNext()) {
                        if (!(step instanceof MethodInsnNode)) continue;
                        MethodInsnNode wait = (MethodInsnNode) step;
                        if (wait.owner.equals("ru/givler/mbo/client/gui/SingleplayerLoading")
                                && wait.name.equals("beginStartup")) return bytes;
                        if (!"java/lang/Thread".equals(wait.owner) || !"sleep".equals(wait.name)
                                || !"(J)V".equals(wait.desc)) continue;
                        AbstractInsnNode delay = wait.getPrevious();
                        if (delay instanceof LdcInsnNode && Long.valueOf(200L).equals(((LdcInsnNode)delay).cst)) {
                            method.instructions.insertBefore(wait, new MethodInsnNode(INVOKESTATIC,
                                    "ru/givler/mbo/client/gui/SingleplayerLoading", "startupDelay", "(J)J", false));
                            break;
                        }
                    }
                    keepLocalLoadingScreen(node.name, method);
                    guardEntryCollections(node, method);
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

    // Vanilla requests a full collection twice before opening the save and once
    // while attaching the world. Keep ordinary unloads and memory recovery intact.
    private static void guardEntryCollections(ClassNode node, MethodNode launch) {
        for (MethodNode method : node.methods) {
            if (method != launch && !("(Lnet/minecraft/client/multiplayer/WorldClient;Ljava/lang/String;)V".equals(method.desc)
                    || "(Lbjf;Ljava/lang/String;)V".equals(method.desc))) continue;
            for (AbstractInsnNode i : method.instructions.toArray()) {
                if (i.getOpcode() != INVOKESTATIC) continue;
                MethodInsnNode call = (MethodInsnNode)i;
                if ("java/lang/System".equals(call.owner) && "gc".equals(call.name) && "()V".equals(call.desc))
                    method.instructions.set(call, hook("collectOutsideEntry"));
            }
        }
    }

    // displayGuiScreen(null) opens the menu while theWorld is still null. Only replace
    // the argument on the path opening the local endpoint, never the StartupQuery abort.
    private static void keepLocalLoadingScreen(String owner, MethodNode method) {
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (!(insn instanceof MethodInsnNode)
                    || !"()Ljava/net/SocketAddress;".equals(((MethodInsnNode) insn).desc)) continue;
            for (AbstractInsnNode step = insn.getPrevious(); step != null; step = step.getPrevious()) {
                if (step.getOpcode() == RETURN || step instanceof JumpInsnNode) break;
                if (step.getOpcode() != INVOKEVIRTUAL) continue;
                MethodInsnNode open = (MethodInsnNode) step;
                if (!owner.equals(open.owner) || !("displayGuiScreen".equals(open.name)
                        || "func_147108_a".equals(open.name) || "a".equals(open.name))) continue;
                if (!open.desc.startsWith("(L") || !open.desc.endsWith(";)V")
                        || Type.getArgumentTypes(open.desc).length != 1) break;
                AbstractInsnNode arg = open.getPrevious();
                if (arg.getOpcode() == CHECKCAST) arg = arg.getPrevious();
                if (arg.getOpcode() == ACONST_NULL) {
                    method.instructions.set(arg, new MethodInsnNode(INVOKESTATIC,
                            "ru/givler/mbo/client/gui/SingleplayerLoading", "localConnectionScreen",
                            "()" + Type.getArgumentTypes(open.desc)[0].getDescriptor(), false));
                }
                return;
            }
        }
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
            for (MethodNode stop : node.methods) {
                if (!"()V".equals(stop.desc) || !("stopServer".equals(stop.name)
                        || "func_71260_j".equals(stop.name) || "o".equals(stop.name))) continue;
                InsnList cleanup = new InsnList();
                cleanup.add(new VarInsnNode(ALOAD, 0));
                cleanup.add(new MethodInsnNode(INVOKESTATIC, "ru/givler/mbo/core/LocalEntryPause",
                        "stopped", "(L" + node.name + ";)V", false));
                stop.instructions.insert(cleanup);
            }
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
