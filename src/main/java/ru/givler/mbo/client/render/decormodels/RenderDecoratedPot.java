package ru.givler.mbo.client.render.decormodels;

import ru.givler.mbo.api.content.MboBlocks;
import ru.givler.mbo.api.content.MboItems;
import ru.givler.mbo.block.model.BlockDecoratedPot;
import ru.givler.mbo.tileentity.ModelTileBase;
import ru.givler.mbo.client.model.decormodels.DecorBlockModel;
import ru.givler.mbo.client.model.decormodels.DecorResources;
import software.bernie.geckolib3.file.GeoModelLoader;
import software.bernie.geckolib3.geo.render.built.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;

import cpw.mods.fml.client.registry.ClientRegistry;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.MinecraftForgeClient;
import org.lwjgl.opengl.GL11;

public final class RenderDecoratedPot extends GeoAnimatedBlockRenderer<ModelTileBase>
        implements IItemRenderer, IResourceManagerReloadListener {
    private int[][] mesh;
    private static final ResourceLocation BASE=DecorResources.texture(BlockDecoratedPot.TEXTURE,"");
    private static final ResourceLocation[] SIDES=new ResourceLocation[MboItems.POTTERY_PATTERNS.length+1];

    public RenderDecoratedPot() { super(new DecorBlockModel()); }

    public static void register() {
        RenderDecoratedPot renderer=new RenderDecoratedPot();
        SIDES[0]=DecorResources.texture("decorated_pot/decorated_pot_side","");
        for (int i=1;i<SIDES.length;i++)
            SIDES[i]=DecorResources.texture("decorated_pot/"+MboItems.POTTERY_PATTERNS[i-1]+"_pottery_pattern","");
        ((IReloadableResourceManager)Minecraft.getMinecraft().getResourceManager()).registerReloadListener(renderer);
        ClientRegistry.bindTileEntitySpecialRenderer(BlockDecoratedPot.Vessel.class,renderer);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new PotContentsOverlay());
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(MboBlocks.decoratedPot),renderer);
    }

    @Override public void onResourceManagerReload(IResourceManager resources) { mesh=null; }

    @Override public void render(ModelTileBase tile,double x,double y,double z,float partial) {
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x+.5,y,z+.5);
            BlockDecoratedPot.Vessel pot=(BlockDecoratedPot.Vessel)tile;
            GL11.glRotatef(180-90*pot.getBlockMetadata(),0,1,0);
            if (tile.getWorldObj()!=null) {
                float time=(tile.getWorldObj().getTotalWorldTime()-pot.wobbleStart()+partial)/(pot.positiveWobble()?7F:10F);
                if (time>=0 && time<1) GL11.glRotatef((float)Math.sin(time*Math.PI*3)*5*(1-time),
                        pot.positiveWobble()?1:0,pot.positiveWobble()?0:1,0);
            }
            draw(pot::pattern);
        } finally { GL11.glPopMatrix(); }
    }

    public boolean handleRenderType(ItemStack stack,ItemRenderType type) {
        return type!=ItemRenderType.FIRST_PERSON_MAP;
    }
    public boolean shouldUseRenderHelper(ItemRenderType type,ItemStack item,ItemRendererHelper helper) {
        return true;
    }
    public void renderItem(ItemRenderType type,ItemStack stack,Object... data) {
        GL11.glPushMatrix();
        try {
            if (type==ItemRenderType.INVENTORY || type==ItemRenderType.ENTITY) GL11.glTranslatef(0,-.5F,0);
            else GL11.glTranslatef(.5F,0,.5F);
            int[] sides=BlockDecoratedPot.sides(stack.getTagCompound());
            draw(face -> sides[face]);
        } finally { GL11.glPopMatrix(); }
    }

    // Body walls use sherd slots in crafting order. All other faces share the clay texture.
    private static int layer(GeoQuad quad) {
        switch (quad.direction) {
            case NORTH: return 0;
            case WEST: return 1;
            case EAST: return 2;
            case SOUTH: return 3;
            default: return 4;
        }
    }

    int[][] bake(GeoModel model) {
        DecorGeometryRecorder[] passes=new DecorGeometryRecorder[5];
        for (int i=0;i<passes.length;i++) passes[i]=new DecorGeometryRecorder();
        // Only the private rest pose loaded for this bake is touched, never the Gecko animation cache.
        for (GeoBone bone:model.topLevelBones) {
            boolean body=true;
            for (GeoCube cube:bone.childCubes) {
                GeoQuad[] faces=cube.quads;
                try {
                    cube.quads=new GeoQuad[1];
                    for (GeoQuad face:faces) {
                        if (face==null) continue;
                        cube.quads[0]=face;
                        MATRIX_STACK.push();
                        try { renderCube(passes[body?layer(face):4],cube,1,1,1,1); }
                        finally { MATRIX_STACK.pop(); }
                    }
                } finally { cube.quads=faces; }
                body=false;
            }
        }
        int[][] result=new int[passes.length][];
        for (int i=0;i<passes.length;i++) result[i]=passes[i].finish();
        return result;
    }

    private void draw(java.util.function.IntUnaryOperator sides) {
        if (mesh==null) mesh=bake(GeoModelLoader.getInstance().loadModel(
                Minecraft.getMinecraft().getResourceManager(),DecorResources.model(BlockDecoratedPot.MODEL)));
        Tessellator builder=Tessellator.instance;
        boolean owned=DecorVertexCompatibility.beginQuads(builder);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        try {
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(org.lwjgl.opengl.GL12.GL_RESCALE_NORMAL);
            GL11.glColor4f(1,1,1,1);
            for (int i=4;i>=0;i--) {
                bindTexture(i==4?BASE:SIDES[sides.applyAsInt(i)]);
                builder.startDrawingQuads();
                DecorVertexCompatibility.replay(builder,mesh[i],8);
                builder.draw();
            }
        } finally {
            GL11.glPopAttrib();
            DecorVertexCompatibility.endQuads(builder,owned);
        }
    }
}
