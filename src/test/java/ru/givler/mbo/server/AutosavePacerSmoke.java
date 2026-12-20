package ru.givler.mbo.server;

import net.minecraft.world.chunk.Chunk;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;
import ru.givler.mbo.core.WorldEntryTransformer;

public final class AutosavePacerSmoke {
    public static void run() throws Exception {
        String name = "net.minecraft.world.gen.ChunkProviderServer";
        WorldEntryTransformer patch = new WorldEntryTransformer();
        byte[] input = new ClassReader(name).b;
        byte[] output = patch.transform(name, name, input);
        if (input == output || patch.transform(name, name, output) != output)
            throw new AssertionError("Missing or duplicate filter");
        ClassNode node = new ClassNode();
        new ClassReader(output).accept(node, 0);
        int gates = 0, saves = 0;
        for (MethodNode method : node.methods) {
            if (!method.name.equals("saveChunks")) continue;
            new Analyzer(new BasicVerifier()).analyze(node.name, method);
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) insn;
                if ("allow".equals(call.name)) gates++;
                if ("safeSaveChunk".equals(call.name)) saves++;
            }
        }
        if (gates != 1 || saves != 1) throw new AssertionError("Changed save path");
        Chunk chunk = new Chunk(null, 0, 0);
        AutosavePacer pass = new AutosavePacer(Long.MAX_VALUE);
        chunk.isModified = true;
        chunk.isChunkLoaded = true;
        chunk.hasEntities = true;
        if (AutosavePacer.allow(true, pass, chunk) || !AutosavePacer.allow(true, null, chunk))
            throw new AssertionError("Entity chunk or vanilla save");
        chunk.hasEntities = false;
        if (AutosavePacer.allow(false, pass, chunk)
                || AutosavePacer.allow(true, new AutosavePacer(System.nanoTime() - 1), chunk)
                || !AutosavePacer.allow(true, pass, chunk) || !AutosavePacer.allow(true, pass, chunk)
                || AutosavePacer.allow(true, pass, chunk) || !AutosavePacer.allow(true, new Object(), chunk))
            throw new AssertionError("Time, count or call isolation");
        System.out.println("PASS paced terrain saves, normal saves and original Forge write path");
    }
}
