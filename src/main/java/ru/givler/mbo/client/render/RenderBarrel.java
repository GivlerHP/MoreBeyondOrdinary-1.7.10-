package ru.givler.mbo.client.render;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.block.BlockBarrel;
import ru.givler.mbo.tileentity.TileEntityBarrel;

import static net.minecraftforge.common.util.ForgeDirection.*;

public final class RenderBarrel extends TileEntitySpecialRenderer implements ISimpleBlockRenderingHandler {
  private final int renderId;

  public RenderBarrel(int renderId) { this.renderId = renderId; }
  @Override public int getRenderId() { return renderId; }
  @Override public boolean shouldRender3DInInventory(int id) { return true; }

  // Model axes after the blockstate rotations, indexed by piston facing.
  private static final ForgeDirection[] X = {EAST, EAST, EAST, WEST, NORTH, SOUTH};
  private static final ForgeDirection[] Y = {DOWN, UP, NORTH, SOUTH, WEST, EAST};
  private static final ForgeDirection[] Z = {NORTH, SOUTH, UP, UP, UP, UP};
  private static final ForgeDirection[] SIDES = {NORTH, EAST, SOUTH, WEST};

  private static final class Model {
    final Tessellator t = Tessellator.instance;
    final ForgeDirection right, up, south;
    final double x, y, z;
    final IIcon top, bottom, side, inside;
    final IBlockAccess world;
    final Block block;

    Model(BlockBarrel b, int facing, IBlockAccess world, double x, double y, double z, IIcon override) {
      this.world = world;
      this.block = b;
      this.x = x;
      this.y = y;
      this.z = z;
      right = X[facing];
      up = Y[facing];
      south = Z[facing];
      top = override != null ? override : b.getIcon(1, 1);
      bottom = override != null ? override : b.getIcon(0, 1);
      side = override != null ? override : b.getIcon(2, 1);
      inside = override != null ? override : b.insideIcon();
    }

    boolean visible(ForgeDirection face) {
      ForgeDirection axis = face == UP ? up : face == DOWN ? up.getOpposite()
          : face == EAST ? right : face == WEST ? right.getOpposite()
          : face == SOUTH ? south : south.getOpposite();
      if (world == null) {
        t.setNormal(axis.offsetX, axis.offsetY, axis.offsetZ);
        return true;
      }
      int a = (int)x + axis.offsetX, b = (int)y + axis.offsetY, c = (int)z + axis.offsetZ;
      if (!block.shouldSideBeRendered(world, a, b, c, axis.ordinal())) return false;
      t.setBrightness(block.getMixedBrightnessForBlock(world, a, b, c));
      float shade = axis == UP ? 1 : axis == DOWN ? .5F : axis.offsetX == 0 ? .8F : .6F;
      t.setColorOpaque_F(shade, shade, shade);
      return true;
    }

    void vertex(double a, double b, double c, double u, double v) {
      a = (a - 8) / 16;
      b = (b - 8) / 16;
      c = (c - 8) / 16;
      t.addVertexWithUV(x + .5 + a*right.offsetX + b*up.offsetX + c*south.offsetX,
          y + .5 + a*right.offsetY + b*up.offsetY + c*south.offsetY,
          z + .5 + a*right.offsetZ + b*up.offsetZ + c*south.offsetZ, u, v);
    }

    // Horizontal faces use texture-space X/Z bounds. The underside faces north.
    void cap(IIcon icon, boolean down, int h, int a, int b, int c, int d,
             int u0, int v0, int u1, int v1) {
      double u = icon.getInterpolatedU(u0), U = icon.getInterpolatedU(u1);
      double v = icon.getInterpolatedV(v0), V = icon.getInterpolatedV(v1);
      int near = down ? b : d, far = down ? d : b;
      vertex(a,h,near,u,V);
      vertex(c,h,near,U,V);
      vertex(c,h,far,U,v);
      vertex(a,h,far,u,v);
    }

    void wall(ForgeDirection f, IIcon icon, int depth, int radius, int low, int high,
              int u0, int v0, int u1, int v1) {
      int a = 8 + depth*f.offsetX, b = 8 + depth*f.offsetZ;
      int dx = radius*f.offsetZ, dz = -radius*f.offsetX;
      double u = icon.getInterpolatedU(u0), U = icon.getInterpolatedU(u1);
      double v = icon.getInterpolatedV(v0), V = icon.getInterpolatedV(v1);
      vertex(a-dx,low,b-dz,u,V);
      vertex(a+dx,low,b+dz,U,V);
      vertex(a+dx,high,b+dz,U,v);
      vertex(a-dx,high,b-dz,u,v);
    }

