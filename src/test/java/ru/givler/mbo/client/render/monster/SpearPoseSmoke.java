package ru.givler.mbo.client.render.monster;

public final class SpearPoseSmoke {
    public static void checkGrip(ru.givler.mbo.entity.monster.EntityMBODrowned mob, boolean throwing) {
        if (mob.getHeldItem() == null || RenderMBODrowned.useThrowPose(mob, .5F) != throwing)
            throw new AssertionError("Wrong drowned spear grip, throwing=" + throwing);
    }

    public static void check(ru.givler.mbo.entity.monster.EntityMBODrowned mob) {
        RenderMBODrowned renderer = new RenderMBODrowned();
        mob.hurtTime = 5;
        for (int pass = 0; pass < 4; pass++) {
            if ((renderer.inheritRenderPass(mob, pass, .5F) >= 0) != (pass == 0))
                throw new AssertionError("Outer skin damage pass " + pass);
        }
        mob.hurtTime = 0;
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
