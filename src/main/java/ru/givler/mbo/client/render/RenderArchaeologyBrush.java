package ru.givler.mbo.client.render;

import ru.givler.mbo.block.BlockSuspiciousSediment;

import cpw.mods.fml.client.registry.ClientRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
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

    @Override
    public void renderTileEntityAt(TileEntity tile,double x,double y,double z,float partial) {
        BlockSuspiciousSediment.Find find=(BlockSuspiciousSediment.Find)tile;
        ItemStack stack=find.visibleLoot();
        if (stack==null) return;
        float progress=find.visibleProgress(partial);
        if (progress<=0) return;
        ForgeDirection face=ForgeDirection.getOrientation(find.face);
        if (face==ForgeDirection.UNKNOWN) return;

        // The sediment is opaque. Light the exposed part from the brushed side.
        int light=tile.getWorldObj().getLightBrightnessForSkyBlocks(tile.xCoord+face.offsetX,
                tile.yCoord+face.offsetY,tile.zCoord+face.offsetZ,0);
        float lightX=OpenGlHelper.lastBrightnessX,lightY=OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        try {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,light&65535,light>>>16);
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(org.lwjgl.opengl.GL12.GL_RESCALE_NORMAL);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(true);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER,.1F);
            GL11.glTranslated(x+.5,y+.5,z+.5);
            positionFind(face,progress);
            Minecraft.getMinecraft().getTextureManager().bindTexture(stack.getItemSpriteNumber()==1
                    ? TextureMap.locationItemsTexture : TextureMap.locationBlocksTexture);
            int passes=stack.getItem().requiresMultipleRenderPasses()
                    ? stack.getItem().getRenderPasses(stack.getItemDamage()) : 1;
            for (int pass=0;pass<passes;pass++) {
                IIcon icon=stack.getItem().getIcon(stack,pass);
                if (icon==null) continue;
                int color=stack.getItem().getColorFromItemStack(stack,pass);
                GL11.glColor4f((color>>16&255)/255F,(color>>8&255)/255F,(color&255)/255F,1);
                ItemRenderer.renderItemIn2D(Tessellator.instance,icon.getMaxU(),icon.getMinV(),
                        icon.getMinU(),icon.getMaxV(),icon.getIconWidth(),icon.getIconHeight(),.0625F);
            }
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,lightX,lightY);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    static void positionFind(ForgeDirection face,float progress) {
        // Rotate local +Z onto the selected face. The tilted sprite intersects the
        // sediment, so depth testing reveals it progressively even when viewed head-on.
        if (face.offsetY!=0) GL11.glRotatef(-90F*face.offsetY,1,0,0);
        else GL11.glRotatef(face==ForgeDirection.NORTH ? 180F : 90F*face.offsetX,0,1,0);
        GL11.glTranslated(0,0,.245+.455*Math.sqrt(progress/10D));
        GL11.glRotatef(42,1,0,0);
        GL11.glScalef(.55F,.55F,.55F);
        GL11.glTranslatef(-.5F,-.5F,.03125F);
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
