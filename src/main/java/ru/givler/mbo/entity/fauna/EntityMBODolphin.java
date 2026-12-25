package ru.givler.mbo.entity.fauna;

import net.minecraft.block.material.Material;
import net.minecraft.entity.*;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import ru.givler.mbo.api.content.MboPotions;
import ru.givler.mbo.entity.boat.EntityMBOBoat;
import ru.givler.mbo.integration.caveabyss.FaunaCaveAbyss;
import ru.givler.mbo.swimming.SwimmingHooks;

public final class EntityMBODolphin extends MarineAnimal {
    private int breath=4800, moisture=2400, guideTicks, playDelay, tossTicks, anger, biteDelay;
    private static final double[] GUIDE_TURNS={0,.39,-.39,.78,-.78,1.57,-1.57};
    private int[] destination;
    private EntityLivingBase enemy;
    private EntityMBOGuardian guardian;
    private EntityItem toy;
    private EntityPlayer companion;
    private boolean breaching;

    public EntityMBODolphin(World world) {
        super(world);
        setSize(.9F,.6F);
        equipmentDropChances[0]=2F;
    }
    public float getEyeHeight() { return isChild()?.195F:.3F; }
    private static final class Pod implements IEntityLivingData {}
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        super.onSpawnWithEgg(data);
        if(data instanceof Pod && rand.nextFloat()<.1F) setGrowingAge(-24000);
        return data==null?new Pod():data;
    }
    public String species() { return "dolphin"; }
    public EntityMBODolphin createChild(EntityAgeable mate) { return new EntityMBODolphin(worldObj); }
    public boolean isBreedingItem(ItemStack food) { return false; }
    protected boolean canDespawn() { return super.canDespawn() && getHeldItem()==null && guideTicks==0; }
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(1.2);
    }
    protected String getLivingSound() { return sound(isInWater()?"ambient_water":"ambient"); }
    protected String getSplashSound() { return sound("splash"); }
    protected void dropFewItems(boolean player,int looting) {
        int amount=rand.nextInt(2)+Math.round(rand.nextFloat()*looting);
        if(amount>0 && !isChild()) dropItem(isBurning()?Items.cooked_fished:Items.fish,amount);
    }
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setInteger("Moistness",moisture);
        n.setInteger("Breath",breath);
        n.setInteger("GuideTicks",guideTicks);
        if(destination!=null) n.setIntArray("DolphinGoal",destination);
    }
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        if(n.hasKey("Moistness")) moisture=n.getInteger("Moistness");
        if(n.hasKey("Breath")) breath=n.getInteger("Breath");
        guideTicks=n.getInteger("GuideTicks");
        int[] saved=n.getIntArray("DolphinGoal");
        destination=saved.length==2?saved:null;
    }
    public boolean interact(EntityPlayer player) {
        ItemStack food=player.getHeldItem();
        if(!fish(food)) return super.interact(player);
        if(!worldObj.isRemote) {
            if(!player.capabilities.isCreativeMode && --food.stackSize==0)
                player.inventory.setInventorySlotContents(player.inventory.currentItem,null);
            playSound(sound("eat"),1,1);
            if(isChild()) setGrowingAge(Math.min(0,getGrowingAge()+Math.max(1,-getGrowingAge()/10)));
            else {
                destination=FaunaCaveAbyss.dolphinTarget(worldObj,(int)Math.floor(posX),(int)Math.floor(posZ));
                guideTicks=destination==null?0:2400;
                if(destination!=null) worldObj.setEntityState(this,(byte)38);
            }
        }
        return true;
    }
    public void handleHealthUpdate(byte id) {
        if(id!=38) { super.handleHealthUpdate(id); return; }
        for(int i=0;i<7;i++) worldObj.spawnParticle("happyVillager",posX+rand.nextDouble()-.5,
                posY+rand.nextDouble(),posZ+rand.nextDouble()-.5,0,.02,0);
    }
    protected void breathe() {
        if(!isInsideOfMaterial(Material.water)) breath=4800;
        else if(--breath<=-20) { breath=0; attackEntityFrom(DamageSource.drown,2); }
        setAir(breath);
        if(isWet()) moisture=2400;
        else if(--moisture<=0) attackEntityFrom(DamageSource.drown,1);
    }
    public boolean attackEntityFrom(DamageSource src,float amount) {
        if(!super.attackEntityFrom(src,amount)) return false;
        if(src.getEntity() instanceof EntityLivingBase && !(src.getEntity() instanceof EntityMBODolphin)
                && !(src.getEntity() instanceof EntityPlayer && ((EntityPlayer)src.getEntity()).capabilities.disableDamage)) {
            for(Object obj:worldObj.getEntitiesWithinAABB(getClass(),boundingBox.expand(16,8,16))) {
                EntityMBODolphin friend=(EntityMBODolphin)obj;
                friend.enemy=(EntityLivingBase)src.getEntity();
                friend.anger=200;
            }
        }
        return true;
    }
    private void findCompany() {
        guardian=null;
        companion=null;
        toy=null;
        double best=100, near=64;
        for(Object obj:worldObj.getEntitiesWithinAABBExcludingEntity(this,boundingBox.expand(10,8,10))) {
            Entity e=(Entity)obj;
            double d=getDistanceSqToEntity(e);
            if(e instanceof EntityMBOGuardian && d<64) guardian=(EntityMBOGuardian)e;
            if(e instanceof EntityPlayer && d<best && follows((EntityPlayer)e)) {
                companion=(EntityPlayer)e; best=d;
            }
            if(e instanceof EntityItem && d<near && e.isInWater() && ((EntityItem)e).delayBeforeCanPickup<=0) {
                toy=(EntityItem)e; near=d;
            }
        }
    }
    private boolean follows(EntityPlayer p) {
        return p.isEntityAlive() && (SwimmingHooks.wantsToSwim(p) ||
                ((p.ridingEntity instanceof EntityBoat || p.ridingEntity instanceof EntityMBOBoat)
                        && Math.hypot(p.ridingEntity.motionX,p.ridingEntity.motionZ)>.03));
    }
    private void toss() {
        double yaw=Math.toRadians(rotationYaw);
        EntityItem thrown=new EntityItem(worldObj,posX,posY+height*.7,posZ,getHeldItem().copy());
        thrown.motionX=-Math.sin(yaw)*.3; thrown.motionZ=Math.cos(yaw)*.3;
        thrown.motionY=.3;
        thrown.delayBeforeCanPickup=40;
        if(worldObj.spawnEntityInWorld(thrown)) {
            setCurrentItemOrArmor(0,null);
            playDelay=40+rand.nextInt(60);
            playSound(sound("play"),1,1);
        }
    }
    protected void swimTick() {
        if(breaching && motionY<=0) { breaching=false; playSound(sound("splash"),.6F,1); }
        if(breaching && motionY>0) return;
        if(getHeldItem()!=null && --tossTicks<=0) toss();
        if(playDelay>0) playDelay--;
        if(biteDelay>0) biteDelay--;
        if(anger>0) anger--;
        if(ticksExisted%10==0) findCompany();
        if(breath<140) {
            // Seek an opening in ice or overhangs rather than pushing against a roof.
            if (isCollidedVertically && water(posX,posY,posZ)) wander(.3);
            else steer(posX,posY+3,posZ,.32);
            return;
        }
        if(guardian!=null && guardian.isEntityAlive() && getDistanceSqToEntity(guardian)<64) {
            steer(2*posX-guardian.posX,posY,2*posZ-guardian.posZ,.42);
            return;
        }
        if(anger>0 && enemy!=null && enemy.isEntityAlive() && getDistanceSqToEntity(enemy)<400) {
            if(isChild()) steer(2*posX-enemy.posX,posY,2*posZ-enemy.posZ,.38);
            else {
                steer(enemy.posX,enemy.posY,enemy.posZ,.4);
                if(biteDelay==0 && getDistanceSqToEntity(enemy)<3 && canEntityBeSeen(enemy)) {
                    enemy.attackEntityFrom(DamageSource.causeMobDamage(this),3);
                    playSound(sound("attack"),1,1);
                    biteDelay=20;
                }
            }
            return;
        }
        if(guideTicks>0 && destination!=null) {
            guideTicks--;
            if(Math.hypot(posX-destination[0],posZ-destination[1])<4) {
                guideTicks=0; destination=null; worldObj.setEntityState(this,(byte)38);
            } else {
                double dx=destination[0]-posX,dz=destination[1]-posZ;
                double step=Math.min(1,5/Math.hypot(dx,dz));
                double y=Math.min(60,posY+.3);
                boolean clear=false;
                for(double angle:GUIDE_TURNS) {
                    double x=posX+(dx*Math.cos(angle)-dz*Math.sin(angle))*step;
                    double z=posZ+(dx*Math.sin(angle)+dz*Math.cos(angle))*step;
                    if(!water(x,y,z) || !water((posX+x)/2,y,(posZ+z)/2)) continue;
                    steer(x,y,z,.35);
                    clear=true;
                    break;
                }
                if(!clear) wander(.24);
                if(rand.nextInt(80)==0) worldObj.setEntityState(this,(byte)38);
            }
            return;
        }
        if(companion!=null && follows(companion) && getDistanceSqToEntity(companion)<256) {
            if(SwimmingHooks.wantsToSwim(companion) && MboPotions.dolphinsGrace!=null
                    && (!companion.isPotionActive(MboPotions.dolphinsGrace) || rand.nextInt(6)==0))
                companion.addPotionEffect(new PotionEffect(MboPotions.dolphinsGrace.id,100,0,true));
            if(getDistanceSqToEntity(companion)>6.25) steer(companion.posX,companion.posY-.4,companion.posZ,.44);
            return;
        }
        if(toy!=null && !toy.isDead && toy.isInWater() && toy.delayBeforeCanPickup<=0
                && getHeldItem()==null && playDelay==0 && worldObj.getGameRules().getGameRuleBooleanValue("mobGriefing")) {
            steer(toy.posX,toy.posY,toy.posZ,.29);
            if(getDistanceSqToEntity(toy)<1.4 && canEntityBeSeen(toy)) {
                setCurrentItemOrArmor(0,toy.getEntityItem().copy());
                toy.setDead(); toy=null; tossTicks=12+rand.nextInt(16);
            }
            return;
        }
        if(!breaching && rand.nextInt(10)==0 && !water(posX,posY+1,posZ) && !isCollidedHorizontally) {
            double a=Math.toRadians(rotationYaw);
            for(int i=0;i<=6;i++) {
                double x=posX-i*Math.sin(a),z=posZ+i*Math.cos(a);
                if(!water(x,posY,z) || !worldObj.isAirBlock((int)Math.floor(x),(int)Math.floor(posY)+1,(int)Math.floor(z))
                        || !worldObj.isAirBlock((int)Math.floor(x),(int)Math.floor(posY)+2,(int)Math.floor(z))) return;
            }
            motionY=.7; motionX-=Math.sin(a)*.6; motionZ+=Math.cos(a)*.6;
            breaching=true;
            playSound(sound("jump"),1,1);
        } else wander(.24);
    }
}
