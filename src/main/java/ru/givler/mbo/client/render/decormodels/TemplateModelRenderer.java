package ru.givler.mbo.client.render.decormodels;

import ru.givler.mbo.tileentity.ModelTileBase;
import ru.givler.mbo.client.model.decormodels.DecorBlockModel;
import ru.givler.mbo.client.model.decormodels.DecorItemModel;
import net.minecraft.util.EnumFacing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.block.BlockDecorModel;
import ru.givler.mbo.block.model.BlockConnectedRope;
import ru.givler.mbo.block.model.RopeConnections;
import net.geckominecraft.client.renderer.GlStateManager;

public class TemplateModelRenderer extends GeoAnimatedBlockRenderer<ModelTileBase> {
    public TemplateModelRenderer() {
        super(new DecorBlockModel(), new DecorItemModel());
        software.bernie.geckolib3.core.controller.AnimationController.addModelFetcher((software.bernie.geckolib3.core.controller.AnimationController.ModelFetcher<ModelTileBase>)(animatable ->
            animatable instanceof ModelTileBase ? (DecorBlockModel)getGeoModelProvider() : null));
    }

    @Override
    public void renderEarly(software.bernie.geckolib3.geo.render.built.GeoModel model, ModelTileBase tile,
                            float partial, float red, float green, float blue, float alpha) {
        // Each cage panel has two opposing, coplanar UV faces. Gecko disables
        // culling before this hook, which otherwise draws both at the same depth.
        if ("instruments_of_torture/iron_cage".equals(tile.getModelName())) GlStateManager.enableCull();
    }

    @Override
    public void renderTileEntityAt(net.minecraft.tileentity.TileEntity tile, double x, double y, double z, float tick) {
        // Older saves used ModelTileBase for this registry ID. Draw those through the new flat renderer too.
        if (tile.getWorldObj() != null && tile.getBlockType() instanceof ru.givler.mbo.block.BlockMirror) {
            net.minecraft.client.Minecraft.getMinecraft().getTextureManager().bindTexture(
                new net.minecraft.util.ResourceLocation("mbo", "textures/models/decor/mirror.png"));
            ru.givler.mbo.client.render.RenderWallMirror.renderPanel(x, y, z, tile.getBlockMetadata() & 3);
            ru.givler.mbo.client.render.MirrorRenderer.INSTANCE.renderMirror(tile, x, y, z, tick);
            return;
        }
        super.renderTileEntityAt(tile, x, y, z, tick);
    }

    @Override
    protected void renderContents(ModelTileBase tile,float partial) {
        if (!(tile.getBlockType() instanceof BlockDecorModel)) return;
        BlockDecorModel.ItemDisplay display=((BlockDecorModel)tile.getBlockType()).getItemDisplay();
        if (display!=null) display.place(tile,partial,this::drawSprite);
    }

    private void drawSprite(ItemStack stack,float x,float y,float z,float tilt,float size,float reveal) {
        if (stack==null || stack.stackSize<=0 || size<=0 || reveal<=0) return;
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_CURRENT_BIT | GL11.GL_ENABLE_BIT | GL11.GL_TEXTURE_BIT);
        try {
            // The Gecko transform already includes rotation, lighting and the model's Y offset.
            GL11.glRotatef(180,0,1,0);
            GL11.glTranslatef(x,y,z);
            GL11.glScalef(size,size*reveal,size);
            GL11.glRotatef(tilt,1,0,0);
            GL11.glTranslatef(-.5F,-.5F,.045F);
            GL11.glEnable(GL11.GL_NORMALIZE);
            bindTexture(Minecraft.getMinecraft().getTextureManager().getResourceLocation(stack.getItemSpriteNumber()));
            int passes=stack.getItem().getRenderPasses(stack.getItemDamage());
            for (int pass=0;pass<passes;pass++) {
                IIcon icon=stack.getItem().getIcon(stack,pass);
                if (icon==null) continue;
                int color=stack.getItem().getColorFromItemStack(stack,pass);
                GL11.glColor4f((color>>16&255)/255F,(color>>8&255)/255F,(color&255)/255F,1);
                ItemRenderer.renderItemIn2D(Tessellator.instance,icon.getMaxU(),icon.getMinV(),
                        icon.getMinU(),icon.getMaxV(),icon.getIconWidth(),icon.getIconHeight(),.09F);
            }
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    @Override
    protected void applyModelTransform(ModelTileBase tile) {
        if (tile.getWorldObj() != null && tile.getBlockType() instanceof ru.givler.mbo.block.BlockDecorModel) {
            GlStateManager.translate(0,
                    ((ru.givler.mbo.block.BlockDecorModel) tile.getBlockType()).getModelOffsetY(), 0);
        }
        if (tile.getWorldObj() != null && tile.getBlockType() instanceof BlockConnectedRope
                && RopeConnections.decoration(tile.getBlockMetadata()) == RopeConnections.KNOT
                && (tile.getBlockMetadata() & 3) == 3) {
            GlStateManager.translate(0, 0.5, 0);
            GlStateManager.rotate(90, 0, 0, 1);
            GlStateManager.translate(0, -0.8125, 0);
            return;
        }
        super.applyModelTransform(tile);
        if(tile.ropeFloor && tile.getWorldObj()!=null && tile.getBlockType() instanceof BlockConnectedRope
                && RopeConnections.decoration(tile.getBlockMetadata())==RopeConnections.KNOT)
            GlStateManager.translate(0,-.5625,0);
        else if(tile.getWorldObj()!=null && tile.getBlockType() instanceof BlockConnectedRope
                && RopeConnections.decoration(tile.getBlockMetadata())==RopeConnections.KNOT)
            GlStateManager.translate(0,-.3125,0);
        if ("instruments_of_torture/hook".equals(tile.getModelName())) {
            GlStateManager.rotate(180, 0, 1, 0);
        }
        if ("instruments_of_torture/hourglass".equals(tile.getModelName())) {
            // Baked geometry is centred at (+1,+1); move it onto the placement origin.
            GlStateManager.translate(-1, 0, -1);
        }
        if ("instruments_of_torture/hanged_corpse".equals(tile.getModelName())) {
            // The hanging rope occupies Z=0..2 in the source model; center it
            // on the block's rope axis. Apply after facing so the offset rotates too.
            GlStateManager.translate(0, 0, -1.0 / 16.0);
        }
    }

    @Override
    protected EnumFacing getFacing(net.minecraft.tileentity.TileEntity tile) {
        if (tile.getWorldObj() != null && tile.getBlockType() instanceof BlockConnectedRope) {
            int decoration = RopeConnections.decoration(tile.getBlockMetadata());
            if (decoration == RopeConnections.NOOSE) return EnumFacing.NORTH;
            if (decoration == RopeConnections.KNOT) {
                return (tile.getBlockMetadata() & 3) == 2 ? EnumFacing.WEST : EnumFacing.NORTH;
            }
            int mask = tile instanceof ModelTileBase&&((ModelTileBase)tile).movingPlatformRopeMask>=0
                ?((ModelTileBase)tile).movingPlatformRopeMask:((BlockConnectedRope) tile.getBlockType()).getConnectionMask(
                    tile.getWorldObj(), tile.xCoord, tile.yCoord, tile.zCoord);
            switch (RopeConnections.rotationQuarterTurns(mask)) {
                case 1: return EnumFacing.WEST;  // +90 degrees around Y
                case 2: return EnumFacing.SOUTH; // +180 degrees
                case 3: return EnumFacing.EAST;  // +270 degrees
                default: return EnumFacing.NORTH;
            }
        }
        return super.getFacing(tile);
    }
}
