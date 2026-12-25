package ru.givler.mbo.client.model.fauna;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.entity.fauna.MarineAnimal;

/** Separate baby shell UV layout. Nautiluses swim shell first. */
public final class ModelMarineAnimal extends ModelBase {
    private final boolean dolphin,baby;
    private Segment body,upper,lower,inner;
    private ModelRenderer tail,fluke,shell;

    /** Legacy ModelRenderer lacks local keyframe scale. Scale around the joint after its rotation. */
    private static final class Segment extends ModelRenderer {
        float xy=1,depth=1;
        Segment(ModelBase model,int u,int v) { super(model,u,v); }
        @Override public void render(float scale) {
            if(xy==1 && depth==1) { super.render(scale); return; }
            GL11.glPushMatrix();
            GL11.glTranslatef(rotationPointX*scale,rotationPointY*scale,rotationPointZ*scale);
            float angle=rotateAngleX*57.29578F;
            GL11.glRotatef(angle,1,0,0);
            GL11.glScalef(xy,xy,depth);
            GL11.glRotatef(-angle,1,0,0);
            GL11.glTranslatef(-rotationPointX*scale,-rotationPointY*scale,-rotationPointZ*scale);
            super.render(scale);
            GL11.glPopMatrix();
        }
    }
    public ModelMarineAnimal(boolean dolphin,boolean baby) {
        this.dolphin=dolphin;
        this.baby=baby;
        textureWidth=textureHeight=dolphin || baby?64:128;
        if(dolphin) buildDolphin();
        else buildNautilus();
    }
    private Segment part(ModelRenderer parent,int u,int v,float x,float y,float z,
                               float bx,float by,float bz,int w,int h,int d) {
        Segment node=new Segment(this,u,v);
        node.setRotationPoint(x,y,z);
        node.addBox(bx,by,bz,w,h,d);
        if(parent!=null) parent.addChild(node);
        return node;
    }
    private void buildDolphin() {
        body=part(null,22,0,0,22,-5,-4,-7,0,8,7,13);
        part(body,51,0,0,0,0,-.5F,0,8,1,4,5).rotateAngleX=1.0472F;
        for(int side:new int[]{-1,1}) {
            ModelRenderer fin=new ModelRenderer(this,48,20);
            fin.mirror=side==1;
            fin.addBox(-.5F,-4,0,1,4,7);
            fin.setRotationPoint(2*side,-2,4);
            fin.rotateAngleX=1.0472F;
            fin.rotateAngleZ=2.0944F*side;
            body.addChild(fin);
        }
        tail=part(body,0,19,0,-2.5F,11,-2,-2.5F,0,4,5,11);
        fluke=part(tail,19,20,0,0,9,-5,-.5F,0,10,1,6);
        ModelRenderer head=part(body,0,0,0,-4,-3,-4,-3,-3,8,7,6);
        part(head,0,13,0,0,0,-1,2,-7,2,2,4);
    }
    private void buildNautilus() {
        if(baby) {
            shell=part(null,0,0,2.5F,20,-2.5F,-6,-4,-1,7,4,7);
            part(shell,0,11,0,0,0,-6,0,-1,7,4,9);
            part(shell,23,11,0,0,0,-6,0,5,7,4,0);
            body=part(null,0,24,0,23,2.5F,-2.5F,-3.01F,-1,5,4,7);
            part(body,0,35,0,0,0,-2.5F,-3.01F,4.1F,5,4,0);
            upper=part(body,24,24,0,-2.01F,3.9F,-2.5F,-1,0,5,2,2);
            lower=part(body,24,28,0,-.01F,3.9F,-2.5F,-1,0,5,2,2);
            inner=part(body,24,32,0,-1.01F,4.9F,-1.5F,-1,-1,3,2,2);
        } else {
            shell=part(null,0,0,0,16,-1,-7,-10,-7,14,10,16);
            part(shell,0,26,0,0,0,-7,0,-7,14,8,20);
            part(shell,48,26,0,0,0,-7,0,6,14,8,0);
            body=part(null,0,54,0,20.5F,6.3F,-5,-4.51F,-3,10,8,14);
            part(body,0,76,0,0,0,-5,-4.51F,7,10,8,0);
            upper=part(body,54,54,0,-2.51F,7,-5,-2,0,10,4,4);
            lower=part(body,54,62,0,1.49F,7,-5,-1.98F,0,10,4,4);
            inner=part(body,54,70,0,-.51F,7.5F,-3,-2,-.5F,6,4,4);
        }
    }
    public void render(Entity e,float walk,float amount,float age,float yaw,float pitch,float scale) {
        if(e instanceof MarineAnimal) pitch=((MarineAnimal)e).renderTilt(age-e.ticksExisted);
        if(dolphin) {
            // RenderLiving interpolates this between ticks, unlike raw packet deltas.
            float speed=MathHelper.clamp_float(amount*1.25F,0,1);
            float wave=MathHelper.cos(age*.3F)*speed;
            body.rotateAngleX=pitch*.017453292F-.05F*(speed+wave);
            tail.rotateAngleX=-.10472F*(1-speed)-.1F*wave;
            fluke.rotateAngleX=-.2F*wave;
        } else {
            float phase=(walk+age*.2F)*.1F;
            phase-=(float)Math.floor(phase);
            float intensity=Math.min(1,(amount+.2F)*3);
            float pulse=Math.max(0,Math.min(phase*2,(.75F-phase)*4))*intensity;
            float recoil=Math.max(0,Math.min((phase-.5F)*4,(.875F-phase)*8))*intensity;
            upper.rotateAngleX=.5236F*pulse;
            lower.rotateAngleX=-upper.rotateAngleX;
            body.depth=1+.2F*pulse-.1F*recoil;
            upper.depth=lower.depth=1+.4F*pulse-.1F*recoil;
            inner.xy=1-.2F*pulse;
            inner.depth=1-.1F*recoil;
            GL11.glPushMatrix();
            float pivot=baby?20:15;
            GL11.glTranslatef(0,pivot*scale,0);
            GL11.glRotatef(MathHelper.clamp_float(pitch,-10,10),1,0,0);
            GL11.glTranslatef(0,-pivot*scale,0);
            shell.render(scale);
        }
        body.render(scale);
        if(!dolphin) GL11.glPopMatrix();
    }
    public void snout() {
        body.postRender(.0625F);
        GL11.glTranslatef(0,-.03F,-.6F);
    }
}
