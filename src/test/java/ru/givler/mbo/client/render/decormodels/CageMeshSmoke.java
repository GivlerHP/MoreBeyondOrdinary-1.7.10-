package ru.givler.mbo.client.render.decormodels;

import net.geckominecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.Pbuffer;
import org.lwjgl.opengl.PixelFormat;
import ru.givler.mbo.block.model.BlockDecorCage;
import ru.givler.mbo.tileentity.ModelTileBase;
import software.bernie.geckolib3.file.GeoModelLoader;
import software.bernie.geckolib3.geo.render.built.GeoBone;
import software.bernie.geckolib3.geo.render.built.GeoModel;

public final class CageMeshSmoke {
    public static void check(BlockDecorCage cage,ModelTileBase tile) throws Exception {
        if (!Boolean.getBoolean("mbo.oysterPixels")) return;
        Pbuffer buffer=new Pbuffer(32,32,new PixelFormat(8,24,0),null,null);
        try (java.io.InputStream in=CageMeshSmoke.class.getResourceAsStream("/assets/mbo/geo/iron_cage.geo.json")) {
            buffer.makeCurrent();
            GeoModel model=GeoModelLoader.getInstance().loadJson(org.apache.commons.io.IOUtils.toString(in,"UTF-8"),
                    new ResourceLocation("mbo","geo/iron_cage.geo.json"));
            TemplateModelRenderer renderer=new TemplateModelRenderer();
            GlStateManager.disableCull();
            renderer.renderEarly(model,tile,0,1,1,1,1);
            if (!GL11.glIsEnabled(GL11.GL_CULL_FACE)) throw new AssertionError("Both sides of cage rendered");
            for (boolean open:new boolean[]{false,true,false,true}) {
                tile.cageOpen=open;
                cage.motion(tile).sample(10,(name,x,y,z)->{
                    GeoBone b=model.getBone(name).get();
                    b.setRotationX(x);
                    b.setRotationY(y);
                    b.setRotationZ(z);
                });
                DecorGeometryRecorder mesh=new DecorGeometryRecorder();
                for (GeoBone bone:model.topLevelBones) renderer.renderRecursively(mesh,tile,bone,1,1,1,1);
                int[] vertices=mesh.finish();
                float minZ=Float.MAX_VALUE;
                for(int i=2;i<vertices.length;i+=8) minZ=Math.min(minZ,Float.intBitsToFloat(vertices[i]));
                if (Math.abs(minZ-(open?-1.5F:-.5625F))>.001F)
                    throw new AssertionError("Cage door open="+open+" rendered Z="+minZ);
            }
            System.out.println("Cage: backface culling and repeated outward Gecko rotations OK");
        } finally { buffer.destroy(); }
    }
}
