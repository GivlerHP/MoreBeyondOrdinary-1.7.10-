package ru.givler.mbo.entity.monster;

import ru.givler.mbo.api.content.MboItems;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import ru.givler.mbo.handler.UndeadEvents;
import ru.givler.mbo.entity.fauna.AquaticMovement;
import ru.givler.mbo.integration.minefantasy2.MineFantasyCompat;

public final class EntityMBODrowned extends EntityZombie {
    private boolean shell;
    private ItemStack[] recoveredGear;
    private int swimTicks, throwDelay = 40;
    private double swimY, heading;
    private static final byte IDLE=0, LIFT=1, THROW=2, RECOVER=3;
    private int recoveryTicks;
    private float previousAim, aim, previousStrike, strike;

    public float aimProgress(float partial) {
        float t=previousAim+(aim-previousAim)*Math.max(0,Math.min(1,partial));
        return t*t*(3-2*t);
    }

    public float strikeProgress(float partial) {
        float t=previousStrike+(strike-previousStrike)*Math.max(0,Math.min(1,partial));
        return t*t*(3-2*t);
    }

    public boolean spearReleased() { return dataWatcher.getWatchableObjectByte(21)==RECOVER; }

    void animateSpear() {
        byte phase=dataWatcher.getWatchableObjectByte(21);
        previousAim=aim;
        previousStrike=strike;
        aim=phase==LIFT || phase==THROW ? Math.min(1F,aim+1F/7) : Math.max(0F,aim-.2F);
        strike=phase==THROW || phase==RECOVER ? Math.min(1F,strike+1F/3) : Math.max(0F,strike-.25F);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(21, (byte)0);
    }

    public boolean aiming() {
        byte phase=dataWatcher.getWatchableObjectByte(21);
        return phase==LIFT || phase==THROW;
    }

    private boolean spear(ItemStack stack) {
        return stack != null && MineFantasyCompat.isLoaded() && Equipment.isSpear(stack);
    }

    // Other mods also equip EntityZombie subclasses after their initial spawn.
    @Override
    public void setCurrentItemOrArmor(int slot, ItemStack stack) {
        if (stack == null || (slot == 0 && spear(stack))) super.setCurrentItemOrArmor(slot, stack);
    }


    public EntityMBODrowned(World world) {
        super(world);
        getNavigator().setAvoidsWater(false);
        // PathNavigate's swim mode projects the starting node onto the surface.
        getNavigator().setCanSwim(false);
    }

    @Override
    public void setJumping(boolean jump) {
        // The inherited zombie swim task requests a jump on most water ticks.
        super.setJumping(jump && !isInWater());
    }

