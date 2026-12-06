package ru.givler.mbo.core;

import cpw.mods.fml.common.asm.transformers.deobf.FMLDeobfuscatingRemapper;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Applies MF2's creative stamina behavior to spectators without changing their game mode. */
public final class SpectatorStaminaTransformer implements IClassTransformer, Opcodes {
    private static final String STAMINA = "minefantasy.mf2.api.stamina.StaminaBar";
    private static final String HUD = "minefantasy.mf2.client.render.MineFantasyHUD";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || (!STAMINA.equals(transformedName) && !HUD.equals(transformedName))) return bytes;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        int patched = 0;
        for (MethodNode method : node.methods) {
            if (STAMINA.equals(transformedName) && "doesAffectEntity".equals(method.name)
                    && "(Lnet/minecraft/entity/EntityLivingBase;)Z".equals(
                            FMLDeobfuscatingRemapper.INSTANCE.mapMethodDesc(method.desc))) {
                for (AbstractInsnNode insn : method.instructions.toArray()) {
                    if (insn.getOpcode() != IRETURN) continue;
                    InsnList code = new InsnList();
                    code.add(new VarInsnNode(ALOAD, 0));
                    code.add(new MethodInsnNode(INVOKESTATIC, "ru/givler/mbo/core/SpectatorCollisionHooks",
                            "filterStamina", "(ZLnet/minecraft/entity/EntityLivingBase;)Z", false));
                    method.instructions.insertBefore(insn, code);
                    patched++;
                }
            } else if (HUD.equals(transformedName) && "renderGameOverlay".equals(method.name)
                    && "(FII)V".equals(method.desc)) {
                for (AbstractInsnNode insn : method.instructions.toArray()) {
                    if (!(insn instanceof FieldInsnNode) || insn.getOpcode() != GETFIELD) continue;
                    FieldInsnNode field = (FieldInsnNode) insn;
                    FMLDeobfuscatingRemapper remapper = FMLDeobfuscatingRemapper.INSTANCE;
                    if (!"Z".equals(field.desc)
                            || !"net/minecraft/entity/player/PlayerCapabilities".equals(remapper.mapType(field.owner))) continue;
                    String mapped = remapper.mapFieldName(field.owner, field.name, field.desc);
                    if (!"isCreativeMode".equals(field.name) && !"field_75098_d".equals(mapped)) continue;
                    method.instructions.insert(field, new MethodInsnNode(INVOKESTATIC,
                            "ru/givler/mbo/spectator/SpectatorClientHandler", "useCreativeHud", "(Z)Z", false));
                    patched++;
                }
            }
        }
        if (patched == 0) {
            System.err.println("[MBO ASM] Spectator stamina hook not found in " + transformedName);
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }
}
