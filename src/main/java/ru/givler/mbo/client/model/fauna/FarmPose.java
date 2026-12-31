package ru.givler.mbo.client.model.fauna;

import net.minecraft.block.material.Material;
import net.minecraft.client.model.ModelPig;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.ModelSheep1;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.util.MathHelper;
import ru.givler.mbo.integration.minefantasy2.FaunaMineFantasy;

/** Pose math shared by the skin, saddle and fleece passes. No world mutations. */
final class FarmPose {
  private FarmPose() {}

  static float forage(EntityAnimal animal, float tick, float amount, int period, int duration) {
    if (animal.worldObj == null || animal.hurtTime != 0 || animal.isInWater()
        || animal.riddenByEntity != null || animal.isInLove() || animal.getAttackTarget()!=null
        || amount >= .24F || FaunaMineFantasy.trappedPaw(animal)!=0) return 0;
    int offset = Math.floorMod(animal.getEntityId()*137, period);
    float time = (animal.ticksExisted%period + offset)%period + tick;
    if (time >= duration) return 0;
    Material floor = animal.worldObj.getBlock(MathHelper.floor_double(animal.posX),
        MathHelper.floor_double(animal.boundingBox.minY-.1), MathHelper.floor_double(animal.posZ)).getMaterial();
    if (animal instanceof EntityCow && floor != Material.grass) return 0;
    if (floor != Material.grass && floor != Material.ground && floor != Material.sand && !floor.isSolid()) return 0;
    if (animal instanceof EntityPig && floor != Material.grass && floor != Material.ground && floor != Material.sand) return 0;
    float t = Math.min(1, Math.min(time,duration-time)/7);
    return t*t*(3-2*t)*Math.min(1,(.24F-amount)/.16F);
  }

  static void head(ModelRenderer head, EntityAnimal mob, float tick, float phase, float amount, float feed) {
    boolean young = mob.isChild();
    float time = mob.ticksExisted + tick;
    if (mob instanceof EntityChicken) {
      float stride = MathHelper.sin(phase*1.3324F)*amount;
      head.rotationPointZ -= stride*(young ? .35F : .7F);
      head.rotationPointY += Math.abs(stride)*.35F;
      float peck = feed*(.73F + .27F*MathHelper.cos(time*1.18F));
      head.rotationPointY += peck*(young ? 4.3F : 4.85F);
      head.rotateAngleX += (1.23F-head.rotateAngleX)*peck;
    } else if (mob instanceof EntityCow) {
      head.rotationPointY += feed*(young ? 4.5F : 4F);
      head.rotateAngleX += (1.30F+.055F*MathHelper.sin(time*.66F)-head.rotateAngleX)*feed;
    } else if (mob instanceof EntityPig) {
      float root = MathHelper.sin(time*.58F);
      head.rotationPointY += feed*(young ? .2F : .65F);
      head.rotateAngleX += ((young ? .74F : 1.03F)+.115F*root-head.rotateAngleX)*feed;
      head.rotateAngleY += (.22F*MathHelper.sin(time*.34F)-head.rotateAngleY)*feed;
    }
    if (!(mob instanceof EntityPig)) head.rotateAngleY *= 1-.85F*feed;
  }

  // MF2 numbers the front pair first, right (negative X) before left.
  static void leg(ModelRenderer leg, boolean hind, float step, int paw, float pull) {
    boolean right = leg.rotationPointX < 0;
    if (paw == 0) {
      leg.rotateAngleX = hind == right ? step : -step;
      return;
    }
    boolean pinned = paw == (hind ? 3 : 1) + (right ? 0 : 1);
    leg.rotateAngleX = pinned ? 0 : (hind ? -.27F : .43F)*pull;
    if (!pinned) leg.rotationPointY -= .85F*pull;
  }

  static final class Wool extends ModelSheep1 {
    @Override public void setRotationAngles(float phase,float amount,float age,float yaw,float pitch,float scale,Entity mob) {
      super.setRotationAngles(phase,amount,age,yaw,pitch,scale,mob);
      int paw = FaunaMineFantasy.trappedPaw(mob);
      float pull = paw == 0 ? 0 : FaunaMineFantasy.struggle(mob, age-mob.ticksExisted);
      float step = MathHelper.cos(phase*.6662F)*1.4F*amount;
      leg1.rotationPointY=leg2.rotationPointY=leg3.rotationPointY=leg4.rotationPointY=12;
      body.rotationPointY=5-.5F*pull;
      leg(leg1,true,step,paw,pull);
      leg(leg2,true,step,paw,pull);
      leg(leg3,false,step,paw,pull);
      leg(leg4,false,step,paw,pull);
    }
  }

  static final class Saddle extends ModelPig {
    Saddle(){super(.5F);}
    @Override public void setRotationAngles(float phase,float amount,float age,float yaw,float pitch,float scale,Entity mob) {
      super.setRotationAngles(phase,amount,age,yaw,pitch,scale,mob);
      EntityPig pig = (EntityPig)mob;
      float tick = age-pig.ticksExisted;
      float feed = forage(pig,tick,amount,193,42);
      head.setRotationPoint(0,15,-7);
      FarmPose.head(head,pig,tick,phase,amount,feed);
      // Vanilla tack is centred three pixels higher than the Excalibur neck.
      float z = -3*MathHelper.sin(head.rotateAngleX) + MathHelper.cos(head.rotateAngleX);
      head.rotationPointX += z*MathHelper.sin(head.rotateAngleY);
      head.rotationPointY -= 3*MathHelper.cos(head.rotateAngleX)+MathHelper.sin(head.rotateAngleX);
      head.rotationPointZ += z*MathHelper.cos(head.rotateAngleY);
      body.rotationPointY = 11 - (FaunaMineFantasy.trappedPaw(pig)==0 ? 0 : .5F*FaunaMineFantasy.struggle(pig,tick));
    }
  }
}
