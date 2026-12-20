package ru.givler.mbo.cutscene;

import java.lang.reflect.Field;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.client.event.GuiOpenEvent;
import ru.givler.mbo.client.gui.GuiCutscene;

final class RpgIntroSmoke {
    // Standalone JavaExec runs without Forge's event transformer.
    private static final class Opening extends GuiOpenEvent {
        Opening(GuiScreen screen) { super(screen); }
        @Override public boolean isCancelable() {
            return GuiOpenEvent.class.isAnnotationPresent(cpw.mods.fml.common.eventhandler.Cancelable.class);
        }
    }
    static void run() throws Exception {
        Field field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        sun.misc.Unsafe unsafe = (sun.misc.Unsafe)field.get(null);
        GuiCutscene.Controller controller = new GuiCutscene.Controller();
        Field pending = GuiCutscene.Controller.class.getDeclaredField("pending");
        pending.setAccessible(true);
        pending.set(controller, unsafe.allocateInstance(GuiCutscene.class));
        Class<?> type = Class.forName("by.jackraidenph.rpgsystem.gui.CharacterGUI");
        GuiScreen form = (GuiScreen)unsafe.allocateInstance(type);
        GuiOpenEvent event = new Opening(form);
        controller.opening(event);
        if (!event.isCanceled()) throw new AssertionError("Character creation interrupted pending intro");
        Field profile = type.getDeclaredField("profile");
        profile.setAccessible(true);
        profile.set(form, unsafe.allocateInstance(profile.getType()));
        event = new Opening(form);
        controller.opening(event);
        if (event.isCanceled()) throw new AssertionError("Profile view was suppressed");
        System.out.println("PASS RPGSystem character creation deferred, profile view unaffected");
    }
}
