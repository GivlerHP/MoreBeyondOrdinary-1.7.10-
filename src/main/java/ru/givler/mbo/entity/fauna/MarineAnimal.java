package ru.givler.mbo.entity.fauna;

import net.minecraft.block.material.Material;
import net.minecraft.entity.*;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.world.World;
import ru.givler.mbo.config.MobSpawnConfig;

/** Ageable ocean animals, using the separate aquatic quota and server-side steering. */
public abstract class MarineAnimal extends EntityAnimal {
    private final AquaticMovement.ClientTurn turn = new AquaticMovement.ClientTurn();
    private boolean poseInitialized;
    private float previousTilt, tilt;
    private int wanderTicks;
    private double gx,gy,gz;

    MarineAnimal(World w) { super(w); }
    public abstract String species();
    protected abstract void swimTick();
    protected abstract void breathe();

    public boolean isCreatureType(EnumCreatureType type, boolean count) { return false; }
    public boolean canBreatheUnderwater() { return true; }
    protected boolean canDespawn() { return !isInLove() && getGrowingAge()==0; }
    protected boolean isAIEnabled() { return false; }
    protected void updateEntityActionState() { despawnEntity(); }
    protected void fall(float distance) {}
    public boolean handleWaterMovement() { return inWater=AquaticMovement.updateWaterContact(this); }
    public boolean getCanSpawnHere() {
        return MobSpawnConfig.allowsPosition(species(),worldObj,MathHelper.floor_double(posX),
                MathHelper.floor_double(posY),MathHelper.floor_double(posZ))
                && worldObj.checkNoEntityCollision(boundingBox)
                && worldObj.getCollidingBoundingBoxes(this,boundingBox).isEmpty();
    }
    public boolean water(double x,double y,double z) {
        int bx=MathHelper.floor_double(x),by=MathHelper.floor_double(y),bz=MathHelper.floor_double(z);
        return worldObj.blockExists(bx,by,bz) && worldObj.getBlock(bx,by,bz).getMaterial()==Material.water;
    }
    protected static boolean fish(ItemStack stack) {
        return stack!=null && (stack.getItem()==Items.fish || stack.getItem()==Items.cooked_fished);
    }
    protected void steer(double x,double y,double z,double speed) {
        double dx=x-posX,dy=y-posY,dz=z-posZ;
        double horizontal=Math.hypot(dx,dz);
        double scale=speed/Math.max(1,Math.hypot(horizontal,dy));
        AquaticMovement.swim(this,dx,dz,scale*horizontal*.1,12);
        motionY+=dy*scale*.1;
        if(isCollidedHorizontally) {
            motionY=water(posX,posY+1.5,posZ)?.12:-.1;
            wanderTicks=0;
        }
        rotationPitch=(float)(-Math.atan2(motionY,Math.max(.04,Math.hypot(motionX,motionZ)))*180/Math.PI);
    }
    protected void wander(double speed) {
        if (--wanderTicks<=0 || getDistanceSq(gx,gy,gz)<2) {
            for(int i=0;i<8;i++) {
                double x=posX+rand.nextInt(17)-8,y=posY+rand.nextInt(9)-4,z=posZ+rand.nextInt(17)-8;
                if(!water(x,y,z) || !water(x,y+height,z)) continue;
                gx=x; gy=y; gz=z;
                wanderTicks=35+rand.nextInt(50);
                break;
            }
        }
        if(wanderTicks>0) steer(gx,gy,gz,speed);
    }
    protected String sound(String event) { return "mbo:entity."+species()+"."+event; }
    protected String getLivingSound() { return sound("ambient"); }
    protected String getHurtSound() { return sound("hurt"); }
    protected String getDeathSound() { return sound("death"); }
    protected String getSwimSound() { return sound("swim"); }
    @Override
    public void onUpdate() {
        super.onUpdate();
        // Vanilla rewrites body and head yaw after onLivingUpdate, just before onUpdate returns.
        if(worldObj.isRemote) updateClientPose();
    }

    private void updateClientPose() {
        turn.update(this);
        if(!poseInitialized) {
            tilt=rotationPitch;
            poseInitialized=true;
        }
        previousTilt=tilt;
        tilt+=MathHelper.clamp_float((rotationPitch-tilt)*.35F,-5F,5F);
    }

    public float renderTilt(float partial) {
        return poseInitialized ? previousTilt+(tilt-previousTilt)*MathHelper.clamp_float(partial,0,1) : rotationPitch;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if(worldObj.isRemote && isInWater()) {
            double dx=posX-prevPosX,dy=posY-prevPosY,dz=posZ-prevPosZ;
            prevLimbSwingAmount=limbSwingAmount;
            limbSwingAmount+=(Math.min(1F,(float)Math.sqrt(dx*dx+dy*dy+dz*dz)*4)-limbSwingAmount)*.4F;
            limbSwing+=limbSwingAmount;
        }
        if(worldObj.isRemote || !isEntityAlive()) return;
        breathe();
        if(isInWater()) swimTick();
        else if(onGround) {
            motionY=.4;
            for(int i=0;i<12;i++) {
                int x=rand.nextInt(5)-2,z=rand.nextInt(5)-2;
                if(water(posX+x,posY,posZ+z) || water(posX+x,posY-1,posZ+z)) {
                    motionX=x*.13; motionZ=z*.13; isAirBorne=true;
                    return;
                }
            }
            motionX+=(rand.nextFloat()-.5)*.4;
            motionZ+=(rand.nextFloat()-.5)*.4;
            isAirBorne=true;
        }
    }
    public void moveEntityWithHeading(float strafe,float forward) {
        if(!isInWater()) { super.moveEntityWithHeading(strafe,forward); return; }
        if(worldObj.isRemote) return;
        moveEntity(motionX,motionY,motionZ);
        motionX*=.9; motionY*=.9; motionZ*=.9;
    }
}
