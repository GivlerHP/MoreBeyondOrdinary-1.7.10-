package ru.givler.mbo.client.render.monster;

public final class SpearPoseSmoke {
    public static void check() {
        if(RenderMBODrowned.armPitch(-1.6F,0,0)!=-1.6F || RenderMBODrowned.shaftPitch(0,30)!=-90F
                || RenderMBODrowned.armPitch(-1.6F,1,0)>-3F || RenderMBODrowned.armPitch(-1.6F,1,1)<-1.5F
                || RenderMBODrowned.shaftPitch(1,20)!=20F) throw new AssertionError("Drowned throw pose");
        for(int x=-2;x<=2;x++) for(int y=-2;y<=2;y++) for(int z=-2;z<=2;z++) {
            if(x==0 && y==0 && z==0) continue;
            double yaw=Math.toRadians(RenderDrownedSpear.heading(x,z));
            double pitch=Math.toRadians(RenderDrownedSpear.elevation(x,y,z));
            double length=Math.sqrt(x*x+y*y+z*z);
            // Local +X after the two OpenGL rotations must point along velocity.
            if(Math.abs(Math.cos(yaw)*Math.cos(pitch)-x/length)>1e-5
                    || Math.abs(Math.sin(pitch)-y/length)>1e-5
                    || Math.abs(-Math.sin(yaw)*Math.cos(pitch)-z/length)>1e-5)
                throw new AssertionError("Spear facing "+x+","+y+","+z);
        }
    }
}
