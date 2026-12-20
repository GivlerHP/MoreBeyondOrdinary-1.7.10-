package ru.givler.mbo.core;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Restrict the pause to named simulation and input handlers. Leave the FML bus and networking running. */
final class EntryPauseCompat implements Opcodes {
    private static final String CLIENT = "ru/givler/mbo/client/gui/ClientEntryStaging";
    private static final String SCHEDULER = "com.mitchej123.hodgepodge.mixins.hooks.ChunkGenScheduler";
    private static final String TICK = "(Lcpw/mods/fml/common/gameevent/TickEvent$ClientTickEvent;)V";
    private static final Set<String> FREEZE = new HashSet<>(Arrays.asList(
            "sereneseasons.handler.season.SeasonHandler",
            "ru.givler.seasonalexpansion.handler.SeasonAnnouncementHandler",
            "ru.givler.seasonalexpansion.handler.YearCycleHandler",
            "ru.ariamis.townygui.client.TownAvailability",
            "ru.ariamis.townygui.client.TownInvitationNotifications",
            "ru.givler.attackdelay.client.SwingHandler",
            "ru.givler.attackdelay.client.TickHandler",
            "minefantasy.mf2.client.ShieldBlockClientHandler",
            "com.geco.darkrootgarden.client.animation.BoatInputClientHandler",
            "com.geco.darkrootgarden.client.ResinApplicationClientHandler",
            "com.gtnewhorizon.gtnhlib.keybind.SyncedKeybind",
            "noppes.npcs.client.KeyPressHandler"));
    // Keep initialization, resets and GeckoLib's per-animation pause policy.
    private static final Set<String> EXTEND = new HashSet<>(Arrays.asList(
            "org.blockartistry.mod.DynSurround.client.ClientEffectHandler",
            "net.superkat.wavify.client.ClientProxy",
            "software.bernie.geckolib3.animation.AnimationTicker",
            "com.garden.weather.client.weather.WeatherClient",
            "noppes.npcs.client.ClientTickHandler",
            "ru.givler.caveabyss.client.MagmaBubbleEffects"));

    static boolean targets(String name) {
        return FREEZE.contains(name) || EXTEND.contains(name) || SCHEDULER.equals(name);
    }

    static byte[] apply(String target, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if ((method.access & (ACC_ABSTRACT | ACC_NATIVE | ACC_BRIDGE | ACC_SYNTHETIC)) != 0) continue;
            boolean scheduler = SCHEDULER.equals(target);
            if (scheduler) {
                if (!"hasTickingStarted".equals(method.name) || !"()Z".equals(method.desc)) continue;
            } else if (!TICK.equals(method.desc) && !("com.garden.weather.client.weather.WeatherClient".equals(target)
                    && "tick".equals(method.name) && "(Lnet/minecraft/client/Minecraft;)V".equals(method.desc))) continue;
            for (AbstractInsnNode i : method.instructions.toArray()) {
                if (i instanceof MethodInsnNode) {
                    MethodInsnNode call = (MethodInsnNode)i;
                    if (CLIENT.equals(call.owner) || "ru/givler/mbo/core/EntryPopulation".equals(call.owner)) return bytes;
                }
            }
            if (FREEZE.contains(target)) {
                InsnList head = new InsnList();
                LabelNode normal = new LabelNode();
                head.add(new MethodInsnNode(INVOKESTATIC, CLIENT, "localPause", "()Z", false));
                head.add(new JumpInsnNode(IFEQ, normal));
                head.add(new InsnNode(RETURN));
                head.add(normal);
                head.add(new FrameNode(F_SAME, 0, null, 0, null));
                method.instructions.insert(head);
                method.maxStack = Math.max(method.maxStack, 1);
                changed = true;
                continue;
            }
            for (AbstractInsnNode i : method.instructions.toArray()) {
                // ExtraWeather increments its clock before resetting the old world's effects.
                // Keep the reset and the particle barrier, only change the increment.
                if ("com.garden.weather.client.weather.WeatherClient".equals(target)
                        && i.getOpcode() == LCONST_1 && i.getPrevious() instanceof FieldInsnNode
                        && i.getNext() != null && i.getNext().getOpcode() == LADD
                        && i.getNext().getNext() instanceof FieldInsnNode) {
                    FieldInsnNode get = (FieldInsnNode)i.getPrevious();
                    FieldInsnNode put = (FieldInsnNode)i.getNext().getNext();
                    if (get.getOpcode() == GETFIELD && put.getOpcode() == PUTFIELD
                            && node.name.equals(get.owner) && get.owner.equals(put.owner)
                            && "tick".equals(get.name) && get.name.equals(put.name)
                            && "J".equals(get.desc) && get.desc.equals(put.desc)) {
                        method.instructions.set(i, new MethodInsnNode(INVOKESTATIC, CLIENT, "weatherTickStep", "()J", false));
                        changed = true;
                    }
                } else if (scheduler && i.getOpcode() == IRETURN) {
                    method.instructions.insertBefore(i, new MethodInsnNode(INVOKESTATIC,
                            "ru/givler/mbo/core/EntryPopulation", "tickingStarted", "(Z)Z", false));
                    changed = true;
                } else if (!scheduler && i.getOpcode() == INVOKEVIRTUAL) {
                    MethodInsnNode call = (MethodInsnNode)i;
                    if (!"net/minecraft/client/Minecraft".equals(call.owner) || !"()Z".equals(call.desc)
                            || !("isGamePaused".equals(call.name) || "func_147113_T".equals(call.name))) continue;
                    if ("net.superkat.wavify.client.ClientProxy".equals(target) && (method.access & ACC_STATIC) == 0) {
                        InsnList warm = new InsnList();
                        warm.add(new VarInsnNode(ALOAD, 0));
                        warm.add(new MethodInsnNode(INVOKESTATIC, CLIENT, "pauseWaves", "(ZLjava/lang/Object;)Z", false));
                        method.instructions.insert(i, warm);
                        method.maxStack++;
                    } else {
                        method.instructions.insert(i, new MethodInsnNode(INVOKESTATIC, CLIENT, "includeLocalPause", "(Z)Z", false));
                    }
                    changed = true;
                }
            }
        }
        if (!changed) return bytes;
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[MBO] Local pause hook " + target);
        return writer.toByteArray();
    }
}