    void shell() {
      for (ForgeDirection f : SIDES)
        if (visible(f)) wall(f,side,8,8,0,16,0,0,16,16);
      if (visible(DOWN)) cap(bottom,true,0,0,0,16,16,0,0,16,16);
      if (!visible(UP)) return;
      cap(top,false,16,0,0,1,16,0,0,1,16);
      cap(top,false,16,15,0,16,16,15,0,16,16);
      cap(top,false,16,1,0,15,1,1,0,15,1);
      cap(top,false,16,1,15,15,16,1,15,15,16);
      cap(inside,false,13,1,1,15,15,2,4,14,16);
      for (ForgeDirection f : SIDES) {
        int inset = f.offsetX == 0 ? 1 : 0;
        wall(f,inside,-7,7,13,16,inset,0,16-inset,3);
      }
    }

    void lid() {
      visible(UP);
      cap(top,false,15,1,1,15,15,1,1,15,15);
      visible(DOWN);
      cap(bottom,true,14,1,1,15,15,1,1,15,15);
      for (ForgeDirection f : SIDES) {
        visible(f);
        wall(f,top,7,7,14,15,1,14,15,15);
      }
    }
  }

  @Override public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z,
      Block block, int id, RenderBlocks renderer) {
    int facing = world.getBlockMetadata(x,y,z) & 7;
    new Model((BlockBarrel)block, facing > 5 ? 1 : facing, world, x,y,z,
        renderer.hasOverrideBlockTexture() ? renderer.overrideBlockTexture : null).shell();
    return true;
  }

  @Override public void renderInventoryBlock(Block block, int meta, int id, RenderBlocks renderer) {
    Model m = new Model((BlockBarrel)block,1,null,-.5,-.5,-.5,null);
    m.t.startDrawingQuads();
    m.shell();
    m.lid();
    m.t.draw();
  }

  private static float smooth(float x) {
    x = Math.max(0, Math.min(1, x));
    return x*x*(3-2*x);
  }

  @Override public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partial) {
    if (!(tile.getBlockType() instanceof BlockBarrel)) return;
    int facing = tile.getBlockMetadata() & 7;
    if (facing > 5) facing = 1;
    ForgeDirection f = Y[facing];
    int a = tile.xCoord+f.offsetX, b = tile.yCoord+f.offsetY, c = tile.zCoord+f.offsetZ;
    if (!tile.getBlockType().shouldSideBeRendered(tile.getWorldObj(), a,b,c, facing)) return;
    float p = ((TileEntityBarrel)tile).lidProgress(partial);
    float lift = smooth(p / .4F), move = smooth((p - .4F) / .6F);
    bindTexture(TextureMap.locationBlocksTexture);
    GL11.glPushMatrix();
    try {
      GL11.glTranslated(x+.5,y+.5,z+.5);
      if (facing == 0) GL11.glRotatef(180,1,0,0);
      if (facing >= 2) {
        GL11.glRotatef(facing == 5 ? -90 : facing == 4 ? 90 : facing == 3 ? 180 : 0,0,1,0);
        GL11.glRotatef(-90,1,0,0);
      }
      // Clear the rim before turning. Both poses use the Excalibur model pivots.
      if (facing == 1) {
        GL11.glTranslatef(4*move/16,(2.5F*lift-.5F*move)/16,-4*move/16);
        GL11.glRotatef(45*move,0,1,0);
      } else {
        GL11.glTranslatef(move/16,(2.5F*lift+.5F*move+1)/16,0);
        GL11.glRotatef(-22.5F*move,0,0,1);
        GL11.glTranslatef(0,-1F/16,0);
      }
      Model m = new Model((BlockBarrel)tile.getBlockType(),1,null,-.5,-.5,-.5,null);
      m.t.startDrawingQuads();
      m.t.setBrightness(tile.getBlockType().getMixedBrightnessForBlock(tile.getWorldObj(), a,b,c));
      m.lid();
      m.t.draw();
    } finally {
      GL11.glPopMatrix();
    }
  }
}
