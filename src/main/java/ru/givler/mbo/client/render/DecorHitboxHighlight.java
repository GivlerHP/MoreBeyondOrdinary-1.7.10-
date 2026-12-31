package ru.givler.mbo.client.render;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.block.BlockDecorModel;
import ru.givler.mbo.block.fauna.BlockClutch;
import ru.givler.mbo.block.model.BlockModelCollision;
import ru.givler.mbo.tileentity.TileEntityModelCollision;

/**
 * Outlines decor by its model hitboxes. 1.7.10 can only outline one box per block, which for
 * shaped decor was the whole envelope. Draws every box of the model, across all its cells,
 * whichever cell the player is looking at.
 */
public final class DecorHitboxHighlight {
    public static final DecorHitboxHighlight INSTANCE = new DecorHitboxHighlight();

    private DecorHitboxHighlight() {}

    @SubscribeEvent
    public void highlight(DrawBlockHighlightEvent event) {
        MovingObjectPosition hit = event.target;
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        EntityPlayer player = event.player;
        World world = player.worldObj;
        Block block = world.getBlock(hit.blockX, hit.blockY, hit.blockZ);
        int ox = hit.blockX, oy = hit.blockY, oz = hit.blockZ;
        BlockDecorModel owner = null;
        if (block instanceof BlockDecorModel) {
            owner = (BlockDecorModel) block;
            oy = owner.modelBaseY(oy,world.getBlockMetadata(ox,oy,oz));
        }
        else if (block instanceof BlockModelCollision) {
            TileEntity tile = world.getTileEntity(ox, oy, oz);
            if (tile instanceof TileEntityModelCollision) {
                TileEntityModelCollision part = (TileEntityModelCollision) tile;
                owner = part.getOwnerBlock();
                ox = part.getOwnerX(); oy = part.getOwnerY(); oz = part.getOwnerZ();
            }
        }
        float[] outline;
        if (block instanceof BlockClutch) {
            outline = ((BlockClutch)block).outline(world.getBlockMetadata(ox,oy,oz));
            if (outline == null) return;
        } else {
            if (owner == null || !(owner.hasModelParts() || owner.hasMultipartCollisionBoxes())
                    || world.getBlock(ox, oy, oz) != owner) return;
            outline = owner.getModelOutline(world,ox,oy,oz,event.partialTicks);
        }

        final double px = player.lastTickPosX + (player.posX - player.lastTickPosX) * event.partialTicks;
        final double py = player.lastTickPosY + (player.posY - player.lastTickPosY) * event.partialTicks;
        final double pz = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * event.partialTicks;
        final int bx = ox, by = oy, bz = oz;
        final World w = world;
        final BlockDecorModel model = owner;

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(0F, 0F, 0F, 0.4F);
        GL11.glLineWidth(2F);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDepthMask(false);
        final double grow = 0.002;
        if (outline != null) {
            net.minecraft.client.renderer.Tessellator t = net.minecraft.client.renderer.Tessellator.instance;
            t.startDrawing(GL11.GL_LINES);
            t.setTranslation(bx - px, by - py + (model == null ? 0 : model.outlineLift()), bz - pz);
            for (int i = 0; i < outline.length; i += 3) t.addVertex(outline[i], outline[i + 1], outline[i + 2]);
            t.draw();
            t.setTranslation(0, 0, 0);
        } else if (model != null) model.forEachShapeCell(w.getBlockMetadata(bx, by, bz), new BlockDecorModel.ShapeCellVisitor() {
            @Override public void visit(int dx, int dy, int dz, float[][] boxes) {
                int cx = bx + dx, cy = by + dy, cz = bz + dz;
                for (float[] b : boxes) {
                    if (!model.includesModelCollisionBox(w, bx, by, bz, b)) continue;
                    RenderGlobal.drawOutlinedBoundingBox(AxisAlignedBB.getBoundingBox(
                        cx + b[0] - grow - px, cy + b[1] - grow - py, cz + b[2] - grow - pz,
                        cx + b[3] + grow - px, cy + b[4] + grow - py, cz + b[5] + grow - pz), -1);
                }
            }
        });
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_BLEND);
        event.setCanceled(true);
    }
}
