package ru.givler.mbo.client.render.fauna;
import ru.givler.mbo.block.fauna.BlockSeaPickle;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import org.lwjgl.opengl.GL11;


public final class RenderSeaPickle implements cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler {
    // Centre X, centre Z and body height in model pixels.
    private static final int[][][] POS={
        {{8,8,6}},
        {{5,5,6},{10,10,4}},
        {{8,11,6},{4,4,4},{10,6,6}},
        {{4,4,6},{11,12,4},{11,4,6},{4,10,7}}
    };
    public int getRenderId() { return BlockSeaPickle.renderId; }
    public boolean shouldRender3DInInventory(int id) { return true; }
    public void renderInventoryBlock(net.minecraft.block.Block b,int meta,int id,net.minecraft.client.renderer.RenderBlocks renderer) {
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        try {
            // The model already shades each face. Centre one live pickle without the water pass.
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glScalef(1.7F,1.7F,1.7F);
            GL11.glTranslatef(-.5F,-.27F,-.5F);
            Tessellator t=Tessellator.instance;
            t.startDrawingQuads();
            drawModel(t,b.getIcon(1,0),0,0,0,0,true);
            t.draw();
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }
    public boolean renderWorldBlock(net.minecraft.world.IBlockAccess w,int x,int y,int z,net.minecraft.block.Block b,
                                    int id,net.minecraft.client.renderer.RenderBlocks renderer) {
        BlockSeaPickle block=(BlockSeaPickle)b;
        if (block.waterPass()) return renderer.renderBlockLiquid(net.minecraft.init.Blocks.water,x,y,z);
        IIcon icon=renderer.hasOverrideBlockTexture() ? renderer.overrideBlockTexture : b.getIcon(1,0);
        Tessellator t=Tessellator.instance;
        t.setBrightness(b.getMixedBrightnessForBlock(w,x,y,z));
        drawModel(t,icon,x,y,z,w.getBlockMetadata(x,y,z),block.wet);
        return true;
    }

    private static void drawModel(Tessellator t,IIcon icon,int x,int y,int z,int meta,boolean wet) {
        for (int[] pos:POS[meta&3]) {
            double cx=x+pos[0]/16D, cz=z+pos[1]/16D;
            double l=cx-.125, r=cx+.125, n=cz-.125, s=cz+.125;
            double h=y+pos[2]/16D;
            t.setColorOpaque_F(.8F,.8F,.8F);
            side(t,icon,r,n,l,n,y,h,4,8,5,5+pos[2]);
            side(t,icon,l,s,r,s,y,h,0,4,5,5+pos[2]);
            t.setColorOpaque_F(.6F,.6F,.6F);
            side(t,icon,l,n,l,s,y,h,8,12,5,5+pos[2]);
            side(t,icon,r,s,r,n,y,h,12,16,5,5+pos[2]);
            t.setColorOpaque_F(.5F,.5F,.5F);
            cap(t,icon,l,r,s,n,y,8);
            t.setColorOpaque_F(1,1,1);
            cap(t,icon,l,r,n,s,h,4);
            cap(t,icon,l,r,n,s,h-.05/16,8);
            if (wet) {
                double a=.5/16, low=h-.8/16, high=h+2.7/16;
                side(t,icon,cx+a,cz-a,cx-a,cz+a,low,high,1,3,0,5);
                side(t,icon,cx-a,cz+a,cx+a,cz-a,low,high,3,1,0,5);
                side(t,icon,cx-a,cz-a,cx+a,cz+a,low,high,13,15,0,5);
                side(t,icon,cx+a,cz+a,cx-a,cz-a,low,high,15,13,0,5);
            }
        }
    }

    private static void side(Tessellator t,IIcon icon,double x,double z,double x2,double z2,
                             double y,double top,int u,int u2,int v,int v2) {
        vertex(t,icon,x,top,z,u,v);
        vertex(t,icon,x,y,z,u,v2);
        vertex(t,icon,x2,y,z2,u2,v2);
        vertex(t,icon,x2,top,z2,u2,v);
    }

    private static void cap(Tessellator t,IIcon icon,double l,double r,double n,double s,double y,int u) {
        vertex(t,icon,l,y,n,u,1);
        vertex(t,icon,l,y,s,u,5);
        vertex(t,icon,r,y,s,u+4,5);
        vertex(t,icon,r,y,n,u+4,1);
    }

    private static void vertex(Tessellator t,IIcon icon,double x,double y,double z,int u,int v) {
        t.addVertexWithUV(x,y,z,icon.getInterpolatedU(u),icon.getInterpolatedV(v));
    }
}
