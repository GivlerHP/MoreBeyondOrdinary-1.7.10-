package ru.givler.mbo.client.render.monster;

import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.entity.monster.EntityDrownedSpear;

public final class RenderDrownedSpear extends Render {
    protected ResourceLocation getEntityTexture(Entity e) { return TextureMap.locationItemsTexture; }

    public void doRender(Entity e,double x,double y,double z,float yaw,float partial) {
        ItemStack stack=((EntityDrownedSpear)e).weapon();
        if (stack==null) return;
        // Packet yaw wraps at 180 degrees. Use the actual flight vector instead.
        if (e.motionX==0 && e.motionY==0 && e.motionZ==0) return;
        bindEntityTexture(e);
        GL11.glPushMatrix();
        GL11.glTranslated(x,y,z);
        GL11.glRotatef(heading(e.motionX,e.motionZ),0,1,0);
        GL11.glRotatef(elevation(e.motionX,e.motionY,e.motionZ),0,0,1);
        drawShaft(stack);
        GL11.glPopMatrix();
    }

    static float heading(double x,double z) {
        return (float)Math.toDegrees(Math.atan2(-z,x));
    }

    static float elevation(double x,double y,double z) {
        return (float)Math.toDegrees(Math.atan2(y,Math.hypot(x,z)));
    }

    // Both renderers use the same grip and orientation. MF2's point is at the
    // upper right of the sprite, so the unmirrored diagonal becomes local +X.
    static void drawShaft(ItemStack stack) {
        GL11.glRotatef(-45F,0,0,1);
        GL11.glScalef(1.85F,1.85F,1);
        GL11.glTranslatef(-.5F,-.5F,.03125F);
        for(int i=0;i<stack.getItem().getRenderPasses(stack.getItemDamage());i++) {
            IIcon icon=stack.getItem().getIcon(stack,i);
            if(icon==null) continue;
            int rgb=stack.getItem().getColorFromItemStack(stack,i);
            GL11.glColor3ub((byte)(rgb>>16),(byte)(rgb>>8),(byte)rgb);
            ItemRenderer.renderItemIn2D(Tessellator.instance,icon.getMinU(),icon.getMinV(),
                    icon.getMaxU(),icon.getMaxV(),icon.getIconWidth(),icon.getIconHeight(),.0625F);
        }
        GL11.glColor4f(1,1,1,1);
    }
}
