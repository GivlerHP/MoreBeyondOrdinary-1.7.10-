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

    @Override
    public byte[] transform(String name, String target, byte[] bytes) {
        if (bytes == null) return null;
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
