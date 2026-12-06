package ru.givler.mbo.spectator;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderBlockOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;

/** Controls observer visibility without changing scoreboard teams. */
public final class SpectatorClientHandler {
    @SubscribeEvent
    public void beforeRender(RenderPlayerEvent.Pre event) {
        if (!SpectatorManager.isSpectator(event.entityPlayer)) return;
        if (event.entityPlayer == Minecraft.getMinecraft().thePlayer
                || !SpectatorManager.isSpectator(Minecraft.getMinecraft().thePlayer)) {
            event.setCanceled(true);
        } else {
            // The vanilla renderer skips invisible models. Reveal only for this render pass.
            event.entityPlayer.setInvisible(false);
        }
    }

    @SubscribeEvent
    public void afterRender(RenderPlayerEvent.Post event) {
        if (SpectatorManager.isSpectator(event.entityPlayer)) event.entityPlayer.setInvisible(true);
    }

    @SubscribeEvent
    public void onBlockOverlay(RenderBlockOverlayEvent event) {
        if (event.overlayType == RenderBlockOverlayEvent.OverlayType.BLOCK
                && SpectatorManager.isSpectator(event.player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onHud(RenderGameOverlayEvent.Pre event) {
        if (!SpectatorManager.isSpectator(Minecraft.getMinecraft().thePlayer)) return;
        switch (event.type) {
            case HEALTH:
            case ARMOR:
            case FOOD:
            case AIR:
            case HEALTHMOUNT:
            case EXPERIENCE:
            case JUMPBAR:
                event.setCanceled(true);
                break;
            default:
                break;
        }
    }

    public static boolean useCreativeHud(boolean creative) {
        return creative || SpectatorManager.isSpectator(Minecraft.getMinecraft().thePlayer);
    }

    public static void applyState(UUID id, boolean active) {
        Minecraft client = Minecraft.getMinecraft();
        EntityPlayer player = client.theWorld == null ? null : client.theWorld.func_152378_a(id);
        boolean wasSpectator = SpectatorManager.isSpectator(player);
        SpectatorManager.setClientState(id, active);
        if (player == null) return;
        if (active) {
            SpectatorManager.apply(player);
        } else if (wasSpectator) {
            player.noClip = false;
        }
    }
}
