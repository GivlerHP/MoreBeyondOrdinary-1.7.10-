package ru.givler.mbo.client.render.light;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.client.registry.RenderingRegistry;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.block.Lantern;

/** Shared floor, hanging, inventory and hand geometry. All UVs use 16-pixel atlas frames. */
public final class LanternRenderer implements ISimpleBlockRenderingHandler {
    private enum Pass { ITEM, FRAME, GLOW }

    static final float GRIP = 11.5F/16;
    private static final float DIAGONAL = .70710678F;
    private static final int FULL = 0xF000F0;

    public static void register() {
        Lantern.renderId = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(new LanternRenderer());
    }

    @Override public int getRenderId() { return Lantern.renderId; }
    @Override public boolean shouldRender3DInInventory(int id) { return true; }

    @Override public boolean renderWorldBlock(IBlockAccess world,int x,int y,int z,Block block,int id,RenderBlocks rb) {
        boolean hanging=(world.getBlockMetadata(x,y,z)&1)!=0;
        IIcon icon=rb.hasOverrideBlockTexture() ? rb.overrideBlockTexture : block.getIcon(0,0);
        // Chunk workers already own the tessellator. Never change GL state here.
        emit(Tessellator.instance,x+.5,y,z+.5,hanging,icon,block.getMixedBrightnessForBlock(world,x,y,z));
        return true;
    }

    @Override public void renderInventoryBlock(Block block,int meta,int id,RenderBlocks renderer) {
        GL11.glPushMatrix();
        try {
            GL11.glScalef(1.25F,1.25F,1.25F);
            GL11.glTranslatef(0,-.375F,0);
            draw(block.getIcon(0,0));
        } finally { GL11.glPopMatrix(); }
    }

    static void held(Lantern lantern) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        draw(lantern.getIcon(0,0));
    }

    private static void draw(IIcon icon) {
        Tessellator t=Tessellator.instance;
        t.startDrawingQuads();
        frame(t,0,0,0,false,icon,Pass.ITEM);
        t.draw();
        t.startDrawingQuads();
        panes(t,0,0,0,icon,Pass.ITEM);
        t.draw();
    }

    static void emit(Tessellator t,double x,double y,double z,boolean hanging,IIcon icon,int light) {
        if (hanging) y+=1D/16;
        t.setBrightness(light);
        frame(t,x,y,z,hanging,icon,Pass.FRAME);
        panes(t,x,y,z,icon,Pass.GLOW);
        t.setBrightness(light);
    }

    // One sprite per lantern. The four glowing panes use the 4x5 area at (1,3).
    private static void frame(Tessellator t,double x,double y,double z,boolean hanging,IIcon icon,Pass pass) {
        band(t,x,y,z,icon,3.5F,0,2,0,7,pass);
        band(t,x,y,z,icon,3.5F,7,9,0,7,pass);
        band(t,x,y,z,icon,2,9,10,1,5,pass);
        for (int i=0;i<4;i++) {
            int nx=i==1 ? 1 : i==3 ? -1 : 0;
            int nz=i==0 ? 1 : i==2 ? -1 : 0;
            side(t,x,y,z,icon,nx,nz,3,-3,-2,2,7,0,3,1,8,pass);
            side(t,x,y,z,icon,nx,nz,3,2,3,2,7,5,3,6,8,pass);
        }
        // The two crossed, double-sided links meet at the carrying point.
        for (int sign=-1;sign<=1;sign+=2) {
            side(t,x,y,z,icon,sign*DIAGONAL,sign*DIAGONAL,0,-1.5F,1.5F,10,hanging?14:12,
                    11,1,14,hanging?5:3,pass);
            side(t,x,y,z,icon,-sign*DIAGONAL,sign*DIAGONAL,0,-1.5F,1.5F,hanging?9:10,hanging?15:12,
                    11,hanging?6:10,14,12,pass);
        }
    }

    private static void panes(Tessellator t,double x,double y,double z,IIcon icon,Pass pass) {
        t.setBrightness(FULL);
        for (int i=0;i<4;i++) {
            int nx=i==1 ? 1 : i==3 ? -1 : 0;
            int nz=i==0 ? 1 : i==2 ? -1 : 0;
            side(t,x,y,z,icon,nx,nz,3,-2,2,2,7,1,3,5,8,pass);
        }
    }

    private static void band(Tessellator t,double x,double y,double z,IIcon icon,float r,int low,int high,
                             int u0,int u1,Pass pass) {
        side(t,x,y,z,icon,0,1,r,-r,r,low,high,u0,0,u1,high-low,pass);
        side(t,x,y,z,icon,1,0,r,-r,r,low,high,u0,0,u1,high-low,pass);
        side(t,x,y,z,icon,0,-1,r,-r,r,low,high,u0,0,u1,high-low,pass);
        side(t,x,y,z,icon,-1,0,r,-r,r,low,high,u0,0,u1,high-low,pass);
        float radius=r/16;
        double a=icon.getInterpolatedU(u0+.01), b=icon.getInterpolatedU(u1-.01);
        double c=icon.getInterpolatedV(9+u0+.01), d=icon.getInterpolatedV(9+u1-.01);
        for (int sign=-1;sign<=1;sign+=2) {
            double h=y+(sign>0?high:low)/16D;
            if (pass==Pass.ITEM) t.setNormal(0,sign,0);
            else t.setColorOpaque_F(sign>0?1:.6F,sign>0?1:.6F,sign>0?1:.6F);
            t.addVertexWithUV(x-radius,h,z+sign*radius,a,d);
            t.addVertexWithUV(x+radius,h,z+sign*radius,b,d);
            t.addVertexWithUV(x+radius,h,z-sign*radius,b,c);
            t.addVertexWithUV(x-radius,h,z-sign*radius,a,c);
        }
    }

    private static void side(Tessellator t,double x,double y,double z,IIcon icon,float nx,float nz,float depth,
                             float left,float right,int low,int high,int u0,int v0,int u1,int v1,Pass pass) {
        double ax=x+(nx*depth+nz*left)/16, az=z+(nz*depth-nx*left)/16;
        double bx=x+(nx*depth+nz*right)/16, bz=z+(nz*depth-nx*right)/16;
        double bottom=y+low/16D, top=y+high/16D;
        double u=icon.getInterpolatedU(u0+.01), U=icon.getInterpolatedU(u1-.01);
        double v=icon.getInterpolatedV(v0+.01), V=icon.getInterpolatedV(v1-.01);
        if (pass==Pass.ITEM) t.setNormal(nx,0,nz);
        else {
            float shade=pass==Pass.GLOW ? 1F : nx==0 ? .85F : .7F;
            t.setColorOpaque_F(shade,shade,shade);
        }
        t.addVertexWithUV(ax,bottom,az,u,V);
        t.addVertexWithUV(bx,bottom,bz,U,V);
        t.addVertexWithUV(bx,top,bz,U,v);
        t.addVertexWithUV(ax,top,az,u,v);
    }
}
