package ru.givler.mbo.integration.angelica.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class AngelicaSpectatorTransformer implements IClassTransformer, Opcodes {
    private static final String SECTIONS = "com.gtnewhorizons.angelica.rendering.celeritas.AngelicaRenderSectionManager";
    private static final String RENDERER = "com.gtnewhorizons.angelica.rendering.celeritas.CeleritasWorldRenderer";
    private static final String VIEWPORT = "Lorg/embeddedt/embeddium/impl/render/viewport/Viewport;";
    private static final String CAMERA = "Lorg/embeddedt/embeddium/impl/render/terrain/SimpleWorldRenderer$CameraState;";
    private static final String HOOKS = "ru/givler/mbo/integration/angelica/client/AngelicaSpectatorHooks";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || (!SECTIONS.equals(transformedName) && !RENDERER.equals(transformedName))) return bytes;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            boolean culling = SECTIONS.equals(transformedName) && "shouldUseOcclusionCulling".equals(method.name)
                    && ("(" + VIEWPORT + "Z)Z").equals(method.desc);
            boolean terrain = RENDERER.equals(transformedName) && "setupTerrain".equals(method.name)
                    && ("(" + VIEWPORT + CAMERA + "IZZ)V").equals(method.desc);
            if (!culling && !terrain) continue;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn instanceof MethodInsnNode && HOOKS.equals(((MethodInsnNode) insn).owner)) return bytes;
            }
            if (culling) {
                for (AbstractInsnNode insn : method.instructions.toArray()) {
                    if (insn.getOpcode() == IRETURN) {
                        method.instructions.insertBefore(insn,
                                new MethodInsnNode(INVOKESTATIC, HOOKS, "useOcclusionCulling", "(Z)Z", false));
                    }
                }
            } else {
                LabelNode unchanged = new LabelNode();
                InsnList code = new InsnList();
                code.add(new VarInsnNode(ALOAD, 0));
                code.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "needsTerrainUpdate", "(Ljava/lang/Object;)Z", false));
                code.add(new JumpInsnNode(IFEQ, unchanged));
                code.add(new VarInsnNode(ALOAD, 0));
                code.add(new MethodInsnNode(INVOKEVIRTUAL, node.name, "scheduleTerrainUpdate", "()V", false));
                code.add(unchanged);
                code.add(new FrameNode(F_SAME, 0, null, 0, null));
                method.instructions.insert(code);
            }
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            node.accept(writer);
            return writer.toByteArray();
        }
        System.err.println("[MBO ASM] Angelica spectator hook not found in " + transformedName);
        return bytes;
    }
}
