package ru.givler.mbo.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

public final class WorldEntryTransformer implements IClassTransformer, Opcodes {
    private static final String STAGING = "ru/givler/mbo/core/WorldEntryStaging";
    private static final String MANAGER = "net.minecraft.server.management.ServerConfigurationManager";
    private static final String NETWORK = "net/minecraft/network/NetworkManager";
    private static final String SERVER_HANDLER = "net.minecraft.network.NetHandlerPlayServer";
    private static final String CLIENT_HANDLER = "net.minecraft.client.network.NetHandlerPlayClient";
    private static final String CLIENT_WORLD = "net.minecraft.client.multiplayer.WorldClient";

    private static byte[] timePackets(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        String timer = "ru/givler/mbo/core/EntryPacketTimer";
        for (MethodNode method : node.methods) {
            if (!"()V".equals(method.desc) || !named(method, "processReceivedPackets", "func_74428_b", "a")) continue;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode)insn;
                if (timer.equals(call.owner)) return bytes;
                if (call.getOpcode() != INVOKEVIRTUAL || !("net/minecraft/network/Packet".equals(call.owner)
                        || "ft".equals(call.owner)) || !("(Lnet/minecraft/network/INetHandler;)V".equals(call.desc)
                        || "(Lfb;)V".equals(call.desc))) continue;
                // Leave packet and handler on the operand stack for the original call.
                InsnList before = new InsnList();
                before.add(new InsnNode(DUP2));
                before.add(new InsnNode(POP));
                before.add(new MethodInsnNode(INVOKESTATIC, timer, "start", "(Ljava/lang/Object;)V", false));
                method.instructions.insertBefore(insn, before);
                method.instructions.insert(insn, new MethodInsnNode(INVOKESTATIC, timer, "stop", "()V", false));
                for (AbstractInsnNode exit : method.instructions.toArray()) {
                    if (exit.getOpcode() == RETURN) method.instructions.insertBefore(exit,
                            new MethodInsnNode(INVOKESTATIC, timer, "drain", "()V", false));
                }
                method.maxStack += 2;
                ClassWriter out = new ClassWriter(0);
                node.accept(out);
                if (EntryDiagnostics.ENABLED) System.out.println("[MBO] Entry packet timer installed");
                return out.toByteArray();
            }
        }
        return bytes;
    }

    private static final String TIMER = "ru/givler/mbo/core/EntryPacketTimer";

    private static byte[] timeEntryWork(byte[] bytes, boolean sound) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ((method.access & (ACC_BRIDGE | ACC_ABSTRACT | ACC_NATIVE)) != 0) continue;
            if (sound) {
                if (!"flushSound".equals(method.name) || !"()V".equals(method.desc)
                        || (method.access & ACC_STATIC) == 0) continue;
            } else if (!"setLivingAnimations".equals(method.name) || !method.desc.endsWith(")V")) continue;
            for (AbstractInsnNode i : method.instructions.toArray()) {
                if (i instanceof MethodInsnNode && TIMER.equals(((MethodInsnNode)i).owner)) return bytes;
            }
            for (AbstractInsnNode i : method.instructions.toArray()) {
                if (EntryDiagnostics.ENABLED && i.getOpcode() == RETURN) method.instructions.insertBefore(i,
                        new MethodInsnNode(INVOKESTATIC, TIMER, sound ? "soundEnd" : "npcEnd", "()V", false));
            }
            InsnList head = new InsnList();
            if (sound) {
                LabelNode run = new LabelNode();
                head.add(new LdcInsnNode(Type.getObjectType(node.name)));
                head.add(new MethodInsnNode(INVOKESTATIC, TIMER, "defer", "(Ljava/lang/Class;)Z", false));
                head.add(new JumpInsnNode(IFEQ, run));
                head.add(new InsnNode(RETURN));
                head.add(run);
                head.add(new FrameNode(F_SAME, 0, null, 0, null));
            } else head.add(new MethodInsnNode(INVOKESTATIC, TIMER, "npcStart", "()V", false));
            method.instructions.insert(head);
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            node.accept(writer);
            if (EntryDiagnostics.ENABLED) System.out.println("[MBO] Entry timer installed for " + node.name);
            return writer.toByteArray();
        }
        return bytes;
    }

    // CodeChickenCore can load ConfigFile before this transformer is registered.
    // Instrument the NEI allocation sites instead of modifying the shared library.
    private static byte[] timeConfigWrites(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        String original = "codechicken/lib/config/ConfigFile";
        String timed = "ru/givler/mbo/integration/nei/TimedConfigFile";
        int sites = 0;
        for (MethodNode method : node.methods) {
            TypeInsnNode allocation = null;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn.getOpcode() == NEW && original.equals(((TypeInsnNode)insn).desc)) {
                    if (allocation != null) return bytes;
                    allocation = (TypeInsnNode)insn;
                }
                if (allocation == null || insn.getOpcode() != INVOKESPECIAL) continue;
                MethodInsnNode call = (MethodInsnNode)insn;
                if (!original.equals(call.owner) || !"<init>".equals(call.name)) continue;
                if (!"(Ljava/io/File;)V".equals(call.desc)) return bytes;
                allocation.desc = call.owner = timed;
                allocation = null;
                sites++;
            }
        }
        if (sites == 0) return bytes;
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[MBO] NEI config timer installed, sites=" + sites);
        return writer.toByteArray();
    }

    static volatile boolean pacedSaves;

    // Filter only MBO's extra save passes. Keep Forge's serialization, session
    // checks, save events, exception handling and dirty flag updates intact.
    private static byte[] paceSaves(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        String hook = "ru/givler/mbo/server/AutosavePacer";
        for (MethodNode method : node.methods) {
            if (!named(method, "saveChunks", "func_73151_a", "a") || (method.access & ACC_STATIC) != 0
                    || !("(ZLnet/minecraft/util/IProgressUpdate;)Z".equals(method.desc)
                    || "(ZLqk;)Z".equals(method.desc))) continue;
            MethodInsnNode site = null;
            for (AbstractInsnNode n : method.instructions.toArray()) {
                if (!(n instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode)n;
                if (hook.equals(call.owner)) return bytes;
                if (!"net/minecraft/world/chunk/Chunk".equals(call.owner) && !"apx".equals(call.owner)) continue;
                if (!"(Z)Z".equals(call.desc) || !("needsSaving".equals(call.name)
                        || "func_76601_a".equals(call.name) || "a".equals(call.name))) continue;
                if (site != null) return bytes;
                site = call;
            }
            if (site == null || !(site.getPrevious() instanceof VarInsnNode)
                    || site.getPrevious().getOpcode() != ILOAD || ((VarInsnNode)site.getPrevious()).var != 1)
                return bytes;
            AbstractInsnNode load = site.getPrevious().getPrevious();
            if (!(load instanceof VarInsnNode) || load.getOpcode() != ALOAD) return bytes;
            InsnList filter = new InsnList();
            filter.add(new VarInsnNode(ALOAD, 2));
            filter.add(new VarInsnNode(ALOAD, ((VarInsnNode)load).var));
            filter.add(new MethodInsnNode(INVOKESTATIC, hook, "allow", "(ZLjava/lang/Object;Ljava/lang/Object;)Z", false));
            method.instructions.insert(site, filter);
            method.maxStack = Math.max(method.maxStack, 3);
            ClassWriter writer = new ClassWriter(0);
            node.accept(writer);
            byte[] result = writer.toByteArray();
            pacedSaves = true;
            return result;
        }
        return bytes;
    }

    @Override
    public byte[] transform(String name, String target, byte[] bytes) {
        if (bytes == null) return null;
        if ("net.minecraft.world.gen.ChunkProviderServer".equals(target)) return paceSaves(bytes);
        if (EntryPauseCompat.targets(target)) return EntryPauseCompat.apply(target, bytes);
        if (EntryDiagnostics.ENABLED && "codechicken.nei.NEIClientConfig".equals(target)) return timeConfigWrites(bytes);
        if ("net.minecraft.network.NetworkManager".equals(target)) return timePackets(bytes);
        if ("org.blockartistry.mod.DynSurround.client.sound.SoundManager".equals(target))
            return timeEntryWork(bytes, true);
        if (EntryDiagnostics.ENABLED && "com.goodbird.npcgecko.client.model.ModelCustom".equals(target))
            return timeEntryWork(bytes, false);
        if (MANAGER.equals(target)) {
            byte[] staged = splitLogin(bytes);
            org.apache.logging.log4j.LogManager.getLogger("MBO").info(
                    staged == bytes ? "Entry staging hook unavailable" : "Entry staging hook installed");
            return staged;
        }
        if (!SERVER_HANDLER.equals(target) && !CLIENT_HANDLER.equals(target) && !CLIENT_WORLD.equals(target)) return bytes;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            Type[] args = Type.getArgumentTypes(method.desc);
            if ((method.access & ACC_BRIDGE) != 0) continue;
            InsnList call = new InsnList();
            boolean cancel = true;
            if (SERVER_HANDLER.equals(target) && args.length == 1
                    && named(method, "onDisconnect", "func_147231_a", "a")
                    && isType(args[0], "net/minecraft/util/IChatComponent", "fj")) {
                call.add(new VarInsnNode(ALOAD, 0));
                call.add(new MethodInsnNode(INVOKESTATIC, STAGING, "disconnect", "(L" + node.name + ";)Z", false));
            } else if (CLIENT_HANDLER.equals(target) && args.length == 1
                    && named(method, "handleCustomPayload", "func_147240_a", "a")
                    && isType(args[0], "net/minecraft/network/play/server/S3FPacketCustomPayload", "gr")) {
                call.add(new VarInsnNode(ALOAD, 0));
                call.add(new VarInsnNode(ALOAD, 1));
                call.add(new MethodInsnNode(INVOKESTATIC, "ru/givler/mbo/client/gui/ClientEntryStaging", "packet",
                        "(L" + node.name + ";" + args[0].getDescriptor() + ")Z", false));
            } else if (CLIENT_HANDLER.equals(target) && args.length == 1
                    && named(method, "handleMapChunkBulk", "func_147269_a", "a")
                    && isType(args[0], "net/minecraft/network/play/server/S26PacketMapChunkBulk", "gz")) {
                cancel = false;
                call.add(new VarInsnNode(ALOAD, 0));
                call.add(new VarInsnNode(ALOAD, 1));
                call.add(new MethodInsnNode(INVOKESTATIC, "ru/givler/mbo/client/gui/EntryChunkReuse", "bulk",
                        "(L" + node.name + ";" + args[0].getDescriptor() + ")V", false));
            } else if (CLIENT_WORLD.equals(target) && "(IIZ)V".equals(method.desc)
                    && named(method, "doPreChunk", "func_73025_a", "a")) {
                call.add(new VarInsnNode(ALOAD, 0));
                call.add(new VarInsnNode(ILOAD, 1));
                call.add(new VarInsnNode(ILOAD, 2));
                call.add(new VarInsnNode(ILOAD, 3));
                call.add(new MethodInsnNode(INVOKESTATIC, "ru/givler/mbo/client/gui/EntryChunkReuse", "retain",
                        "(L" + node.name + ";IIZ)Z", false));
            } else continue;
            if (cancel) {
                LabelNode proceed = new LabelNode();
                call.add(new JumpInsnNode(IFEQ, proceed));
                call.add(new InsnNode(RETURN));
                call.add(proceed);
                call.add(new FrameNode(F_SAME, 0, null, 0, null));
            }
            method.instructions.insert(call);
            changed = true;
        }
        if (changed) {
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            node.accept(writer);
            return writer.toByteArray();
        }
        return bytes;
    }

    private static byte[] splitLogin(byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        for (MethodNode init : node.methods) {
            Type[] args = Type.getArgumentTypes(init.desc);
            if (args.length != 3 || !named(init, "initializeConnectionToPlayer", "func_72355_a")
                    || !isType(args[0], NETWORK, "ej")) continue;
            for (AbstractInsnNode instruction : init.instructions.toArray()) {
                if (!(instruction instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) instruction;
                if (!node.name.equals(call.owner) || !("(" + args[1].getDescriptor() + ")V").equals(call.desc)
                        || !("playerLoggedIn".equals(call.name) || "func_72377_c".equals(call.name) || "c".equals(call.name))) continue;
                AbstractInsnNode player = call.getPrevious();
                AbstractInsnNode split = player == null ? null : player.getPrevious();
                if (!isLoad(player, 2) || !isLoad(split, 0)) continue;
                return split(reader, node, init, split, args);
            }
        }
        return bytes;
    }

    private static byte[] split(ClassReader reader, ClassNode node, MethodNode init, AbstractInsnNode split, Type[] args) {
        int boundary = init.instructions.indexOf(split);
        for (AbstractInsnNode instruction : init.instructions.toArray()) {
            if (instruction instanceof JumpInsnNode && (init.instructions.indexOf(instruction) < boundary)
                    != (init.instructions.indexOf(((JumpInsnNode) instruction).label) < boundary)) return reader.b;
        }
        for (TryCatchBlockNode block : init.tryCatchBlocks) {
            boolean prefix = init.instructions.indexOf(block.start) < boundary;
            if (prefix != (init.instructions.indexOf(block.end) < boundary)
                    || prefix != (init.instructions.indexOf(block.handler) < boundary)) return reader.b;
        }
        boolean obfuscated = "ej".equals(args[0].getInternalName());
        String params = init.desc.substring(1, init.desc.length() - 2)
                + (obfuscated ? "Ldh;Lmt;" : "Lnet/minecraft/nbt/NBTTagCompound;Lnet/minecraft/world/WorldServer;");
        MethodNode finish = new MethodNode(ACC_PUBLIC, "mboFinishEntry", "(" + params + ")V", null, null);
        for (TryCatchBlockNode block : init.tryCatchBlocks) {
            if (init.instructions.indexOf(block.start) >= boundary) finish.tryCatchBlocks.add(block);
        }
        init.tryCatchBlocks.removeAll(finish.tryCatchBlocks);
        finish.instructions.add(new VarInsnNode(ALOAD, 4));
        finish.instructions.add(new VarInsnNode(ASTORE, 8));
        finish.instructions.add(new VarInsnNode(ALOAD, 5));
        finish.instructions.add(new VarInsnNode(ASTORE, 11));
        for (AbstractInsnNode current = split; current != null; ) {
            AbstractInsnNode next = current.getNext();
            init.instructions.remove(current);
            if (!(current instanceof FrameNode) && !(current instanceof LineNumberNode)) finish.instructions.add(current);
            current = next;
        }
        init.localVariables = null;
        for (AbstractInsnNode current : init.instructions.toArray()) {
            if (current instanceof FrameNode || current instanceof LineNumberNode) init.instructions.remove(current);
        }
        for (int local : new int[]{0, 1, 2, 3, 8, 11}) init.instructions.add(new VarInsnNode(ALOAD, local));
        init.instructions.add(new MethodInsnNode(INVOKESTATIC, STAGING, "begin", "(L" + node.name + ";" + params + ")V", false));
        init.instructions.add(new InsnNode(RETURN));
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        ClassVisitor edit = new ClassVisitor(ASM5, writer) {
            @Override public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
                String[] updated = java.util.Arrays.copyOf(interfaces, interfaces.length + 1);
                updated[interfaces.length] = STAGING + "$Continuation";
                super.visit(version, access, name, signature, superName, updated);
            }

            @Override public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                return init.name.equals(name) && init.desc.equals(desc) ? null
                        : super.visitMethod(access, name, desc, signature, exceptions);
            }

            @Override public void visitEnd() {
                init.accept(cv);
                finish.accept(cv);
                super.visitEnd();
            }
        };
        reader.accept(edit, 0);
        return writer.toByteArray();
    }

    private static boolean isLoad(AbstractInsnNode instruction, int index) {
        return instruction instanceof VarInsnNode && instruction.getOpcode() == ALOAD
                && ((VarInsnNode) instruction).var == index;
    }

    private static boolean isType(Type type, String normal, String obfuscated) {
        return type.getSort() == Type.OBJECT
                && (normal.equals(type.getInternalName()) || obfuscated.equals(type.getInternalName()));
    }

    private static boolean named(MethodNode method, String... names) {
        for (String name : names) if (name.equals(method.name)) return true;
        return false;
    }
}
