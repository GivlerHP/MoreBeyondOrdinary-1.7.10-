package ru.givler.mbo.client.render.fauna;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.client.model.fauna.ModelMarineAnimal;

public final class RenderMarineAnimal extends RenderLiving {
    private final boolean dolphin;
    private final ModelMarineAnimal adult,baby;
    private final ResourceLocation large,small;

    public RenderMarineAnimal(boolean dolphin) {
        super(new ModelMarineAnimal(dolphin,false),.45F);
        this.dolphin=dolphin;
        adult=(ModelMarineAnimal)mainModel;
        baby=dolphin?adult:new ModelMarineAnimal(false,true);
        large=new ResourceLocation("mbo:textures/entity/"+(dolphin?"dolphin":"nautilus/nautilus")+".png");
        small=dolphin?large:new ResourceLocation("mbo:textures/entity/nautilus/nautilus_baby.png");
    }
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((EntityLivingBase)e).isChild()?small:large;
    }
    protected void preRenderCallback(EntityLivingBase e,float partial) {
        mainModel=e.isChild()?baby:adult;
        if(dolphin && e.isChild()) GL11.glScalef(.65F,.65F,.65F);
    }
    protected void renderEquippedItems(net.minecraft.entity.EntityLiving e,float partial) {
        if(!dolphin || e.getHeldItem()==null) return;
        GL11.glPushMatrix();
        adult.snout();
        GL11.glScalef(.4F,.4F,.4F);
        renderManager.itemRenderer.renderItem(e,e.getHeldItem(),0);
        GL11.glPopMatrix();
    }
}
