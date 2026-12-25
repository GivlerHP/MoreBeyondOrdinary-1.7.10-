package ru.givler.mbo.entity.fauna;

import net.minecraft.entity.*;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import ru.givler.mbo.api.content.MboItems;

/** Wild adults can pair directly. There is deliberately no owner, saddle or rider input. */
public final class EntityMBONautilus extends MarineAnimal {
    private int dryAir=300, chargeCooldown, charging, courtship, angry;
    private EntityLivingBase target;
    private EntityMBONautilus mate;

    public EntityMBONautilus(World w) { super(w); setSize(.875F,.95F); }
    public String species() { return "nautilus"; }
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(15);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(1);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(.3);
    }
    protected String getLivingSound() { return sound(isInWater()?"ambient":"ambient_land"); }
    protected String getDeathSound() { return sound(isInWater()?"death":"death_land"); }
    protected String getHurtSound() { return sound(isInWater()?"hurt":"hurt_land"); }
    protected void breathe() {
        if(isInWater()) dryAir=300;
        else if(--dryAir<=-20) { dryAir=0; attackEntityFrom(DamageSource.drown,2); }
        setAir(dryAir);
    }
    protected void dropFewItems(boolean player,int looting) {
        if(player && !isChild() && rand.nextFloat()<.05F+.01F*looting)
            dropItem(MboItems.nautilusShell,1);
    }
    private static boolean bucket(ItemStack s) {
        if(s!=null) for(int i=0;i<4;i++) if(s.getItem()==MboItems.fishBuckets[i]) return true;
        return false;
    }
    public boolean isBreedingItem(ItemStack stack) { return fish(stack)||bucket(stack); }
    public boolean interact(EntityPlayer player) {
        ItemStack food=player.getHeldItem();
        if(!isBreedingItem(food)) return super.interact(player);
        boolean heal=getHealth()<getMaxHealth();
        if(!heal && !isChild() && (getGrowingAge()!=0 || isInLove())) return false;
        if(!worldObj.isRemote) {
            if(heal) heal(2);
            else if(isChild()) setGrowingAge(Math.min(0,getGrowingAge()+Math.max(1,-getGrowingAge()/10)));
            else func_146082_f(player);
            if(!player.capabilities.isCreativeMode) {
                if(bucket(food)) player.inventory.setInventorySlotContents(player.inventory.currentItem,new ItemStack(Items.water_bucket));
                else if(--food.stackSize==0) player.inventory.setInventorySlotContents(player.inventory.currentItem,null);
            }
            playSound(sound("eat"),1,1);
            func_110163_bv();
        }
        return true;
    }
    public EntityMBONautilus createChild(EntityAgeable other) { return new EntityMBONautilus(worldObj); }
    public boolean attackEntityFrom(DamageSource src,float amount) {
        if(!super.attackEntityFrom(src,amount)) return false;
        if(src.getEntity() instanceof EntityLivingBase && src.getEntity()!=this) {
            target=(EntityLivingBase)src.getEntity();
            angry=100;
        }
        return true;
    }
    private boolean breed() {
        if(!isInLove()) { mate=null; courtship=0; return false; }
        if(mate==null || !mate.isEntityAlive() || !mate.isInLove() || getDistanceSqToEntity(mate)>144) {
            mate=null;
            courtship=0;
            if(ticksExisted%10==0) for(Object e:worldObj.getEntitiesWithinAABB(getClass(),boundingBox.expand(8,5,8))) {
                EntityMBONautilus other=(EntityMBONautilus)e;
                if(canMateWith(other)) { mate=other; break; }
            }
        }
        if(mate==null) return false;
        steer(mate.posX,mate.posY,mate.posZ,.09);
        if(++courtship>=60 && getDistanceSqToEntity(mate)<9) {
            EntityMBONautilus child=createChild(mate);
            child.setGrowingAge(-24000);
            child.setLocationAndAngles(posX,posY,posZ,rotationYaw,0);
            child.func_110163_bv();
            if(worldObj.spawnEntityInWorld(child)) {
                setGrowingAge(6000); mate.setGrowingAge(6000);
                resetInLove(); mate.resetInLove();
                worldObj.setEntityState(this,(byte)18);
                if(worldObj.getGameRules().getGameRuleBooleanValue("doMobLoot"))
                    worldObj.spawnEntityInWorld(new EntityXPOrb(worldObj,posX,posY,posZ,1+rand.nextInt(7)));
            }
            courtship=0;
        }
        return true;
    }
    protected void swimTick() {
        if(chargeCooldown>0 && --chargeCooldown==0) playSound(sound("dash_ready"),.6F,1);
        if(angry>0) angry--;
        if(breed()) return;
        if(target!=null && (!target.isEntityAlive() || !target.isInWater() || getDistanceSqToEntity(target)>144
                || (angry==0 && !(target instanceof EntityMBOPufferfish)))) target=null;
        if(isChild() && target!=null) {
            steer(2*posX-target.posX,posY,2*posZ-target.posZ,.26);
            return;
        }
        if(!isChild() && target==null && chargeCooldown==0 && ticksExisted%10==0) {
            double best=121;
            for(Object e:worldObj.getEntitiesWithinAABB(EntityMBOPufferfish.class,boundingBox.expand(11,11,11))) {
                EntityMBOPufferfish fish=(EntityMBOPufferfish)e;
                double d=getDistanceSqToEntity(fish);
                if(d<best && fish.isInWater() && canEntityBeSeen(fish)) { target=fish; best=d; }
            }
        }
        if(target!=null && (charging>0 || chargeCooldown==0)) {
            if(charging==0) {
                charging=20; chargeCooldown=80;
                playSound(sound("dash"),1,1);
                double distance=Math.max(.1,getDistanceToEntity(target));
                motionX=(target.posX-posX)*.6/distance;
                motionY=(target.posY-posY)*.6/distance;
                motionZ=(target.posZ-posZ)*.6/distance;
                AquaticMovement.face(this,target.posX-posX,target.posZ-posZ,180);
            }
            charging--;
            steer(target.posX,target.posY,target.posZ,.6);
            if(getDistanceSqToEntity(target)<2.25 && canEntityBeSeen(target)) {
                if(target.attackEntityFrom(DamageSource.causeMobDamage(this),3))
                    target.knockBack(this,2,posX-target.posX,posZ-target.posZ);
                charging=0; target=null;
            }
            return;
        }
        charging=0;
        EntityPlayer p=worldObj.getClosestPlayerToEntity(this,10);
        if(p!=null && isBreedingItem(p.getHeldItem())) {
            if(getDistanceSqToEntity(p)>6.25) steer(p.posX,p.posY,p.posZ,.2);
        } else wander(.13);
    }
}
