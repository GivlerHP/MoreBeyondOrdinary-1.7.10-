package ru.givler.mbo.entity.monster;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.block.material.Material;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

// A visual copy of the weapon, never an item that players can farm by dodging.
public final class EntityDrownedSpear extends EntityThrowable {
    public EntityDrownedSpear(World world) { super(world); }

    public EntityDrownedSpear(World world, EntityMBODrowned owner, EntityLivingBase target) {
        super(world,owner);
        dataWatcher.updateObject(10,owner.getHeldItem().copy());
        double dx=target.posX-posX, dz=target.posZ-posZ;
        double dy=target.boundingBox.minY+target.height/3-posY;
        setThrowableHeading(dx,dy+.2*Math.sqrt(dx*dx+dz*dz),dz,1.6F,
                14-4*world.difficultySetting.getDifficultyId());
    }

    protected void entityInit() { dataWatcher.addObjectByDataType(10,5); }
    public ItemStack weapon() { return dataWatcher.getWatchableObjectItemStack(10); }
    protected float getGravityVelocity() { return .05F; }

    public void onUpdate() {
        super.onUpdate();
        // EntityThrowable applies 0.8 water drag, a thrown trident uses 0.99.
        if (isInWater()) {
            motionX*=.99/.8;
            motionZ*=.99/.8;
            motionY=(motionY+.05)*(.99/.8)-.05;
        }
        if (ticksExisted>100 || (!worldObj.isRemote && weapon()==null)) setDead();
    }

    protected void onImpact(MovingObjectPosition hit) {
        if (worldObj.isRemote) return;
        if (hit.entityHit!=null)
            hit.entityHit.attackEntityFrom(DamageSource.causeThrownDamage(this,getThrower()),8F);
        Material surface=hit.entityHit==null
                ? worldObj.getBlock(hit.blockX,hit.blockY,hit.blockZ).getMaterial() : null;
        boolean armored=hit.entityHit instanceof EntityLivingBase
                && ((EntityLivingBase)hit.entityHit).getTotalArmorValue()>0;
        playSound(impactSound(surface,armored),.85F,.92F+rand.nextFloat()*.12F);
        setDead();
    }

    static String impactSound(Material surface,boolean armored) {
        if (armored || surface==Material.iron || surface==Material.anvil)
            return "minefantasy2:weapon.hit.blade.metal";
        if (surface==Material.rock || surface==Material.glass)
            return "minefantasy2:weapon.hit.blade.stone";
        return "minefantasy2:weapon.hit.blade.wood";
    }
}