    public boolean canBreatheUnderwater() { return true; }
    public boolean getCanSpawnHere() {
        return worldObj.difficultySetting.getDifficultyId()!=0 && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this,boundingBox).isEmpty();
    }

    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setVillager(false);
        setChild(rand.nextFloat()<.05F);
        shell=rand.nextFloat()<.03F;
        setCanPickUpLoot(false);
        setCurrentItemOrArmor(0, MineFantasyCompat.isLoaded() && rand.nextFloat()<.0625F ? Equipment.spear() : null);
        return data;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        // The swim controller already supplies propulsion. Keep vanilla drag and collisions.
        if (isInWater() && !worldObj.isRemote) super.moveEntityWithHeading(0, 0);
        else super.moveEntityWithHeading(strafe, forward);
    }

    @Override
    protected float func_110146_f(float yaw, float distance) {
        if (!isInWater() || isRiding()) return super.func_110146_f(yaw, distance);
        // The ground body helper otherwise turns an idle swimmer toward its wandering head.
        renderYawOffset = rotationYawHead = rotationYaw;
        return distance;
    }

    @Override
    public void onLivingUpdate() {
        float headingBeforeAI = rotationYaw;
        boolean swimming = isInWater();
        super.onLivingUpdate();
        if (isInWater()) extinguish();
        if (worldObj.isRemote) {
            animateSpear();
            return;
        }
        if (!isEntityAlive()) return;
        // Conversion reads the old zombie's NBT before the new spawn can be
        // vetoed. Return picked-up gear only after the spawn actually succeeds.
        if (recoveredGear!=null) {
            for (ItemStack stack:recoveredGear) if (stack!=null) entityDropItem(stack,0);
            recoveredGear=null;
        }
        EntityLivingBase target=getAttackTarget();
        if (target!=null && worldObj.isDaytime() && !target.isInWater() && isInWater()) {
            setAttackTarget(null);
            target=null;
        }
        boolean visible=target!=null && target.isEntityAlive() && canEntityBeSeen(target);
        double distance=visible ? getDistanceToEntity(target) : Double.MAX_VALUE;
        boolean ranged=visible && distance<=10 && distance>2 && spear(getHeldItem());
        if (recoveryTicks>0) recoveryTicks--;
        if (!ranged) {
            throwDelay=40;
        } else {
            getLookHelper().setLookPositionWithEntity(target,30,30);
            getNavigator().clearPathEntity();
            if (--throwDelay<=0) {
                if (worldObj.spawnEntityInWorld(new EntityDrownedSpear(worldObj,this,target))) {
                    recoveryTicks=6;
                    playSound("mbo:entity.drowned.shoot",1F,1F/(rand.nextFloat()*.4F+.8F));
                }
                throwDelay=40;
            }
        }
        byte phase=recoveryTicks>0 ? RECOVER : throwDelay<=3 ? THROW : throwDelay<=15 ? LIFT : IDLE;
        if (dataWatcher.getWatchableObjectByte(21)!=phase) dataWatcher.updateObject(21,phase);
        if (!isInWater()) { swimTicks=0; return; }
        // Ignore land navigation's yaw changes, but retain the network interpolation on clients.
        if (swimming && !isRiding()) rotationYaw = headingBeforeAI;
        swim(visible ? target : null,ranged);
    }

    void swim(EntityLivingBase target,boolean ranged) {
        boolean visible=target!=null;
        double distance=visible ? getDistanceToEntity(target) : Double.MAX_VALUE;
        int x=net.minecraft.util.MathHelper.floor_double(posX);
        int z=net.minecraft.util.MathHelper.floor_double(posZ);
        int y=net.minecraft.util.MathHelper.floor_double(boundingBox.minY);
        boolean nearSurface=!water(x,y+2,z);
        double desired;
        if (visible) {
            swimTicks=0;
            double dx=target.posX-posX, dz=target.posZ-posZ;
            double horizontal=Math.sqrt(dx*dx+dz*dz);
            if (ranged || horizontal < 1 || hurtTime > 0) {
                AquaticMovement.face(this,dx,dz,18F);
                if (hurtTime == 0) {
                    motionX*=.5;
                    motionZ*=.5;
                }
            } else {
                AquaticMovement.swim(this,dx,dz,.035*horizontal/Math.max(1,distance),18F);
            }
            desired=Math.max(-.22,Math.min(.22,(target.posY-posY)*.16));
        } else {
            if (--swimTicks<=0 || isCollidedHorizontally) {
                swimTicks=60+rand.nextInt(81);
                int low=y, high=y;
                while (low>y-5 && water(x,low-1,z)) low--;
                while (high<y+7 && water(x,high+1,z)) high++;
                swimY=low+Math.max(0,high-low-3)*(.2+.65*rand.nextDouble());
                heading=rand.nextDouble()*Math.PI*2;
            }
            getNavigator().clearPathEntity();
            double dx=Math.cos(heading), dz=Math.sin(heading);
            if (water(net.minecraft.util.MathHelper.floor_double(posX+dx),y,
                    net.minecraft.util.MathHelper.floor_double(posZ+dz))) {
                if (hurtTime == 0) AquaticMovement.swim(this,dx,dz,.012,7F);
            } else swimTicks=0;
            desired=Math.max(-.09,Math.min(.09,(swimY-posY)*.08));
        }
        if (nearSurface && (!visible || target.isInWater())) {
            desired=water(x,y-1,z) ? -.09 : 0;
            swimY=Math.min(swimY,posY-1);
        }
        // Vanilla water travel has already applied drag and -0.02 gravity.
        motionY=(motionY+.02)*.55+desired*.45;
    }

    private boolean water(int x,int y,int z) {
        return worldObj.blockExists(x,y,z) && worldObj.getBlock(x,y,z).getMaterial()==Material.water;
    }

    private String voice(String event) {
        return "mbo:entity.drowned."+event+(isInWater() ? "_water" : "");
    }
    @Override
    protected String getSwimSound() { return "mbo:entity.drowned.swim"; }
    protected String getLivingSound() { return voice("ambient"); }
    protected String getHurtSound() { return voice("hurt"); }
    protected String getDeathSound() { return voice("death"); }
    protected void func_145780_a(int x,int y,int z,net.minecraft.block.Block block) {
        if (!isInWater()) super.func_145780_a(x,y,z,block);
    }

    protected void dropRareDrop(int bonus) {}
    protected void dropFewItems(boolean player,int looting) {
        super.dropFewItems(player,looting);
        if (shell) dropItem(MboItems.nautilusShell,1);
        if (player && rand.nextFloat()<.11F+.02F*looting)
            entityDropItem(MineFantasyCompat.isLoaded()?Equipment.copper():new ItemStack(MboItems.copperIngot),0);
    }

    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("Nautilus",shell);
        if (recoveredGear!=null) {
            for (int i=0;i<5;i++) if (recoveredGear[i]!=null)
                n.setTag("MBORecovered"+i,recoveredGear[i].writeToNBT(new NBTTagCompound()));
        }
    }
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        shell=n.getBoolean("Nautilus") || (getHeldItem()!=null && getHeldItem().getItem()==MboItems.nautilusShell);
        recoveredGear=null;
        for (int i=0;i<5;i++) {
            ItemStack item=getEquipmentInSlot(i);
            ItemStack recovered=n.hasKey("MBORecovered"+i)
                    ? ItemStack.loadItemStackFromNBT(n.getCompoundTag("MBORecovered"+i)) : null;
            if (item!=null && !(i==0 && spear(item))) {
                if (equipmentDropChances[i]>1 && item.getItem()!=MboItems.nautilusShell) recovered=item;
                setCurrentItemOrArmor(i,null);
                equipmentDropChances[i]=.085F;
            }
            if (recovered!=null) {
                if (recoveredGear==null) recoveredGear=new ItemStack[5];
                recoveredGear[i]=recovered;
            }
        }
        setCanPickUpLoot(false);
    }

    private static final class Equipment {
        static boolean isSpear(ItemStack stack) {
            return stack.getItem()==minefantasy.mf2.item.list.CustomToolListMF.standard_spear;
        }
        static ItemStack spear() {
            return minefantasy.mf2.item.list.CustomToolListMF.standard_spear.construct("Copper","OakWood");
        }
        static ItemStack copper() { return minefantasy.mf2.item.list.ComponentListMF.ingot("copper"); }
    }

    public static final class Events {
        @SubscribeEvent
        public void drown(LivingUpdateEvent event) {
            if (event.entityLiving.getClass()!=EntityZombie.class || event.entityLiving.worldObj.isRemote) return;
            EntityZombie zombie=(EntityZombie)event.entityLiving;
            if (zombie.isVillager() || !zombie.isEntityAlive()) return;
            NBTTagCompound n=zombie.getEntityData();
            int ticks=n.getInteger("MBOImmersion");
            if (ticks<600 && !zombie.isInsideOfMaterial(Material.water)) {
                if (ticks!=0) n.removeTag("MBOImmersion");
            } else if (ticks>=899) {
                n.removeTag("MBOImmersion");
                UndeadEvents.convert(zombie,new EntityMBODrowned(zombie.worldObj));
            } else n.setInteger("MBOImmersion",ticks+1);
        }
    }
}
