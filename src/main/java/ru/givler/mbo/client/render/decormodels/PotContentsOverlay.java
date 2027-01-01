package ru.givler.mbo.client.render.decormodels;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.block.model.BlockDecoratedPot.Vessel;

/** A camera-facing item and count, only for the vessel under the crosshair. */
public final class PotContentsOverlay {
    private java.lang.ref.WeakReference<Vessel> target = new java.lang.ref.WeakReference<>(null);
    private long started;

    @SubscribeEvent
    public void draw(RenderWorldLastEvent event) {
        Minecraft mc=Minecraft.getMinecraft();
        MovingObjectPosition hit=mc.objectMouseOver;
        TileEntity tile = !mc.gameSettings.hideGUI && mc.currentScreen == null && mc.theWorld != null
                && hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
                ? mc.theWorld.getTileEntity(hit.blockX,hit.blockY,hit.blockZ) : null;
        Vessel pot = tile instanceof Vessel ? (Vessel)tile : null;
        ItemStack item = pot == null ? null : pot.first();
        if (item == null) {
            target.clear();
            return;
        }
        long now = System.nanoTime();
        if (target.get() != pot) {
            target = new java.lang.ref.WeakReference<>(pot);
            started = now;
        }
        // Thaumcraft tagscale: +.031 - scale/10 on highlight, -.005 at frame end.
        // Evaluate the recurrence at 60 Hz so fast clients get the same rise time.
        double frames = (now - started) * 6e-8;
        float tagScale = .291F - .26F * (float)Math.pow(.9, frames);
        float scale = .022F * tagScale / .291F;
        String count=Integer.toString(pot.count());
        int width=mc.fontRenderer.getStringWidth(count);
        int x=-(18+width)/2;
        RenderManager camera=RenderManager.instance;
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
        try {
            GL11.glTranslated(hit.blockX+.5-RenderManager.renderPosX,
                    hit.blockY+.9+2*tagScale-RenderManager.renderPosY,hit.blockZ+.5-RenderManager.renderPosZ);
            GL11.glRotatef(-camera.playerViewY,0,1,0);
            GL11.glRotatef(camera.playerViewX,1,0,0);
            GL11.glScalef(-scale,-scale,scale);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            mc.getTextureManager().bindTexture(mc.getTextureManager().getResourceLocation(item.getItemSpriteNumber()));
            Tessellator t=Tessellator.instance;
            int passes=item.getItem().getRenderPasses(item.getItemDamage());
            for (int pass=0;pass<passes;pass++) {
                IIcon icon=item.getItem().getIcon(item,pass);
                if (icon==null) continue;
                int rgb=item.getItem().getColorFromItemStack(item,pass);
                GL11.glColor4f((rgb>>16&255)/255F,(rgb>>8&255)/255F,(rgb&255)/255F,1);
                t.startDrawingQuads();
                t.addVertexWithUV(x,-8,0,icon.getMinU(),icon.getMinV());
                t.addVertexWithUV(x,8,0,icon.getMinU(),icon.getMaxV());
                t.addVertexWithUV(x+16,8,0,icon.getMaxU(),icon.getMaxV());
                t.addVertexWithUV(x+16,-8,0,icon.getMaxU(),icon.getMinV());
                t.draw();
            }
            mc.fontRenderer.drawStringWithShadow(count,x+18,-4,0xffffff);
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }
}
