package ru.givler.mbo.client.render.monster;
import ru.givler.mbo.entity.monster.EntityMBODrowned;

import net.minecraft.client.model.ModelZombie;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.texture.TextureMap;
import org.lwjgl.opengl.GL11;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

public final class RenderMBODrowned extends RenderBiped {
    static float armPitch(float zombie,float aim,float strike) {
        float raised=-3.05F+1.62F*strike;
        return zombie+(raised-zombie)*aim;
    }

    static float shaftPitch(float aim,float headPitch) {
        // Living renderers invert Y. The point faces straight up at rest.
        return -90F+(90F+headPitch)*aim;
    }

    private static final class DrownedModel extends ModelZombie {
        DrownedModel(float size) { super(size,false); }
        public void setRotationAngles(float walk,float amount,float age,float yaw,float pitch,float scale,Entity entity) {
            super.setRotationAngles(walk,amount,age,yaw,pitch,scale,entity);
            EntityMBODrowned mob=(EntityMBODrowned)entity;
            float partial=age-mob.ticksExisted;
            float aim=mob.aimProgress(partial);
            bipedRightArm.rotateAngleX=armPitch(bipedRightArm.rotateAngleX,aim,mob.strikeProgress(partial));
            bipedRightArm.rotateAngleY*=1-aim;
            bipedRightArm.rotateAngleZ*=1-aim;
        }
    }

    private final ModelZombie outer=new DrownedModel(.25F);
    public RenderMBODrowned() { super(new DrownedModel(0),.5F); }
    protected ResourceLocation getEntityTexture(Entity e) {
        return texture((EntityMBODrowned)e,"");
    }
    private ResourceLocation texture(EntityMBODrowned e,String layer) {
        return new ResourceLocation("mbo:textures/entity/zombie/drowned"+layer+".png");
    }
    protected void renderEquippedItems(EntityLiving e,float partial) {
        EntityMBODrowned mob=(EntityMBODrowned)e;
        bindTexture(texture(mob,"_outer_layer"));
        outer.isChild=mob.isChild();
        outer.isRiding=mob.isRiding();
        outer.onGround=modelBipedMain.onGround;
        outer.render(e,e.limbSwing-e.limbSwingAmount*(1-partial),e.limbSwingAmount,e.ticksExisted+partial,
                mob.rotationYawHead-mob.renderYawOffset,mob.rotationPitch,.0625F);
        if (mob.getHeldItem()==null) {
            super.renderEquippedItems(e,partial);
            return;
        }
        if (mob.spearReleased()) return;
        // MF2 flips the equipped sprite on swing. Attach our throwing pose to
        // the hand, then undo only the arm rotations to aim independently.
        bindTexture(TextureMap.locationItemsTexture);
        GL11.glPushMatrix();
        if (mob.isChild()) {
            GL11.glScalef(.5F,.5F,.5F);
            GL11.glTranslatef(0,1.5F,0);
        }
        ModelRenderer arm=modelBipedMain.bipedRightArm;
        arm.postRender(.0625F);
        GL11.glTranslatef(-.0625F,.5F,.0625F);
        GL11.glRotatef((float)-Math.toDegrees(arm.rotateAngleX),1,0,0);
        GL11.glRotatef((float)-Math.toDegrees(arm.rotateAngleY),0,1,0);
        GL11.glRotatef((float)-Math.toDegrees(arm.rotateAngleZ),0,0,1);
        float aim=mob.aimProgress(partial);
        GL11.glRotatef(35F+aim*(55F+(float)Math.toDegrees(modelBipedMain.bipedHead.rotateAngleY)),0,1,0);
        GL11.glRotatef(shaftPitch(aim,(float)Math.toDegrees(modelBipedMain.bipedHead.rotateAngleX)),0,0,1);
        RenderDrownedSpear.drawShaft(mob.getHeldItem());
        GL11.glPopMatrix();
    }
}

