package ru.givler.mbo.client.render;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.block.BlockWallCladding;
import ru.givler.mbo.client.texture.ConnectedTextureHooks;

public final class RenderWallCladding implements ISimpleBlockRenderingHandler {
    private static final float[] SHADE = {.5F, 1F, .8F, .8F, .6F, .6F};

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block,
                                    int modelId, RenderBlocks renderer) {
        BlockWallCladding cladding = (BlockWallCladding) block;
        IBlockAccess materials = new GroundMaterialAccess(world);
        int mask = BlockWallCladding.shapeMask(world, x, y, z);
        int brightness = block.getMixedBrightnessForBlock(world, x, y, z);
        Tessellator tess = Tessellator.instance;
        for (int side = 0; side < 6; side++) {
            ForgeDirection direction = ForgeDirection.getOrientation(side);
            int nx = x + direction.offsetX, ny = y + direction.offsetY, nz = z + direction.offsetZ;
            Block neighbor = world.getBlock(nx, ny, nz);
            int neighborMask = neighbor instanceof BlockWallCladding
                    ? BlockWallCladding.shapeMask(world, nx, ny, nz) : 0;
            boolean opaque = neighbor.isOpaqueCube();
            int externalBrightness = block.getMixedBrightnessForBlock(world, nx, ny, nz);
            IIcon base = block.getIcon(side, 0);
            IIcon icon = ConnectedTextureHooks.resolve(base, cladding, world, x, y, z, side);
            if (icon == base) icon = ConnectedTextureHooks.resolve(base, cladding.source, materials, x, y, z, side);
            for (int remaining = mask; remaining != 0; remaining &= remaining - 1) {
                int cell = Integer.numberOfTrailingZeros(remaining);
                int adjacent = BlockWallCladding.adjacentCell(cell, side);
                if (adjacent >= 0 && (mask & 1 << adjacent) != 0) continue;
                if (adjacent < 0 && (opaque || (neighborMask & 1 << oppositeCell(cell, side)) != 0)) continue;
                AxisAlignedBB box = BlockWallCladding.cellBounds(cell, 0, 0, 0);
                renderer.setRenderBounds(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
                tess.setBrightness(adjacent < 0 ? externalBrightness : brightness);
                tess.setColorOpaque_F(SHADE[side], SHADE[side], SHADE[side]);
                RenderVerticalSlab.face(renderer, block, x, y, z, side, icon);
            }
        }
        renderer.setRenderBounds(0, 0, 0, 1, 1, 1);
        return true;
    }

    private static int oppositeCell(int cell, int side) {
        switch (side) {
            case 2: return cell + 6;
            case 3: return cell - 6;
            case 4: return cell + 2;
            case 5: return cell - 2;
            default: return cell;
        }
    }

    @Override
    public void renderInventoryBlock(Block block, int meta, int modelId, RenderBlocks renderer) {
        Tessellator tess = Tessellator.instance;
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(-.5F, -.5F, (float) -BlockWallCladding.THICKNESS / 2);
            renderer.setRenderBounds(0, 0, 0, 1, 1, BlockWallCladding.THICKNESS);
            for (int side = 0; side < 6; side++) {
                ForgeDirection direction = ForgeDirection.getOrientation(side);
                tess.startDrawingQuads();
                tess.setNormal(direction.offsetX, direction.offsetY, direction.offsetZ);
                RenderVerticalSlab.face(renderer, block, 0, 0, 0, side, block.getIcon(side, 0));
                tess.draw();
            }
        } finally {
            renderer.setRenderBounds(0, 0, 0, 1, 1, 1);
            GL11.glPopMatrix();
        }
    }

    @Override public boolean shouldRender3DInInventory(int modelId) { return true; }
    @Override public int getRenderId() { return BlockWallCladding.renderId; }
}
