package ru.givler.mbo.client.render.decormodels;

import software.bernie.geckolib3.geo.render.built.GeoModel;

public final class PotMeshSmoke {
    public static void check(GeoModel geo) {
        int[][] mesh=new RenderDecoratedPot().bake(geo);
        for(int i=0;i<5;i++) {
            if(mesh[i].length!=(i==4?12:1)*32) throw new AssertionError("Pot layer "+i+" length "+mesh[i].length);
        }
        for(int side=0;side<4;side++) {
            for(int i=0;i<32;i+=8) {
                int[] face=mesh[side];
                float x=Float.intBitsToFloat(face[i]), y=Float.intBitsToFloat(face[i+1]);
                float z=Float.intBitsToFloat(face[i+2]), u=Float.intBitsToFloat(face[i+3]), v=Float.intBitsToFloat(face[i+4]);
                float along=side==0?-x:side==1?z:side==2?-z:x;
                float plane=side==0?-z:side==1?-x:side==2?x:z;
                if(plane!=7/16F || u!=.5F+along || v!=1-y) throw new AssertionError("Mirrored sherd "+side);
            }
        }
        System.out.println("Gecko pot bake: four independent sides and 12 clay faces OK");
    }
}
