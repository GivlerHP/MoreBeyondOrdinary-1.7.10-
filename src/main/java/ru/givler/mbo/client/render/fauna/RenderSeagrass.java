package ru.givler.mbo.client.render.fauna;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.init.Blocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraftforge.common.util.ForgeDirection;
import ru.givler.mbo.block.fauna.BlockCoralPlant;
import net.minecraft.world.IBlockAccess;

public final class RenderSeagrass implements ISimpleBlockRenderingHandler {
  private final int id;

  public RenderSeagrass(int id) {
    this.id = id;
  }

  public int getRenderId() {
    return id;
  }

  public boolean shouldRender3DInInventory(int modelId) {
    return false;
  }

  public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {}

  public boolean renderWorldBlock(
      IBlockAccess world, int x, int y, int z, Block block, int modelId, RenderBlocks renderer) {
    renderer.renderBlockLiquid(Blocks.water, x, y, z);
    if (!(block instanceof BlockCoralPlant) || !((BlockCoralPlant)block).fan)
      return renderer.renderCrossedSquares(block, x, y, z);
    Tessellator t=Tessellator.instance;
    t.setBrightness(block.getMixedBrightnessForBlock(world,x,y,z));
    t.setColorOpaque_F(1,1,1);
    IIcon icon=renderer.hasOverrideBlockTexture() ? renderer.overrideBlockTexture : block.getIcon(1,0);
    int face=world.getBlockMetadata(x,y,z);
    if (face>=2 && face<=5) {
      // Two planes hinge two pixels in from the support, rescaled to a full block.
      for (int sign=-1;sign<=1;sign+=2) {
        double slope=sign*Math.tan(Math.PI/8);
        sheet(t,icon,x,z,face,-.5,y+.5-.125*slope,.5,y+.5+.875*slope);
      }
    } else {
      for(int dir=2;dir<=5;dir++)
        sheet(t,icon,x,z,dir,0,y,Math.cos(Math.PI/8),y+Math.sin(Math.PI/8));
    }
    return true;
  }

  private static void sheet(Tessellator t,IIcon icon,int x,int z,int face,
                            double base,double bottom,double end,double top) {
    ForgeDirection d=ForgeDirection.getOrientation(face);
    double u=d.offsetX,v=d.offsetZ;
    double ax=x+.5+base*u,az=z+.5+base*v,bx=x+.5+end*u,bz=z+.5+end*v;
    for(int side=-1;side<=1;side+=2) {
      double dx=v*side*.5,dz=-u*side*.5;
      float left=side==1 ? icon.getMinU() : icon.getMaxU();
      float right=side==1 ? icon.getMaxU() : icon.getMinU();
      t.addVertexWithUV(ax-dx,bottom,az-dz,left,icon.getMaxV());
      t.addVertexWithUV(ax+dx,bottom,az+dz,right,icon.getMaxV());
      t.addVertexWithUV(bx+dx,top,bz+dz,right,icon.getMinV());
      t.addVertexWithUV(bx-dx,top,bz-dz,left,icon.getMinV());
    }
  }
}
