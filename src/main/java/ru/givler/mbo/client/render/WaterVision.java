package ru.givler.mbo.client.render;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import ru.givler.mbo.spectator.SpectatorManager;

/** Adapt the player's eyes once per tick. F5 fog itself follows the clipped camera. */
public final class WaterVision {
    public static final WaterVision INSTANCE=new WaterVision();
    private EntityPlayer viewer;
    private World world;
    private int previous, ticks;

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase!=TickEvent.Phase.END) return;
        Minecraft mc=Minecraft.getMinecraft();
        if (viewer!=mc.thePlayer || world!=mc.theWorld) {
            viewer=mc.thePlayer;
            world=mc.theWorld;
            previous=ticks=0;
        }
        if (viewer==null || world==null || mc.isGamePaused()) return;
        previous=ticks;
        ticks=viewer.isEntityAlive() ? advance(ticks,viewer.isInsideOfMaterial(Material.water),
                SpectatorManager.isSpectator(viewer)) : 0;
    }

    public static int advance(int ticks,boolean immersed,boolean spectator) {
        return immersed ? Math.min(600,ticks+(spectator ? 10 : 1)) : Math.max(0,ticks-10);
    }

    public static float distance(float ticks,int chunks) {
        float first=Math.min(1,ticks/100F);
        float rest=Math.max(0,Math.min(1,(ticks-100)/500F));
        float range=96F*Math.max(.25F,.6F*first+.4F*rest);
        return Math.min(range,Math.max(16F,chunks*16F-8F));
    }

    float range(float partialTicks,int chunks) {
        return distance(previous+(ticks-previous)*partialTicks,chunks);
    }
}
