package ru.givler.mbo.client.render.decormodels;

import java.util.HashSet;
import software.bernie.geckolib3.renderers.geo.IGeoRenderer;
import ru.givler.mbo.tileentity.ModelTileBase;
import software.bernie.geckolib3.geo.render.built.GeoBone;
import software.bernie.geckolib3.geo.render.built.GeoModel;

public final class OysterMeshSmoke {
    public static void check(GeoModel model) throws Exception {
        java.awt.image.BufferedImage atlas=javax.imageio.ImageIO.read(OysterMeshSmoke.class.getResourceAsStream(
                "/assets/mbo/textures/models/decor/oyster.png"));
        if (atlas.getWidth()!=32 || atlas.getHeight()!=64) throw new AssertionError("Oyster texture dimensions");
        HashSet<Integer> palette=new HashSet<>();
        for (int i=0;i<6;i++) palette.add(atlas.getRGB(i%2*16+8,i/2*16+8));
        if (palette.size()!=6) throw new AssertionError("Missing baked oyster material");
        if (!Boolean.getBoolean("mbo.oysterPixels")) return;
        org.lwjgl.opengl.Pbuffer buffer=new org.lwjgl.opengl.Pbuffer(32,32,new org.lwjgl.opengl.PixelFormat(8,24,0),null,null);
        try {
            buffer.makeCurrent();
            checkMesh(new GeoAnimatedBlockRenderer<ModelTileBase>(null),model);
            checkMesh(new GeoItemBlockRenderer<ModelTileBase>(null),model);
        } finally { buffer.destroy(); }
    }
    private static void checkMesh(IGeoRenderer<ModelTileBase> renderer,GeoModel model) {
        DecorGeometryRecorder recorder=new DecorGeometryRecorder();
        for (GeoBone bone:model.topLevelBones) renderer.renderRecursively(recorder,null,bone,1,1,1,1);
        int[] vertices=recorder.finish();
        HashSet<Integer> regions=new HashSet<>();
        for (int i=0;i<vertices.length;i+=32) {
            double u=0,v=0;
            for (int j=i;j<i+32;j+=8) {
                if (vertices[j+5]!=-1) throw new AssertionError("Unexpected vertex tint");
                u+=Float.intBitsToFloat(vertices[j+3]);
                v+=Float.intBitsToFloat(vertices[j+4]);
            }
            if (u<0 || u>=4 || v<0 || v>=3) throw new AssertionError("UV outside the six sprites");
            regions.add((int)(u/2)+2*(int)v);
        }
        if (regions.size()!=6) throw new AssertionError("Missing UV regions "+regions);
    }
}
