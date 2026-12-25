package ru.givler.mbo.client.render.monster;
import ru.givler.mbo.entity.monster.EntityMBODrowned;

import net.minecraft.client.model.ModelZombie;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.texture.TextureMap;
import org.lwjgl.opengl.GL11;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

public final class RenderMBODrowned extends RenderBiped {
    static float armPitch(float zombie,float aim,float strike) {
        float raised=-3.05F+1.62F*strike;
        return zombie+(raised-zombie)*aim;
    }

    static float shaftPitch(float aim,float headPitch) {
        // Living renderers invert Y. Start the wind-up with the point facing up.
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

    private static final ResourceLocation SKIN = new ResourceLocation("mbo:textures/entity/zombie/drowned.png");
    private static final ResourceLocation OUTER = new ResourceLocation("mbo:textures/entity/zombie/drowned_outer_layer.png");
    private final ModelZombie outer = new DrownedModel(.25F);

    public RenderMBODrowned() {
        super(new DrownedModel(0), .5F);
        setRenderPassModel(outer);
    }

    @Override protected ResourceLocation getEntityTexture(Entity entity) { return SKIN; }

    @Override
    protected int shouldRenderPass(EntityLiving entity, int pass, float partial) {
        if (pass != 0 || entity.isInvisible()) return -1;
        outer.heldItemRight = modelBipedMain.heldItemRight;
        outer.isSneak = modelBipedMain.isSneak;
        outer.aimedBow = modelBipedMain.aimedBow;
        bindTexture(OUTER);
        return 1;
    }

    // Vanilla redraws this model with the damage tint while textures are disabled.
    @Override
    protected int inheritRenderPass(EntityLivingBase entity, int pass, float partial) {
        return pass == 0 && !entity.isInvisible() ? 1 : -1;
    }

    static boolean useThrowPose(EntityMBODrowned mob, float partial) {
        return mob.getHeldItem() != null && mob.aimProgress(partial) > 0F;
    }

    @Override
    protected void renderEquippedItems(EntityLiving e,float partial) {
        EntityMBODrowned mob=(EntityMBODrowned)e;
        if (mob.spearReleased()) return;
        if (!useThrowPose(mob, partial)) {
            // Same hand transform and Forge EQUIPPED renderer as RenderZombie, including melee swings.
            super.renderEquippedItems(e,partial);
            return;
        }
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

