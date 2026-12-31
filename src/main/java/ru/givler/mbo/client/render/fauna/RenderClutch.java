package ru.givler.mbo.client.render.fauna;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.block.fauna.BlockClutch;
import ru.givler.mbo.tileentity.TileClutch;

/** Bake the axis-aligned Blockbench geometry once. Chunk workers only read metadata and sprites. */
public final class RenderClutch implements ISimpleBlockRenderingHandler {
    private static final String[] SIDES = {"down","up","north","south","west","east"};
    private static final int[][] CORNERS = {{4,0,1,5},{2,6,7,3},{1,0,2,3},{4,5,7,6},{0,4,6,2},{5,1,3,7}};
    private static final float[] SHADE = {.5F,1,.8F,.8F,.6F,.6F};
    private final List<Quad> empty = bake(BlockClutch.modelName(true,0));
    private final List<List<Quad>> models = new ArrayList<>();
    private final boolean hud = !Loader.isModLoaded("Waila");
    private IIcon chicken, duck;

    private RenderClutch() {
        for (boolean nest : new boolean[]{false,true})
            for (int i=1;i<=4;i++) models.add(bake(BlockClutch.modelName(nest,i)));
    }
    public static void register() {
        BlockClutch.renderId = RenderingRegistry.getNextAvailableRenderId();
        RenderClutch render = new RenderClutch();
        RenderingRegistry.registerBlockHandler(render);
        MinecraftForge.EVENT_BUS.register(render);
    }
    @SubscribeEvent public void stitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType()!=0) return;
        chicken = event.map.registerIcon("mbo:fauna/clutch_chicken");
        duck = event.map.registerIcon("mbo:fauna/clutch_duck");
    }
    @SubscribeEvent public void count(RenderGameOverlayEvent.Post event) {
        if (!hud || event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        MovingObjectPosition hit = mc.objectMouseOver;
        if (mc.currentScreen != null || mc.gameSettings.hideGUI || hit == null
                || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        if (!(mc.theWorld.getBlock(hit.blockX,hit.blockY,hit.blockZ) instanceof BlockClutch)) return;
        TileEntity tile = mc.theWorld.getTileEntity(hit.blockX,hit.blockY,hit.blockZ);
        if (!(tile instanceof TileClutch)) return;
        String text = ((TileClutch)tile).label();
        mc.fontRenderer.drawStringWithShadow(text, (event.resolution.getScaledWidth()-mc.fontRenderer.getStringWidth(text))/2,
                event.resolution.getScaledHeight()/2+13,0xFFF1CE);
    }
    @Override public int getRenderId() { return BlockClutch.renderId; }
    @Override public boolean shouldRender3DInInventory(int id) { return true; }
    @Override public void renderInventoryBlock(Block block,int meta,int id,RenderBlocks renderer) {
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(-.5F,-.1F,-.5F);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            for (Quad q : empty) q.emit(t,0,0,0,block.getIcon(1,0),true);
            t.draw();
        } finally { GL11.glPopMatrix(); }
    }
    @Override public boolean renderWorldBlock(IBlockAccess world,int x,int y,int z,Block block,int id,RenderBlocks rb) {
        int meta=world.getBlockMetadata(x,y,z), stage=Math.min(4,meta&7);
        boolean nest=((BlockClutch)block).nest;
        if (!nest && stage==0) return false;
        List<Quad> model=stage==0?empty:models.get((nest?4:0)+stage-1);
        Tessellator t=Tessellator.instance;
        t.setBrightness(block.getMixedBrightnessForBlock(world,x,y,z));
        IIcon straw=block.getIcon(1,0), egg=(meta&8)==0?chicken:duck;
        if (rb.hasOverrideBlockTexture()) straw=egg=rb.overrideBlockTexture;
        for (Quad q : model) q.emit(t,x,y,z,q.egg?egg:straw,false);
        return true;
    }

    private static final class FileData { @SerializedName("minecraft:geometry") Geometry[] geometry; }
    private static final class Geometry { Bone[] bones; }
    private static final class Bone { Cube[] cubes; }
    private static final class Cube { float[] origin,size; Map<String,Face> uv; }
    private static final class Face { float[] uv,uv_size; }

    private static List<Quad> bake(String name) {
        String path="/assets/mbo/geo/"+name+".geo.json";
        List<Quad> result=new ArrayList<>();
        try (InputStreamReader in=new InputStreamReader(RenderClutch.class.getResourceAsStream(path),StandardCharsets.UTF_8)) {
            for (Bone bone : new Gson().fromJson(in,FileData.class).geometry[0].bones)
                if (bone.cubes!=null) for (Cube cube : bone.cubes)
                    for (int i=0;i<6;i++) result.add(new Quad(cube,i));
        } catch (Exception e) { throw new IllegalStateException(path,e); }
        return result;
    }
    private static final class Quad {
        final int side;
        final boolean egg;
        final float[][] vertices=new float[4][3];
        final float u,v,U,V;
        Quad(Cube cube,int side) {
            this.side=side;
            Face f=cube.uv.get(SIDES[side]);
            float left=Math.min(f.uv[0],f.uv[0]+f.uv_size[0]);
            egg=left>=16;
            u=left%16+.01F;
            v=Math.min(f.uv[1],f.uv[1]+f.uv_size[1])+.01F;
            U=u+Math.abs(f.uv_size[0])-.02F;
            V=v+Math.abs(f.uv_size[1])-.02F;
            for (int i=0;i<4;i++) for (int a=0;a<3;a++) {
                float start=a==0?8-cube.origin[0]-cube.size[0]:cube.origin[a]+(a==2?8:0);
                vertices[i][a]=(start+((CORNERS[side][i]&(1<<a))==0?0:cube.size[a]))/16;
            }
        }
        void emit(Tessellator t,int x,int y,int z,IIcon sprite,boolean inventory) {
            if (inventory) t.setNormal(side==4?-1:side==5?1:0,side==0?-1:side==1?1:0,side==2?-1:side==3?1:0);
            else t.setColorOpaque_F(SHADE[side],SHADE[side],SHADE[side]);
            for (int i=0;i<4;i++) {
                float[] p=vertices[i];
                boolean right=side<2?i>=2:i==1||i==2;
                boolean bottom=side<2?i==1||i==2:i<2;
                t.addVertexWithUV(x+(double)p[0],y+(double)p[1],z+(double)p[2],
                        sprite.getInterpolatedU(right?U:u),sprite.getInterpolatedV(bottom?V:v));
            }
        }
    }
}
