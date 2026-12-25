package ru.givler.mbo.client.render;

import ru.givler.mbo.block.BlockSuspiciousSediment;

import cpw.mods.fml.client.registry.ClientRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraftforge.common.util.ForgeDirection;
import org.lwjgl.opengl.GL11;

public final class RenderArchaeologyBrush extends TileEntitySpecialRenderer {
    public static void register() {
        RenderArchaeologyBrush renderer=new RenderArchaeologyBrush();
        ClientRegistry.bindTileEntitySpecialRenderer(BlockSuspiciousSediment.Find.class,renderer);
    }

    public void renderTileEntityAt(TileEntity tile,double x,double y,double z,float partial) {
        GL11.glPushMatrix();
        GL11.glTranslated(x+.5,y,z+.5);
        BlockSuspiciousSediment.Find find=(BlockSuspiciousSediment.Find)tile;
        if (find.progress>0 && find.loot!=null) {
            ForgeDirection f=ForgeDirection.getOrientation(find.face);
            double distance=.36+.021*find.progress;
            GL11.glTranslated(f.offsetX*distance,.5+f.offsetY*distance,f.offsetZ*distance);
            GL11.glRotatef(f.offsetX!=0?0:90,0,1,0);
            GL11.glScalef(.55F,.55F,.55F);
            EntityItem item=new EntityItem(tile.getWorldObj(),0,0,0,find.loot);
            item.hoverStart=0;
            RenderManager.instance.renderEntityWithPosYaw(item,0,-.15,0,0,0);
        }
        GL11.glPopMatrix();
    }

    // Called before the legacy hand swing and held-item transforms.
    public static void renderFirstPerson(Minecraft mc,ItemStack stack,float partial,float equip) {
        float lightX=OpenGlHelper.lastBrightnessX,lightY=OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            int light=mc.thePlayer.getBrightnessForRender(partial);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,light&65535,light>>>16);
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(org.lwjgl.opengl.GL12.GL_RESCALE_NORMAL);
            GL11.glColor4f(1,1,1,1);
            RenderHelper.enableStandardItemLighting();
            mc.getTextureManager().bindTexture(TextureMap.locationItemsTexture);

            float phase=1-(mc.thePlayer.getItemInUseCount()%10-partial+1)/10F;
            float angle=-15+75*(float)Math.cos(phase*2*Math.PI);
            GL11.glTranslatef(.56F,-.52F-.6F*equip,-.72F);
            GL11.glTranslatef(-.25F,.22F,.35F);
            GL11.glRotatef(-80,1,0,0);
            GL11.glRotatef(90,0,1,0);
            GL11.glRotatef(angle,1,0,0);

            // Generated item model, firstperson_righthand. Center the 1/16 thick sprite.
            GL11.glTranslatef(1.13F/16,3.2F/16,1.13F/16);
            GL11.glRotatef(-90,0,1,0);
            GL11.glRotatef(25,0,0,1);
            GL11.glScalef(.68F,.68F,.68F);
            // Legacy renderItemIn2D puts maxU at x=0. Face its reverse side
            // toward the player to keep the bristles at the positive X end.
            GL11.glRotatef(180,0,1,0);
            GL11.glTranslatef(-.5F,-.5F,.03125F);
            IIcon icon=stack.getIconIndex();
            ItemRenderer.renderItemIn2D(Tessellator.instance,icon.getMaxU(),icon.getMinV(),icon.getMinU(),icon.getMaxV(),
                    icon.getIconWidth(),icon.getIconHeight(),.0625F);
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,lightX,lightY);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
